package connectedtex.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Одно правило из файла .properties (формат OptiFine / MCPatcher). */
public final class CtmRule {
    public enum Method { CTM, CTM_COMPACT, HORIZONTAL, VERTICAL, TOP, FIXED, RANDOM, REPEAT, OVERLAY, UNSUPPORTED }
    public enum Connect { BLOCK, TILE, MATERIAL }

    /** Путь файла относительно папки ctm без расширения, например "roof/z_mt_4300". Служит идентификатором. */
    public String id;
    /** Папка файла относительно папки ctm ("" для корня, иначе "roof"). */
    public String dir;
    public String namespace = "minecraft";

    public Method method = Method.UNSUPPORTED;
    public String methodRaw = "";
    public Connect connect = null;           // null = по умолчанию (block)
    public final List<String> matchTiles = new ArrayList<String>();
    public final List<String> matchBlocks = new ArrayList<String>();
    public final List<String> tiles = new ArrayList<String>();
    public long metadata = -1L;              // битовая маска 0..31, -1 = любые
    public int faces = 0x3F;                 // биты по EnumFacing.getIndex(): DOWN0 UP1 NORTH2 SOUTH3 WEST4 EAST5
    public int width = 1, height = 1;
    public int[] weights = null;

    public Connect effectiveConnect() { return connect == null ? Connect.BLOCK : connect; }

