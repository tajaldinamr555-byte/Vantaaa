package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.setting.NumberSetting;
import dev.vanta.util.Actions;
import dev.vanta.util.Combat;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.util.List;
import java.util.Locale;

final class AnchorModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Category CAT = Category.ANCHOR;

    private AnchorModules() {}

    static void register(ModuleManager m) {
        m.add(
            Huds.text("Anchor HUD", "Charge and damage of the anchor you look at", CAT, 1f, 0.5f, () -> {
                BlockPos pos = lookedAtAnchor();
                if (pos == null) return List.of();
                int charges = mc.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES);
                float self = Combat.explosionDamage(mc.player, Vec3d.ofCenter(pos), Combat.ANCHOR_POWER);
                return List.of("Anchor charge " + charges + "/4",
                        String.format(Locale.ROOT, "Self ~%.1f", self));
            }),
            Huds.text("Anchor Supplies", "Anchors and glowstone you carry", CAT, 0f, 0.65f, () ->
                    List.of("Anchors: " + mc.player.getInventory().count(Items.RESPAWN_ANCHOR),
                            "Glowstone: " + mc.player.getInventory().count(Items.GLOWSTONE))),
            new AnchorMacro()
        );
    }

    private static BlockPos lookedAtAnchor() {
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        return mc.world.getBlockState(hit.getBlockPos()).isOf(Blocks.RESPAWN_ANCHOR) ? hit.getBlockPos() : null;
    }

    private static final class AnchorMacro extends Module {
        private final NumberSetting delay = num("Delay (ticks)", 4, 1, 20, 1);
        private int wait;

        AnchorMacro() {
            super("Anchor Macro", "Hold use on an anchor to charge and detonate it", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (wait-- > 0 || mc.currentScreen != null || !mc.options.useKey.isPressed()) return;
            BlockPos pos = lookedAtAnchor();
            if (pos == null) return;
            // Anchors only explode outside the Nether.
            if (mc.world.getRegistryKey() == net.minecraft.world.World.NETHER) return;
            if (mc.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES) == 0) {
                if (!Actions.select(Items.GLOWSTONE)) return;
            } else if (mc.player.getMainHandStack().isOf(Items.GLOWSTONE)) {
                if (!Actions.select(Items.RESPAWN_ANCHOR) && !Actions.select(Items.TOTEM_OF_UNDYING)) return;
            }
            Actions.use(pos, Direction.UP);
            wait = delay.asInt();
        }
    }
}
