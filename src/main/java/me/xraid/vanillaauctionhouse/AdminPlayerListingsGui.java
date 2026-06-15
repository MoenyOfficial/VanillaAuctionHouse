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

public final class AdminPlayerListingsGui {

    private AdminPlayerListingsGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player admin, UUID targetUuid, int page) {
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetUuid);
        String targetName = target.getName() != null ? target.getName() : targetUuid.toString();

        Inventory inventory = Bukkit.createInventory(new GuiHolders.AdminListingsHolder(), 54, "AH Admin Listings");

        List<Listing> listings = plugin.getAuctionManager().getPlayerListings(targetUuid);

        int start = page * 45;
        int end = Math.min(start + 45, listings.size());

        NamespacedKey listingKey = new NamespacedKey(plugin, "admin_remove_listing_id");
        NamespacedKey actionKey = new NamespacedKey(plugin, "admin_listings_action");
        NamespacedKey targetKey = new NamespacedKey(plugin, "admin_target_uuid");
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy HH:mm");

        for (int i = start, slot = 0; i < end && slot < 45; i++, slot++) {
            Listing listing = listings.get(i);

            ItemStack display = listing.getItem().clone();
            ItemMeta meta = display.getItemMeta();
            if (meta == null) {
                continue;
            }

            List<String> lore = meta.hasLore() ? meta.getLore() : new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 Seller: §f" + targetName);
            lore.add("§7 Listing ID: §8#" + listing.getId());
            lore.add("§7 Price: §6" + listing.getPriceAmount() + "x §e" + InventoryUtils.formatMaterialName(listing.getPriceMaterial()));
            lore.add("§7 Created: §f" + format.format(new Date(listing.getCreatedAt())));
            lore.add("§8§m---------------------------------");
            lore.add("§c▸ Click to remove this listing");
            lore.add("§8§m---------------------------------");

            meta.setLore(lore);
            meta.getPersistentDataContainer().set(listingKey, PersistentDataType.INTEGER, listing.getId());
            meta.getPersistentDataContainer().set(targetKey, PersistentDataType.STRING, targetUuid.toString());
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
