package connectedtex.mixin;

import connectedtex.client.CtmContext;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Передаёт обёртке модели мир и позицию блока на время его отрисовки в чанк. */
@Mixin(BlockModelRenderer.class)
public abstract class MixinBlockModelRenderer {

    @Inject(method = "renderModel(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/client/renderer/block/model/IBakedModel;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/client/renderer/BufferBuilder;ZJ)Z",
            at = @At("HEAD"))
    private void connectedtex$enter(IBlockAccess world, IBakedModel model, IBlockState state, BlockPos pos,
                                    BufferBuilder buffer, boolean checkSides, long rand,
                                    CallbackInfoReturnable<Boolean> cir) {
        CtmContext.enter(world, pos);
    }

    @Inject(method = "renderModel(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/client/renderer/block/model/IBakedModel;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/client/renderer/BufferBuilder;ZJ)Z",
            at = @At("RETURN"))
    private void connectedtex$exit(IBlockAccess world, IBakedModel model, IBlockState state, BlockPos pos,
                                   BufferBuilder buffer, boolean checkSides, long rand,
                                   CallbackInfoReturnable<Boolean> cir) {
        CtmContext.exit();
    }
}
