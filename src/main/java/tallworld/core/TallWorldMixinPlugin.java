package tallworld.core;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Отключает рендер-миксины, если рендер заменён Vintagium/Sodium. */
public class TallWorldMixinPlugin implements IMixinConfigPlugin {
    private static boolean present(String cls) {
        try {
            return TallWorldMixinPlugin.class.getClassLoader().getResource(cls.replace('.', '/') + ".class") != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private static final boolean SODIUM = present("me.jellysquid.mods.sodium.client.SodiumMixinTweaker")
            || present("me.jellysquid.mods.sodium.client.SodiumClientMod");

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (SODIUM && mixinClassName.endsWith("MixinRenderGlobal")) return false;
        if (mixinClassName.endsWith("MixinChunkPrimerGround") && present("org.dimdev.jeid.mixin.core.MixinChunkPrimer")) return false;
        return true;
    }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) {}
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) {}
}
