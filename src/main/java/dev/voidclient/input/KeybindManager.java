package dev.voidclient.input;

import dev.voidclient.core.Module;
import dev.voidclient.core.ModuleManager;
import dev.voidclient.gui.VoidScreen;
import dev.voidclient.VoidClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

/**
 * Polls GLFW key state every client tick and runs the bound module's action on a key press edge.
 * Keybinds only fire in-game with no screen open (so typing in chat never toggles anything);
 * modules that return {@code worksInGui()} also fire while the VOID GUI is open.
 */
public final class KeybindManager {
    private KeybindManager() {}

    private static final int KEY_MAX = GLFW.GLFW_KEY_LAST;
    private static final boolean[] PREV = new boolean[KEY_MAX + 1];

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long handle = mc.getWindow().getHandle();
        Screen screen = mc.currentScreen;
        boolean inGame = mc.player != null && mc.world != null;
        boolean free = screen == null;
        boolean inVoidGui = screen instanceof VoidScreen;
        boolean capturing = VoidScreen.capturing;

        boolean[] down = new boolean[KEY_MAX + 1];
        for (int k = GLFW.GLFW_KEY_SPACE; k <= KEY_MAX; k++) {
            down[k] = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
        }

        if (inGame && !capturing) {
            for (Module m : ModuleManager.all()) {
                int key = m.keybind.get();
                if (key < GLFW.GLFW_KEY_SPACE || key > KEY_MAX) continue;
                if (!(down[key] && !PREV[key])) continue;
                if (!(free || (inVoidGui && m.worksInGui()))) continue;
                try {
                    m.onKeyPressed();
                } catch (Throwable t) {
                    VoidClient.LOGGER.error("[VOID] keybind action of {} failed", m.getName(), t);
                }
            }
        }

        System.arraycopy(down, 0, PREV, 0, down.length);
    }
}
