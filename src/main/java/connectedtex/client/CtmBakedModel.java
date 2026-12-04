package connectedtex.client;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import org.apache.commons.lang3.tuple.Pair;

/** Оборачивает модель блока и подменяет текстуры граней по правилам. */
public final class CtmBakedModel implements IBakedModel {
    private final IBakedModel original;

    public CtmBakedModel(IBakedModel original) {
        this.original = original;
    }

    public IBakedModel original() {
        return original;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
        List<BakedQuad> base = original.getQuads(state, side, rand);
        if (state == null || base.isEmpty()) return base;
        CtmContext ctx = CtmContext.get();
        if (ctx == null) return base;
        RuleSet rs = RuleSet.get();
        if (rs.isEmpty()) return base;
        List<BakedQuad> out = null;
        for (int i = 0; i < base.size(); i++) {
            BakedQuad q = base.get(i);
            BakedQuad n;
            try {
                n = QuadMapper.map(rs, q, state, ctx.world, ctx.pos);
            } catch (Throwable t) {
                n = q;                                   // никогда не ломаем рендер блока
            }
            if (n != q) {
                if (out == null) out = new ArrayList<BakedQuad>(base);
                out.set(i, n);
            }
        }
        return out == null ? base : out;
    }

    @Override public boolean isAmbientOcclusion() { return original.isAmbientOcclusion(); }
    @Override public boolean isAmbientOcclusion(IBlockState state) { return original.isAmbientOcclusion(state); }
    @Override public boolean isGui3d() { return original.isGui3d(); }
    @Override public boolean isBuiltInRenderer() { return original.isBuiltInRenderer(); }
    @Override public TextureAtlasSprite getParticleTexture() { return original.getParticleTexture(); }
    @Override public ItemCameraTransforms getItemCameraTransforms() { return original.getItemCameraTransforms(); }
    @Override public ItemOverrideList getOverrides() { return original.getOverrides(); }

    @Override
    public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
        Pair<? extends IBakedModel, Matrix4f> p = original.handlePerspective(type);
        return Pair.of(this, p.getRight());
    }
}
