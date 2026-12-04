package connectedtex.core;

import java.awt.image.BufferedImage;

/** Из 5 тайлов ctm_compact собирает 47 тайлов обычного ctm (по четвертям). */
public final class CompactComposer {
    private CompactComposer() {}

    public static BufferedImage[] compose(BufferedImage[] c) {
        if (c.length != 5) throw new IllegalArgumentException("ctm_compact needs 5 tiles, got " + c.length);
        int s = c[0].getWidth();
        for (BufferedImage b : c) {
            if (b.getWidth() != s || b.getHeight() != s) throw new IllegalArgumentException("tile sizes differ");
        }
        int h = s / 2;
        BufferedImage[] out = new BufferedImage[47];
        for (int k = 0; k < 47; k++) {
            int[] q = CtmLogic.compactQuarters(CtmLogic.maskOf(k));      // NW, NE, SW, SE
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            copy(c[q[0]], img, 0, 0, h, h);
            copy(c[q[1]], img, h, 0, s - h, h);
            copy(c[q[2]], img, 0, h, h, s - h);
            copy(c[q[3]], img, h, h, s - h, s - h);
            out[k] = img;
        }
        return out;
    }

    private static void copy(BufferedImage src, BufferedImage dst, int x0, int y0, int w, int h) {
        for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) dst.setRGB(x, y, src.getRGB(x, y));
    }
}
