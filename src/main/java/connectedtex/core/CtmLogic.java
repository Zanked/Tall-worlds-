package connectedtex.core;

import java.util.Arrays;

/**
 * Выбор тайла по соседям. Таблица из 47 состояний выведена из тайлов набора и
 * подтверждена независимо: два разных набора дали одну и ту же таблицу, а множество
 * состояний совпало с ожидаемым (47 из 47).
 *
 * Маска соседей: бит = сосед СОЕДИНЁН.
 */
public final class CtmLogic {
    public static final int N = 1, E = 2, S = 4, W = 8, NE = 16, SE = 32, SW = 64, NW = 128;

    /** {краяСоединены (N=1,E=2,S=4,W=8), углыСоединены (NE=1,SE=2,SW=4,NW=8)}; угол важен только при обоих соседних краях. */
    private static final int[][] STATES = { {0,0},{2,0},{10,0},{8,0},{6,0},{12,0},{7,0},{14,0},{15,1},{15,2},{15,12},{15,9},{4,0},{6,2},{14,6},{12,4},{3,0},{9,0},{11,0},{13,0},{15,8},{15,4},{15,6},{15,3},{5,0},{7,3},{15,15},{13,12},{7,2},{14,4},{7,1},{14,2},{15,13},{15,11},{15,5},{15,10},{1,0},{3,1},{11,9},{9,8},{11,1},{13,8},{11,8},{13,4},{15,14},{15,7},{15,0} };

    private static final int[] LOOKUP = new int[256];

    static {
        Arrays.fill(LOOKUP, -1);
        for (int i = 0; i < STATES.length; i++) {
            LOOKUP[STATES[i][0] | (STATES[i][1] << 4)] = i;
        }
        for (int m = 0; m < 256; m++) {
            int idx = LOOKUP[canon(m)];
            if (idx < 0) throw new IllegalStateException("no tile for mask " + m);
            LOOKUP[m] = idx;
        }
    }

    private CtmLogic() {}

    /** Оставляет только значимые угловые биты. Результат всегда равен edges | corners<<4. */
    static int canon(int m) {
        int edges = m & 15;
        int c = (m >> 4) & 15;
        int rel = 0;
        if ((edges & (N | E)) == (N | E)) rel |= 1;   // NE
        if ((edges & (S | E)) == (S | E)) rel |= 2;   // SE
        if ((edges & (S | W)) == (S | W)) rel |= 4;   // SW
        if ((edges & (N | W)) == (N | W)) rel |= 8;   // NW
        return edges | ((c & rel) << 4);
    }

    /** Каноническая маска соседей для тайла 0..46. */
    public static int maskOf(int tile) {
        return STATES[tile][0] | (STATES[tile][1] << 4);
    }

    /** method=ctm, 47 тайлов. */
    public static int ctm(int mask) {
        return LOOKUP[mask & 255];
    }

    /** method=horizontal, 4 тайла: 0 = только справа, 1 = обе стороны, 2 = только слева, 3 = никого. */
    public static int horizontal(int mask) {
        boolean l = (mask & W) != 0, r = (mask & E) != 0;
        if (l) return r ? 1 : 2;
        return r ? 0 : 3;
    }

    /** method=vertical, 4 тайла: 0 = только сверху, 1 = обе стороны, 2 = только снизу, 3 = никого. */
    public static int vertical(int mask) {
        boolean u = (mask & N) != 0, d = (mask & S) != 0;
        if (u) return d ? 1 : 0;
        return d ? 2 : 3;
    }

    /** Тайл ctm_compact для четверти: 0 одиночный, 1 сплошной, 2 вертикальная полоса, 3 горизонтальная полоса, 4 внутренний угол. */
    public static int compactQuarter(boolean vertNeighbour, boolean horizNeighbour, boolean diagonal) {
        if (!vertNeighbour && !horizNeighbour) return 0;
        if (vertNeighbour && horizNeighbour) return diagonal ? 1 : 4;
        return vertNeighbour ? 2 : 3;
    }

    /** Четыре тайла compact для четвертей [NW, NE, SW, SE] при заданной маске. */
    public static int[] compactQuarters(int mask) {
        boolean n = (mask & N) != 0, e = (mask & E) != 0, s = (mask & S) != 0, w = (mask & W) != 0;
        return new int[] {
            compactQuarter(n, w, (mask & NW) != 0),
            compactQuarter(n, e, (mask & NE) != 0),
            compactQuarter(s, w, (mask & SW) != 0),
            compactQuarter(s, e, (mask & SE) != 0)
        };
    }
}
