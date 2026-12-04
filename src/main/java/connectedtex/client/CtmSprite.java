package connectedtex.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.function.Function;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

/** Спрайт, данные которого берутся не из textures/, а из PNG в mcpatcher/ctm (или из памяти). */
public class CtmSprite extends TextureAtlasSprite {
    private final byte[] png;
    private final BufferedImage image;

    public CtmSprite(String name, byte[] png) {
        super(name);
        this.png = png;
        this.image = null;
    }

    public CtmSprite(String name, BufferedImage image) {
        super(name);
        this.png = null;
        this.image = image;
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    @Override
    public boolean load(IResourceManager manager, ResourceLocation location,
                        Function<ResourceLocation, TextureAtlasSprite> textureGetter) {
        try {
            BufferedImage img = image != null ? image : ImageIO.read(new ByteArrayInputStream(png));
            if (img == null) return true;     // true = не клеить в атлас
            int w = img.getWidth();
            int h = img.getHeight();
            if (h > w && h % w == 0) h = w;          // анимированная полоса: берём первый кадр
            int[] pixels = new int[w * h];
            img.getRGB(0, 0, w, h, pixels, 0, w);
            setIconWidth(w);
            setIconHeight(h);
            int[][] data = new int[Minecraft.getMinecraft().gameSettings.mipmapLevels + 1][];
            data[0] = pixels;
            this.framesTextureData.add(data);
            return false;                             // Forge 1.12: false = данные загружены, спрайт клеится в атлас
        } catch (IOException e) {
            return true;
        }
    }
}
