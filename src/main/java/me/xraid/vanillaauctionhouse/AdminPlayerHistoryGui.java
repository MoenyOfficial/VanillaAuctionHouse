package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public final class AdminPlayerHistoryGui {

    private static final int PAGE_SIZE = 45;

    private AdminPlayerHistoryGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player admin, UUID targetUuid, int page) {
        plugin.getDatabaseManager().supplyAsync(() ->
                plugin.getDatabaseManager().getSellerHistory(targetUuid, page * PAGE_SIZE, PAGE_SIZE)
        ).thenAccept(entries -> plugin.runSync(() -> openSync(plugin, admin, targetUuid, page, entries)))
         .exceptionally(ex -> {
             plugin.runSync(() -> admin.sendMessage(plugin.msg("&cFailed to load admin history.")));
             ex.printStackTrace();
             return null;
         });
    }

    private static void openSync(VanillaAuctionHouse plugin, Player admin, UUID targetUuid, int page, List<SaleHistoryEntry> entries) {
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetUuid);
        String targetName = target.getName() != null ? target.getName() : targetUuid.toString();

        Inventory inventory = Bukkit.createInventory(new GuiHolders.AdminHistoryHolder(), 54, "AH Admin History");

        NamespacedKey actionKey = new NamespacedKey(plugin, "admin_history_action");
        NamespacedKey targetKey = new NamespacedKey(plugin, "admin_target_uuid");
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy HH:mm");

        for (int slot = 0; slot < entries.size() && slot < 45; slot++) {
            SaleHistoryEntry entry = entries.get(slot);

            ItemStack display = entry.getItem().clone();
            ItemMeta meta = display.getItemMeta();
            if (meta == null) {
                continue;
            }

            List<String> lore = new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 Seller: §f" + targetName);
            lore.add("§7 Sale ID: §8#" + entry.getId());
            lore.add("§7 Buyer: §f" + entry.getBuyerName());
            lore.add("§7 Price: §6" + entry.getPriceAmount() + "x §e" + InventoryUtils.formatMaterialName(entry.getPriceMaterial()));
            lore.add("§7 Date: §f" + format.format(new Date(entry.getBoughtAt())));
            lore.add("§8§m---------------------------------");

            meta.setLore(lore);
            display.setItemMeta(meta);
            inventory.setItem(slot, display);
        }

        inventory.setItem(45, createButton(plugin, actionKey, targetKey, "prev:" + page, targetUuid, Material.ARROW, "§e§lPrevious Page"));
        inventory.setItem(46, InventoryUtils.getFillerItem());
        inventory.setItem(47, InventoryUtils.getFillerItem());
        inventory.setItem(48, InventoryUtils.getFillerItem());
        inventory.setItem(49, createButton(plugin, actionKey, targetKey, "back_overview", targetUuid, Material.BARRIER, "§c§lBack"));
        inventory.setItem(50, InventoryUtils.getFillerItem());
        inventory.setItem(51, InventoryUtils.getFillerItem());
        inventory.setItem(52, InventoryUtils.getFillerItem());
        inventory.setItem(53, createButton(plugin, actionKey, targetKey, "next:" + page, targetUuid, Material.ARROW, "§e§lNext Page"));

        admin.openInventory(inventory);
    }

    private static ItemStack createButton(
            VanillaAuctionHouse plugin,
            NamespacedKey actionKey,
            NamespacedKey targetKey,
            String action,
            UUID targetUuid,
            Material material,
            String name
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        meta.getPersistentDataContainer().set(targetKey, PersistentDataType.STRING, targetUuid.toString());
        item.setItemMeta(meta);
        return item;
    }
}
