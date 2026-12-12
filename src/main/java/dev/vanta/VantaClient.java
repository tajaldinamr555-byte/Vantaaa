package dev.vanta;

import dev.vanta.core.ConfigManager;
import dev.vanta.core.ModuleManager;
import dev.vanta.gui.ClickGui;
import dev.vanta.util.Combat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VantaClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Vanta");
    public static final ModuleManager MODULES = new ModuleManager();
    public static final ConfigManager CONFIG = new ConfigManager(MODULES);

    private boolean guiKeyWasDown;

    @Override
    public void onInitializeClient() {
        MODULES.registerAll();
        CONFIG.load();

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.of("vanta", "hud"),
                (context, tickCounter) -> MODULES.renderHud(context, tickCounter.getTickProgress(false)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            MODULES.stopAll();
            Combat.reset();
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CONFIG.save());
    }

    private void tick(MinecraftClient mc) {
        boolean down = isKeyDown(CONFIG.guiKey);
        if (down && !guiKeyWasDown && mc.currentScreen == null) mc.setScreen(new ClickGui());
        guiKeyWasDown = down;

        MODULES.tick(mc);
        CONFIG.tick();
    }

    public static boolean isKeyDown(int key) {
        if (key < 0) return false;
        long window = MinecraftClient.getInstance().getWindow().getHandle();
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }
}
