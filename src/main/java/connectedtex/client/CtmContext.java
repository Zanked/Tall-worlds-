package connectedtex.client;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/** Мир и позиция блока, который сейчас строится в чанк. Выставляется миксином, читается обёрткой модели. */
public final class CtmContext {
    public final IBlockAccess world;
    public final BlockPos pos;

    private static final ThreadLocal<CtmContext> CURRENT = new ThreadLocal<CtmContext>();

    private CtmContext(IBlockAccess world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
    }

    public static void enter(IBlockAccess world, BlockPos pos) {
        CURRENT.set(new CtmContext(world, pos));
    }

    public static void exit() {
        CURRENT.remove();
    }

    public static CtmContext get() {
        return CURRENT.get();
    }
}
