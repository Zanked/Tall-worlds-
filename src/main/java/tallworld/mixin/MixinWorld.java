package tallworld.mixin;

import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tallworld.TallWorldHooks;

@Mixin(World.class)
public abstract class MixinWorld {

    @ModifyConstant(method = "isOutsideBuildHeight", constant = @Constant(intValue = 256))
    private int tallworld$outside(int original) {
        return TallWorldHooks.maxHeight((World) (Object) this);
    }

    @ModifyConstant(method = "isValid", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$valid(int original) {
        return TallWorldHooks.maxHeight((World) (Object) this);
    }

    @ModifyConstant(method = "getHeight()I", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$height(int original) {
        return TallWorldHooks.maxHeight((World) (Object) this);
    }

    @ModifyConstant(method = "getActualHeight", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$actual(int original) {
        return TallWorldHooks.maxHeight((World) (Object) this);
    }

    /** isAreaLoaded(xs, ys, zs, xe, ye, ze, allowEmpty): yStart >= 256 */
    @ModifyConstant(method = "isAreaLoaded(IIIIIIZ)Z", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$areaLoaded(int original) {
        return TallWorldHooks.maxHeight((World) (Object) this);
    }
}
