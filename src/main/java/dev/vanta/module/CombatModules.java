package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.hud.HudModule;
import dev.vanta.hud.TextHud;
import dev.vanta.setting.BoolSetting;
import dev.vanta.setting.NumberSetting;
import dev.vanta.util.Actions;
import dev.vanta.util.Combat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sword and axe categories. */
final class CombatModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private CombatModules() {}

    static void register(ModuleManager m) {
        m.add(
            new TargetHud(),
            Huds.text("Attack Cooldown", "Weapon charge percentage", Category.SWORD, 0.5f, 0.62f, () -> {
                float charge = mc.player.getAttackCooldownProgress(0f);
                return charge >= 1f ? List.of() : List.of("Charge " + (int) (charge * 100) + "%");
            }),
            new ComboCounter(),
            new KillAura(),
            new AimAssist(),
            new AutoClicker(),
            Huds.text("Shield Status", "Your shield and whether your target is blocking", Category.AXE, 1f, 0.8f, () -> {
                List<String> out = new ArrayList<>();
                if (mc.player.isBlocking()) out.add("You: blocking");
                if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity t
                        && t.isBlocking()) out.add("Target: SHIELD UP");
                return out;
            }),
            Huds.text("Weapon Info", "Held weapon and durability", Category.AXE, 0f, 0.75f, () -> {
                var s = mc.player.getMainHandStack();
                if (s.isEmpty() || !s.isDamageable()) return List.of();
                return List.of(s.getName().getString(), "Durability " + (s.getMaxDamage() - s.getDamage()));
            })
        );
    }

    private static final class TargetHud extends HudModule {
        private LivingEntity target;
        private int memory;

        TargetHud() {
            super("Target HUD", "Health and distance of the player you aim at", Category.SWORD, 0.62f, 0.55f);
        }

        @Override
        public void onTick() {
            if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
                target = living;
                memory = 40;
            } else if (--memory <= 0 || (target != null && !target.isAlive())) {
                target = null;
            }
        }

        @Override protected void onDisable() { target = null; }
        @Override protected boolean hasContent() { return target != null; }
        @Override public int width() { return 130; }
        @Override public int height() { return 36; }

        @Override
        protected void content(DrawContext c, boolean preview) {
            String name = target == null ? "Target" : target.getName().getString();
            float health = target == null ? 20 : target.getHealth();
            float max = target == null ? 20 : target.getMaxHealth();
            double distance = target == null ? 3 : mc.player.distanceTo(target);
            c.drawTextWithShadow(mc.textRenderer, mc.textRenderer.trimToWidth(name, 118), 7, 5, textColor.get());
            c.drawTextWithShadow(mc.textRenderer,
                    String.format(Locale.ROOT, "%.1f HP   %.1fm", health, distance), 7, 16, textColor.get());
            c.fill(7, 28, 123, 31, 0xFF2A2D52);
            c.fillGradient(7, 28, 7 + (int) (116 * MathHelper.clamp(health / max, 0f, 1f)), 31, 0xFF8B5CF6, 0xFF2F7BFF);
        }
    }

    /** Counts your landed hits in a row; resets when you are hurt or after three seconds. */
    private static final class ComboCounter extends TextHud {
        private int combo, idle;
        private boolean attackWasDown;
        private LivingEntity pending;
        private int pendingTicks;

        ComboCounter() {
            super("Combo Counter", "Consecutive hits without being hit", Category.SWORD, 0.38f, 0.55f);
        }

        @Override
        protected List<String> lines() {
            boolean down = mc.options.attackKey.isPressed();
            if (down && !attackWasDown && mc.crosshairTarget instanceof EntityHitResult hit
                    && hit.getEntity() instanceof LivingEntity living && living.hurtTime == 0) {
                pending = living;
                pendingTicks = 10;
            }
            attackWasDown = down;
            // Count only once the server shows the target taking damage.
            if (pending != null && pending.hurtTime > 0) {
                combo++;
                idle = 0;
                pending = null;
            } else if (--pendingTicks <= 0) {
                pending = null;
            }
            if (mc.player.hurtTime > 0 || ++idle > 60) combo = 0;
            return combo > 0 ? List.of("Combo " + combo) : List.of();
        }
    }

    private static final class KillAura extends Module {
        private final NumberSetting range = num("Range", 3, 2, 3, 0.1);
        private final BoolSetting playersOnly = bool("Players only", false);

        KillAura() {
            super("KillAura", "Attacks nearby entities when your weapon is charged", Category.SWORD);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (mc.currentScreen != null || mc.player.getAttackCooldownProgress(0f) < 1f) return;
            LivingEntity target = Combat.nearest(range.get(), playersOnly.get());
            if (target != null && mc.player.canSee(target)) Actions.attack(target);
        }
    }

    private static final class AimAssist extends Module {
        private final NumberSetting strength = num("Strength", 4, 1, 15, 0.5);
        private final NumberSetting range = num("Range", 4.5, 2, 8, 0.5);

        AimAssist() {
            super("Aim Assist", "Turns you towards the nearest target while attacking", Category.SWORD);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (mc.currentScreen != null || !mc.options.attackKey.isPressed()) return;
            LivingEntity t = Combat.nearest(range.get(), false);
            if (t == null || !mc.player.canSee(t)) return;
            double dx = t.getX() - mc.player.getX();
            double dz = t.getZ() - mc.player.getZ();
            double dy = t.getEyeY() - mc.player.getEyeY();
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
            float max = strength.asFloat();
            mc.player.setYaw(mc.player.getYaw() + MathHelper.clamp(MathHelper.wrapDegrees(yaw - mc.player.getYaw()), -max, max));
            mc.player.setPitch(mc.player.getPitch() + MathHelper.clamp(pitch - mc.player.getPitch(), -max, max));
        }
    }

    private static final class AutoClicker extends Module {
        private final NumberSetting cps = num("Clicks per second", 8, 1, 20, 1);
        private double buildUp;

        AutoClicker() {
            super("Auto Clicker", "Repeats attacks while the attack button is held", Category.SWORD);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (mc.currentScreen != null || !mc.options.attackKey.isPressed()) {
                buildUp = 0;
                return;
            }
            buildUp += cps.get() / 20.0;
            if (buildUp < 1) return;
            buildUp -= 1;
            if (mc.crosshairTarget instanceof EntityHitResult hit) Actions.attack(hit.getEntity());
        }
    }
}
