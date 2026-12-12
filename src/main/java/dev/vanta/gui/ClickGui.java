package dev.vanta.gui;

import dev.vanta.VantaClient;
import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.hud.HudModule;
import dev.vanta.setting.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.awt.Color;
import java.util.*;
import java.util.function.Consumer;

/**
 * Sidebar ClickGUI. Each frame rebuilds a list of clickable regions while drawing,
 * so what is drawn and what is clickable cannot drift apart.
 */
public final class ClickGui extends Screen {
    private static final int W = 440, H = 270, SIDE = 108, TOP = 30;

    private record Hit(int x, int y, int w, int h, int button, boolean content, Consumer<Double> action) {}

    // Remembered between openings.
    private static Category category = Category.CRYSTAL;
    private static boolean configPage;
    private static float windowDx, windowDy;

    private final List<Hit> hits = new ArrayList<>();
    private final Set<Module> expanded = new HashSet<>();
    private final Map<Module, Float> toggleAnim = new HashMap<>();
    private Setting<?> openSetting;
    private Consumer<Double> slider;
    private Module bindingModule;
    private boolean bindingGui, searchFocused, draggingWindow;
    private String search = "", status = "";
    private float scroll, maxScroll, open, slide = 1f;
    private boolean closing, drawingContent;
    private long lastFrame = System.nanoTime();
    private float fit = 1f, originX, originY;
    private int mouseX, mouseY;

    public ClickGui() { super(Text.literal("Vanta")); }

    @Override public boolean shouldPause() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    private int localX(double mx) { return (int) ((mx - originX) / fit); }
    private int localY(double my) { return (int) ((my - originY) / fit); }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        open = Math.max(0, Math.min(1, open + (closing ? -dt : dt) * 7));
        slide = Math.min(1, slide + dt * 6);
        if (closing && open <= 0) {
            client.setScreen(null);
            return;
        }
        float ease = 1 - (1 - open) * (1 - open);
        c.fill(0, 0, width, height, Theme.lerp(0x00060716, 0x9C060716, ease));

        float base = Math.min(1f, Math.min((width - 10) / (float) W, (height - 10) / (float) H));
        fit = base * (0.92f + 0.08f * ease);
        originX = (width - W * fit) / 2f + windowDx;
        originY = (height - H * fit) / 2f + windowDy;
        mouseX = localX(mx);
        mouseY = localY(my);

        hits.clear();
        var matrices = c.getMatrices();
        matrices.pushMatrix();
        matrices.translate(originX, originY);
        matrices.scale(fit, fit);

        Theme.rounded(c, -1, -1, W + 2, H + 2, 0xFF3B2F7A);
        Theme.rounded(c, 0, 0, W, H, Theme.NAVY);
        float pulse = (float) (Math.sin(now / 900_000_000.0) * 0.5 + 0.5);
        c.fillGradient(SIDE, TOP, W, H - 2, Theme.lerp(0x102F7BFF, 0x228B5CF6, pulse), 0x00000000);
        drawSidebar(c);
        drawHeader(c);

