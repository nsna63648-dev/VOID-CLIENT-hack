package dev.voidclient.util;

import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Map;

/** Human readable GLFW key names. */
public final class Keys {
    private Keys() {}

    private static final Map<Integer, String> SPECIAL = Map.ofEntries(
            Map.entry(GLFW.GLFW_KEY_SPACE, "Space"),
            Map.entry(GLFW.GLFW_KEY_ESCAPE, "Esc"),
            Map.entry(GLFW.GLFW_KEY_ENTER, "Enter"),
            Map.entry(GLFW.GLFW_KEY_TAB, "Tab"),
            Map.entry(GLFW.GLFW_KEY_BACKSPACE, "Backspace"),
            Map.entry(GLFW.GLFW_KEY_INSERT, "Insert"),
            Map.entry(GLFW.GLFW_KEY_DELETE, "Delete"),
            Map.entry(GLFW.GLFW_KEY_RIGHT, "Right"),
            Map.entry(GLFW.GLFW_KEY_LEFT, "Left"),
            Map.entry(GLFW.GLFW_KEY_DOWN, "Down"),
            Map.entry(GLFW.GLFW_KEY_UP, "Up"),
            Map.entry(GLFW.GLFW_KEY_PAGE_UP, "PageUp"),
            Map.entry(GLFW.GLFW_KEY_PAGE_DOWN, "PageDown"),
            Map.entry(GLFW.GLFW_KEY_HOME, "Home"),
            Map.entry(GLFW.GLFW_KEY_END, "End"),
            Map.entry(GLFW.GLFW_KEY_CAPS_LOCK, "CapsLock"),
            Map.entry(GLFW.GLFW_KEY_LEFT_SHIFT, "LShift"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_SHIFT, "RShift"),
            Map.entry(GLFW.GLFW_KEY_LEFT_CONTROL, "LCtrl"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_CONTROL, "RCtrl"),
            Map.entry(GLFW.GLFW_KEY_LEFT_ALT, "LAlt"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_ALT, "RAlt")
    );

    public static String name(int key) {
        if (key < 0) return "None";
        String special = SPECIAL.get(key);
        if (special != null) return special;
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) return "Num" + (key - GLFW.GLFW_KEY_KP_0);
        String printable = GLFW.glfwGetKeyName(key, 0);
        if (printable != null && !printable.isEmpty()) return printable.toUpperCase(Locale.ROOT);
        return "Key" + key;
    }

    /** Character typed by a printable key in the search box (letters, digits, space), or 0. */
    public static char typedChar(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) return ' ';
        if ((key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) || (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9)) {
            String n = GLFW.glfwGetKeyName(key, 0);
            if (n != null && n.length() == 1) return n.toLowerCase(Locale.ROOT).charAt(0);
            return (char) (key >= GLFW.GLFW_KEY_A ? 'a' + (key - GLFW.GLFW_KEY_A) : key);
        }
        return 0;
    }
}
