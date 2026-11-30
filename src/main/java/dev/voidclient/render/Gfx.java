package dev.voidclient.render;

import dev.voidclient.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Tiny 2D render layer used by the GUI and HUD. {@link #alpha} fades everything (open/close animation). */
public final class Gfx {
    private Gfx() {}

    /** Global alpha multiplier, 0..1. */
    public static float alpha = 1f;

    private static TextRenderer tr() { return MinecraftClient.getInstance().textRenderer; }

    public static void rect(DrawContext c, int x, int y, int w, int h, int argb) {
        if (w <= 0 || h <= 0) return;
        int col = ColorUtil.withAlpha(argb, alpha);
        if ((col >>> 24) == 0) return;
        c.fill(x, y, x + w, y + h, col);
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int argb) {
        rect(c, x, y, w, 1, argb);
        rect(c, x, y + h - 1, w, 1, argb);
        rect(c, x, y + 1, 1, h - 2, argb);
        rect(c, x + w - 1, y + 1, 1, h - 2, argb);
    }

    public static void text(DrawContext c, String s, int x, int y, int argb) {
        int col = ColorUtil.withAlpha(argb, alpha);
        if ((col >>> 24) < 8) return; // near-invisible text would be drawn opaque by the vanilla renderer
        c.drawText(tr(), s, x, y, col, false);
    }

    public static void textRight(DrawContext c, String s, int rightX, int y, int argb) {
        text(c, s, rightX - width(s), y, argb);
    }

    public static int width(String s) { return tr().getWidth(s); }
}
