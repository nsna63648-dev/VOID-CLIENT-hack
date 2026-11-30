package dev.voidclient.render;

import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Small stat panel used by training modules. */
public final class Panel {
    private Panel() {}

    public static final int LINE_H = 10;

    public static int height(List<String> lines) { return 16 + lines.size() * LINE_H; }

    /** Draws the panel and returns its height. */
    public static int draw(DrawContext ctx, int x, int y, String title, List<String> lines) {
        int w = Gfx.width(title) + 10;
        for (String l : lines) w = Math.max(w, Gfx.width(l) + 10);
        int h = height(lines);
        Gfx.rect(ctx, x, y, w, h, Theme.BG);
        Gfx.rect(ctx, x, y, w, 1, Theme.accent());
        Gfx.text(ctx, title, x + 5, y + 4, Theme.accent());
        int ty = y + 15;
        for (String l : lines) {
            Gfx.text(ctx, l, x + 5, ty, Theme.TEXT);
            ty += LINE_H;
        }
        return h;
    }
}
