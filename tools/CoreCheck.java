import connectedtex.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public class CoreCheck {
    static int fails = 0;
    static void check(boolean ok, String msg) { if (!ok) { fails++; System.out.println("FAIL: " + msg); } }

    public static void main(String[] a) throws Exception {
        // ---- логика ----
        Set<Integer> used = new TreeSet<Integer>();
        for (int m = 0; m < 256; m++) { int i = CtmLogic.ctm(m); check(i >= 0 && i < 47, "ctm range " + m); used.add(i); }
        check(used.size() == 47, "ctm uses all 47 tiles, got " + used.size());
        check(CtmLogic.ctm(0) == 0, "no neighbours -> tile 0");
        check(CtmLogic.ctm(15 | 0xF0) == 26, "full surround -> tile 26");
        check(CtmLogic.ctm(15) == 46, "edges only, all 4 diagonals missing -> tile 46");
        check(CtmLogic.ctm(CtmLogic.E) == 1 && CtmLogic.ctm(CtmLogic.E | CtmLogic.W) == 2 && CtmLogic.ctm(CtmLogic.W) == 3, "row 1: E, E+W, W");
        check(CtmLogic.ctm(CtmLogic.S) == 12, "S only -> 12");
        // угол вне значимых краёв не влияет
        check(CtmLogic.ctm(CtmLogic.E | CtmLogic.NE) == CtmLogic.ctm(CtmLogic.E), "irrelevant corner ignored");
        // horizontal / vertical
        check(CtmLogic.horizontal(0) == 3 && CtmLogic.horizontal(CtmLogic.E) == 0 && CtmLogic.horizontal(CtmLogic.E | CtmLogic.W) == 1 && CtmLogic.horizontal(CtmLogic.W) == 2, "horizontal");
        check(CtmLogic.vertical(0) == 3 && CtmLogic.vertical(CtmLogic.N) == 0 && CtmLogic.vertical(CtmLogic.N | CtmLogic.S) == 1 && CtmLogic.vertical(CtmLogic.S) == 2, "vertical");
        // compact
        int[] q = CtmLogic.compactQuarters(0xFF);
        check(Arrays.equals(q, new int[]{1,1,1,1}), "compact full");
        q = CtmLogic.compactQuarters(0);
        check(Arrays.equals(q, new int[]{0,0,0,0}), "compact single");
        q = CtmLogic.compactQuarters(15);
        check(Arrays.equals(q, new int[]{4,4,4,4}), "compact inner corners");
        q = CtmLogic.compactQuarters(CtmLogic.N | CtmLogic.S);       // вертикальная линия
        check(Arrays.equals(q, new int[]{2,2,2,2}), "compact vertical line: " + Arrays.toString(q));
        q = CtmLogic.compactQuarters(CtmLogic.E | CtmLogic.W);
        check(Arrays.equals(q, new int[]{3,3,3,3}), "compact horizontal line: " + Arrays.toString(q));

        // ---- разбор пака ----
        Path root = Paths.get(a[0]);
        List<Path> files;
        try (Stream<Path> s = Files.walk(root)) { files = s.filter(p -> p.toString().endsWith(".properties")).sorted().collect(Collectors.toList()); }
        Map<CtmRule.Method,Integer> byMethod = new TreeMap<CtmRule.Method,Integer>();
        int countMismatch = 0, missingFiles = 0, noMatch = 0; Set<String> missingSample = new LinkedHashSet<String>();
        Map<String,Integer> countMismatchBy = new TreeMap<String,Integer>();
        int chain = 0, mod = 0;
        for (Path p : files) {
            String rel = root.relativize(p).toString().replace('\\','/');
            String id = rel.substring(0, rel.length() - ".properties".length());
            CtmRule r = CtmRule.parse(id, "minecraft", new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            byMethod.merge(r.method, 1, Integer::sum);
            if (r.matchTiles.isEmpty() && r.matchBlocks.isEmpty()) noMatch++;
            for (String t : r.matchTiles) { String k = CtmRule.matchTileKey(t, r.dir); if (k.startsWith("ctm:")) chain++; else mod++; }
            int exp = r.expectedTiles();
            if (exp >= 0 && r.tiles.size() != exp) { countMismatch++; countMismatchBy.merge(r.method + ":" + r.tiles.size() + "!=" + exp, 1, Integer::sum); }
            for (String t : r.tiles) {
                String ref = CtmRule.resolveTile(t, r.dir);
                if (ref.startsWith("ctm:")) {
                    Path f = root.resolve(ref.substring(4) + ".png");
                    if (!Files.exists(f)) { missingFiles++; if (missingSample.size() < 8) missingSample.add(id + " -> " + ref); }
                }
            }
        }
        System.out.println("rules parsed: " + files.size());
        System.out.println("by method: " + byMethod);
        System.out.println("rules without matchTiles/matchBlocks: " + noMatch);
        System.out.println("matchTiles keys: chained(ctm:) = " + chain + ", mod/ns = " + mod);
        System.out.println("tile-count mismatches: " + countMismatch + " " + countMismatchBy);
        System.out.println("missing tile files: " + missingFiles + " " + missingSample);
        System.out.println(fails == 0 ? "LOGIC CHECKS: ALL PASSED" : ("LOGIC CHECKS FAILED: " + fails));
    }
}
