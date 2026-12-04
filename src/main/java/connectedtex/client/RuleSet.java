package connectedtex.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.imageio.ImageIO;

import connectedtex.core.CompactComposer;
import connectedtex.core.CtmRule;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.registry.IRegistry;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Все загруженные правила и индексы для быстрого поиска. Неизменяем после load(). */
public final class RuleSet {
    private static final Logger LOG = LogManager.getLogger("connectedtex");
    private static volatile RuleSet INSTANCE = new RuleSet();

    public static RuleSet get() {
        return INSTANCE;
    }

    public static final class Compiled {
        public final CtmRule rule;
        public String[] spriteNames;
        public TextureAtlasSprite[] sprites;
        public boolean valid = true;
        /** Блок -> маска metadata (-1 = любые); null, если matchBlocks не задан. */
        public Map<Block, Long> blocks;

        Compiled(CtmRule rule) {
            this.rule = rule;
        }

        public boolean accepts(IBlockState state, EnumFacing face) {
            if (!valid) return false;
            if ((rule.faces & (1 << face.getIndex())) == 0) return false;
            int meta = 0;
            if (rule.metadata != -1L || blocks != null) {
                try {
                    meta = state.getBlock().getMetaFromState(state);
                } catch (Throwable ignored) {
                    meta = 0;
                }
            }
            if (rule.metadata != -1L && (meta < 0 || meta > 63 || (rule.metadata & (1L << meta)) == 0)) return false;
            if (blocks != null) {
                Long m = blocks.get(state.getBlock());
                if (m == null) return false;
                if (m != -1L && (meta < 0 || meta > 63 || (m & (1L << meta)) == 0)) return false;
            }
            return true;
        }
    }

    private final Map<String, List<Compiled>> byTile = new HashMap<String, List<Compiled>>();
    private final Map<Block, List<Compiled>> byBlock = new IdentityHashMap<Block, List<Compiled>>();
    /** имя нашего спрайта -> ключ цепочки ("ctm:путь"). */
    private final Map<String, String> chainKeys = new HashMap<String, String>();
    private final Map<String, String> keyCache = new ConcurrentHashMap<String, String>();
    private final List<Compiled> all = new ArrayList<Compiled>();

    public boolean isEmpty() {
        return all.isEmpty();
    }

    public int size() {
        return all.size();
    }

    // ------------------------------------------------------------------ загрузка

    /** Вызывается из TextureStitchEvent.Pre: читает правила и регистрирует спрайты в атласе. */
    public static void load(TextureMap map) {
        RuleSet rs = new RuleSet();
        try {
            rs.build(map);
        } catch (Throwable t) {
            LOG.error("failed to load connected texture rules", t);
        }
        INSTANCE = rs;
    }

