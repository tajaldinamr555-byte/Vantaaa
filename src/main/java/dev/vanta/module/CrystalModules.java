package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.setting.ColorSetting;
import dev.vanta.setting.NumberSetting;
import dev.vanta.util.Actions;
import dev.vanta.util.Combat;
import dev.vanta.util.Projector;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class CrystalModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Category CAT = Category.CRYSTAL;

    private CrystalModules() {}

    static void register(ModuleManager m) {
        m.add(
            Huds.text("Crystal Damage", "Estimated damage from the nearest crystal", CAT, 1f, 0.35f, () -> {
                EndCrystalEntity crystal = nearestCrystal();
                if (crystal == null) return List.of();
                Vec3d at = new Vec3d(crystal.getX(), crystal.getY(), crystal.getZ());
                List<String> out = new ArrayList<>();
                out.add(String.format(Locale.ROOT, "Crystal %.1fm", Math.sqrt(mc.player.squaredDistanceTo(at))));
                out.add(String.format(Locale.ROOT, "Self ~%.1f", Combat.explosionDamage(mc.player, at, Combat.CRYSTAL_POWER)));
                LivingEntity target = Combat.nearest(10, true);
                if (target != null) {
                    out.add(String.format(Locale.ROOT, "%s ~%.1f", target.getName().getString(),
                            Combat.explosionDamage(target, at, Combat.CRYSTAL_POWER)));
                }
                return out;
            }),
            Huds.text("Crystal Counter", "Crystals and obsidian you carry", CAT, 0f, 0.55f, () ->
                    List.of("Crystals: " + mc.player.getInventory().count(Items.END_CRYSTAL),
                            "Obsidian: " + mc.player.getInventory().count(Items.OBSIDIAN))),
            new CrystalVisualizer(),
            new PlacementPreview(),
            new CrystalMacro(),
            new CrystalAura(),
            new AutoSurround()
        );
    }

    private static EndCrystalEntity nearestCrystal() {
        EndCrystalEntity best = null;
        double bestSq = 144;
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof EndCrystalEntity c && mc.player.squaredDistanceTo(e) < bestSq) {
                bestSq = mc.player.squaredDistanceTo(e);
                best = c;
            }
        }
        return best;
    }

    private static final class CrystalVisualizer extends Module {
        private final ColorSetting tint = color("Colour", 0xC86BFF);

        CrystalVisualizer() {
            super("Crystal Visualizer", "Outlines crystals you can see", CAT);
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            for (Entity e : mc.world.getEntities()) {
                // Line-of-sight only, so this is not a wall-hack on servers.
                if (e instanceof EndCrystalEntity && mc.player.canSee(e)) Projector.box(c, e.getBoundingBox(), tint.get());
            }
        }
    }

    private static final class PlacementPreview extends Module {
        PlacementPreview() {
            super("Crystal Placement Preview", "Shows if a crystal fits on the block you look at", CAT);
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
            if (!mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) return;
            BlockPos base = hit.getBlockPos();
            Projector.box(c, new Box(base.up()), Actions.canPlaceCrystal(base) ? 0xFF4DFF9A : 0xFFFF4D6A);
        }
    }

    private static final class CrystalMacro extends Module {
        private final NumberSetting delay = num("Delay (ticks)", 4, 1, 20, 1);
        private int wait;

        CrystalMacro() {
            super("Crystal Macro", "Hold use on obsidian to place and break crystals", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (wait-- > 0 || mc.currentScreen != null || !mc.options.useKey.isPressed()) return;
            if (!mc.player.getMainHandStack().isOf(Items.END_CRYSTAL)) return;
            if (mc.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit
                    && hit.getEntity() instanceof EndCrystalEntity crystal) {
                Actions.attack(crystal);
                wait = delay.asInt();
            } else if (mc.crosshairTarget instanceof BlockHitResult hit && Actions.canPlaceCrystal(hit.getBlockPos())) {
                Actions.use(hit.getBlockPos(), Direction.UP);
                wait = delay.asInt();
            }
        }
    }

    private static final class CrystalAura extends Module {
        private final NumberSetting range = num("Target range", 8, 3, 12, 0.5);
        private final NumberSetting minDamage = num("Min target damage", 4, 1, 20, 0.5);
        private final NumberSetting maxSelf = num("Max self damage", 8, 1, 20, 0.5);
        private final NumberSetting delay = num("Delay (ticks)", 6, 2, 20, 1);
        private int wait;

        CrystalAura() {
            super("Crystal Aura", "Places and breaks crystals near a test target", CAT);
            testOnly = true;
        }

        private boolean worthIt(Vec3d at, LivingEntity target) {
            float self = Combat.explosionDamage(mc.player, at, Combat.CRYSTAL_POWER);
            return self <= maxSelf.get() && self < mc.player.getHealth() + mc.player.getAbsorptionAmount()
                    && Combat.explosionDamage(target, at, Combat.CRYSTAL_POWER) >= minDamage.get();
        }

        @Override
        public void onTick() {
            if (wait-- > 0 || mc.currentScreen != null) return;
            LivingEntity target = Combat.nearest(range.get(), false);
            if (target == null) return;
            for (Entity e : mc.world.getEntities()) {
                if (e instanceof EndCrystalEntity && Combat.reachSq(e) <= 9
                        && worthIt(new Vec3d(e.getX(), e.getY(), e.getZ()), target)) {
                    Actions.attack(e);
                    wait = delay.asInt();
                    return;
                }
            }
            if (Actions.hotbarSlot(Items.END_CRYSTAL) < 0) return;
            BlockPos best = null;
            float bestDamage = 0;
            for (BlockPos pos : BlockPos.iterateOutwards(target.getBlockPos().down(), 3, 2, 3)) {
                if (!Actions.inBlockReach(pos) || !Actions.canPlaceCrystal(pos)) continue;
                Vec3d at = new Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
                if (!worthIt(at, target)) continue;
                float damage = Combat.explosionDamage(target, at, Combat.CRYSTAL_POWER);
                if (damage > bestDamage) {
                    bestDamage = damage;
                    best = pos.toImmutable();
                }
            }
            if (best != null && Actions.select(Items.END_CRYSTAL)) {
                Actions.use(best, Direction.UP);
                wait = delay.asInt();
            }
        }
    }

    private static final class AutoSurround extends Module {
        AutoSurround() {
            super("Auto Surround", "Places obsidian around your feet", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (mc.currentScreen != null || !mc.player.isOnGround()) return;
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos pos = mc.player.getBlockPos().offset(d);
                if (!mc.world.getBlockState(pos).isReplaceable()) continue;
                BlockPos support = pos.down();
                var below = mc.world.getBlockState(support);
                if (below.isReplaceable() || below.isOf(Blocks.AIR) || !Actions.select(Items.OBSIDIAN)) continue;
                Actions.use(support, Direction.UP);
                return; // one block per tick
            }
        }
    }
}
