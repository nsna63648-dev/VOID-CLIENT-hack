package dev.voidclient.core;

import dev.voidclient.VoidClient;
import dev.voidclient.config.ConfigManager;
import dev.voidclient.hud.HudManager;
import dev.voidclient.setting.KeybindSetting;
import dev.voidclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Base class for every VOID module. Subclasses register settings with {@link #add}. */
public abstract class Module {
    protected final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final boolean singleplayerOnly;
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;

    public final KeybindSetting keybind;

    protected Module(String name, String description, Category category, boolean singleplayerOnly, int defaultKey) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.singleplayerOnly = singleplayerOnly;
        this.keybind = new KeybindSetting("Keybind", defaultKey);
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    // ---- metadata ----
    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isSingleplayerOnly() { return singleplayerOnly; }
    public List<Setting<?>> getSettings() { return Collections.unmodifiableList(settings); }

    /** false for modules whose row is an action (e.g. Interface closes the GUI). */
    public boolean isToggleable() { return true; }
    /** true if the module's keybind must also work while the VOID GUI is open. */
    public boolean worksInGui() { return false; }

    // ---- state ----
    public boolean isEnabled() { return enabled; }

    /** Enabled AND allowed to run in the current world. */
    public boolean isActive() {
        return enabled && (!singleplayerOnly || SingleplayerGuard.allowed());
    }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        try {
            if (value) onEnable(); else onDisable();
        } catch (Throwable t) {
            fail("toggle", t);
            return;
        }
        ConfigManager.markDirty();
        if (value && singleplayerOnly && mc.world != null && !SingleplayerGuard.allowed()) {
            HudManager.notify(name + ": Singleplayer only (inactive here)");
        }
    }

    /** Used by the config loader: restores state without notifications. */
    public void loadEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        try {
            if (value) onEnable(); else onDisable();
        } catch (Throwable t) {
            enabled = false;
            VoidClient.LOGGER.error("[VOID] {} failed while restoring state", name, t);
        }
    }

    /** Called when this module's keybind is pressed. */
    public void onKeyPressed() { toggle(); }

    // ---- hooks for subclasses ----
    protected void onEnable() {}
    protected void onDisable() {}
    /** Runs every client tick while active. */
    protected void onTick() {}
    /** Runs every rendered frame while active and no screen is open. */
    protected void onFrame() {}
    /** Short text shown after the name in the HUD list, or null. */
    public String getHudInfo() { return null; }
    /** Lines for an on-screen panel (training stats), or null for none. */
    public List<String> getPanelLines() { return null; }

    // ---- driven by ModuleManager ----
    public final void tick() {
        if (!isActive()) return;
        try { onTick(); } catch (Throwable t) { fail("tick", t); }
    }

    public final void frame() {
        if (!isActive()) return;
        try { onFrame(); } catch (Throwable t) { fail("frame", t); }
    }

    public final List<String> safePanelLines() {
        if (!isActive()) return null;
        try { return getPanelLines(); } catch (Throwable t) { fail("panel", t); return null; }
    }

    /** Error handling: log, disable the module, tell the player. Never crashes the game. */
    private void fail(String where, Throwable t) {
        VoidClient.LOGGER.error("[VOID] {} crashed in {} - module disabled", name, where, t);
        enabled = false;
        try { onDisable(); } catch (Throwable ignored) {}
        HudManager.notify(name + " disabled (error, see log)");
        ConfigManager.markDirty();
    }
}