    private void build(TextureMap map) {
        Map<String, byte[]> files = PackScanner.scan();
        Map<String, CtmSprite> sprites = new HashMap<String, CtmSprite>();
        int skippedMethod = 0, skippedTiles = 0, skippedBad = 0;
        List<String> keys = new ArrayList<String>(files.keySet());
        Collections.sort(keys);
        for (String key : keys) {
            if (!key.endsWith(".properties")) continue;
            int bar = key.indexOf('|');
            String ns = key.substring(0, bar);
            String rel = key.substring(bar + 1);
            String id = rel.substring(0, rel.length() - ".properties".length());
            CtmRule r = CtmRule.parse(id, ns, new String(files.get(key), StandardCharsets.UTF_8));
            switch (r.method) {
                case CTM: case CTM_COMPACT: case HORIZONTAL: case VERTICAL: case FIXED: case RANDOM: case REPEAT:
                    break;
                default:
                    skippedMethod++;
                    if (Config.debug) LOG.info("skip {} (method {})", key, r.methodRaw);
                    continue;
            }
            if (r.matchTiles.isEmpty() && r.matchBlocks.isEmpty()) {
                int slash = id.lastIndexOf('/');
                r.matchTiles.add(slash < 0 ? id : id.substring(slash + 1));
            }
            Compiled c = new Compiled(r);
            if (!resolveTiles(c, ns, files, sprites, map)) {
                skippedTiles++;
                if (Config.debug) LOG.info("skip {}: tile list invalid or files missing", key);
                continue;
            }
            if (!resolveBlocks(c)) {
                skippedBad++;
                continue;
            }
            all.add(c);
        }
        Collections.sort(all, new Comparator<Compiled>() {
            @Override
            public int compare(Compiled a, Compiled b) {
                return a.rule.id.compareTo(b.rule.id);
            }
        });
        for (Compiled c : all) {
            for (String t : c.rule.matchTiles) {
                String k = CtmRule.matchTileKey(t, c.rule.dir);
                List<Compiled> l = byTile.get(k);
                if (l == null) byTile.put(k, l = new ArrayList<Compiled>());
                l.add(c);
            }
            if (c.rule.matchTiles.isEmpty() && c.blocks != null) {
                for (Block b : c.blocks.keySet()) {
                    List<Compiled> l = byBlock.get(b);
                    if (l == null) byBlock.put(b, l = new ArrayList<Compiled>());
                    l.add(c);
                }
            }
        }
        for (Map.Entry<String, CtmSprite> e : sprites.entrySet()) map.setTextureEntry(e.getValue());
        LOG.info("connected textures: {} rules active, {} skipped (unsupported method), {} skipped (missing tiles), {} skipped (unknown blocks), {} sprites",
                all.size(), skippedMethod, skippedTiles, skippedBad, sprites.size());
    }

    private static String sanitize(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toLowerCase(Locale.ROOT).toCharArray()) {
            boolean ok = (ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '/' || ch == '.' || ch == '_' || ch == '-';
            sb.append(ok ? ch : '_');
        }
        return sb.toString();
    }

    private boolean resolveTiles(Compiled c, String ns, Map<String, byte[]> files,
                                 Map<String, CtmSprite> sprites, TextureMap map) {
        CtmRule r = c.rule;
        int expected = r.expectedTiles();
        if (r.tiles.isEmpty()) return false;
        if (r.method == CtmRule.Method.REPEAT) {
            if (r.tiles.size() < r.width * r.height) return false;
        } else if (expected > 0 && r.tiles.size() != expected) {
            return false;
        }
        List<String> names = new ArrayList<String>();
        List<byte[]> pngs = new ArrayList<byte[]>();      // для compact
        for (String tok : r.tiles) {
            String ref = CtmRule.resolveTile(tok, r.dir);
            if (ref.startsWith("ctm:")) {
                String path = ref.substring(4);
                byte[] data = files.get(ns + "|" + path + ".png");
                if (data == null) data = files.get("minecraft|" + path + ".png");
                if (data == null) return false;
                String name = "connectedtex:" + sanitize(ns + "/" + path);
                if (!sprites.containsKey(name)) sprites.put(name, new CtmSprite(name, data));
                chainKeys.put(name, ref);
                names.add(name);
                pngs.add(data);
            } else {
                map.registerSprite(new ResourceLocation(ref));
                names.add(ref);
                pngs.add(null);
            }
        }
        if (r.method == CtmRule.Method.CTM_COMPACT) {
            BufferedImage[] five = new BufferedImage[5];
            try {
                for (int i = 0; i < 5; i++) {
                    if (pngs.get(i) == null) return false;
                    five[i] = ImageIO.read(new ByteArrayInputStream(pngs.get(i)));
                    if (five[i] == null) return false;
                    if (five[i].getHeight() > five[i].getWidth() && five[i].getHeight() % five[i].getWidth() == 0) {
                        five[i] = five[i].getSubimage(0, 0, five[i].getWidth(), five[i].getWidth());
                    }
                }
                BufferedImage[] full = CompactComposer.compose(five);
                names = new ArrayList<String>();
                for (int k = 0; k < 47; k++) {
                    String name = "connectedtex:compact/" + sanitize(ns + "/" + r.id) + "/" + k;
                    sprites.put(name, new CtmSprite(name, full[k]));
                    names.add(name);
                }
            } catch (Exception e) {
                LOG.warn("compact tiles of {} unusable: {}", r.id, e.toString());
                return false;
            }
        }
        c.spriteNames = names.toArray(new String[0]);
        c.sprites = new TextureAtlasSprite[names.size()];
        return true;
    }

