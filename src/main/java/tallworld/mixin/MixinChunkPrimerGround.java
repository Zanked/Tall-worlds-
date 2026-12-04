package tallworld.mixin;

import net.minecraft.world.chunk.ChunkPrimer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Отдельно, потому что JustEnoughIDs/RoughlyEnoughIDs переписывает findGroundBlockIdx; тогда этот миксин отключается плагином. */
@Mixin(ChunkPrimer.class)
public abstract class MixinChunkPrimerGround {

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
