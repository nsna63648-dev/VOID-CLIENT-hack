package dev.voidclient.render;

import dev.voidclient.core.ModuleManager;
import dev.voidclient.util.ColorUtil;

/** Black / grey / purple palette. The accent color is user adjustable (Client > Interface). */
public final class Theme {
    private Theme() {}

    public static final int DIM       = 0x88000000;
    public static final int BG        = 0xF00E0E12;
    public static final int HEADER    = 0xFF15151B;
    public static final int ROW_HOVER = 0xFF1F1F27;
    public static final int SETTINGS  = 0xFF121217;
    public static final int TEXT      = 0xFFE8E8EE;
    public static final int MUTED     = 0xFF80808C;
    public static final int OFF_PILL  = 0xFF34343E;

    public static int accent() {
        return 0xFF000000 | ModuleManager.INTERFACE.accent.get();
    }

    public static int accentDim() {
        return ColorUtil.lerp(0xFF0E0E12, accent(), 0.35f);
    }

    public static int accentAlpha(float a) {
        return ColorUtil.withAlpha(accent(), a);
    }
}
