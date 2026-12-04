package connectedtex.client;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import connectedtex.core.CtmLogic;
import connectedtex.core.CtmRule;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** Подмена спрайта и UV у одного квада. */
final class QuadMapper {
    private QuadMapper() {}

    private static final Map<IBlockState, Map<EnumFacing, Set<String>>> NEIGHBOUR_KEYS =
            new ConcurrentHashMap<IBlockState, Map<EnumFacing, Set<String>>>();

    static void clearCaches() {
        NEIGHBOUR_KEYS.clear();
    }

    // ------------------------------------------------------------------ вход

    static BakedQuad map(RuleSet rs, BakedQuad quad, IBlockState state, IBlockAccess world, BlockPos pos) {
        TextureAtlasSprite sprite = quad.getSprite();
        if (sprite == null || quad.getFace() == null) return quad;
        String baseKey = rs.keyOf(sprite);
        BakedQuad cur = quad;
        String key = baseKey;
        for (int depth = 0; depth < 4; depth++) {
            RuleSet.Compiled r = rs.find(key, state, cur.getFace());
            if (r == null) break;
            BakedQuad next = apply(rs, r, cur, baseKey, state, world, pos);
            if (next == null || next == cur) break;
            cur = next;
            key = rs.keyOf(cur.getSprite());
        }
        return cur;
    }

    private static BakedQuad apply(RuleSet rs, RuleSet.Compiled r, BakedQuad quad, String baseKey,
                                   IBlockState state, IBlockAccess world, BlockPos pos) {
        CtmRule rule = r.rule;
        int idx;
        switch (rule.method) {
            case FIXED:
                idx = 0;
                break;
            case RANDOM:
                idx = pickRandom(rule, pos, quad.getFace(), r.sprites.length);
                break;
            case REPEAT: {
                EnumFacing[] ax = axes(quad);
                int s = dot(pos, ax[0]);
                int t = dot(pos, ax[1]);
                idx = Math.floorMod(t, rule.height) * rule.width + Math.floorMod(s, rule.width);
                break;
            }
            case HORIZONTAL:
            case VERTICAL:
            case CTM:
            case CTM_COMPACT: {
                int mask = mask(rs, r, quad, baseKey, state, world, pos);
                if (rule.method == CtmRule.Method.HORIZONTAL) idx = CtmLogic.horizontal(mask);
                else if (rule.method == CtmRule.Method.VERTICAL) idx = CtmLogic.vertical(mask);
                else idx = CtmLogic.ctm(mask);
                break;
            }
            default:
                return quad;
        }
        if (idx < 0 || idx >= r.sprites.length) return quad;
        TextureAtlasSprite ns = r.sprites[idx];
        if (ns == null) return quad;
        return remap(quad, ns);
    }

    // ------------------------------------------------------------------ соседи

    private static int mask(RuleSet rs, RuleSet.Compiled r, BakedQuad quad, String baseKey,
                            IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing[] ax = axes(quad);
        EnumFacing right = ax[0], down = ax[1], up = down.getOpposite(), left = right.getOpposite();
        EnumFacing face = quad.getFace();
        int m = 0;
        if (connects(rs, r, state, world, pos, face, baseKey, up)) m |= CtmLogic.N;
        if (connects(rs, r, state, world, pos, face, baseKey, right)) m |= CtmLogic.E;
        if (connects(rs, r, state, world, pos, face, baseKey, down)) m |= CtmLogic.S;
        if (connects(rs, r, state, world, pos, face, baseKey, left)) m |= CtmLogic.W;
        if (connects(rs, r, state, world, pos, face, baseKey, up, right)) m |= CtmLogic.NE;
        if (connects(rs, r, state, world, pos, face, baseKey, down, right)) m |= CtmLogic.SE;
        if (connects(rs, r, state, world, pos, face, baseKey, down, left)) m |= CtmLogic.SW;
        if (connects(rs, r, state, world, pos, face, baseKey, up, left)) m |= CtmLogic.NW;
        return m;
    }

