package tallworld.mixin;

import net.minecraft.client.network.NetHandlerPlayClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinNetHandlerPlayClient {

    /** markBlockRangeForRenderUpdate(..., 256, ...) после получения чанка */
    @ModifyConstant(method = "handleChunkData", constant = @Constant(intValue = 256))
    private int tallworld$renderRange(int original) {
        return 512;
    }
}
