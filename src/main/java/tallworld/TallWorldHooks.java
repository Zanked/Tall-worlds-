package tallworld;

import net.minecraft.world.World;

public final class TallWorldHooks {
    /** 32 секции по 16 блоков = 512 */
    public static final int SECTIONS = 32;
    public static final int HEIGHT = 512;
    public static final int VANILLA_HEIGHT = 256;

    private TallWorldHooks() {}

    /** Высота только для Верхнего мира (dim 0). Незер/Энд остаются ванильными. */
    public static int maxHeight(int dimension) {
        return dimension == 0 ? HEIGHT : VANILLA_HEIGHT;
    }

    public static int maxHeight(World world) {
        return maxHeight(world.provider.getDimension());
    }
}