    private static boolean connects(RuleSet rs, RuleSet.Compiled r, IBlockState state, IBlockAccess world,
                                    BlockPos pos, EnumFacing face, String baseKey, EnumFacing... dirs) {
        BlockPos np = pos;
        for (EnumFacing d : dirs) np = np.offset(d);
        IBlockState n = world.getBlockState(np);
        if (n.getBlock() == Blocks.AIR) return false;
        switch (r.rule.effectiveConnect()) {
            case MATERIAL:
                return n.getMaterial() == state.getMaterial();
            case TILE:
                return neighbourKeys(rs, n, face).contains(baseKey);
            default:
                return n.getBlock() == state.getBlock();
        }
    }

    /** Исходные ключи спрайтов, которыми блок-сосед рисует данную грань. */
    private static Set<String> neighbourKeys(RuleSet rs, IBlockState n, EnumFacing face) {
        Map<EnumFacing, Set<String>> perFace = NEIGHBOUR_KEYS.get(n);
        if (perFace == null) {
            perFace = new ConcurrentHashMap<EnumFacing, Set<String>>();
            NEIGHBOUR_KEYS.put(n, perFace);
        }
        Set<String> keys = perFace.get(face);
        if (keys == null) {
            keys = new HashSet<String>();
            try {
                IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(n);
                if (model instanceof CtmBakedModel) model = ((CtmBakedModel) model).original();
                collect(rs, model.getQuads(n, face, 0L), keys);
                collect(rs, model.getQuads(n, null, 0L), keys);
            } catch (Throwable ignored) {
                // модель с особым поведением: считаем, что граней нет
            }
            perFace.put(face, keys);
        }
        return keys;
    }

    private static void collect(RuleSet rs, List<BakedQuad> quads, Set<String> out) {
        for (BakedQuad q : quads) if (q.getSprite() != null) out.add(rs.keyOf(q.getSprite()));
    }

    // ------------------------------------------------------------------ геометрия

    private static final EnumFacing[][] DEFAULT_AXES = new EnumFacing[6][];

    static {
        DEFAULT_AXES[EnumFacing.DOWN.getIndex()]  = new EnumFacing[] {EnumFacing.EAST,  EnumFacing.NORTH};
        DEFAULT_AXES[EnumFacing.UP.getIndex()]    = new EnumFacing[] {EnumFacing.EAST,  EnumFacing.SOUTH};
        DEFAULT_AXES[EnumFacing.NORTH.getIndex()] = new EnumFacing[] {EnumFacing.WEST,  EnumFacing.DOWN};
        DEFAULT_AXES[EnumFacing.SOUTH.getIndex()] = new EnumFacing[] {EnumFacing.EAST,  EnumFacing.DOWN};
        DEFAULT_AXES[EnumFacing.WEST.getIndex()]  = new EnumFacing[] {EnumFacing.SOUTH, EnumFacing.DOWN};
        DEFAULT_AXES[EnumFacing.EAST.getIndex()]  = new EnumFacing[] {EnumFacing.NORTH, EnumFacing.DOWN};
    }

    private static int uvInt(VertexFormat format) {
        try {
            return format.getUvOffsetById(0) / 4;
        } catch (Throwable t) {
            return 4;
        }
    }

    /**
     * Направления в мире, в которые на этом квадe растут U (вправо по текстуре) и V (вниз по текстуре).
     * Берётся из самих вершин, поэтому верно и для повёрнутых моделей.
     */
    static EnumFacing[] axes(BakedQuad q) {
        EnumFacing[] def = DEFAULT_AXES[q.getFace().getIndex()];
        try {
            int[] d = q.getVertexData();
            VertexFormat fmt = q.getFormat();
            int stride = fmt.getIntegerSize();
            int uv = uvInt(fmt);
            if (d.length < stride * 4) return def;
            float[][] p = new float[4][3];
            float[] u = new float[4], v = new float[4];
            for (int i = 0; i < 4; i++) {
                for (int k = 0; k < 3; k++) p[i][k] = Float.intBitsToFloat(d[i * stride + k]);
                u[i] = Float.intBitsToFloat(d[i * stride + uv]);
                v[i] = Float.intBitsToFloat(d[i * stride + uv + 1]);
            }
            EnumFacing r = dominant(split(p, u));
            EnumFacing dn = dominant(split(p, v));
            if (r == null || dn == null) return def;
            if (r.getAxis() == dn.getAxis() || r.getAxis() == q.getFace().getAxis() || dn.getAxis() == q.getFace().getAxis()) return def;
            return new EnumFacing[] {r, dn};
        } catch (Throwable t) {
            return def;
        }
    }

