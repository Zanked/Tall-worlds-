import connectedtex.core.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class ComposeCheck {
    public static void main(String[] a) throws Exception {
        // пять тайлов с разной «окраской», чтобы видеть, откуда пришла четверть
        BufferedImage[] c = new BufferedImage[5];
        for (int i = 0; i < 5; i++) { c[i] = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB); for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) c[i].setRGB(x, y, 0xFF000000 | (i + 1) * 0x10); }
        BufferedImage[] o = CompactComposer.compose(c);
        int bad = 0;
        if ((o[26].getRGB(0, 0) & 0xFF) != 0x20 || (o[26].getRGB(7, 7) & 0xFF) != 0x20) { bad++; System.out.println("tile 26 must be all tile1"); }
        if ((o[0].getRGB(0, 0) & 0xFF) != 0x10 || (o[0].getRGB(7, 7) & 0xFF) != 0x10) { bad++; System.out.println("tile 0 must be all tile0"); }
        if ((o[46].getRGB(0, 0) & 0xFF) != 0x50 || (o[46].getRGB(7, 0) & 0xFF) != 0x50 || (o[46].getRGB(0, 7) & 0xFF) != 0x50 || (o[46].getRGB(7, 7) & 0xFF) != 0x50) { bad++; System.out.println("tile 46 must be all inner-corner tile4"); }
        System.out.println(bad == 0 ? "COMPOSE CHECKS: ALL PASSED" : "COMPOSE FAILED " + bad);
        // реальный набор из пака, для глаза
        File dir = new File(a[0]);
        String[] names = {"wrapsiding_white_meta0_0","wrapsiding_white_meta0_1","wrapsiding_white_meta0_2","wrapsiding_white_meta0_3","wrapsiding_white_meta0_4"};
        BufferedImage[] r = new BufferedImage[5];
        for (int i = 0; i < 5; i++) { File f = new File(dir, names[i] + ".png"); if (!f.exists()) { System.out.println("no " + f); return; } r[i] = ImageIO.read(f); }
        BufferedImage[] full = CompactComposer.compose(r);
        int s = r[0].getWidth();
        BufferedImage sheet = new BufferedImage(8 * s, 6 * s, BufferedImage.TYPE_INT_ARGB);
        for (int k = 0; k < 47; k++) sheet.getGraphics().drawImage(full[k], (k % 8) * s, (k / 8) * s, null);
        ImageIO.write(sheet, "png", new File(a[1]));
        System.out.println("sheet written, tile size " + s);
    }
}
