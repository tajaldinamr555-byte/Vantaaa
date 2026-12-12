package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.ModuleManager;
import dev.vanta.hud.HudModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Exploration and inventory panels. */
final class InfoModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    private InfoModules() {}

    static void register(ModuleManager m) {
        Category explore = Category.EXPLORATION;
        m.add(
            Huds.text("Coordinates", "Position and facing", explore, 0f, 1f, () -> {
                BlockPos p = mc.player.getBlockPos();
                return List.of("XYZ " + p.getX() + " " + p.getY() + " " + p.getZ(),
                        "Facing " + mc.player.getHorizontalFacing().asString());
            }),
            Huds.text("World Info", "Biome, dimension and light level", explore, 0f, 0.85f, () -> {
                BlockPos p = mc.player.getBlockPos();
                String biome = mc.world.getBiome(p).getKey().map(k -> k.getValue().getPath()).orElse("unknown");
                return List.of("Biome " + biome,
                        "Dimension " + mc.world.getRegistryKey().getValue().getPath(),
                        "Light " + mc.world.getLightLevel(LightType.BLOCK, p) + " block, "
                                + mc.world.getLightLevel(LightType.SKY, p) + " sky");
            }),
            Huds.text("Block Info", "Name of the block you look at", explore, 0.5f, 0.1f, () -> {
                if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                    return List.of();
                }
                var block = mc.world.getBlockState(hit.getBlockPos()).getBlock();
                return List.of(block.getName().getString(), Registries.BLOCK.getId(block).toString());
            }),
            new ArmorHud(),
            new InventoryHud(),
            Huds.text("Potion HUD", "Active effects and time left", Category.INVENTORY, 1f, 0f, () -> {
                List<String> out = new ArrayList<>();
                for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                    int seconds = e.getDuration() / 20;
                    String time = e.isInfinite() ? "--:--" : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
                    out.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  " + time);
                }
                return out;
            }),
            Huds.text("Item Count", "How many of the held item you carry", Category.INVENTORY, 0.62f, 0.92f, () -> {
                ItemStack s = mc.player.getMainHandStack();
                return s.isEmpty() ? List.of()
                        : List.of(s.getName().getString() + " x" + mc.player.getInventory().count(s.getItem()));
            })
        );
    }

    private static final class ArmorHud extends HudModule {
        private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET};

        ArmorHud() { super("Armor HUD", "Worn armour and durability", Category.INVENTORY, 1f, 1f); }

        @Override public int width() { return 88; }
        @Override public int height() { return 30; }

        @Override
        protected void content(DrawContext c, boolean preview) {
            ItemStack[] sample = {new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE),
                    new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS)};
            for (int i = 0; i < 4; i++) {
                ItemStack s = mc.player.getEquippedStack(SLOTS[i]);
                if (s.isEmpty() && preview) s = sample[i];
                if (s.isEmpty()) continue;
                int x = 5 + i * 20;
                c.drawItem(s, x, 3);
                if (s.isDamageable()) {
                    String percent = 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage() + "";
                    c.drawCenteredTextWithShadow(mc.textRenderer, percent, x + 8, 20, textColor.get());
                }
            }
        }
    }

    private static final class InventoryHud extends HudModule {
        InventoryHud() { super("Inventory HUD", "Your three inventory rows", Category.INVENTORY, 1f, 0.15f); }

        @Override public int width() { return 168; }
        @Override public int height() { return 60; }

        @Override
        protected void content(DrawContext c, boolean preview) {
            for (int i = 0; i < 27; i++) {
                ItemStack s = mc.player.getInventory().getStack(i + 9);
                int x = 4 + (i % 9) * 18, y = 4 + (i / 9) * 18;
                c.drawItem(s, x, y);
                c.drawStackOverlay(mc.textRenderer, s, x, y);
            }
        }
    }
}
