package tallworld.mixin;

import net.minecraft.client.renderer.ViewFrustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tallworld.TallWorldHooks;

@Mixin(ViewFrustum.class)
public abstract class MixinViewFrustum {

    /** countChunksY = 16 -> 32 */
    @ModifyConstant(method = "setCountChunksXYZ", constant = @Constant(intValue = 16))
    private int tallworld$countY(int original) {
        return TallWorldHooks.SECTIONS;
    }
}
