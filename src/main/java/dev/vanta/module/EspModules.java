package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.setting.BoolSetting;
import dev.vanta.setting.ColorSetting;
import dev.vanta.setting.NumberSetting;
import dev.vanta.util.Projector;
import net.minecraft.block.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** All through-wall overlays. Every module here is single-player only. */
final class EspModules {
    private EspModules() {}

    static void register(ModuleManager m) {
        m.add(
            new PlayerEsp(),
            new EntityEsp(),
            new BlockEsp("Storage ESP", "Chests, barrels, shulkers and ender chests", Category.WORLD_ESP, 0xFFB454,
                    s -> s.getBlock() instanceof ChestBlock || s.getBlock() instanceof ShulkerBoxBlock
                            || s.isOf(Blocks.BARREL) || s.isOf(Blocks.ENDER_CHEST)),
            new BlockEsp("Ore ESP", "Ores and ancient debris", Category.WORLD_ESP, 0x4DFFD2,
                    s -> Registries.BLOCK.getId(s.getBlock()).getPath().endsWith("_ore") || s.isOf(Blocks.ANCIENT_DEBRIS)),
            new BlockEsp("Obsidian ESP", "Highlights obsidian", Category.WORLD_ESP, 0x8B5CF6,
                    s -> s.isOf(Blocks.OBSIDIAN)),
            new BlockEsp("Bed and Portal ESP", "Beds and portal blocks", Category.WORLD_ESP, 0xFF5CA8,
                    s -> s.getBlock() instanceof BedBlock || s.isOf(Blocks.NETHER_PORTAL) || s.isOf(Blocks.END_PORTAL)),
            new BlockEsp("Piston ESP", "Pistons and sticky pistons", Category.WORLD_ESP, 0xC8E05C,
                    s -> s.isOf(Blocks.PISTON) || s.isOf(Blocks.STICKY_PISTON)),
            new HoleEsp()
        );
    }

    private static final class PlayerEsp extends Module {
        private final ColorSetting tint = color("Colour", 0x8B5CF6);
        private final BoolSetting boxes = bool("Boxes", true);
        private final BoolSetting tracers = bool("Tracers", false);
        private final BoolSetting labels = bool("Name, health, distance", true);

        PlayerEsp() {
            super("Player ESP", "Boxes, tracers and labels for players", Category.PLAYER_ESP);
            testOnly = true;
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                Vec3d pos = p.getLerpedPos(tick);
                Box box = p.getBoundingBox().offset(pos.x - p.getX(), pos.y - p.getY(), pos.z - p.getZ());
                if (boxes.get()) Projector.box(c, box, tint.get());
                if (tracers.get()) Projector.tracer(c, box.getCenter(), tint.get());
                if (!labels.get()) continue;
                float[] at = Projector.project(c, new Vec3d(pos.x, box.maxY + 0.3, pos.z));
                if (at == null) continue;
                String text = String.format(Locale.ROOT, "%s  %.0f HP  %.0fm", p.getName().getString(),
                        p.getHealth() + p.getAbsorptionAmount(), mc.player.distanceTo(p));
                c.drawCenteredTextWithShadow(mc.textRenderer, text, (int) at[0], (int) at[1] - 8, 0xFFEDEAF7);
            }
        }
    }

    private static final class EntityEsp extends Module {
        private final BoolSetting hostile = bool("Hostile mobs", true);
        private final BoolSetting items = bool("Dropped items", true);
        private final NumberSetting range = num("Range", 48, 8, 128, 8);

        EntityEsp() {
            super("Entity ESP", "Boxes for mobs and dropped items", Category.PLAYER_ESP);
            testOnly = true;
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            double max = range.get() * range.get();
            for (Entity e : mc.world.getEntities()) {
                if (mc.player.squaredDistanceTo(e) > max) continue;
                if (hostile.get() && e instanceof Monster) Projector.box(c, e.getBoundingBox(), 0xFFFF4D6A);
                else if (items.get() && e instanceof ItemEntity) Projector.box(c, e.getBoundingBox(), 0xFF2F7BFF);
            }
        }
    }

    /** Scans nearby blocks a slice at a time so no single tick does all the work. */
    private static class BlockEsp extends Module {
        private final ColorSetting tint;
        private final NumberSetting radius = num("Radius", 24, 8, 48, 4);
        private final BoolSetting tracers = bool("Tracers", false);
        private final Predicate<BlockState> wanted;
        private List<BlockPos> found = List.of();
        private List<BlockPos> building = new ArrayList<>();
        private BlockPos center;
        private Object world;
        private int slice;

        BlockEsp(String name, String description, Category category, int defaultColor, Predicate<BlockState> wanted) {
            super(name, description, category);
            testOnly = true;
            this.wanted = wanted;
            this.tint = color("Colour", defaultColor);
        }

        @Override
        protected void onDisable() {
            found = List.of();
            building = new ArrayList<>();
            center = null;
        }

        @Override
        public void onTick() {
            if (world != mc.world) {
                onDisable();
                world = mc.world;
            }
            int r = radius.asInt();
            if (center == null || slice > r) {
                if (center != null) found = building;
                building = new ArrayList<>();
                center = mc.player.getBlockPos();
                slice = -r;
            }
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int n = 0; n < 3 && slice <= r; n++, slice++) {
                for (int y = -r; y <= r; y++) {
                    for (int z = -r; z <= r; z++) {
                        pos.set(center.getX() + slice, center.getY() + y, center.getZ() + z);
                        if (building.size() < 512 && wanted.test(mc.world.getBlockState(pos))) building.add(pos.toImmutable());
                    }
                }
            }
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            for (BlockPos pos : found) {
                Projector.box(c, new Box(pos), tint.get());
                if (tracers.get()) Projector.tracer(c, Vec3d.ofCenter(pos), tint.get());
            }
        }
    }

    private static final class HoleEsp extends Module {
        private final NumberSetting radius = num("Radius", 8, 4, 16, 1);
        private final List<BlockPos> holes = new ArrayList<>();
        private int wait;

        HoleEsp() {
            super("Hole ESP", "Marks blast-resistant holes", Category.WORLD_ESP);
            testOnly = true;
        }

        private boolean solid(BlockPos p) {
            BlockState s = mc.world.getBlockState(p);
            return s.isOf(Blocks.BEDROCK) || s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.CRYING_OBSIDIAN);
        }

        @Override protected void onDisable() { holes.clear(); }

        @Override
        public void onTick() {
            if (wait-- > 0) return;
            wait = 10;
            holes.clear();
            int r = radius.asInt();
            for (BlockPos p : BlockPos.iterateOutwards(mc.player.getBlockPos(), r, 4, r)) {
                if (mc.world.getBlockState(p).isAir() && mc.world.getBlockState(p.up()).isAir()
                        && solid(p.down()) && solid(p.north()) && solid(p.south())
                        && solid(p.east()) && solid(p.west())) {
                    holes.add(p.toImmutable());
                }
            }
        }

        @Override
        public void onOverlay(DrawContext c, float tick) {
            for (BlockPos p : holes) {
                Projector.box(c, new Box(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 0.1, p.getZ() + 1), 0xFF4DFF9A);
            }
        }
    }
}
