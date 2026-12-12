package dev.vanta.hud;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.gui.Theme;
import dev.vanta.setting.BoolSetting;
import dev.vanta.setting.ColorSetting;
import net.minecraft.client.gui.DrawContext;

/** A module that draws a movable, resizable panel. Position is stored as a fraction of the screen. */
public abstract class HudModule extends Module {
    public float x, y, scale = 1f;
    private final float defaultX, defaultY;
    protected final ColorSetting textColor = color("Text colour", 0xEDEAF7);
    protected final BoolSetting background = bool("Background", true);

    protected HudModule(String name, String description, Category category, float defaultX, float defaultY) {
        super(name, description, category);
        this.x = this.defaultX = defaultX;
        this.y = this.defaultY = defaultY;
    }

    @Override
    public void reset() {
        super.reset();
        x = defaultX;
        y = defaultY;
        scale = 1f;
    }

    public abstract int width();
    public abstract int height();
    /** Draw at 0,0. When preview is true there may be nothing real to show. */
    protected abstract void content(DrawContext context, boolean preview);
    /** Panels with nothing to say are hidden outside the editor. */
    protected boolean hasContent() { return true; }

    public int screenX(DrawContext c) {
        return Math.round(x * Math.max(0, c.getScaledWindowWidth() - width() * scale));
    }

    public int screenY(DrawContext c) {
        return Math.round(y * Math.max(0, c.getScaledWindowHeight() - height() * scale));
    }

    public void draw(DrawContext c, boolean preview) {
        if (!preview && !hasContent()) return;
        var matrices = c.getMatrices();
        matrices.pushMatrix();
        matrices.translate(screenX(c), screenY(c));
        matrices.scale(scale, scale);
        if (background.get()) {
            Theme.rounded(c, 0, 0, width(), height(), Theme.HUD_BG);
            c.fillGradient(0, 2, 2, height() - 2, Theme.VIOLET, Theme.BLUE);
        }
        content(c, preview);
        matrices.popMatrix();
    }
}
