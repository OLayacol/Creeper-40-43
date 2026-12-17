package com.creeperclient.config;

import com.creeperclient.modules.Module;
import com.creeperclient.modules.ModuleManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Perfiles de configuracion en config/creeperclient/profiles/*.json con guardado automatico.
 * Exportar copia el perfil a exports/; importar lee todos los .json de imports/.
 */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long AUTOSAVE_MS = 3000L;

    private static Path root;
    private static volatile boolean dirty;
    private static boolean loading;
    private static long lastChange;
    private static String activeProfile = "Main";
    private static int theme;

    private ConfigManager() {
    }

    public static void init() {
        root = FabricLoader.getInstance().getConfigDir().resolve("creeperclient");
        try {
            Files.createDirectories(profilesDir());
            Files.createDirectories(exportsDir());
            Files.createDirectories(importsDir());
        } catch (IOException e) {
            System.err.println("[CreeperClient] No se pudieron crear las carpetas de configuracion: " + e);
        }
        Path index = root.resolve("config.json");
        if (Files.exists(index)) {
            JsonObject o = readJson(index);
            if (o != null && o.has("activeProfile")) {
                activeProfile = safeName(o.get("activeProfile").getAsString());
            }
            if (o != null) {
                VisualSettings.fromJson(o.get("visual"));
            }
        }
    }

    public static Path profilesDir() {
        return root.resolve("profiles");
    }

    public static Path exportsDir() {
        return root.resolve("exports");
    }

    public static Path importsDir() {
        return root.resolve("imports");
    }

    public static String activeProfile() {
        return activeProfile;
    }

    public static int theme() {
        return theme;
    }

    public static void setTheme(int value) {
        theme = Math.floorMod(value, Theme.COUNT);
        markDirty();
    }

    public static void markDirty() {
        if (loading) {
            return;
        }
        dirty = true;
        lastChange = System.currentTimeMillis();
    }

    /** Guardado automatico: se llama cada tick; escribe 3 s despues del ultimo cambio. */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastChange >= AUTOSAVE_MS) {
            save();
        }
    }

    public static List<String> profiles() {
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.list(profilesDir())) {
            files.filter(p -> p.getFileName().toString().endsWith(".json")).forEach(p -> {
                String n = p.getFileName().toString();
                names.add(n.substring(0, n.length() - 5));
            });
        } catch (IOException ignored) {
        }
        if (!names.contains(activeProfile)) {
            names.add(activeProfile);
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static void loadActive() {
        load(activeProfile);
    }

    public static void load(String name) {
        loading = true;
        try {
            for (Module m : ModuleManager.all()) {
                m.resetToDefaults();
            }
            theme = 0;
            Path file = profilesDir().resolve(name + ".json");
            JsonObject o = Files.exists(file) ? readJson(file) : null;
            if (o != null) {
                if (o.has("theme")) {
                    theme = Math.floorMod(o.get("theme").getAsInt(), Theme.COUNT);
                }
                JsonElement mods = o.get("modules");
                if (mods != null && mods.isJsonObject()) {
                    JsonObject mo = mods.getAsJsonObject();
                    for (Module m : ModuleManager.all()) {
                        if (mo.has(m.id) && mo.get(m.id).isJsonObject()) {
                            m.fromJson(mo.getAsJsonObject(m.id));
                        }
                    }
                }
            }
            activeProfile = name;
        } catch (RuntimeException e) {
            System.err.println("[CreeperClient] Perfil corrupto '" + name + "', se usan valores por defecto: " + e);
        } finally {
            loading = false;
        }
        dirty = true;
        save();
    }

    public static void save() {
        if (root == null) {
            return;
        }
        dirty = false;
        try {
            writeJson(profilesDir().resolve(activeProfile + ".json"), snapshot());
            JsonObject index = new JsonObject();
            index.addProperty("activeProfile", activeProfile);
            index.add("visual", VisualSettings.toJson());
            writeJson(root.resolve("config.json"), index);
        } catch (IOException e) {
            System.err.println("[CreeperClient] No se pudo guardar la configuracion: " + e);
        }
    }

    private static JsonObject snapshot() {
        JsonObject o = new JsonObject();
        o.addProperty("theme", theme);
        JsonObject mods = new JsonObject();
        for (Module m : ModuleManager.all()) {
            mods.add(m.id, m.toJson());
        }
        o.add("modules", mods);
        return o;
    }

    public static boolean switchProfile(String name) {
        if (name.equals(activeProfile)) {
            return false;
        }
        save();
        load(name);
        return true;
    }

    /** Crea un perfil nuevo con la configuracion actual y lo activa. */
    public static String createProfile() {
        save();
        List<String> existing = profiles();
        int n = existing.size() + 1;
        String name = "Profile " + n;
        while (existing.contains(name)) {
            n++;
            name = "Profile " + n;
        }
        activeProfile = name;
        save();
        return name;
    }

    public static boolean deleteProfile(String name) {
        List<String> all = profiles();
        if (all.size() <= 1) {
            return false;
        }
        try {
            Files.deleteIfExists(profilesDir().resolve(name + ".json"));
        } catch (IOException e) {
            return false;
        }
        if (name.equals(activeProfile)) {
            for (String other : profiles()) {
                if (!other.equals(name)) {
                    load(other);
                    break;
                }
            }
        }
        return true;
    }

    public static Path exportActive() throws IOException {
        save();
        Path target = exportsDir().resolve(activeProfile + ".json");
        Files.copy(profilesDir().resolve(activeProfile + ".json"), target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    /** Importa cada .json de la carpeta imports/ como perfil nuevo. Devuelve cuantos se importaron. */
    public static int importAll() {
        int count = 0;
        try (Stream<Path> files = Files.list(importsDir())) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.getFileName().toString().endsWith(".json"))::iterator) {
                JsonObject o = readJson(p);
                if (o == null || !o.has("modules")) {
                    continue;
                }
                String base = safeName(p.getFileName().toString().replaceFirst("\\.json$", ""));
                String name = base;
                int i = 2;
                while (Files.exists(profilesDir().resolve(name + ".json"))) {
                    name = base + " (" + i++ + ")";
                }
                writeJson(profilesDir().resolve(name + ".json"), o);
                count++;
            }
        } catch (IOException e) {
            System.err.println("[CreeperClient] Error importando perfiles: " + e);
        }
        return count;
    }

    private static String safeName(String name) {
        String clean = name.replaceAll("[^A-Za-z0-9 _()-]", "_").trim();
        return clean.isEmpty() ? "Main" : clean;
    }

    private static JsonObject readJson(Path path) {
        try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement e = JsonParser.parseReader(r);
            return e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void writeJson(Path path, JsonElement json) throws IOException {
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            GSON.toJson(json, w);
        }
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
    }
}
