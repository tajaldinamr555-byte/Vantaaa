package dev.vanta.core;

import dev.vanta.setting.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class for every feature. "enabled" is what the user chose; "running" is
 * whether it is actually active (in a world, and allowed there).
 */
public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<>();

    /** Single-player only: never runs on a server or a LAN-published world. */
    public boolean testOnly;
    /** Active only while the keybind is held, instead of toggling. */
    public boolean holdKey;

    public boolean enabled;
    public int key = -1;
    boolean running;
    boolean keyWasDown;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    public boolean isRunning() { return running; }
    public boolean isAllowed() { return !testOnly || mc.isInSingleplayer(); }

    protected BoolSetting bool(String n, boolean def) { return add(new BoolSetting(n, def)); }
    protected NumberSetting num(String n, double def, double min, double max, double step) {
        return add(new NumberSetting(n, def, min, max, step));
    }
    protected ModeSetting mode(String n, String... options) { return add(new ModeSetting(n, options)); }
    protected ColorSetting color(String n, int def) { return add(new ColorSetting(n, def)); }

    private <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    public void reset() {
        enabled = false;
        key = -1;
        settings.forEach(Setting::reset);
    }

    protected void onEnable() {}
    protected void onDisable() {}
    /** Called each client tick while running. Player, world and interaction manager are non-null. */
    public void onTick() {}
    /** Draws world-space overlays (projected to the screen) while running. */
    public void onOverlay(DrawContext context, float tickProgress) {}
}
