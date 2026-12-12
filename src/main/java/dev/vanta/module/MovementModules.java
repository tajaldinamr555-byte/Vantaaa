package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
import java.util.List;
import java.util.Locale;

final class MovementModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Category CAT = Category.MOVEMENT;

    private MovementModules() {}

    static void register(ModuleManager m) {
        m.add(
            new Sprint(),
            Huds.text("Speed Meter", "Horizontal speed in blocks per second", CAT, 0f, 0.35f, () -> {
                Vec3d v = mc.player.getVelocity();
                return List.of(String.format(Locale.ROOT, "%.1f b/s", Math.hypot(v.x, v.z) * 20));
            }),
            new Fly(), new Speed(), new NoFall(), new Step(), new Spider()
        );
    }

    private static final class Sprint extends Module {
        Sprint() { super("Sprint", "Sprints whenever you walk forward", CAT); }

        @Override
        public void onTick() {
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && !mc.player.horizontalCollision
                    && !mc.player.isUsingItem() && mc.player.getHungerManager().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    }

    private static final class Fly extends Module {
        private final NumberSetting speed = num("Speed", 1, 0.2, 3, 0.1);

        Fly() {
            super("Fly", "Creative-style flight", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            double s = speed.get() * 0.5;
            double yaw = Math.toRadians(mc.player.getYaw());
            double forward = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
            double side = (mc.options.leftKey.isPressed() ? 1 : 0) - (mc.options.rightKey.isPressed() ? 1 : 0);
            double up = (mc.options.jumpKey.isPressed() ? 1 : 0) - (mc.options.sneakKey.isPressed() ? 1 : 0);
            mc.player.setVelocity((-Math.sin(yaw) * forward + Math.cos(yaw) * side) * s, up * s,
                    (Math.cos(yaw) * forward + Math.sin(yaw) * side) * s);
            mc.player.fallDistance = 0;
            mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
        }
    }

    private static final class Speed extends Module {
        private final NumberSetting multiplier = num("Multiplier", 1.3, 1, 2.5, 0.1);

        Speed() {
            super("Speed", "Faster ground movement", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (!mc.player.isOnGround()) return;
            Vec3d v = mc.player.getVelocity();
            double length = Math.hypot(v.x, v.z);
            if (length < 0.02) return;
            double target = Math.min(length * multiplier.get(), 0.29 * multiplier.get());
            mc.player.setVelocity(v.x / length * target, v.y, v.z / length * target);
        }
    }

    private static final class NoFall extends Module {
        NoFall() {
            super("No Fall", "Cancels fall damage", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (mc.player.fallDistance > 2.5 && !mc.player.isGliding()) {
                mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, false));
            }
        }
    }

    private static final class Step extends Module {
        private final NumberSetting height = num("Height", 1, 0.6, 2.5, 0.1);
        private double previous = 0.6;

        Step() {
            super("Step", "Walk up full blocks", CAT);
            testOnly = true;
        }

        private EntityAttributeInstance attribute() {
            return mc.player == null ? null : mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        }

        @Override
        protected void onEnable() {
            var a = attribute();
            if (a != null) previous = a.getBaseValue();
        }

        @Override
        public void onTick() {
            var a = attribute();
            if (a != null) a.setBaseValue(height.get());
        }

        @Override
        protected void onDisable() {
            var a = attribute();
            if (a != null) a.setBaseValue(previous);
        }
    }

    private static final class Spider extends Module {
        Spider() {
            super("Spider", "Climb walls you walk into", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (!mc.player.horizontalCollision) return;
            Vec3d v = mc.player.getVelocity();
            mc.player.setVelocity(v.x, 0.2, v.z);
            mc.player.fallDistance = 0;
        }
    }
}
