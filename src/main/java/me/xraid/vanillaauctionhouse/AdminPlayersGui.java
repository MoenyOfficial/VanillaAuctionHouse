package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public final class AdminPlayersGui {

    private static final int PAGE_SIZE = 45;

    private AdminPlayersGui() {
    }

    public static void open(VanillaAuctionHouse plugin, Player admin, int page) {
        plugin.getDatabaseManager().supplyAsync(() ->
                plugin.getDatabaseManager().getKnownPlayers(page * PAGE_SIZE, PAGE_SIZE)
        ).thenAccept(players -> plugin.runSync(() -> openSync(plugin, admin, page, players)))
         .exceptionally(ex -> {
             plugin.runSync(() -> admin.sendMessage(plugin.msg("&cFailed to load admin players GUI.")));
             ex.printStackTrace();
             return null;
         });
    }

    private static void openSync(VanillaAuctionHouse plugin, Player admin, int page, List<KnownPlayerEntry> players) {
        Inventory inventory = Bukkit.createInventory(new GuiHolders.AdminPlayersHolder(), 54, "AH Admin Players");

        NamespacedKey targetKey = new NamespacedKey(plugin, "admin_target_uuid");
        NamespacedKey actionKey = new NamespacedKey(plugin, "admin_players_action");
        SimpleDateFormat format = new SimpleDateFormat("dd-MM-yyyy HH:mm");

        for (int slot = 0; slot < players.size() && slot < 45; slot++) {
            KnownPlayerEntry entry = players.get(slot);

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            ItemMeta rawMeta = head.getItemMeta();
            if (!(rawMeta instanceof SkullMeta meta)) {
                continue;
            }

            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(entry.getUuid());
            // Safe skull loading: only set skin if player is online to prevent blocking Mojang API requests on main thread
            if (offlinePlayer.isOnline()) {
                meta.setOwningPlayer(offlinePlayer);
            }
            meta.setDisplayName("§e§l" + entry.getName());

            List<String> lore = new ArrayList<>();
            lore.add("§8§m---------------------------------");
            lore.add("§7 UUID: §f" + entry.getUuid());
            lore.add("§7 Last AH Activity: §f" + format.format(new Date(entry.getLastSeen())));
            lore.add("§8§m---------------------------------");
            lore.add("§a▸ Click to open admin overview");
            lore.add("§8§m---------------------------------");

            meta.setLore(lore);
            meta.getPersistentDataContainer().set(targetKey, PersistentDataType.STRING, entry.getUuid().toString());
            head.setItemMeta(meta);
            inventory.setItem(slot, head);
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

        admin.openInventory(inventory);
    }

    private static ItemStack createButton(VanillaAuctionHouse plugin, NamespacedKey actionKey, String action, Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(name);
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        item.setItemMeta(meta);
        return item;
    }
}
