package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class HistoryGui {

    private static final int PAGE_SIZE = 45;

    private HistoryGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player player, int page) {
        plugin.getDatabaseManager().supplyAsync(() ->
                plugin.getDatabaseManager().getSellerHistory(player.getUniqueId(), page * PAGE_SIZE, PAGE_SIZE)
        ).thenAccept(entries -> plugin.runSync(() -> openSync(plugin, player, page, entries)))
         .exceptionally(ex -> {
             plugin.runSync(() -> player.sendMessage(plugin.msg("&cFailed to load history.")));
             ex.printStackTrace();
             return null;
         });
    }

    private static void openSync(VanillaAuctionHouse plugin, Player player, int page, List<SaleHistoryEntry> entries) {
        Inventory inventory = Bukkit.createInventory(new GuiHolders.HistoryHolder(), 54, "AH History");

        NamespacedKey actionKey = new NamespacedKey(plugin, "history_action");
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy HH:mm");

        for (int slot = 0; slot < entries.size() && slot < 45; slot++) {
            SaleHistoryEntry entry = entries.get(slot);

            ItemStack display = entry.getItem().clone();
            ItemMeta meta = display.getItemMeta();
            if (meta == null) continue;

            List<String> lore = new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 Sale ID: §8#" + entry.getId());
            lore.add("§7 Buyer: §f" + entry.getBuyerName());
            lore.add("§7 Price: §6" + entry.getPriceAmount() + "x §e" + InventoryUtils.formatMaterialName(entry.getPriceMaterial()));
            lore.add("§7 Date: §f" + format.format(new Date(entry.getBoughtAt())));
            lore.add("§8§m---------------------------------");

            meta.setLore(lore);
            display.setItemMeta(meta);
            inventory.setItem(slot, display);
        }

        inventory.setItem(45, createButton(plugin, actionKey, "prev:" + page, Material.ARROW, "§e§lPrevious Page"));
        inventory.setItem(46, InventoryUtils.getFillerItem());
        inventory.setItem(47, InventoryUtils.getFillerItem());
        inventory.setItem(48, InventoryUtils.getFillerItem());
        inventory.setItem(49, createButton(plugin, actionKey, "back", Material.BARRIER, "§c§lBack"));
        inventory.setItem(50, InventoryUtils.getFillerItem());
        inventory.setItem(51, InventoryUtils.getFillerItem());
        inventory.setItem(52, InventoryUtils.getFillerItem());
        inventory.setItem(53, createButton(plugin, actionKey, "next:" + page, Material.ARROW, "§e§lNext Page"));

        player.openInventory(inventory);
    }

    private static ItemStack createButton(VanillaAuctionHouse plugin, NamespacedKey actionKey, String action, Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(name);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        item.setItemMeta(meta);
        return item;
    }
}
