package dev.vanta.gui;

import dev.vanta.VantaClient;
import dev.vanta.core.Module;
import dev.vanta.hud.HudModule;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Drag to move, scroll to resize, right-click to toggle. Colours are set in the ClickGUI. */
public final class HudEditorScreen extends Screen {
    private HudModule dragging;
    private double grabX, grabY;
    private int screenW, screenH;

    public HudEditorScreen() { super(Text.literal("Vanta HUD editor")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        screenW = c.getScaledWindowWidth();
        screenH = c.getScaledWindowHeight();
        c.fill(0, 0, width, height, 0x80060716);
        c.drawCenteredTextWithShadow(textRenderer,
                "Drag to move  |  scroll to resize  |  right-click to enable or disable  |  Esc to return",
                width / 2, height / 2, Theme.TEXT);
        for (Module m : VantaClient.MODULES.modules) {
            if (!(m instanceof HudModule h)) continue;
            if (!h.enabled) continue;
            h.draw(c, true);
            outline(c, h, over(h, mx, my) ? Theme.BLUE : Theme.VIOLET);
        }
        int y = 8;
        c.drawTextWithShadow(textRenderer, "Disabled (click to add):", 8, y, Theme.MUTED);
        int x = 8;
        y += 12;
        for (Module m : VantaClient.MODULES.modules) {
            if (!(m instanceof HudModule h) || h.enabled) continue;
            int w = textRenderer.getWidth(h.name) + 8;
            if (x + w > width - 8) {
                x = 8;
                y += 14;
            }
            Theme.rounded(c, x, y, w, 12, Theme.CARD);
            c.drawTextWithShadow(textRenderer, h.name, x + 4, y + 2, Theme.MUTED);
            x += w + 3;
        }
    }

    private int[] rect(HudModule h) {
        int w = Math.round(h.width() * h.scale), ht = Math.round(h.height() * h.scale);
        int x = Math.round(h.x * Math.max(0, screenW - h.width() * h.scale));
        int y = Math.round(h.y * Math.max(0, screenH - h.height() * h.scale));
        return new int[] {x, y, w, ht};
    }

    private boolean over(HudModule h, double mx, double my) {
        int[] r = rect(h);
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private void outline(DrawContext c, HudModule h, int color) {
        int[] r = rect(h);
        c.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], color);
        c.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, color);
        c.fill(r[0] - 1, r[1], r[0], r[1] + r[3], color);
        c.fill(r[0] + r[2], r[1], r[0] + r[2] + 1, r[1] + r[3], color);
    }

    private HudModule at(double mx, double my) {
        HudModule found = null;
        for (Module m : VantaClient.MODULES.modules) {
            if (m instanceof HudModule h && h.enabled && over(h, mx, my)) found = h;
        }
        return found;
    }

    /** Finds a chip in the "disabled" list, using the same layout as render. */
    private HudModule chipAt(double mx, double my) {
        int x = 8, y = 20;
        for (Module m : VantaClient.MODULES.modules) {
            if (!(m instanceof HudModule h) || h.enabled) continue;
            int w = textRenderer.getWidth(h.name) + 8;
            if (x + w > width - 8) {
                x = 8;
                y += 14;
            }
            if (mx >= x && mx < x + w && my >= y && my < y + 12) return h;
            x += w + 3;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        HudModule h = at(click.x(), click.y());
        if (h != null) {
            if (click.button() == 1) h.enabled = false;
            else {
                int[] r = rect(h);
                dragging = h;
                grabX = click.x() - r[0];
                grabY = click.y() - r[1];
            }
        } else {
            HudModule chip = chipAt(click.x(), click.y());
            if (chip != null) chip.enabled = true;
        }
        VantaClient.CONFIG.markDirty();
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging == null) return true;
        float freeX = Math.max(1, screenW - dragging.width() * dragging.scale);
        float freeY = Math.max(1, screenH - dragging.height() * dragging.scale);
        dragging.x = (float) Math.max(0, Math.min(1, (click.x() - grabX) / freeX));
        dragging.y = (float) Math.max(0, Math.min(1, (click.y() - grabY) / freeY));
        VantaClient.CONFIG.markDirty();
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        HudModule h = at(mx, my);
        if (h != null) {
            h.scale = (float) Math.max(0.5, Math.min(3, h.scale + vertical * 0.1));
            VantaClient.CONFIG.markDirty();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) client.setScreen(new ClickGui());
        return true;
    }

    @Override
    public void removed() { VantaClient.CONFIG.save(); }
}