    /** Вектор от вершин с малым параметром к вершинам с большим. */
    private static float[] split(float[][] p, float[] t) {
        float min = Math.min(Math.min(t[0], t[1]), Math.min(t[2], t[3]));
        float max = Math.max(Math.max(t[0], t[1]), Math.max(t[2], t[3]));
        if (max - min < 1e-6f) return null;
        float mid = (min + max) * 0.5f;
        float[] hi = new float[3], lo = new float[3];
        int nh = 0, nl = 0;
        for (int i = 0; i < 4; i++) {
            if (t[i] > mid) { nh++; for (int k = 0; k < 3; k++) hi[k] += p[i][k]; }
            else { nl++; for (int k = 0; k < 3; k++) lo[k] += p[i][k]; }
        }
        if (nh == 0 || nl == 0) return null;
        float[] out = new float[3];
        for (int k = 0; k < 3; k++) out[k] = hi[k] / nh - lo[k] / nl;
        return out;
    }

    private static EnumFacing dominant(float[] v) {
        if (v == null) return null;
        float ax = Math.abs(v[0]), ay = Math.abs(v[1]), az = Math.abs(v[2]);
        float max = Math.max(ax, Math.max(ay, az));
        if (max < 1e-6f) return null;
        if (max == ax) return v[0] > 0 ? EnumFacing.EAST : EnumFacing.WEST;
        if (max == ay) return v[1] > 0 ? EnumFacing.UP : EnumFacing.DOWN;
        return v[2] > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH;
    }

    private static int dot(BlockPos pos, EnumFacing f) {
        net.minecraft.util.math.Vec3i v = f.getDirectionVec();
        return pos.getX() * v.getX() + pos.getY() * v.getY() + pos.getZ() * v.getZ();
    }

    // ------------------------------------------------------------------ random / remap

    private static int pickRandom(CtmRule rule, BlockPos pos, EnumFacing face, int count) {
        long h = pos.getX() * 3129871L ^ pos.getZ() * 116129781L ^ pos.getY();
        h = h * h * 42317861L + h * 11L + face.getIndex() * 31L;
        h ^= (h >>> 17);
        h *= 0x9E3779B97F4A7C15L;
        h ^= (h >>> 29);
        int n = Math.min(count, rule.tiles.size());
        if (n <= 1) return 0;
        int[] w = rule.weights;
        if (w == null || w.length < n) return (int) Math.floorMod(h, (long) n);
        long sum = 0;
        for (int i = 0; i < n; i++) sum += w[i];
        if (sum <= 0) return (int) Math.floorMod(h, (long) n);
        long pick = Math.floorMod(h, sum);
        for (int i = 0; i < n; i++) {
            pick -= w[i];
            if (pick < 0) return i;
        }
        return n - 1;
    }

    static BakedQuad remap(BakedQuad quad, TextureAtlasSprite ns) {
        TextureAtlasSprite old = quad.getSprite();
        VertexFormat fmt = quad.getFormat();
        int[] data = quad.getVertexData().clone();
        int stride = fmt.getIntegerSize();
        int uv = uvInt(fmt);
        float ou = old.getMinU(), ov = old.getMinV();
        float odu = old.getMaxU() - ou, odv = old.getMaxV() - ov;
        float nu = ns.getMinU(), nv = ns.getMinV();
        float ndu = ns.getMaxU() - nu, ndv = ns.getMaxV() - nv;
        for (int i = 0; i < 4; i++) {
            int iu = i * stride + uv, iv = iu + 1;
            float u = Float.intBitsToFloat(data[iu]);
            float v = Float.intBitsToFloat(data[iv]);
            float fu = odu == 0f ? 0f : (u - ou) / odu;
            float fv = odv == 0f ? 0f : (v - ov) / odv;
            data[iu] = Float.floatToRawIntBits(nu + fu * ndu);
            data[iv] = Float.floatToRawIntBits(nv + fv * ndv);
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getFace(), ns, quad.shouldApplyDiffuseLighting(), fmt);
    }
}
