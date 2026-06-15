package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class SellGui {

    private static final Material[] COMMON_MATERIALS = {
            Material.DIAMOND,
            Material.EMERALD,
            Material.GOLD_INGOT,
            Material.IRON_INGOT,
            Material.COAL
    };

    private SellGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player player) {
        SellState state = plugin.getAuctionManager().getSellState(player);
        if (state == null) {
            player.sendMessage(plugin.msg("&cYou are not currently creating a listing."));
            return;
        }

        Inventory inventory = Bukkit.createInventory(new GuiHolders.SellHolder(), 36, "§8§lAH: Create Listing");

        NamespacedKey actionKey = new NamespacedKey(plugin, "sell_action");

        // Fill all slots initially with glass pane fillers
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, InventoryUtils.getFillerItem());
        }

        // Preview item (slot 13)
        if (state.getItemToSell() == null) {
            ItemStack emptyPreview = new ItemStack(Material.RED_STAINED_GLASS_PANE);
            ItemMeta meta = emptyPreview.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§c§lNo Item Selected");
                List<String> lore = new ArrayList<>();
                lore.add("§8§m---------------------------------");
                lore.add("§7Click any item in your inventory");
                lore.add("§7below to set it for sale.");
                lore.add("§8§m---------------------------------");
                meta.setLore(lore);
                emptyPreview.setItemMeta(meta);
            }
            inventory.setItem(13, emptyPreview);
        } else {
            ItemStack previewItem = state.getItemToSell().clone();
            ItemMeta previewMeta = previewItem.getItemMeta();
            if (previewMeta != null) {
                List<String> previewLore = previewMeta.hasLore() ? previewMeta.getLore() : new ArrayList<>();
                previewLore.add("§8§m---------------------------------");
                previewLore.add("§e§lItem Selected");
                previewLore.add("§7This is the item you are listing.");
                previewLore.add("");
                previewLore.add("§c▸ Click to return item to inventory");
                previewLore.add("§8§m---------------------------------");
                previewMeta.setLore(previewLore);
                previewMeta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "remove_preview");
                previewItem.setItemMeta(previewMeta);
            }
            inventory.setItem(13, previewItem);
        }

        // Adjustments
        inventory.setItem(20, createActionButton(plugin, actionKey, "minus_10", Material.RED_DYE, "§c§lDecrease Price -10"));
        inventory.setItem(21, createActionButton(plugin, actionKey, "minus_1", Material.RED_DYE, "§c§lDecrease Price -1"));

        // Price display and cycle button
        inventory.setItem(22, createPriceDisplayButton(plugin, actionKey, state));

        inventory.setItem(23, createActionButton(plugin, actionKey, "plus_1", Material.LIME_DYE, "§a§lIncrease Price +1"));
        inventory.setItem(24, createActionButton(plugin, actionKey, "plus_10", Material.LIME_DYE, "§a§lIncrease Price +10"));

        // Confirm / Cancel
        inventory.setItem(30, createConfirmButton(plugin, actionKey, state));
        inventory.setItem(31, createActionButton(plugin, actionKey, "chat_material", Material.PAPER, "§b§lSet Custom Material (Chat)",
                "§7Click to type the name of the",
                "§7item you want in chat.",
                "§7Example: BREAD, OAK_LOG"
        ));
        inventory.setItem(32, createActionButton(plugin, actionKey, "chat_amount", Material.ANVIL, "§b§lSet Custom Amount (Chat)",
                "§7Click to type the exact amount",
                "§7you want in chat.",
                "§7Example: 64, 250"
        ));
        inventory.setItem(34, createActionButton(plugin, actionKey, "cancel", Material.BARRIER, "§c§lCancel & Back",
                "§7Returns your item to you",
                "§7and goes back to the AH."
        ));

        player.openInventory(inventory);
    }

    private static ItemStack createActionButton(VanillaAuctionHouse plugin, NamespacedKey actionKey, String action, Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(name);
        List<String> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(line);
        }
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createPriceDisplayButton(VanillaAuctionHouse plugin, NamespacedKey actionKey, SellState state) {
        ItemStack item = new ItemStack(state.getPriceMaterial());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName("§6§lCurrent Price: §e" + state.getPriceAmount() + "x " + InventoryUtils.formatMaterialName(state.getPriceMaterial()));
        List<String> lore = new ArrayList<>();
        lore.add("§8§m---------------------------------");
        lore.add("§7Click any item in your inventory");
        lore.add("§7to set it as the payment material.");
        lore.add("");
        lore.add("§7Or click this button to cycle");
        lore.add("§7through common payment materials.");
        lore.add("§8§m---------------------------------");

        meta.setLore(lore);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "cycle_material");
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createConfirmButton(VanillaAuctionHouse plugin, NamespacedKey actionKey, SellState state) {
        if (state.getItemToSell() == null) {
            ItemStack item = new ItemStack(Material.REDSTONE_BLOCK);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§c§lSelect Item First");
                List<String> lore = new ArrayList<>();
                lore.add("§8§m---------------------------------");
                lore.add("§7You must select an item from");
                lore.add("§7your inventory to list.");
                lore.add("§8§m---------------------------------");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            return item;
        }

        ItemStack item = new ItemStack(Material.EMERALD_BLOCK);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName("§a§lConfirm & List Item");
        List<String> lore = new ArrayList<>();
        lore.add("§8§m---------------------------------");
        lore.add("§7Lists your item on the AH for:");
        lore.add("§e" + state.getPriceAmount() + "x " + InventoryUtils.formatMaterialName(state.getPriceMaterial()));
        lore.add("§8§m---------------------------------");

        meta.setLore(lore);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "confirm");
        item.setItemMeta(meta);
        return item;
    }

    public static Material getNextCommonMaterial(Material current) {
        for (int i = 0; i < COMMON_MATERIALS.length; i++) {
            if (COMMON_MATERIALS[i] == current) {
                return COMMON_MATERIALS[(i + 1) % COMMON_MATERIALS.length];
            }
        }
        return COMMON_MATERIALS[0]; // If custom, default to first common
    }
}
