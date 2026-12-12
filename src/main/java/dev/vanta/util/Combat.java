package dev.vanta.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Combat {
    public static final float CRYSTAL_POWER = 6f;
    public static final float ANCHOR_POWER = 5f;

    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Map<UUID, Integer> pops = new HashMap<>();

    private Combat() {}

    public static void recordPop(Entity e) { pops.merge(e.getUuid(), 1, Integer::sum); }
    public static int pops(Entity e) { return pops.getOrDefault(e.getUuid(), 0); }
    public static void reset() { pops.clear(); }

    /**
     * Estimated explosion damage: distance, block cover, armour and toughness.
     * Enchantments, Resistance and difficulty scaling are not included.
     */
    public static float explosionDamage(LivingEntity target, Vec3d source, float power) {
        double range = power * 2.0;
        double distance = Math.sqrt(target.squaredDistanceTo(source)) / range;
        if (distance > 1) return 0;
        double impact = (1 - distance) * exposure(target, source);
        float raw = (float) ((impact * impact + impact) / 2 * 7 * range + 1);
        float armor = target.getArmor();
        float toughness = (float) target.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
        float effective = Math.max(armor / 5f, armor - raw / (2f + toughness / 4f));
        return raw * (1f - Math.min(20f, effective) / 25f);
    }

    /** Fraction of sample points on the target with a clear line to the explosion. */
    private static double exposure(Entity target, Vec3d source) {
        Box b = target.getBoundingBox();
        BlockPos sourceBlock = BlockPos.ofFloored(source);
        int clear = 0, total = 0;
        for (int x = 0; x <= 2; x++) for (int y = 0; y <= 3; y++) for (int z = 0; z <= 2; z++) {
            Vec3d point = new Vec3d(b.minX + (b.maxX - b.minX) * x / 2.0,
                    b.minY + (b.maxY - b.minY) * y / 3.0,
                    b.minZ + (b.maxZ - b.minZ) * z / 2.0);
            BlockHitResult hit = mc.world.raycast(new RaycastContext(point, source,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, target));
            total++;
            if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(sourceBlock)) clear++;
        }
        return (double) clear / total;
    }

    public static double reachSq(Entity e) {
        Vec3d eye = mc.player.getEyePos();
        Box b = e.getBoundingBox();
        double x = Math.max(b.minX, Math.min(eye.x, b.maxX));
        double y = Math.max(b.minY, Math.min(eye.y, b.maxY));
        double z = Math.max(b.minZ, Math.min(eye.z, b.maxZ));
        return eye.squaredDistanceTo(x, y, z);
    }

    /** Closest living entity within range; players only when playersOnly is set. */
    public static LivingEntity nearest(double range, boolean playersOnly) {
        LivingEntity best = null;
        double bestSq = range * range;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity living) || !living.isAlive()) continue;
            if (playersOnly && !(e instanceof PlayerEntity)) continue;
            double d = reachSq(e);
            if (d <= bestSq) {
                bestSq = d;
                best = living;
            }
        }
        return best;
    }
}
