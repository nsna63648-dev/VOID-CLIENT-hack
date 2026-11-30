package dev.voidclient.core;

import dev.voidclient.module.client.HudModule;
import dev.voidclient.module.client.InterfaceModule;
import dev.voidclient.module.combat.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Registry of all modules. To add a module: create a class extending {@link Module}
 * and add one line in {@link #init()}.
 */
public final class ModuleManager {
    private ModuleManager() {}

    private static final List<Module> MODULES = new ArrayList<>();

    public static InterfaceModule INTERFACE;
    public static HudModule HUD;
    public static AnchorTrainingModule ANCHOR;

    public static void init() {
        MODULES.clear();

        // Combat
        add(new AutoTotemModule());
        ANCHOR = add(new AnchorTrainingModule());
        add(new AutoCrystalModule());
        add(new AimBotModule());
        add(new MaceKillModule());
        add(new AutoMaceModule());
        add(new TriggerBotModule());

        // Client
        INTERFACE = add(new InterfaceModule());
        HUD = add(new HudModule());
        HUD.loadEnabled(true); // HUD list is on by default
    }

    private static <M extends Module> M add(M module) {
        MODULES.add(module);
        return module;
    }

    public static List<Module> all() { return Collections.unmodifiableList(MODULES); }

    public static List<Module> inCategory(Category category) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.getCategory() == category) out.add(m);
        return out;
    }

    public static Module byName(String name) {
        for (Module m : MODULES) if (m.getName().equalsIgnoreCase(name)) return m;
        return null;
    }

    public static List<Module> search(Category category, String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<Module> out = new ArrayList<>();
        for (Module m : inCategory(category)) {
            if (q.isEmpty() || m.getName().toLowerCase(Locale.ROOT).contains(q)
                    || m.getCategory().getDisplayName().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(m);
            }
        }
        return out;
    }

    public static void tick() { for (Module m : MODULES) m.tick(); }
    public static void frame() { for (Module m : MODULES) m.frame(); }
}
