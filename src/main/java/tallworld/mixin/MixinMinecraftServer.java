package tallworld.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tallworld.TallWorldHooks;

/** server.properties max-build-height по умолчанию 256: поднимаем минимум до 512. */
@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer {

    @Inject(method = "getBuildLimit", at = @At("RETURN"), cancellable = true)
    private void tallworld$buildLimit(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() < TallWorldHooks.HEIGHT) {
            cir.setReturnValue(TallWorldHooks.HEIGHT);
        }
    }
}
