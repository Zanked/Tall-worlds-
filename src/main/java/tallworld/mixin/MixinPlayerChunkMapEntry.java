package tallworld.mixin;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.SPacketBlockChange;
import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerChunkMapEntry.class)
public abstract class MixinPlayerChunkMapEntry {

    /** До скольких блоков выше 256 шлём одиночные пакеты; дальше - секции целиком (как в ванили при >=64). */
    private static final int TALL_LIMIT = 63;

    @Shadow private boolean sentToPlayers;
    @Shadow private int changes;
    @Shadow private int changedSectionFilter;
    @Shadow @Final private PlayerChunkMap playerChunkMap;
    @Shadow @Final private List<EntityPlayerMP> players;

    private List<BlockPos> tallworld$pending = new ArrayList<BlockPos>();
    private int tallworld$pendingMask;

    /** Первая отправка чанка клиенту: маска всех секций. */
    @ModifyConstant(method = {"sendToPlayers", "sendToPlayer"},
            constant = @Constant(intValue = 65535))
    private int tallworld$fullMask(int original) {
        return -1;
    }

    /**
     * Ванильный формат (short: x<<12|z<<8|y) не вмещает y >= 256.
     * Мало изменений -> одиночные SPacketBlockChange (long-позиция, Y до 4095),
     * много -> секции целиком (changes = 64).
     */
    @Inject(method = "blockChanged", at = @At("HEAD"), cancellable = true)
    private void tallworld$tallBlockChanged(int x, int y, int z, CallbackInfo ci) {
        if (y < 256) {
            return;
        }
        if (this.sentToPlayers) {
            Chunk chunk = ((PlayerChunkMapEntry) (Object) this).getChunk();
            int bit = 1 << (y >> 4);
            if (this.changes == 64) {
                this.changedSectionFilter |= bit;
            } else if (chunk != null && this.tallworld$pending.size() < TALL_LIMIT) {
                if (this.tallworld$pending.isEmpty() && this.changes == 0) {
                    ((IPlayerChunkMapInvoker) this.playerChunkMap)
                            .tallworld$entryChanged((PlayerChunkMapEntry) (Object) this);
                }
                this.tallworld$pending.add(new BlockPos((chunk.x << 4) + x, y, (chunk.z << 4) + z));
                this.tallworld$pendingMask |= bit;
            } else {
                this.tallworld$pending.clear();
                this.changedSectionFilter |= this.tallworld$pendingMask | bit;
                this.tallworld$pendingMask = 0;
                if (this.changes == 0) {
                    ((IPlayerChunkMapInvoker) this.playerChunkMap)
                            .tallworld$entryChanged((PlayerChunkMapEntry) (Object) this);
                }
                this.changes = 64;
            }
        }
        ci.cancel();
    }

    /** Перед ванильным update(): рассылаем накопленные одиночные изменения выше 256. */
    @Inject(method = "update", at = @At("HEAD"))
    private void tallworld$flushTall(CallbackInfo ci) {
        if (this.tallworld$pending.isEmpty()) {
            return;
        }
        Chunk chunk = ((PlayerChunkMapEntry) (Object) this).getChunk();
        if (this.sentToPlayers && chunk != null) {
            World world = chunk.getWorld();
            for (BlockPos pos : this.tallworld$pending) {
                SPacketBlockChange change = new SPacketBlockChange(world, pos);
                Packet<?> tile = null;
                IBlockState state = world.getBlockState(pos);
                if (state.getBlock().hasTileEntity(state)) {
                    TileEntity te = world.getTileEntity(pos);
                    if (te != null) {
                        tile = te.getUpdatePacket();
                    }
                }
                for (EntityPlayerMP player : this.players) {
                    player.connection.sendPacket(change);
                    if (tile != null) {
                        player.connection.sendPacket(tile);
                    }
                }
            }
        }
        this.tallworld$pending.clear();
        this.tallworld$pendingMask = 0;
    }
}
