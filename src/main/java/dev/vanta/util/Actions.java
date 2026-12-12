package dev.vanta.util;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Ordinary player actions, used by the single-player testing modules. */
public final class Actions {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private Actions() {}

    public static int hotbarSlot(Item item) {
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getStack(i).isOf(item)) return i;
        return -1;
    }

    public static boolean select(Item item) {
        int slot = hotbarSlot(item);
        if (slot < 0) return false;
        mc.player.getInventory().setSelectedSlot(slot);
        return true;
    }

    public static void attack(Entity e) {
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    public static void use(BlockPos pos, Direction side) {
        Vec3d point = Vec3d.ofCenter(pos).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(point, side, pos, false));
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    public static boolean inBlockReach(BlockPos pos) {
        return mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos)) <= 4.5 * 4.5;
    }

    public static boolean canPlaceCrystal(BlockPos base) {
        var state = mc.world.getBlockState(base);
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return false;
        BlockPos up = base.up();
        if (!mc.world.getBlockState(up).isAir()) return false;
        Box space = new Box(up.getX(), up.getY(), up.getZ(), up.getX() + 1, up.getY() + 2, up.getZ() + 1);
        return mc.world.getOtherEntities(null, space).isEmpty();
    }
}
