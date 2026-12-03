package tallworld.mixin;

import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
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

    @Shadow private boolean sentToPlayers;
    @Shadow private int changes;
    @Shadow private int changedSectionFilter;
    @Shadow @Final private PlayerChunkMap playerChunkMap;

    /** Первая отправка чанка клиенту: маска всех секций. */
    @ModifyConstant(method = {"sendToPlayers", "sendToPlayer"},
            constant = @Constant(intValue = 65535))
    private int tallworld$fullMask(int original) {
        return -1;
    }

    /**
     * Ванильный формат изменения блока пакует Y в 8 бит (short: x<<12|z<<8|y),
     * поэтому для y >= 256 принудительно переключаемся на пересылку секций целиком
     * (changes = 64 -> update() шлёт SPacketChunkData по changedSectionFilter).
     */
    @Inject(method = "blockChanged", at = @At("HEAD"), cancellable = true)
    private void tallworld$tallBlockChanged(int x, int y, int z, CallbackInfo ci) {
        if (y >= 256) {
            if (this.sentToPlayers) {
                if (this.changes == 0) {
                    ((IPlayerChunkMapInvoker) this.playerChunkMap)
                            .tallworld$entryChanged((PlayerChunkMapEntry) (Object) this);
                }
                this.changedSectionFilter |= 1 << (y >> 4);
                this.changes = 64;
            }
            ci.cancel();
        }
    }
}
