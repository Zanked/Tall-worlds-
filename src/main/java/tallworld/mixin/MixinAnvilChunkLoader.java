package tallworld.mixin;

import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tallworld.TallWorldHooks;

/**
 * Формат Anvil хранит Y секции в байте, так что 0..31 влезает.
 * Старые чанки (секции 0..15) читаются как есть, выше просто воздух.
 */
@Mixin(AnvilChunkLoader.class)
public abstract class MixinAnvilChunkLoader {

    @ModifyConstant(method = "readChunkFromNBT", constant = @Constant(intValue = 16))
    private int tallworld$sections(int original) {
        return TallWorldHooks.SECTIONS;
    }
}
