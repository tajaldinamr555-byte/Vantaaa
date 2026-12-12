package dev.vanta.hud;

import dev.vanta.core.Category;
import net.minecraft.client.gui.DrawContext;
import java.util.List;

/** A HUD panel made of text lines. Lines are rebuilt once per tick, not every frame. */
public abstract class TextHud extends HudModule {
    private List<String> lines = List.of();

    protected TextHud(String name, String description, Category category, float x, float y) {
        super(name, description, category, x, y);
    }

    protected abstract List<String> lines();

    @Override
    public void onTick() { lines = lines(); }

    @Override
    protected void onDisable() { lines = List.of(); }

    private List<String> shown() { return lines.isEmpty() ? List.of(name) : lines; }

    @Override protected boolean hasContent() { return !lines.isEmpty(); }

    @Override
    public int width() {
        int w = 0;
        for (String s : shown()) w = Math.max(w, mc.textRenderer.getWidth(s));
        return w + 12;
    }

    @Override public int height() { return shown().size() * 10 + 6; }

    @Override
    protected void content(DrawContext c, boolean preview) {
        int y = 4;
        for (String s : shown()) {
            c.drawTextWithShadow(mc.textRenderer, s, 7, y, textColor.get());
            y += 10;
        }
    }
}
