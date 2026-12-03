package tallworld.mixin;

import net.minecraft.world.ChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Кэш чанков для рендера: иначе всё выше 256 рисуется как воздух. */
@Mixin(ChunkCache.class)
public abstract class MixinChunkCache {

    @ModifyConstant(method = {"getBlockState", "getTileEntity", "getLightForExt", "getCombinedLight",
            "isAirBlock", "getLightFor"},
            constant = @Constant(intValue = 256), require = 0)
    private int tallworld$height(int original) {
        return 512;
    }
}