    public static CtmRule parse(String id, String namespace, String text) {
        CtmRule r = new CtmRule();
        r.id = id;
        r.namespace = namespace;
        int slash = id.lastIndexOf('/');
        r.dir = slash < 0 ? "" : id.substring(0, slash);
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!")) continue;
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq).trim();
            String val = line.substring(eq + 1).trim();
            switch (key) {
                case "method": r.methodRaw = val; r.method = parseMethod(val); break;
                case "matchTiles": addTokens(r.matchTiles, val); break;
                case "matchBlocks": addTokens(r.matchBlocks, val); break;
                case "tiles": r.tiles.addAll(expandTiles(val)); break;
                case "metadata": r.metadata = intMask(val); break;
                case "faces": r.faces = parseFaces(val); break;
                case "connect": r.connect = parseConnect(val); break;
                case "width": r.width = Math.max(1, parseInt(val, 1)); break;
                case "height": r.height = Math.max(1, parseInt(val, 1)); break;
                case "weights": r.weights = parseWeights(val); break;
                default: break;
            }
        }
        return r;
    }

    static Method parseMethod(String v) {
        switch (v.toLowerCase(Locale.ROOT)) {
            case "ctm": return Method.CTM;
            case "ctm_compact": return Method.CTM_COMPACT;
            case "horizontal": return Method.HORIZONTAL;
            case "vertical": return Method.VERTICAL;
            case "top": return Method.TOP;
            case "fixed": return Method.FIXED;
            case "random": return Method.RANDOM;
            case "repeat": return Method.REPEAT;
            case "overlay": return Method.OVERLAY;
            default: return Method.UNSUPPORTED;
        }
    }

    static Connect parseConnect(String v) {
        switch (v.toLowerCase(Locale.ROOT)) {
            case "tile": return Connect.TILE;
            case "material": return Connect.MATERIAL;
            default: return Connect.BLOCK;
        }
    }

    static void addTokens(List<String> out, String val) {
        for (String t : val.trim().split("[\\s,]+")) if (!t.isEmpty()) out.add(t);
    }

    static int parseInt(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return def; }
    }

    /** "0-3 5 7-9" в маску битов (значения 0..63). */
    public static long intMask(String val) {
        long mask = 0;
        for (String t : val.trim().split("[\\s,]+")) {
            if (t.isEmpty()) continue;
            int dash = t.indexOf('-', 1);
            try {
                if (dash > 0) {
                    int a = Integer.parseInt(t.substring(0, dash)), b = Integer.parseInt(t.substring(dash + 1));
                    for (int i = Math.max(0, a); i <= Math.min(63, b); i++) mask |= 1L << i;
                } else {
                    int a = Integer.parseInt(t);
                    if (a >= 0 && a < 64) mask |= 1L << a;
                }
            } catch (NumberFormatException ignored) { }
        }
        return mask;
    }

    static int parseFaces(String val) {
        int m = 0;
        for (String t : val.trim().toLowerCase(Locale.ROOT).split("[\\s,]+")) {
            switch (t) {
                case "bottom": case "down": m |= 1; break;
                case "top": case "up": m |= 2; break;
                case "north": m |= 4; break;
                case "south": m |= 8; break;
                case "west": m |= 16; break;
                case "east": m |= 32; break;
                case "sides": m |= 4 | 8 | 16 | 32; break;
                case "all": m |= 0x3F; break;
                default: break;
            }
        }
        return m == 0 ? 0x3F : m;
    }

    static int[] parseWeights(String val) {
        String[] p = val.trim().split("[\\s,]+");
        int[] w = new int[p.length];
        for (int i = 0; i < p.length; i++) w[i] = Math.max(0, parseInt(p[i], 1));
        return w;
    }

    /** Разворачивает диапазоны "4300-4301" в отдельные токены; остальное оставляет как есть. */
    static List<String> expandTiles(String val) {
        List<String> out = new ArrayList<String>();
        for (String t : val.trim().split("[\\s,]+")) {
            if (t.isEmpty()) continue;
            int dash = t.indexOf('-');
            if (dash > 0 && isDigits(t.substring(0, dash)) && isDigits(t.substring(dash + 1))) {
                int a = Integer.parseInt(t.substring(0, dash)), b = Integer.parseInt(t.substring(dash + 1));
                for (int i = a; i <= b && i - a < 4096; i++) out.add(Integer.toString(i));
            } else {
                out.add(t);
            }
        }
        return out;
    }

    static boolean isDigits(String s) {
        if (s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return true;
    }

    /** Сколько тайлов должно быть в списке для метода; -1 = любое число. */
    public int expectedTiles() {
        switch (method) {
            case CTM: return 47;
            case CTM_COMPACT: return 5;
            case HORIZONTAL: case VERTICAL: return 4;
            case TOP: case FIXED: return 1;
            case REPEAT: return width * height;
            case OVERLAY: return 47;
            default: return -1;
        }
    }

    /**
     * Ссылка на тайл: либо файл-спрайт в папке ctm ("ctm:" + путь без расширения),
     * либо спрайт из атласа блоков ("ns:путь").
     */
    public static String resolveTile(String token, String dir) {
        String t = token.trim();
        if (t.endsWith(".png")) t = t.substring(0, t.length() - 4);
        if (t.startsWith("./")) return "ctm:" + join(dir, t.substring(2));
        if (t.startsWith("assets/")) {
            String rest = t.substring("assets/".length());
            int s = rest.indexOf('/');
            String ns = rest.substring(0, s), path = rest.substring(s + 1);
            if (path.startsWith("textures/")) return ns + ":" + path.substring("textures/".length());
            return "ctm:" + path;   // assets/ns/mcpatcher/ctm/... 
        }
        if (t.indexOf(':') > 0) return t;
        return "ctm:" + join(dir, t);
    }

    static String join(String dir, String name) {
        return dir.isEmpty() ? name : dir + "/" + name;
    }

    /** matchTiles ключ: "ns:имя" либо "ctm:путь" для ./файл.png. */
    public static String matchTileKey(String token, String dir) {
        String t = token.trim();
        if (t.endsWith(".png")) t = t.substring(0, t.length() - 4);
        if (t.startsWith("./")) return "ctm:" + join(dir, t.substring(2));
        if (t.indexOf(':') < 0) t = "minecraft:" + t;
        int c = t.indexOf(':');
        String path = t.substring(c + 1);
        if (path.startsWith("blocks/")) path = path.substring("blocks/".length());
        return t.substring(0, c) + ":" + path;
    }
}
