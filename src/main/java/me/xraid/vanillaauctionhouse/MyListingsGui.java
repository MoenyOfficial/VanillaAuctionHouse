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

public final class MyListingsGui {

    private MyListingsGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player player, int page) {
        Inventory inventory = Bukkit.createInventory(new GuiHolders.MyListingsHolder(), 54, "AH My Listings");

        List<Listing> listings = plugin.getAuctionManager().getPlayerListings(player.getUniqueId());

        int start = page * 45;
        int end = Math.min(start + 45, listings.size());

        NamespacedKey listingKey = new NamespacedKey(plugin, "cancel_listing_id");
        NamespacedKey actionKey = new NamespacedKey(plugin, "mylistings_action");
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy HH:mm");

        for (int i = start, slot = 0; i < end && slot < 45; i++, slot++) {
            Listing listing = listings.get(i);

            ItemStack display = listing.getItem().clone();
            ItemMeta meta = display.getItemMeta();
            if (meta == null) continue;

            List<String> lore = meta.hasLore() ? meta.getLore() : new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 Listing ID: §8#" + listing.getId());
            lore.add("§7 Price: §6" + listing.getPriceAmount() + "x §e" + InventoryUtils.formatMaterialName(listing.getPriceMaterial()));
            lore.add("§7 Created: §f" + format.format(new Date(listing.getCreatedAt())));
            lore.add("§8§m---------------------------------");
            lore.add("§c▸ Click to cancel listing");
            lore.add("§8§m---------------------------------");

            meta.setLore(lore);
            meta.getPersistentDataContainer().set(listingKey, PersistentDataType.INTEGER, listing.getId());
            display.setItemMeta(meta);
            inventory.setItem(slot, display);
        }

        inventory.setItem(45, createButton(plugin, actionKey, "prev", Material.ARROW, "§e§lPrevious Page"));
        inventory.setItem(46, InventoryUtils.getFillerItem());
        inventory.setItem(47, InventoryUtils.getFillerItem());
        inventory.setItem(48, InventoryUtils.getFillerItem());
        inventory.setItem(49, createButton(plugin, actionKey, "back", Material.BARRIER, "§c§lBack"));
        inventory.setItem(50, InventoryUtils.getFillerItem());
        inventory.setItem(51, InventoryUtils.getFillerItem());
        inventory.setItem(52, InventoryUtils.getFillerItem());
        inventory.setItem(53, createButton(plugin, actionKey, "next", Material.ARROW, "§e§lNext Page"));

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