    private boolean resolveBlocks(Compiled c) {
        if (c.rule.matchBlocks.isEmpty()) return true;
        Map<Block, Long> m = new IdentityHashMap<Block, Long>();
        for (String tok : c.rule.matchBlocks) {
            String name = tok;
            long meta = -1L;
            String[] parts = tok.split(":");
            if (parts.length == 3 && parts[2].matches("\\d+")) {
                name = parts[0] + ":" + parts[1];
                meta = connectedtex.core.CtmRule.intMask(parts[2]);
            } else if (parts.length == 2 && parts[1].matches("\\d+")) {
                name = "minecraft:" + parts[0];
                meta = connectedtex.core.CtmRule.intMask(parts[1]);
            } else if (parts.length == 1) {
                name = "minecraft:" + tok;
            }
            Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(name));
            if (b == null || b == net.minecraft.init.Blocks.AIR) continue;
            Long old = m.get(b);
            long merged;
            if (old == null) merged = meta;
            else if (old == -1L || meta == -1L) merged = -1L;
            else merged = old | meta;
            m.put(b, merged);
        }
        if (m.isEmpty() && c.rule.matchTiles.isEmpty()) return false;
        c.blocks = m;
        return true;
    }

    /** Вызывается из TextureStitchEvent.Post. */
    public void bindSprites(TextureMap map) {
        TextureAtlasSprite missing = map.getMissingSprite();
        for (Compiled c : all) {
            for (int i = 0; i < c.spriteNames.length; i++) {
                TextureAtlasSprite s = map.getAtlasSprite(c.spriteNames[i]);
                if (s == null || s == missing) {
                    c.valid = false;
                    if (Config.debug) LOG.info("rule {} disabled: sprite {} not in atlas", c.rule.id, c.spriteNames[i]);
                    break;
                }
                c.sprites[i] = s;
            }
        }
    }

    // ------------------------------------------------------------------ поиск

    /** Нормализованный ключ спрайта для сопоставления с matchTiles. */
    public String keyOf(TextureAtlasSprite sprite) {
        String n = sprite.getIconName();
        String k = keyCache.get(n);
        if (k == null) {
            k = chainKeys.get(n);
            if (k == null) k = CtmRule.matchTileKey(n, "");
            keyCache.put(n, k);
        }
        return k;
    }

    public Compiled find(String key, IBlockState state, EnumFacing face) {
        List<Compiled> l = byTile.get(key);
        if (l != null) {
            for (int i = 0; i < l.size(); i++) if (l.get(i).accepts(state, face)) return l.get(i);
        }
        List<Compiled> bl = byBlock.get(state.getBlock());
        if (bl != null) {
            for (int i = 0; i < bl.size(); i++) if (bl.get(i).accepts(state, face)) return bl.get(i);
        }
        return null;
    }

    // ------------------------------------------------------------------ модели

    /** Вызывается из ModelBakeEvent: оборачивает модели блоков нужных модов. */
    public void wrapModels(IRegistry<ModelResourceLocation, IBakedModel> registry) {
        QuadMapper.clearCaches();
        if (all.isEmpty()) return;
        int wrapped = 0;
        for (ModelResourceLocation key : new ArrayList<ModelResourceLocation>(registry.getKeys())) {
            String s = key.toString();                    // ns:path#variant
            int colon = s.indexOf(':');
            int hash = s.indexOf('#');
            String ns = colon > 0 ? s.substring(0, colon) : "minecraft";
            String variant = hash >= 0 ? s.substring(hash + 1) : "";
            if (!Config.modids.contains(ns.toLowerCase(Locale.ROOT)) || "inventory".equals(variant)) continue;
            IBakedModel m = registry.getObject(key);
            if (m == null || m instanceof CtmBakedModel) continue;
            registry.putObject(key, new CtmBakedModel(m));
            wrapped++;
        }
        LOG.info("connected textures: wrapped {} block models (mods: {})", wrapped, Config.modids);
    }
}
