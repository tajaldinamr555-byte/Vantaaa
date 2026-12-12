package dev.vanta.core;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

public enum Category {
    CRYSTAL("Crystal PvP", Items.END_CRYSTAL),
    ANCHOR("Anchor PvP", Items.RESPAWN_ANCHOR),
    TOTEM("Totem PvP", Items.TOTEM_OF_UNDYING),
    SWORD("Sword PvP", Items.NETHERITE_SWORD),
    AXE("Axe PvP", Items.NETHERITE_AXE),
    MACE("Mace PvP", Items.MACE),
    MOVEMENT("Movement", Items.FEATHER),
    PLAYER_ESP("Player ESP", Items.PLAYER_HEAD),
    WORLD_ESP("World ESP", Items.CHEST),
    EXPLORATION("Exploration", Items.COMPASS),
    INVENTORY("Inventory", Items.BUNDLE),
    RENDER("Render", Items.SPYGLASS);

    public final String title;
    public final Item icon;

    Category(String title, Item icon) {
        this.title = title;
        this.icon = icon;
    }
}
