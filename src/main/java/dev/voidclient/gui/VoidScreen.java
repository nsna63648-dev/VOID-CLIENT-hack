package dev.voidclient.gui;

import dev.voidclient.config.ConfigManager;
import dev.voidclient.core.Category;
import dev.voidclient.core.Module;
import dev.voidclient.core.ModuleManager;
import dev.voidclient.hud.HudManager;
import dev.voidclient.render.Gfx;
import dev.voidclient.render.Theme;
import dev.voidclient.setting.*;
import dev.voidclient.util.ColorUtil;
import dev.voidclient.util.Keys;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The VOID ClickGUI. Immediate-mode: input is polled from GLFW every frame so it does not depend on the
 * Screen input method signatures that changed between Minecraft versions.
 *
 * Left click = toggle module, right click = open its settings, drag a header to move a window,
 * drag the HUD list to move it. Closing/opening is animated.
 */
public final class VoidScreen extends Screen {
    /** True while the GUI is capturing the keyboard (search box focused or waiting for a keybind). */
    public static volatile boolean capturing = false;

    private static final int WIN_W = 138;
    private static final int HEAD_H = 20;
    private static final int ROW_H = 17;
    private static final int SET_H = 15;
    private static final int SLIDER_H = 23;

    private final MinecraftClient mc = MinecraftClient.getInstance();

    private float anim;
    private boolean closing;
    private long lastNs;

    private final boolean[] prevKeys = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private final boolean[] prevMouse = new boolean[2];

    private String search = "";
    private boolean searchFocused;
    private KeybindSetting listening;

    private final Set<Module> expanded = new HashSet<>();

    // drag state
    private Category dragWindow;
    private int dragDX, dragDY;
    private NumberSetting dragNumber;
    private ColorSetting dragColor;
    private int dragBarX, dragBarW;
    private boolean dragHud;
    private int hudDX, hudDY;

    // per-frame state
    private boolean consumed;
    private String tooltip;

    public VoidScreen() {
        super(Text.literal("VOID"));
    }

    public void requestClose() { closing = true; }

