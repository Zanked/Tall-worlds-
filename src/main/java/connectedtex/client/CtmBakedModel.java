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
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Оборачивает модель блока и подменяет текстуры граней по правилам. */
public final class CtmBakedModel implements IBakedModel {
    private static final Logger LOG = LogManager.getLogger("connectedtex");
    private static final AtomicInteger CALLS = new AtomicInteger(), NO_CTX = new AtomicInteger(),
            WITH_CTX = new AtomicInteger(), MAPPED = new AtomicInteger(), ERRORS = new AtomicInteger();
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
        int c = CALLS.incrementAndGet();
        if (c == 1 || c == 1000 || c == 20000 || c == 200000) {
            LOG.info("stats after {} getQuads: no-context={}, with-context={}, quads remapped={}, errors={}",
                    c, NO_CTX.get(), WITH_CTX.get(), MAPPED.get(), ERRORS.get());
        }
        CtmContext ctx = CtmContext.get();
        if (ctx == null) { NO_CTX.incrementAndGet(); return base; }
        WITH_CTX.incrementAndGet();
        RuleSet rs = RuleSet.get();
        if (rs.isEmpty()) return base;
        List<BakedQuad> out = null;
        for (int i = 0; i < base.size(); i++) {
            BakedQuad q = base.get(i);
            BakedQuad n;
            try {
                n = QuadMapper.map(rs, q, state, ctx.world, ctx.pos);
            } catch (Throwable t) {
                if (ERRORS.incrementAndGet() <= 5) LOG.error("quad mapping failed", t);
                n = q;                                   // никогда не ломаем рендер блока
            }
            if (n != q) {
                MAPPED.incrementAndGet();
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
