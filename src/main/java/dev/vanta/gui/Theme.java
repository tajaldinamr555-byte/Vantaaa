package dev.vanta.gui;

import net.minecraft.client.gui.DrawContext;

public final class Theme {
    public static final int VIOLET = 0xFF8B5CF6;
    public static final int BLUE = 0xFF2F7BFF;
    public static final int NAVY = 0xF20C0E1F;
    public static final int SIDEBAR = 0xFF11132A;
    public static final int CARD = 0xFF181B36;
    public static final int CARD_HOVER = 0xFF222650;
    public static final int TEXT = 0xFFEDEAF7;
    public static final int MUTED = 0xFF8D8AAE;
    public static final int WARN = 0xFFFFB454;
    public static final int HUD_BG = 0xB00C0E1F;

    private Theme() {}

    /** Rectangle with a 2px rounded corner. */
    public static void rounded(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    public static int lerp(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = (a >>> shift) & 255, cb = (b >>> shift) & 255;
            out |= ((int) (ca + (cb - ca) * t) & 255) << shift;
        }
        return out;
    }
}
