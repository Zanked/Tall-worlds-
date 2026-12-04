package connectedtex.client;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Собирает файлы assets/&lt;ns&gt;/(mcpatcher|optifine)/ctm/** из модов и ресурспаков.
 * Ключ результата: "ns|путь/относительно/ctm.расширение". Пак с большим приоритетом перекрывает меньший.
 */
final class PackScanner {
    private static final Logger LOG = LogManager.getLogger("connectedtex");
    private static final Pattern P =
            Pattern.compile("^assets/([^/]+)/(?:mcpatcher|optifine)/ctm/(.+\\.(?:properties|png))$", Pattern.CASE_INSENSITIVE);

    private PackScanner() {}

    static Map<String, byte[]> scan() {
        Map<String, byte[]> out = new LinkedHashMap<String, byte[]>();
        List<File> sources = new ArrayList<File>();
        try {
            for (ModContainer mc : Loader.instance().getModList()) {
                File f = mc.getSource();
                if (f != null && f.exists() && !sources.contains(f)) sources.add(f);
            }
        } catch (Throwable t) {
            LOG.warn("could not list mods: {}", t.toString());
        }
        try {
            for (ResourcePackRepository.Entry e : Minecraft.getMinecraft().getResourcePackRepository().getRepositoryEntries()) {
                File f = fileOf(e.getResourcePack());
                if (f != null) {
                    sources.remove(f);
                    sources.add(f);
                }
            }
        } catch (Throwable t) {
            LOG.warn("could not list resource packs: {}", t.toString());
        }
        for (File f : sources) {
            try {
                if (f.isDirectory()) readDir(f, out); else readZip(f, out);
            } catch (Throwable t) {
                LOG.warn("could not scan {}: {}", f, t.toString());
            }
        }
        LOG.info("ctm scan: {} files from {} sources", out.size(), sources.size());
        return out;
    }

    private static File fileOf(IResourcePack pack) {
        if (!(pack instanceof AbstractResourcePack)) return null;
        try {
            for (java.lang.reflect.Field fl : AbstractResourcePack.class.getDeclaredFields()) {
                if (fl.getType() == File.class && !java.lang.reflect.Modifier.isStatic(fl.getModifiers())) {
                    fl.setAccessible(true);
                    File f = (File) fl.get(pack);
                    if (f != null) return f;
                }
            }
        } catch (Throwable t) {
            LOG.warn("cannot read pack file of {}: {}", pack.getPackName(), t.toString());
        }
        return null;
    }

    private static void readZip(File f, Map<String, byte[]> out) throws IOException {
        ZipFile zf = new ZipFile(f);
        try {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                Matcher m = P.matcher(e.getName());
                if (!m.matches()) continue;
                InputStream in = zf.getInputStream(e);
                try {
                    out.put(m.group(1).toLowerCase() + "|" + m.group(2), readAll(in));
                } finally {
                    in.close();
                }
            }
        } finally {
            zf.close();
        }
    }

    private static void readDir(File dir, Map<String, byte[]> out) throws IOException {
        Path base = dir.toPath();
        Path assets = base.resolve("assets");
        if (!Files.isDirectory(assets)) return;
        Stream<Path> walk = Files.walk(assets);
        try {
            for (Path p : (Iterable<Path>) walk::iterator) {
                if (!Files.isRegularFile(p)) continue;
                String rel = base.relativize(p).toString().replace('\\', '/');
                Matcher m = P.matcher(rel);
                if (m.matches()) out.put(m.group(1).toLowerCase() + "|" + m.group(2), Files.readAllBytes(p));
            }
        } finally {
            walk.close();
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(8192);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return bo.toByteArray();
    }
}
