package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AdminPlayerOverviewGui {

    private AdminPlayerOverviewGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player admin, UUID targetUuid) {
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetUuid);
        String targetName = target.getName() != null ? target.getName() : targetUuid.toString();

        plugin.getDatabaseManager().supplyAsync(() -> plugin.getDatabaseManager().countSellerHistory(targetUuid))
                .thenAccept(historyCount -> plugin.runSync(() -> openSync(plugin, admin, targetUuid, targetName, historyCount)))
                .exceptionally(ex -> {
                    plugin.runSync(() -> admin.sendMessage(plugin.msg("&cFailed to load admin overview.")));
                    ex.printStackTrace();
                    return null;
                });
    }

    private static void openSync(VanillaAuctionHouse plugin, Player admin, UUID targetUuid, String targetName, int historyCount) {
        Inventory inventory = Bukkit.createInventory(new GuiHolders.AdminOverviewHolder(), 27, "AH Admin User");

        NamespacedKey actionKey = new NamespacedKey(plugin, "admin_overview_action");
        NamespacedKey targetKey = new NamespacedKey(plugin, "admin_target_uuid");

        int activeListings = plugin.getAuctionManager().getPlayerListings(targetUuid).size();

        // Put borders
        for (int i = 0; i < 27; i++) {
            if (i != 11 && i != 13 && i != 15 && i != 22) {
                inventory.setItem(i, InventoryUtils.getFillerItem());
            }
        }

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta headMetaRaw = head.getItemMeta();
        if (headMetaRaw instanceof SkullMeta headMeta) {
            OfflinePlayer offlineTarget = Bukkit.getOfflinePlayer(targetUuid);
            if (offlineTarget.isOnline()) {
                headMeta.setOwningPlayer(offlineTarget);
            }
            headMeta.setDisplayName("§e§l" + targetName);

            List<String> lore = new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 UUID: §f" + targetUuid);
            lore.add("§7 Active Listings: §b" + activeListings);
            lore.add("§7 History Entries: §b" + historyCount);
            lore.add("§8§m---------------------------------");

            headMeta.setLore(lore);
            head.setItemMeta(headMeta);
        }

        inventory.setItem(13, head);
        inventory.setItem(11, createTargetButton(plugin, actionKey, targetKey, "view_listings", targetUuid, Material.CHEST, "§a§lView Active Listings"));
        inventory.setItem(15, createTargetButton(plugin, actionKey, targetKey, "view_history", targetUuid, Material.BOOK, "§b§lView History"));
        inventory.setItem(22, createTargetButton(plugin, actionKey, targetKey, "back_players", targetUuid, Material.BARRIER, "§c§lBack"));

        admin.openInventory(inventory);
    }

    private static ItemStack createTargetButton(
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
