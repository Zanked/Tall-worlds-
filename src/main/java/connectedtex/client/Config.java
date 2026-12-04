package connectedtex.client;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import net.minecraftforge.common.config.Configuration;

public final class Config {
    /** modid-ы, чьи блоки получают соединяемые текстуры. */
    public static volatile Set<String> modids = Collections.singleton("miniaturia_mod");
    public static volatile boolean debug = false;

    private Config() {}

    public static void init(File file) {
        Configuration cfg = new Configuration(file);
        String[] ids = cfg.getStringList("modids", "general",
                new String[] {"miniaturia_mod", "cocricotmod"},
                "Mods whose blocks get connected textures. Add the modid of any mod whose models use textures named in the ctm rules.");
        debug = cfg.getBoolean("debug", "general", false, "Log every rule that is skipped and why.");
        Set<String> set = new HashSet<String>();
        for (String s : ids) {
            String t = s.trim().toLowerCase();
            if (!t.isEmpty()) set.add(t);
        }
        modids = set;
        if (cfg.hasChanged()) cfg.save();
    }
}
