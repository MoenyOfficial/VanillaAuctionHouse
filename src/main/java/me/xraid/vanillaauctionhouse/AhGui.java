package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class AhGui {

    private AhGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player player) {
        UUID uuid = player.getUniqueId();
        plugin.getDatabaseManager().supplyAsync(() -> {
            int payments = plugin.getDatabaseManager().countPendingPayments(uuid);
            int items = plugin.getDatabaseManager().countUnclaimedItems(uuid);
            return new int[]{payments, items};
        }).thenAccept(counts -> plugin.runSync(() -> openSync(plugin, player, counts[0], counts[1])))
          .exceptionally(ex -> {
              plugin.runSync(() -> openSync(plugin, player, 0, 0));
              ex.printStackTrace();
              return null;
          });
    }

    private static void openSync(VanillaAuctionHouse plugin, Player player, int pendingPayments, int pendingItems) {
        String rawTitle = plugin.getConfig().getString("auction.gui-title", "&8&lVanilla Auction House");
        String title = ChatColor.translateAlternateColorCodes('&', rawTitle);
        Inventory inventory = Bukkit.createInventory(new GuiHolders.AhHolder(), 54, title);

        PlayerBrowseState state = plugin.getAuctionManager().getBrowseState(player);
        List<Listing> listings = plugin.getAuctionManager().getFilteredListings(player);

        int itemsPerPage = plugin.getConfig().getInt("auction.items-per-page", 45);
        int start = state.getPage() * itemsPerPage;
        int end = Math.min(start + itemsPerPage, listings.size());

        NamespacedKey listingKey = new NamespacedKey(plugin, "listing_id");
        NamespacedKey actionKey = new NamespacedKey(plugin, "vah_action");

        for (int i = start, slot = 0; i < end && slot < 45; i++, slot++) {
            Listing listing = listings.get(i);
            ItemStack display = listing.getItem().clone();
            ItemMeta meta = display.getItemMeta();
            if (meta == null) {
                continue;
            }

            List<String> lore = meta.hasLore() ? meta.getLore() : new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 Seller: §f" + listing.getSellerName());
            lore.add("§7 Price: §6" + listing.getPriceAmount() + "x §e" + InventoryUtils.formatMaterialName(listing.getPriceMaterial()));
            lore.add("§7 Listing ID: §8#" + listing.getId());
            lore.add("§8§m---------------------------------");
            lore.add("§a▸ Click to purchase");
            lore.add("§8§m---------------------------------");

            meta.setLore(lore);
            meta.getPersistentDataContainer().set(listingKey, PersistentDataType.INTEGER, listing.getId());
            display.setItemMeta(meta);
            inventory.setItem(slot, display);
        }

        // Navigation
        inventory.setItem(45, createActionItem(plugin, actionKey, "prev_page", Material.ARROW, "§e§lPrevious Page"));
        inventory.setItem(46, createActionItem(plugin, actionKey, "sort", Material.HOPPER, "§b§lSort Mode", "§7Current: §f" + state.getSortMode().name()));
        inventory.setItem(47, createActionItem(plugin, actionKey, "category", Material.CHEST, "§d§lCategory", "§7Current: §f" + state.getCategory().name()));

        // Claim button (slot 48)
        if (pendingPayments > 0 || pendingItems > 0) {
            inventory.setItem(48, createActionItem(plugin, actionKey, "claim", Material.GOLD_INGOT, "§a§lClaim Payouts & Items",
                    "§7You have pending claims!",
                    "",
                    " §8- §e" + pendingPayments + " §apending payment(s)",
                    " §8- §e" + pendingItems + " §aunclaimed/cancelled item(s)",
                    "",
                    "§a▸ Click to claim everything!"
            ));
        } else {
            inventory.setItem(48, createDisabledItem(Material.GRAY_DYE, "§8§lNo Claims Available",
                    "§7You have no pending payments",
                    "§7or unclaimed items."
            ));
        }

        // Center Sell Button (slot 49)
        inventory.setItem(49, createActionItem(plugin, actionKey, "start_sell", Material.NETHER_STAR, "§a§lList an Item",
                "§7List the item in your main hand",
                "§7on the auction house!"
        ));

        // My Listings & Cancellations (slot 50)
        inventory.setItem(50, createActionItem(plugin, actionKey, "my_listings", Material.ENDER_CHEST, "§e§lMy Listings",
                "§7View, manage, and cancel",
                "§7your active listings."
        ));

        // Transaction History (slot 51)
        inventory.setItem(51, createActionItem(plugin, actionKey, "history", Material.BOOK, "§6§lTransaction History",
                "§7View your past sales and",
                "§7completed transactions."
        ));

        // Admin panel (slot 52)
        if (player.hasPermission("vah.admin")) {
            inventory.setItem(52, createActionItem(plugin, actionKey, "admin", Material.REDSTONE, "§c§lAdmin Panel",
                    "§7Manage other players'",
                    "§7listings and history."
            ));
        } else {
            inventory.setItem(52, InventoryUtils.getFillerItem());
        }

        inventory.setItem(53, createActionItem(plugin, actionKey, "next_page", Material.ARROW, "§e§lNext Page"));

        player.openInventory(inventory);
    }

    private static ItemStack createActionItem(
            VanillaAuctionHouse plugin,
            NamespacedKey actionKey,
            String action,
            Material material,
            String name,
            String... loreLines
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);

        List<String> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(line);
        }

        meta.setLore(lore);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack createDisabledItem(Material material, String name, String... loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);

        List<String> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(line);
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
