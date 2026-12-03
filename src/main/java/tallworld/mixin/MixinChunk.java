package tallworld.mixin;

import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tallworld.TallWorldHooks;

@Mixin(Chunk.class)
public abstract class MixinChunk {

    /** storageArrays[16] и entityLists[16] -> 32 */
    @ModifyConstant(method = "<init>(Lnet/minecraft/world/World;II)V",
            constant = @Constant(intValue = 16))
    private int tallworld$sections(int original) {
        return TallWorldHooks.SECTIONS;
    }

    /** Chunk(World, ChunkPrimer, x, z): цикл по Y и локальная переменная 256 */
    @ModifyConstant(method = "<init>(Lnet/minecraft/world/World;Lnet/minecraft/world/chunk/ChunkPrimer;II)V",
            constant = @Constant(intValue = 256))
    private int tallworld$primerHeight(int original) {
        return TallWorldHooks.HEIGHT;
    }

    @ModifyConstant(method = "isEmptyBetween", constant = @Constant(intValue = 256), require = 0)
    private int tallworld$emptyBetweenA(int original) {
        return TallWorldHooks.HEIGHT;
    }

    @ModifyConstant(method = "isEmptyBetween", constant = @Constant(intValue = 255), require = 0)
    private int tallworld$emptyBetweenB(int original) {
        return TallWorldHooks.HEIGHT - 1;
    }
}
