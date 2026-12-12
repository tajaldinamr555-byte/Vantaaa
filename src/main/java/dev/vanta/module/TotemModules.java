package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.core.Module;
import dev.vanta.core.ModuleManager;
import dev.vanta.setting.NumberSetting;
import dev.vanta.util.Combat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import java.util.ArrayList;
import java.util.List;

final class TotemModules {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Category CAT = Category.TOTEM;

    private TotemModules() {}

    static void register(ModuleManager m) {
        m.add(
            Huds.text("Totem Status", "Totem count and off-hand state", CAT, 0.5f, 0.82f, () -> {
                int count = mc.player.getInventory().count(Items.TOTEM_OF_UNDYING);
                boolean held = mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
                return List.of("Totems: " + count + (held ? "  (off-hand)" : "  (off-hand EMPTY)"));
            }),
            Huds.text("Totem Pop Counter", "Pops seen since you joined", CAT, 1f, 0.65f, () -> {
                List<String> out = new ArrayList<>();
                for (PlayerEntity p : mc.world.getPlayers()) {
                    int pops = Combat.pops(p);
                    if (pops > 0) out.add(p.getName().getString() + ": " + pops);
                }
                return out;
            }),
            new DurabilityWarning(),
            new AutoTotem()
        );
    }

    private static final class DurabilityWarning extends dev.vanta.hud.TextHud {
        private final NumberSetting threshold = num("Warn below %", 20, 5, 60, 5);

        DurabilityWarning() {
            super("Durability Warning", "Warns when armour is close to breaking", CAT, 0.5f, 0.2f);
        }

        @Override
        protected List<String> lines() {
            List<String> out = new ArrayList<>();
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = mc.player.getEquippedStack(slot);
                if (s.isEmpty() || !s.isDamageable()) continue;
                int percent = 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage();
                if (percent <= threshold.get()) out.add(s.getName().getString() + " " + percent + "%");
            }
            return out;
        }
    }

    private static final class AutoTotem extends Module {
        private final NumberSetting delay = num("Delay (ticks)", 2, 0, 20, 1);
        private int wait;

        AutoTotem() {
            super("Auto Totem", "Refills your off-hand with a totem", CAT);
            testOnly = true;
        }

        @Override
        public void onTick() {
            if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
                wait = delay.asInt();
                return;
            }
            // Only act on the player's own inventory, never while a container is open.
            if (mc.currentScreen != null || mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
            if (wait-- > 0) return;
            for (int i = 0; i < 36; i++) {
                if (!mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
                int slot = i < 9 ? i + 36 : i;
                // Button 40 swaps the slot with the off-hand.
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, 40,
                        SlotActionType.SWAP, mc.player);
                wait = delay.asInt();
                return;
            }
        }
    }
}
