package dev.voidclient.config;

import com.google.gson.*;
import dev.voidclient.VoidClient;
import dev.voidclient.core.Module;
import dev.voidclient.core.ModuleManager;
import dev.voidclient.hud.HudManager;
import dev.voidclient.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Saves module states, settings, keybinds, GUI window positions and HUD position to
 * {@code .minecraft/config/void-client.json}. Saves are debounced and written atomically.
 */
public final class ConfigManager {
    private ConfigManager() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long DEBOUNCE_MS = 750;

    /** GUI window positions: category name -> {x, y}. */
    public static final Map<String, int[]> WINDOWS = new HashMap<>();

    private static Path path;
    private static boolean dirty;
    private static boolean loading;
    private static long lastChange;

    public static void init() {
        path = FabricLoader.getInstance().getConfigDir().resolve("void-client.json");
        load();
    }

    public static void markDirty() {
        if (loading) return;
        dirty = true;
        lastChange = System.currentTimeMillis();
    }

    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastChange >= DEBOUNCE_MS) save();
    }

    // ------------------------------------------------------------------ load
    private static void load() {
        if (path == null || !Files.exists(path)) return;
        loading = true;
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(text).getAsJsonObject();

            if (root.has("hud")) {
                JsonObject hud = root.getAsJsonObject("hud");
                if (hud.has("rightX")) HudManager.rightX = hud.get("rightX").getAsInt();
                if (hud.has("y")) HudManager.y = hud.get("y").getAsInt();
            }

            if (root.has("windows")) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("windows").entrySet()) {
                    JsonArray a = e.getValue().getAsJsonArray();
                    WINDOWS.put(e.getKey(), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
                }
            }

            if (root.has("modules")) {
                JsonObject modules = root.getAsJsonObject("modules");
                for (Module m : ModuleManager.all()) {
                    if (!modules.has(m.getName())) continue;
                    JsonObject mo = modules.getAsJsonObject(m.getName());
                    try {
                        if (mo.has("enabled") && m.isToggleable()) m.loadEnabled(mo.get("enabled").getAsBoolean());
                        if (mo.has("keybind")) m.keybind.fromJson(mo.get("keybind"));
                        if (mo.has("settings")) {
                            JsonObject so = mo.getAsJsonObject("settings");
                            for (Setting<?> s : m.getSettings()) {
                                if (!so.has(s.getName())) continue;
                                try { s.fromJson(so.get(s.getName())); }
                                catch (Exception ex) { VoidClient.LOGGER.warn("[VOID] bad value for {}.{}", m.getName(), s.getName()); }
                            }
                        }
                    } catch (Exception ex) {
                        VoidClient.LOGGER.warn("[VOID] could not load config of {}", m.getName(), ex);
                    }
                }
            }
        } catch (Exception ex) {
            VoidClient.LOGGER.error("[VOID] config unreadable, using defaults (old file kept as .bak)", ex);
            try { Files.move(path, path.resolveSibling("void-client.json.bak"), StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException ignored) {}
        } finally {
            loading = false;
        }
    }

    // ------------------------------------------------------------------ save
    public static void save() {
        if (path == null) return;
        dirty = false;
        try {
            JsonObject root = new JsonObject();

            JsonObject hud = new JsonObject();
            hud.addProperty("rightX", HudManager.rightX);
            hud.addProperty("y", HudManager.y);
            root.add("hud", hud);

            JsonObject windows = new JsonObject();
            for (Map.Entry<String, int[]> e : WINDOWS.entrySet()) {
                JsonArray a = new JsonArray();
                a.add(e.getValue()[0]);
                a.add(e.getValue()[1]);
                windows.add(e.getKey(), a);
            }
            root.add("windows", windows);

            JsonObject modules = new JsonObject();
            for (Module m : ModuleManager.all()) {
                JsonObject mo = new JsonObject();
                if (m.isToggleable()) mo.addProperty("enabled", m.isEnabled());
                mo.add("keybind", m.keybind.toJson());
                JsonObject so = new JsonObject();
                for (Setting<?> s : m.getSettings()) so.add(s.getName(), s.toJson());
                mo.add("settings", so);
                modules.add(m.getName(), mo);
            }
            root.add("modules", modules);

            Files.createDirectories(path.getParent());
            Path tmp = path.resolveSibling("void-client.json.tmp");
            Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ex) {
            VoidClient.LOGGER.error("[VOID] failed to save config", ex);
        }
    }
}
