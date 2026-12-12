package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.util.Projector;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import java.util.List;
import java.util.Locale;

final class MaceModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Category CAT = Category.MACE;

    private MaceModules() {}

    static void register(ModuleManager m) {
        m.add(
            Huds.text("Smash Damage", "Bonus mace damage for your current fall", CAT, 0.62f, 0.45f, () -> {
                double fall = mc.player.fallDistance;
                if (!mc.player.getMainHandStack().isOf(Items.MACE) || fall <= 1.5) return List.of();
                return List.of(String.format(Locale.ROOT, "Smash +%.1f", smashBonus(fall)));
            }),
            Huds.text("Fall Distance", "Blocks fallen so far", CAT, 0.38f, 0.45f, () -> {
                double fall = mc.player.fallDistance;
                return fall > 1 ? List.of(String.format(Locale.ROOT, "Fall %.1f", fall)) : List.of();
            }),
            Huds.text("Wind Charge HUD", "Wind charges you carry", CAT, 0f, 0.45f, () ->
                    List.of("Wind charges: " + mc.player.getInventory().count(Items.WIND_CHARGE))),
            new LandingPrediction()
        );
    }

    /** Vanilla mace fall bonus, without Density. */
    static double smashBonus(double fall) {
        if (fall <= 3) return 4 * fall;
        if (fall <= 8) return 12 + 2 * (fall - 3);
        return 22 + (fall - 8);
    }

    /** Predicts the block you will land on by stepping vanilla-style gravity and drag. */
    private static final class LandingPrediction extends Module {
        LandingPrediction() {
            super("Landing Prediction", "Marks where you are likely to land", CAT);
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            if (mc.player.isOnGround() || mc.player.fallDistance < 2) return;
            Vec3d pos = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            Vec3d velocity = mc.player.getVelocity();
            for (int i = 0; i < 100; i++) {
                Vec3d next = pos.add(velocity);
                BlockHitResult hit = mc.world.raycast(new RaycastContext(pos, next,
                        RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, mc.player));
                if (hit.getType() != HitResult.Type.MISS) {
                    Vec3d p = hit.getPos();
                    Projector.box(c, new Box(p.x - 0.4, p.y, p.z - 0.4, p.x + 0.4, p.y + 0.05, p.z + 0.4), 0xFF2F7BFF);
                    return;
                }
                pos = next;
                velocity = new Vec3d(velocity.x * 0.91, (velocity.y - 0.08) * 0.98, velocity.z * 0.91);
            }
        }
    }
}