        c.enableScissor(SIDE, TOP, W, H - 4);
        drawingContent = true;
        matrices.pushMatrix();
        float offset = (1 - slide) * 14;
        matrices.translate(offset, 0);
        if (configPage && search.isEmpty()) drawConfigPage(c);
        else drawModules(c);
        matrices.popMatrix();
        c.disableScissor();
        drawingContent = false;
        matrices.popMatrix();
    }

    private void drawSidebar(DrawContext c) {
        c.fill(0, 2, SIDE, H - 2, Theme.SIDEBAR);
        c.drawTextWithShadow(textRenderer, "VANTA", 10, 8, Theme.TEXT);
        c.fillGradient(10, 19, 42, 21, Theme.VIOLET, Theme.BLUE);
        int y = 26;
        for (Category cat : Category.values()) {
            tab(c, y, cat.title, new ItemStack(cat.icon), !configPage && cat == category, () -> {
                category = cat;
                configPage = false;
            });
            y += 17;
        }
        tab(c, y + 3, "Configs", new ItemStack(net.minecraft.item.Items.COMPARATOR), configPage,
                () -> configPage = true);
    }

    private void tab(DrawContext c, int y, String label, ItemStack icon, boolean selected, Runnable pick) {
        boolean hover = inside(4, y, SIDE - 8, 16);
        if (selected) c.fillGradient(4, y, SIDE - 4, y + 16, 0xCC6D43D9, 0xCC2458C8);
        else if (hover) Theme.rounded(c, 4, y, SIDE - 8, 16, Theme.CARD_HOVER);
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(8, y + 2);
        m.scale(0.75f, 0.75f);
        c.drawItem(icon, 0, 0);
        m.popMatrix();
        c.drawTextWithShadow(textRenderer, label, 25, y + 4, selected || hover ? Theme.TEXT : Theme.MUTED);
        hit(4, y, SIDE - 8, 16, 0, mx -> {
            pick.run();
            search = "";
            scroll = 0;
            slide = 0;
        });
    }

    private void drawHeader(DrawContext c) {
        String title = !search.isEmpty() ? "Search" : configPage ? "Configs" : category.title;
        c.drawTextWithShadow(textRenderer, title, SIDE + 10, 11, Theme.TEXT);

        int sx = W - 204;
        Theme.rounded(c, sx, 7, 128, 16, searchFocused ? Theme.CARD_HOVER : Theme.CARD);
        String shown = search.isEmpty() && !searchFocused ? "Search modules" : search + (searchFocused ? "_" : "");
        c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(shown, 116), sx + 6, 11,
                search.isEmpty() ? Theme.MUTED : Theme.TEXT);
        hit(sx, 7, 128, 16, 0, mx -> searchFocused = true);

        button(c, W - 70, 7, 60, "Edit HUD", () -> client.setScreen(new HudEditorScreen()));
        // Dragging the empty part of the header moves the window.
        hit(SIDE, 0, sx - SIDE, TOP, 0, mx -> draggingWindow = true);
    }

    private void drawModules(DrawContext c) {
        int x = SIDE + 8, w = W - SIDE - 16;
        int y = TOP + 2 - (int) scroll;
        String needle = search.toLowerCase(Locale.ROOT);
        for (Module m : VantaClient.MODULES.modules) {
            if (search.isEmpty() ? m.category != category
                    : !(m.name + " " + m.description).toLowerCase(Locale.ROOT).contains(needle)) continue;
            y = drawCard(c, m, x, y, w) + 4;
        }
        maxScroll = Math.max(0, y + scroll - (H - 6));
        scroll = Math.min(scroll, maxScroll);
    }

    private int drawCard(DrawContext c, Module m, int x, int y, int w) {
        boolean open = expanded.contains(m);
        boolean hover = inside(x, y, w, 28) && mouseY > TOP;
        Theme.rounded(c, x, y, w, 28, hover ? Theme.CARD_HOVER : Theme.CARD);
        if (m.enabled) c.fillGradient(x, y + 3, x + 2, y + 25, Theme.VIOLET, Theme.BLUE);

        c.drawTextWithShadow(textRenderer, m.name, x + 8, y + 5, Theme.TEXT);
        int tagX = x + 14 + textRenderer.getWidth(m.name);
        if (m.testOnly) {
            String tag = m.isAllowed() ? "SP" : "SP only - off here";
            c.drawTextWithShadow(textRenderer, tag, tagX, y + 5, Theme.WARN);
        }
        String keyName = m.key < 0 ? "" : "[" + keyName(m.key) + "]";
        int keyW = textRenderer.getWidth(keyName);
        c.drawTextWithShadow(textRenderer, keyName, x + w - 36 - keyW, y + 5, Theme.BLUE);
        c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.description, w - 44), x + 8, y + 16, Theme.MUTED);

        float target = m.enabled ? 1 : 0;
        float t = toggleAnim.getOrDefault(m, target);
        t += (target - t) * 0.25f;
        toggleAnim.put(m, t);
        int tx = x + w - 30, ty = y + 9;
        Theme.rounded(c, tx, ty, 22, 11, Theme.lerp(0xFF343757, Theme.VIOLET, t));
        Theme.rounded(c, tx + 2 + (int) (11 * t), ty + 2, 7, 7, Theme.TEXT);

        // Order matters: the first matching region wins.
        hit(tx - 2, ty - 3, 26, 17, 0, mx -> {
            m.enabled = !m.enabled;
            dirty();
        });
        hit(x, y, w, 28, 0, mx -> {
            if (!expanded.remove(m)) expanded.add(m);
        });
        hit(x, y, w, 28, 1, mx -> {
            if (!expanded.remove(m)) expanded.add(m);
        });
        y += 28;
        if (!open) return y;

        for (Setting<?> s : m.settings) y = drawSetting(c, s, x + 6, y + 2, w - 12);
        if (m instanceof HudModule h) {
            row(c, x + 6, y += 2, w - 12, "Size", String.format(Locale.ROOT, "%.1fx (set in HUD editor)", h.scale));
            y += 14;
        }
        y += 2;
        row(c, x + 6, y, w - 12, "Keybind", bindingModule == m ? "press a key, Esc clears"
                : m.key < 0 ? "none" : keyName(m.key));
        hit(x + 6, y, w - 12, 14, 0, mx -> bindingModule = m);
        y += 16;
        row(c, x + 6, y, w - 12, "Reset module", "");
        hit(x + 6, y, w - 12, 14, 0, mx -> {
            m.reset();
            dirty();
        });
        return y + 14;
    }

    private void row(DrawContext c, int x, int y, int w, String label, String value) {
        c.fill(x, y, x + w, y + 14, inside(x, y, w, 14) ? 0xFF1E2145 : 0xFF13152C);
        c.drawTextWithShadow(textRenderer, label, x + 5, y + 3, Theme.MUTED);
        c.drawTextWithShadow(textRenderer, value, x + w - 5 - textRenderer.getWidth(value), y + 3, Theme.TEXT);
    }

    private int drawSetting(DrawContext c, Setting<?> s, int x, int y, int w) {
        if (s instanceof BoolSetting b) {
            row(c, x, y, w, s.name, b.get() ? "on" : "off");
            hit(x, y, w, 14, 0, mx -> {
                b.set(!b.get());
                dirty();
            });
            return y + 14;
        }
        if (s instanceof NumberSetting n) {
            row(c, x, y, w, s.name, String.format(Locale.ROOT, n.step < 1 ? "%.1f" : "%.0f", n.get()));
            float t = (float) ((n.get() - n.min) / (n.max - n.min));
            track(c, x, y + 14, w, t, v -> n.set(n.min + (n.max - n.min) * v));
            return y + 20;
        }
        if (s instanceof ModeSetting mode) {
            row(c, x, y, w, s.name, mode.get() + (openSetting == s ? "  ^" : "  v"));
            hit(x, y, w, 14, 0, mx -> openSetting = openSetting == s ? null : s);
            y += 14;
            if (openSetting == s) {
                for (String option : mode.options) {
                    row(c, x + 10, y, w - 10, option, mode.is(option) ? "*" : "");
                    hit(x + 10, y, w - 10, 14, 0, mx -> {
                        mode.set(option);
                        openSetting = null;
                        dirty();
                    });
                    y += 14;
                }
            }
            return y;
        }
        ColorSetting color = (ColorSetting) s;
        row(c, x, y, w, s.name, "");
        c.fill(x + w - 24, y + 3, x + w - 5, y + 11, color.get());
        hit(x, y, w, 14, 0, mx -> openSetting = openSetting == s ? null : s);
        y += 14;
        if (openSetting != s) return y;
        int argb = color.get();
        float[] hsb = Color.RGBtoHSB((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, null);
        for (int i = 0; i < 3; i++) {
            int channel = i;
            for (int px = 0; px < w; px += 2) {
                float[] sample = hsb.clone();
                sample[channel] = px / (float) w;
                if (channel == 0) sample[1] = sample[2] = 1;
                c.fill(x + px, y + 2, x + Math.min(w, px + 2), y + 8, 0xFF000000 | Color.HSBtoRGB(sample[0], sample[1], sample[2]));
            }
            c.fill(x + (int) (hsb[i] * (w - 2)), y + 1, x + (int) (hsb[i] * (w - 2)) + 2, y + 9, Theme.TEXT);
            hit(x, y, w, 10, 0, mx -> drag(x, w, v -> {
                float[] now = hsb.clone();
                now[channel] = v.floatValue();
                color.set(Color.HSBtoRGB(now[0], now[1], now[2]));
            }, mx));
            y += 10;
        }
        return y;
    }

    private void track(DrawContext c, int x, int y, int w, float t, Consumer<Double> set) {
        c.fill(x, y + 1, x + w, y + 4, 0xFF2A2D52);
        c.fillGradient(x, y + 1, x + (int) (w * t), y + 4, Theme.VIOLET, Theme.BLUE);
        c.fill(x + (int) ((w - 3) * t), y - 1, x + (int) ((w - 3) * t) + 3, y + 6, Theme.TEXT);
        hit(x, y - 2, w, 9, 0, mx -> drag(x, w, set, mx));
    }

    private void drag(int x, int w, Consumer<Double> set, double mx) {
        slider = pos -> {
            set.accept(Math.max(0, Math.min(1, (pos - x) / (double) w)));
            dirty();
        };
        slider.accept(mx);
    }

    private void drawConfigPage(DrawContext c) {
        int x = SIDE + 8, w = W - SIDE - 16, y = TOP + 2 - (int) scroll;
        var config = VantaClient.CONFIG;
        y = action(c, x, y, w, "Menu key", bindingGui ? "press a key" : keyName(config.guiKey), () -> bindingGui = true);
        y = action(c, x, y, w, "New profile (copy of current)", "", () -> {
            config.createProfile();
            status = "Created " + config.profile;
        });
        y = action(c, x, y, w, "Export profile to clipboard", "", () -> {
            client.keyboard.setClipboard(config.exportText());
            status = "Copied to clipboard";
        });
        y = action(c, x, y, w, "Import from clipboard", "", () ->
                status = config.importText(client.keyboard.getClipboard()) ? "Imported" : "Clipboard is not a Vanta profile");
        y = action(c, x, y, w, "Reset this profile", "", () -> {
            config.resetProfile();
            status = "Profile reset";
        });
        c.drawTextWithShadow(textRenderer, status, x, y + 2, Theme.WARN);
        y += 14;
        for (String name : config.profileNames()) {
            y = action(c, x, y, w, "Profile: " + name, name.equals(config.profile) ? "active" : "load", () -> {
                if (!name.equals(config.profile)) config.switchProfile(name);
            });
        }
        maxScroll = Math.max(0, y + scroll - (H - 6));
        scroll = Math.min(scroll, maxScroll);
    }

    private int action(DrawContext c, int x, int y, int w, String label, String value, Runnable run) {
        row(c, x, y, w, label, value);
        hit(x, y, w, 14, 0, mx -> run.run());
        return y + 17;
    }

    private void button(DrawContext c, int x, int y, int w, String label, Runnable run) {
        boolean hover = inside(x, y, w, 16);
        c.fillGradient(x, y, x + w, y + 16, hover ? 0xFF9D75FF : Theme.VIOLET, hover ? 0xFF4C93FF : Theme.BLUE);
        c.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 4, Theme.TEXT);
        hit(x, y, w, 16, 0, mx -> run.run());
    }

    private void hit(int x, int y, int w, int h, int button, Consumer<Double> action) {
        hits.add(new Hit(x, y, w, h, button, drawingContent, action));
    }

    private boolean inside(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static String keyName(int key) {
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RShift";
        String name = GLFW.glfwGetKeyName(key, 0);
        return name != null ? name.toUpperCase(Locale.ROOT) : "Key " + key;
    }

    private static void dirty() { VantaClient.CONFIG.markDirty(); }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        int x = localX(click.x()), y = localY(click.y());
        searchFocused = false;
        for (Hit h : hits) {
            if (h.button != click.button() || x < h.x || x >= h.x + h.w || y < h.y || y >= h.y + h.h) continue;
            // Content scrolled under the header or footer must not be clickable.
            if (h.content && (y < TOP || y >= H - 4)) continue;
            h.action.accept((double) x);
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (slider != null) slider.accept((double) localX(click.x()));
        else if (draggingWindow) {
            windowDx += (float) dx;
            windowDy += (float) dy;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        slider = null;
        draggingWindow = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) vertical * 18));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (bindingModule != null || bindingGui) {
            if (bindingModule != null) bindingModule.key = key == GLFW.GLFW_KEY_ESCAPE ? -1 : key;
            else if (key != GLFW.GLFW_KEY_ESCAPE) VantaClient.CONFIG.guiKey = key;
            bindingModule = null;
            bindingGui = false;
            dirty();
            return true;
        }
        if (searchFocused && key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || key == VantaClient.CONFIG.guiKey) {
            closing = true;
            return true;
        }
        return true;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (searchFocused && search.length() < 24) {
            search += input.asString();
            scroll = 0;
            slide = 0;
        }
        return true;
    }

    @Override
    public void removed() { VantaClient.CONFIG.save(); }
}
