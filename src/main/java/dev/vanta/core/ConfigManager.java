package dev.vanta.core;

import com.google.gson.*;
import dev.vanta.VantaClient;
import dev.vanta.hud.HudModule;
import dev.vanta.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Profiles live in config/vanta/profiles. Writes are atomic; broken files are set aside. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ModuleManager modules;
    private final Path root = FabricLoader.getInstance().getConfigDir().resolve("vanta");
    private final Path profiles = root.resolve("profiles");
    private int dirtyTicks = -1;

    public String profile = "default";
    public int guiKey = GLFW.GLFW_KEY_RIGHT_SHIFT;

    public ConfigManager(ModuleManager modules) { this.modules = modules; }

    public void load() {
        JsonObject global = read(root.resolve("global.json"));
        if (global != null) {
            try {
                profile = sanitize(global.get("profile").getAsString());
                guiKey = global.get("guiKey").getAsInt();
            } catch (Exception e) {
                VantaClient.LOG.warn("Ignoring invalid global settings", e);
            }
        }
        loadProfile(profile);
    }

    public void loadProfile(String name) {
        profile = sanitize(name);
        resetAll();
        JsonObject json = read(file(profile));
        if (json != null) apply(json);
        else defaults();
        markDirty();
    }

    /** Saves the current profile, then switches to another one. */
    public void switchProfile(String name) {
        save();
        loadProfile(name);
    }

    public void createProfile() {
        save();
        int i = 1;
        while (Files.exists(file("profile" + i))) i++;
        profile = "profile" + i;
        save();
    }

    public void resetProfile() {
        resetAll();
        defaults();
        markDirty();
    }

    private void resetAll() {
        modules.stopAll();
        for (Module m : modules.modules) m.reset();
    }

    private void defaults() {
        for (String n : new String[] {"Watermark", "Coordinates", "Armor HUD"}) {
            Module m = modules.byName(n);
            if (m != null) m.enabled = true;
        }
        Module zoom = modules.byName("Zoom");
        if (zoom != null) zoom.key = GLFW.GLFW_KEY_C;
    }

    public List<String> profileNames() {
        List<String> names = new ArrayList<>();
        if (Files.isDirectory(profiles)) {
            try (Stream<Path> files = Files.list(profiles)) {
                files.map(p -> p.getFileName().toString())
                        .filter(n -> n.endsWith(".json"))
                        .map(n -> n.substring(0, n.length() - 5))
                        .sorted()
                        .forEach(names::add);
            } catch (IOException e) {
                VantaClient.LOG.warn("Could not list profiles", e);
            }
        }
        if (!names.contains(profile)) names.add(profile);
        return names;
    }

    public void markDirty() { dirtyTicks = 40; }

    public void tick() {
        if (dirtyTicks > 0) dirtyTicks--;
        else if (dirtyTicks == 0) save();
    }

    public void save() {
        dirtyTicks = -1;
        JsonObject global = new JsonObject();
        global.addProperty("profile", profile);
        global.addProperty("guiKey", guiKey);
        write(root.resolve("global.json"), global);
        write(file(profile), serialize());
    }

    public String exportText() { return GSON.toJson(serialize()); }

    public boolean importText(String text) {
        try {
            JsonObject json = JsonParser.parseString(text).getAsJsonObject();
            if (!json.has("modules")) return false;
            resetAll();
            apply(json);
            markDirty();
            return true;
        } catch (Exception e) {
            VantaClient.LOG.warn("Import failed", e);
            return false;
        }
    }

    private JsonObject serialize() {
        JsonObject all = new JsonObject();
        for (Module m : modules.modules) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", !m.holdKey && m.enabled);
            o.addProperty("key", m.key);
            JsonObject s = new JsonObject();
            for (Setting<?> setting : m.settings) s.add(setting.name, setting.save());
            o.add("settings", s);
            if (m instanceof HudModule h) {
                o.addProperty("x", h.x);
                o.addProperty("y", h.y);
                o.addProperty("scale", h.scale);
            }
            all.add(m.name, o);
        }
        JsonObject json = new JsonObject();
        json.add("modules", all);
        return json;
    }

    private void apply(JsonObject json) {
        if (!json.has("modules") || !json.get("modules").isJsonObject()) return;
        JsonObject all = json.getAsJsonObject("modules");
        for (Module m : modules.modules) {
            if (!all.has(m.name)) continue;
            // One bad entry only resets that module, not the whole profile.
            try {
                JsonObject o = all.getAsJsonObject(m.name);
                m.enabled = o.get("enabled").getAsBoolean();
                m.key = o.get("key").getAsInt();
                JsonObject s = o.getAsJsonObject("settings");
                for (Setting<?> setting : m.settings) {
                    if (s.has(setting.name)) setting.load(s.get(setting.name));
                }
                if (m instanceof HudModule h && o.has("x")) {
                    h.x = o.get("x").getAsFloat();
                    h.y = o.get("y").getAsFloat();
                    h.scale = Math.max(0.5f, Math.min(3f, o.get("scale").getAsFloat()));
                }
            } catch (Exception e) {
                VantaClient.LOG.warn("Invalid settings for {}, using defaults", m.name, e);
                m.reset();
            }
        }
    }

    private Path file(String name) { return profiles.resolve(name + ".json"); }

    private static String sanitize(String name) {
        String clean = name.replaceAll("[^A-Za-z0-9_-]", "");
        return clean.isEmpty() ? "default" : clean;
    }

    private JsonObject read(Path path) {
        if (!Files.exists(path)) return null;
        try {
            return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        } catch (Exception e) {
            VantaClient.LOG.error("Corrupted config {}, keeping a backup", path, e);
            try {
                Files.move(path, path.resolveSibling(path.getFileName() + ".corrupt-" + System.currentTimeMillis()));
            } catch (IOException moveError) {
                VantaClient.LOG.error("Could not back up {}", path, moveError);
            }
            return null;
        }
    }

    private void write(Path path, JsonObject json) {
        try {
            Files.createDirectories(path.getParent());
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(json));
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            VantaClient.LOG.error("Could not save {}", path, e);
        }
    }
}
