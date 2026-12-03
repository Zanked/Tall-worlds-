package tallworld.mixin;

import net.minecraft.network.play.server.SPacketChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** "Полный чанк" раньше = маска 65535 (16 секций). Теперь = -1 (все 32 бита). */
@Mixin(SPacketChunkData.class)
public abstract class MixinSPacketChunkData {

    @ModifyConstant(method = "<init>(Lnet/minecraft/world/chunk/Chunk;I)V",
            constant = @Constant(intValue = 65535))
    private int tallworld$fullMask(int original) {
        return -1;
    }
}
