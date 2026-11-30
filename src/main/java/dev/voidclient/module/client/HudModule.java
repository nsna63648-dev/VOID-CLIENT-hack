package dev.voidclient.module.client;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.ModeSetting;

/** On-screen list of enabled modules. Drag it while the GUI is open. Settings are read by HudManager. */
public final class HudModule extends Module {
    public final BooleanSetting showInfo = add(new BooleanSetting("Show Info", true));
    public final BooleanSetting showKeybind = add(new BooleanSetting("Show Keybind", false));
    public final BooleanSetting background = add(new BooleanSetting("Background", true));
    public final ModeSetting sort = add(new ModeSetting("Sort", "Length", "Length", "Alphabetical"));

    public HudModule() {
        super("HUD", "Shows enabled modules on screen. Drag it while the GUI is open.", Category.CLIENT, false, -1);
    }
}