    // ------------------------------------------------------------------ lifecycle
    @Override
    protected void init() {
        anim = 0f;
        closing = false;
        lastNs = System.nanoTime();
        long h = mc.getWindow().getHandle();
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            prevKeys[k] = GLFW.glfwGetKey(h, k) == GLFW.GLFW_PRESS;
        }
        prevMouse[0] = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        prevMouse[1] = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
    }

    @Override public boolean shouldPause() { return false; }

    /** ESC closes the GUI, except while it is used to cancel a keybind capture or the search box. */
    @Override public boolean shouldCloseOnEsc() { return listening == null && !searchFocused; }

    @Override public void close() { closing = true; }

    @Override
    public void removed() {
        capturing = false;
        ConfigManager.save();
        super.removed();
    }

    /** No vanilla blur / dim: we draw our own background. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;

        float speed = ModuleManager.INTERFACE.animSpeed.getFloat();
        anim += (closing ? -1f : 1f) * dt * speed / 0.20f;
        anim = Math.max(0f, Math.min(1f, anim));
        if (closing && anim <= 0f) {
            capturing = false;
            mc.setScreen(null);
            return;
        }

        float eased = 1f - (float) Math.pow(1f - anim, 3);
        int slide = (int) ((1f - eased) * -16f);
        Gfx.alpha = eased;

        // ---- input polling
        long handle = mc.getWindow().getHandle();
        boolean left = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean interactive = !closing && anim > 0.85f;
        boolean clickL = interactive && left && !prevMouse[0];
        boolean clickR = interactive && right && !prevMouse[1];
        prevMouse[0] = left;
        prevMouse[1] = right;
        if (!left) {
            if (dragWindow != null || dragNumber != null || dragColor != null || dragHud) ConfigManager.markDirty();
            dragWindow = null;
            dragNumber = null;
            dragColor = null;
            dragHud = false;
        }
        pollKeys(handle);

        consumed = false;
        tooltip = null;

        // ---- background
        if (ModuleManager.INTERFACE.dim.isOn()) Gfx.rect(ctx, 0, 0, width, height, Theme.DIM);

        // ---- continuous drags
        if (dragNumber != null && left) {
            double frac = (mx - dragBarX) / (double) dragBarW;
            frac = Math.max(0, Math.min(1, frac));
            dragNumber.set(dragNumber.getMin() + frac * (dragNumber.getMax() - dragNumber.getMin()));
        }
        if (dragColor != null && left) {
            double frac = Math.max(0, Math.min(1, (mx - dragBarX) / (double) dragBarW));
            dragColor.set(ColorUtil.hsvToRgb((float) (frac * 359.0), 0.62f, 1f));
        }

        drawTopBar(ctx, mx, my, clickL);

        // ---- windows
        int ci = 0;
        for (Category cat : Category.values()) {
            List<Module> mods = ModuleManager.search(cat, search);
            if (!search.isEmpty() && mods.isEmpty()) { ci++; continue; }
            drawWindow(ctx, cat, ci, mods, mx, my, clickL, clickR, left, slide);
            ci++;
        }

        // ---- HUD list dragging
        handleHudDrag(mx, my, clickL, left);

        if (tooltip != null) drawTooltip(ctx, mx, my);

        // footer hint
        String hint = "Left click: toggle   Right click: settings   Drag headers/HUD to move   Esc / Right Shift: close";
        Gfx.text(ctx, hint, (width - Gfx.width(hint)) / 2, height - 12, Theme.MUTED);

        capturing = listening != null || searchFocused;
        Gfx.alpha = 1f;
    }

    // ------------------------------------------------------------------ top bar
    private void drawTopBar(DrawContext ctx, int mx, int my, boolean clickL) {
        int by = 6;
        Gfx.text(ctx, "VOID", 10, by + 4, Theme.accent());
        Gfx.text(ctx, "CLIENT", 10 + Gfx.width("VOID "), by + 4, Theme.MUTED);

        int sw = 190, sh = 16;
        int sx = (width - sw) / 2;
        boolean over = hit(mx, my, sx, by, sw, sh);
        boolean overClear = !search.isEmpty() && hit(mx, my, sx + sw - 14, by, 14, sh);

        if (clickL) {
            if (overClear) { search = ""; consumed = true; }
            else if (over) { searchFocused = true; listening = null; consumed = true; }
            else searchFocused = false;
        }

        Gfx.rect(ctx, sx, by, sw, sh, Theme.HEADER);
        Gfx.outline(ctx, sx, by, sw, sh, searchFocused ? Theme.accent() : 0xFF2A2A33);
        String shown = search.isEmpty() ? (searchFocused ? "" : "Search modules...") : search;
        int tc = search.isEmpty() ? Theme.MUTED : Theme.TEXT;
        Gfx.text(ctx, shown, sx + 5, by + 4, tc);
        if (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = sx + 5 + (search.isEmpty() ? 0 : Gfx.width(search));
            Gfx.rect(ctx, cx, by + 3, 1, 10, Theme.accent());
        }
        if (!search.isEmpty()) Gfx.text(ctx, "x", sx + sw - 10, by + 4, overClear ? Theme.accent() : Theme.MUTED);
    }

    // ------------------------------------------------------------------ windows
    private void drawWindow(DrawContext ctx, Category cat, int index, List<Module> mods,
                            int mx, int my, boolean clickL, boolean clickR, boolean left, int slide) {
        int[] pos = ConfigManager.WINDOWS.computeIfAbsent(cat.name(),
                k -> new int[]{24 + index * (WIN_W + 14), 40});

        // header drag
        int headY = pos[1] + slide;
        if (clickL && !consumed && hit(mx, my, pos[0], headY, WIN_W, HEAD_H)) {
            dragWindow = cat;
            dragDX = mx - pos[0];
            dragDY = my - pos[1];
            consumed = true;
        }
        if (dragWindow == cat && left) {
            pos[0] = Math.max(0, Math.min(width - WIN_W, mx - dragDX));
            pos[1] = Math.max(0, Math.min(height - HEAD_H, my - dragDY));
        }

        int x = pos[0];
        int y = pos[1] + slide;

        int total = HEAD_H;
        for (Module m : mods) {
            total += ROW_H;
            if (expanded.contains(m)) total += settingsHeight(m);
        }

        Gfx.rect(ctx, x - 1, y - 1, WIN_W + 2, total + 2, Theme.accentAlpha(0.45f));
        Gfx.rect(ctx, x, y, WIN_W, total, Theme.BG);

        // header
        Gfx.rect(ctx, x, y, WIN_W, HEAD_H, Theme.HEADER);
        Gfx.rect(ctx, x, y + HEAD_H - 1, WIN_W, 1, Theme.accent());
        Gfx.text(ctx, cat.getDisplayName().toUpperCase(Locale.ROOT), x + 7, y + 6, Theme.TEXT);
        int on = 0;
        for (Module m : ModuleManager.inCategory(cat)) if (m.isEnabled() && m.isToggleable()) on++;
        Gfx.textRight(ctx, on + " on", x + WIN_W - 6, y + 6, Theme.MUTED);

        int cy = y + HEAD_H;
        for (Module m : mods) {
            boolean hovered = hit(mx, my, x, cy, WIN_W, ROW_H) && dragWindow == null;
            if (hovered) {
                tooltip = m.getDescription() + (m.isSingleplayerOnly() ? "  [Singleplayer only]" : "");
                if (clickL && !consumed) {
                    consumed = true;
                    if (m.isToggleable()) m.toggle(); else m.onKeyPressed();
                } else if (clickR && !consumed) {
                    consumed = true;
                    if (!expanded.remove(m)) expanded.add(m);
                }
            }
            boolean enabled = m.isEnabled() && m.isToggleable();

            if (enabled) Gfx.rect(ctx, x, cy, WIN_W, ROW_H, Theme.accentAlpha(0.14f));
            else if (hovered) Gfx.rect(ctx, x, cy, WIN_W, ROW_H, Theme.ROW_HOVER);
            if (enabled) Gfx.rect(ctx, x, cy, 2, ROW_H, Theme.accent());

            Gfx.text(ctx, m.getName(), x + 8, cy + 5, enabled ? Theme.TEXT : 0xFFA8A8B4);
            if (m.isToggleable()) {
                String state = enabled ? "ON" : "OFF";
                Gfx.textRight(ctx, state, x + WIN_W - 7, cy + 5, enabled ? Theme.accent() : Theme.MUTED);
            } else {
                Gfx.textRight(ctx, "CLOSE", x + WIN_W - 7, cy + 5, Theme.MUTED);
            }
            cy += ROW_H;

            if (expanded.contains(m)) cy = drawSettings(ctx, m, x, cy, mx, my, clickL, clickR);
        }
    }

    private int settingsHeight(Module m) {
        int h = 4 + SET_H; // padding + keybind row
        for (Setting<?> s : m.getSettings()) {
            h += (s instanceof NumberSetting || s instanceof ColorSetting) ? SLIDER_H : SET_H;
        }
        return h;
    }

    private int drawSettings(DrawContext ctx, Module m, int x, int cy, int mx, int my, boolean clickL, boolean clickR) {
        int top = cy;
        int h = settingsHeight(m);
        Gfx.rect(ctx, x, top, WIN_W, h, Theme.SETTINGS);
        Gfx.rect(ctx, x, top, 1, h, Theme.accentAlpha(0.6f));
        cy += 2;
        int lx = x + 8;
        int rx = x + WIN_W - 7;

        for (Setting<?> s : m.getSettings()) {
            if (s instanceof BooleanSetting b) {
                boolean hov = hit(mx, my, x, cy, WIN_W, SET_H);
                if (hov && clickL && !consumed) { consumed = true; b.toggle(); }
                Gfx.text(ctx, b.getName(), lx, cy + 4, Theme.TEXT);
                int pw = 18, ph = 8, px = rx - pw, py = cy + 3;
                Gfx.rect(ctx, px, py, pw, ph, b.isOn() ? Theme.accent() : Theme.OFF_PILL);
                int kx = b.isOn() ? px + pw - 7 : px + 1;
                Gfx.rect(ctx, kx, py + 1, 6, ph - 2, 0xFFFFFFFF);
                cy += SET_H;
            } else if (s instanceof NumberSetting n) {
                int barX = lx, barW = WIN_W - 16, barY = cy + 15;
                if (hit(mx, my, x, cy, WIN_W, SLIDER_H) && clickL && !consumed) {
                    consumed = true;
                    dragNumber = n;
                    dragBarX = barX;
                    dragBarW = barW;
                }
                Gfx.text(ctx, n.getName(), lx, cy + 3, Theme.TEXT);
                String val = n.getStep() >= 1 ? String.valueOf(n.getInt())
                        : String.format(Locale.ROOT, n.getStep() >= 0.1 ? "%.1f" : "%.2f", n.getDouble());
                Gfx.textRight(ctx, val, rx, cy + 3, Theme.accent());
                double frac = (n.getDouble() - n.getMin()) / (n.getMax() - n.getMin());
                Gfx.rect(ctx, barX, barY, barW, 4, Theme.OFF_PILL);
                Gfx.rect(ctx, barX, barY, (int) (barW * frac), 4, Theme.accent());
                Gfx.rect(ctx, barX + (int) (barW * frac) - 1, barY - 1, 2, 6, 0xFFFFFFFF);
                cy += SLIDER_H;
            } else if (s instanceof ModeSetting ms) {
                boolean hov = hit(mx, my, x, cy, WIN_W, SET_H);
                if (hov && !consumed) {
                    if (clickL) { consumed = true; ms.cycle(1); }
                    else if (clickR) { consumed = true; ms.cycle(-1); }
                }
                Gfx.text(ctx, ms.getName(), lx, cy + 4, Theme.TEXT);
                Gfx.textRight(ctx, "< " + ms.get() + " >", rx, cy + 4, Theme.accent());
                cy += SET_H;
            } else if (s instanceof ColorSetting cs) {
                int barX = lx, barW = WIN_W - 16, barY = cy + 15;
                if (hit(mx, my, x, cy, WIN_W, SLIDER_H) && clickL && !consumed) {
                    consumed = true;
                    dragColor = cs;
                    dragBarX = barX;
                    dragBarW = barW;
                    cs.set(ColorUtil.hsvToRgb((float) (Math.max(0, Math.min(1, (mx - barX) / (double) barW)) * 359.0), 0.62f, 1f));
                }
                Gfx.text(ctx, cs.getName(), lx, cy + 3, Theme.TEXT);
                Gfx.rect(ctx, rx - 14, cy + 2, 14, 9, 0xFF000000 | cs.get());
                for (int i = 0; i < barW; i += 2) {
                    int c = 0xFF000000 | ColorUtil.hsvToRgb(i / (float) barW * 359f, 0.62f, 1f);
                    Gfx.rect(ctx, barX + i, barY, Math.min(2, barW - i), 6, c);
                }
                int mxp = barX + (int) (ColorUtil.hue(cs.get()) / 359f * barW);
                Gfx.rect(ctx, mxp - 1, barY - 2, 2, 10, 0xFFFFFFFF);
                cy += SLIDER_H;
            }
        }

        // keybind row
        boolean hov = hit(mx, my, x, cy, WIN_W, SET_H);
        if (hov && !consumed) {
            if (clickL) { consumed = true; listening = (listening == m.keybind) ? null : m.keybind; searchFocused = false; }
            else if (clickR) { consumed = true; m.keybind.set(-1); listening = null; }
        }
        Gfx.text(ctx, "Keybind", lx, cy + 4, Theme.TEXT);
        if (listening == m.keybind) Gfx.textRight(ctx, "press a key...", rx, cy + 4, Theme.accent());
        else Gfx.textRight(ctx, "[" + Keys.name(m.keybind.get()) + "]", rx, cy + 4, m.keybind.isBound() ? Theme.accent() : Theme.MUTED);
        cy += SET_H;
        return cy + 2;
    }

    // ------------------------------------------------------------------ HUD drag
    private void handleHudDrag(int mx, int my, boolean clickL, boolean left) {
        int[] b = HudManager.BOUNDS;
        if (clickL && !consumed && hit(mx, my, b[0], b[1], b[2], Math.max(b[3], 11))) {
            consumed = true;
            dragHud = true;
            hudDX = (b[0] + b[2] - 4) - mx; // distance from mouse to the list's right edge
            hudDY = my - b[1];
        }
        if (dragHud && left) {
            HudManager.rightX = Math.max(b[2], Math.min(width, mx + hudDX));
            HudManager.y = Math.max(0, Math.min(height - 12, my - hudDY));
        }
    }

    // ------------------------------------------------------------------ tooltip
    private void drawTooltip(DrawContext ctx, int mx, int my) {
        int w = Gfx.width(tooltip) + 10;
        int x = Math.min(mx + 10, width - w - 2);
        int y = Math.min(my + 12, height - 16);
        Gfx.rect(ctx, x, y, w, 14, Theme.BG);
        Gfx.outline(ctx, x, y, w, 14, Theme.accentAlpha(0.6f));
        Gfx.text(ctx, tooltip, x + 5, y + 3, Theme.TEXT);
    }

    // ------------------------------------------------------------------ keyboard
    private void pollKeys(long handle) {
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean down = GLFW.glfwGetKey(handle, k) == GLFW.GLFW_PRESS;
            if (down && !prevKeys[k]) onKeyEdge(k);
            prevKeys[k] = down;
        }
    }

    private void onKeyEdge(int key) {
        if (closing) return;
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) listening = null;
            else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) { listening.set(-1); listening = null; }
            else { listening.set(key); listening = null; }
            return;
        }
        if (searchFocused) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) searchFocused = false;
            else if (key == GLFW.GLFW_KEY_BACKSPACE) { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); }
            else {
                char c = Keys.typedChar(key);
                if (c != 0 && search.length() < 24) search += c;
            }
        }
    }

    private static boolean hit(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
