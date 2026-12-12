package dev.vanta.module;

import dev.vanta.VantaClient;
import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.setting.ColorSetting;
import dev.vanta.setting.ModeSetting;
import dev.vanta.setting.NumberSetting;
import dev.vanta.util.Projector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

final class RenderModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Category CAT = Category.RENDER;

    private RenderModules() {}

    static void register(ModuleManager m) {
        m.add(
            Huds.text("Watermark", "Client name and FPS", CAT, 0f, 0f, () ->
                    List.of("VANTA  " + mc.getCurrentFps() + " fps")),
            Huds.text("Module List", "Lists the modules that are running", CAT, 1f, 0.02f, () -> {
                List<String> out = new ArrayList<>();
                for (Module mod : VantaClient.MODULES.modules) {
                    if (mod.isRunning() && !(mod instanceof dev.vanta.hud.HudModule)) out.add(mod.name);
                }
                return out;
            }),
            Huds.text("Clock", "Real time and in-game time", CAT, 0.5f, 0f, () -> {
                long t = (mc.world.getTimeOfDay() + 6000) % 24000;
                return List.of(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                        String.format("Game %02d:%02d", t / 1000, t % 1000 * 60 / 1000));
            }),
            new Zoom(),
            new Fullbright(),
            new Crosshair()
        );
    }

    private static final class Zoom extends Module {
        private final NumberSetting factor = num("Magnification", 4, 2, 10, 0.5);

        Zoom() {
            super("Zoom", "Hold the keybind to zoom", CAT);
            holdKey = true;
        }

        @Override public void onTick() { Projector.zoom = factor.asFloat(); }
        @Override protected void onDisable() { Projector.zoom = 1f; }
    }

    /** Client-side night vision. Nothing is sent to the server. */
    private static final class Fullbright extends Module {
        private boolean added;

        Fullbright() { super("Fullbright", "See clearly in the dark", CAT); }

        @Override
        public void onTick() {
            StatusEffectInstance current = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            // Never overwrite a real potion effect.
            if (current != null && !added) return;
            if (current == null || current.getDuration() < 220) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
                added = true;
            }
        }

        @Override
        protected void onDisable() {
            if (added && mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            added = false;
        }
    }

    private static final class Crosshair extends Module {
        private final ModeSetting style = mode("Style", "Cross", "Dot", "Circle");
        private final ColorSetting tint = color("Colour", 0x2F7BFF);
        private final NumberSetting size = num("Size", 4, 2, 12, 1);

        Crosshair() { super("Custom Crosshair", "Draws your own crosshair over the vanilla one", CAT); }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            if (!mc.options.getPerspective().isFirstPerson()) return;
            int x = c.getScaledWindowWidth() / 2, y = c.getScaledWindowHeight() / 2, s = size.asInt();
            if (style.is("Dot")) {
                c.fill(x - 1, y - 1, x + 1, y + 1, tint.get());
            } else if (style.is("Cross")) {
                c.fill(x - s, y, x - 1, y + 1, tint.get());
                c.fill(x + 2, y, x + s + 1, y + 1, tint.get());
                c.fill(x, y - s, x + 1, y - 1, tint.get());
                c.fill(x, y + 2, x + 1, y + s + 1, tint.get());
            } else {
                for (int i = 0; i < 32; i++) {
                    double a = Math.PI * 2 * i / 32;
                    int px = x + (int) Math.round(Math.cos(a) * s), py = y + (int) Math.round(Math.sin(a) * s);
                    c.fill(px, py, px + 1, py + 1, tint.get());
                }
            }
        }
    }
}
