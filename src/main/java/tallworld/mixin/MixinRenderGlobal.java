package tallworld.mixin;

import net.minecraft.client.renderer.RenderGlobal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(RenderGlobal.class)
public abstract class MixinRenderGlobal {

    /** обход видимости не должен обрезаться на Y=256 */
    @ModifyConstant(method = "getRenderChunkOffset", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$offsetLimit(int original) {
        return 512;
    }

    /** старт BFS, когда камера вне мира сверху */
    @ModifyConstant(method = "setupTerrain", constant = @Constant(intValue = 248), require = 0)
    private int tallworld$startTop(int original) {
        return 504;
    }
}
