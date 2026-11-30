package dev.voidclient.module.client;

import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.gui.VoidScreen;
import dev.voidclient.setting.BooleanSetting;
import dev.voidclient.setting.ColorSetting;
import dev.voidclient.setting.NumberSetting;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

/** GUI settings. Its keybind (default Right Shift) opens and closes the VOID GUI. */
public final class InterfaceModule extends Module {
    public final ColorSetting accent = add(new ColorSetting("Accent", 0x9D5CFF));
    public final NumberSetting animSpeed = add(new NumberSetting("Animation Speed", 1.0, 0.5, 3.0, 0.1));
    public final BooleanSetting dim = add(new BooleanSetting("Dim Background", true));

    public InterfaceModule() {
        super("Interface", "VOID GUI settings. Keybind opens/closes the GUI.", Category.CLIENT, false, GLFW.GLFW_KEY_RIGHT_SHIFT);
    }

    @Override public boolean isToggleable() { return false; }
    @Override public boolean worksInGui() { return true; }

    /** Pressing the keybind (or clicking the row) opens the GUI, or closes it if it is open. */
    @Override
    public void onKeyPressed() {
        Screen s = mc.currentScreen;
        if (s instanceof VoidScreen gui) {
            gui.requestClose();
        } else if (s == null && mc.player != null) {
            mc.setScreen(new VoidScreen());
        }
    }
}
