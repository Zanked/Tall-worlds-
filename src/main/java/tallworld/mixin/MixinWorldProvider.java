package tallworld.mixin;

import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tallworld.TallWorldHooks;

@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider {

    @ModifyConstant(method = "getHeight", constant = @Constant(intValue = 256), require = 0, remap = false)
    private int tallworld$height(int original) {
        return TallWorldHooks.maxHeight(((WorldProvider) (Object) this).getDimension());
    }

    @ModifyConstant(method = "getActualHeight", constant = @Constant(intValue = 256), require = 0, remap = false)
    private int tallworld$actual(int original) {
        return TallWorldHooks.maxHeight(((WorldProvider) (Object) this).getDimension());
    }
}
