package tallworld.mixin;

import net.minecraft.world.chunk.ChunkPrimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Индекс блока: x<<12 | z<<8 | y  (y: 8 бит)  ->  x<<13 | z<<9 | y  (y: 9 бит).
 * Размер массива 65536 -> 131072.
 */
@Mixin(ChunkPrimer.class)
public abstract class MixinChunkPrimer {

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 65536))
    private int tallworld$size(int original) {
        return 131072;
    }

    @ModifyConstant(method = "getBlockIndex", constant = @Constant(intValue = 12))
    private static int tallworld$shiftX(int original) {
        return 13;
    }

    @ModifyConstant(method = "getBlockIndex", constant = @Constant(intValue = 8))
    private static int tallworld$shiftZ(int original) {
        return 9;
    }

    // findGroundBlockIdx: (x<<12 | z<<8) + 256 - 1, цикл с 255 вниз
    @ModifyConstant(method = "findGroundBlockIdx", constant = @Constant(intValue = 12), require = 0)
    private int tallworld$gShiftX(int original) { return 13; }

    @ModifyConstant(method = "findGroundBlockIdx", constant = @Constant(intValue = 8), require = 0)
    private int tallworld$gShiftZ(int original) { return 9; }

    @ModifyConstant(method = "findGroundBlockIdx", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$gHeight(int original) { return 512; }

    @ModifyConstant(method = "findGroundBlockIdx", constant = @Constant(intValue = 255), require = 0)
    private int tallworld$gTop(int original) { return 511; }
}
