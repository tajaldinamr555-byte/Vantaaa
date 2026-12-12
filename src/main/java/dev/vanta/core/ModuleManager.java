package dev.vanta.core;

import dev.vanta.VantaClient;
import dev.vanta.hud.HudModule;
import dev.vanta.module.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public final List<Module> modules = new ArrayList<>();

    public void registerAll() {
        CrystalModules.register(this);
        AnchorModules.register(this);
        TotemModules.register(this);
        CombatModules.register(this);
        MaceModules.register(this);
        MovementModules.register(this);
        EspModules.register(this);
        InfoModules.register(this);
        RenderModules.register(this);
    }

    public void add(Module... list) { modules.addAll(List.of(list)); }

    public Module byName(String name) {
        for (Module m : modules) if (m.name.equals(name)) return m;
        return null;
    }

    public void tick(MinecraftClient mc) {
        boolean inWorld = mc.player != null && mc.world != null && mc.interactionManager != null;
        for (Module m : modules) {
            handleKey(mc, m);
            boolean shouldRun = m.enabled && inWorld && m.isAllowed();
            try {
                if (shouldRun != m.running) {
                    m.running = shouldRun;
                    if (shouldRun) m.onEnable();
                    else m.onDisable();
                }
                if (m.running) m.onTick();
            } catch (Exception e) {
                fail(m, e);
            }
        }
    }

    private void handleKey(MinecraftClient mc, Module m) {
        boolean down = mc.currentScreen == null && VantaClient.isKeyDown(m.key);
        if (m.holdKey) {
            m.enabled = down;
        } else if (down && !m.keyWasDown) {
            m.enabled = !m.enabled;
            VantaClient.CONFIG.markDirty();
        }
        m.keyWasDown = down;
    }

    public void renderHud(DrawContext context, float tickProgress) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
        for (Module m : modules) {
            if (!m.running) continue;
            try {
                m.onOverlay(context, tickProgress);
                if (m instanceof HudModule hud) hud.draw(context, false);
            } catch (Exception e) {
                fail(m, e);
            }
        }
    }

    public void stopAll() {
        for (Module m : modules) {
            if (!m.running) continue;
            m.running = false;
            try {
                m.onDisable();
            } catch (Exception e) {
                VantaClient.LOG.error("Error while stopping {}", m.name, e);
            }
        }
    }

    /** A module that throws is switched off so it cannot take the game down every tick. */
    private void fail(Module m, Exception e) {
        VantaClient.LOG.error("{} failed and was disabled", m.name, e);
        m.enabled = false;
        VantaClient.CONFIG.markDirty();
    }
}
