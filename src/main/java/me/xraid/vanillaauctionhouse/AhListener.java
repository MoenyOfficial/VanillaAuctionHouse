package me.xraid.vanillaauctionhouse;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Map;
import java.util.UUID;

public final class AhListener implements Listener {

    private final VanillaAuctionHouse plugin;

    private final NamespacedKey listingKey;
    private final NamespacedKey actionKey;

    private final NamespacedKey cancelListingKey;
    private final NamespacedKey cancelActionKey;

    private final NamespacedKey myListingsActionKey;
    private final NamespacedKey historyActionKey;

    private final NamespacedKey adminTargetKey;
    private final NamespacedKey adminPlayersActionKey;
    private final NamespacedKey adminOverviewActionKey;
    private final NamespacedKey adminListingsActionKey;
    private final NamespacedKey adminRemoveListingKey;
    private final NamespacedKey adminHistoryActionKey;

    public AhListener(VanillaAuctionHouse plugin) {
        this.plugin = plugin;

        this.listingKey = new NamespacedKey(plugin, "listing_id");
        this.actionKey = new NamespacedKey(plugin, "vah_action");

        this.cancelListingKey = new NamespacedKey(plugin, "cancel_listing_id");
        this.cancelActionKey = new NamespacedKey(plugin, "cancel_action");

        this.myListingsActionKey = new NamespacedKey(plugin, "mylistings_action");
        this.historyActionKey = new NamespacedKey(plugin, "history_action");

        this.adminTargetKey = new NamespacedKey(plugin, "admin_target_uuid");
        this.adminPlayersActionKey = new NamespacedKey(plugin, "admin_players_action");
        this.adminOverviewActionKey = new NamespacedKey(plugin, "admin_overview_action");
        this.adminListingsActionKey = new NamespacedKey(plugin, "admin_listings_action");
        this.adminRemoveListingKey = new NamespacedKey(plugin, "admin_remove_listing_id");
        this.adminHistoryActionKey = new NamespacedKey(plugin, "admin_history_action");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        InventoryHolder holder = event.getInventory().getHolder();
        if (holder == null) {
            return;
        }

        if (holder instanceof GuiHolders.AhHolder) {
            event.setCancelled(true);
            handleMainAhClick(player, event.getCurrentItem());
            return;
        }



        if (holder instanceof GuiHolders.MyListingsHolder) {
            event.setCancelled(true);
            handleMyListingsClick(player, event.getCurrentItem());
            return;
        }

        if (holder instanceof GuiHolders.HistoryHolder) {
            event.setCancelled(true);
            handleHistoryClick(player, event.getCurrentItem());
            return;
        }

        if (holder instanceof GuiHolders.AdminPlayersHolder) {
            event.setCancelled(true);
            handleAdminPlayersClick(player, event.getCurrentItem());
            return;
        }

        if (holder instanceof GuiHolders.AdminOverviewHolder) {
            event.setCancelled(true);
            handleAdminOverviewClick(player, event.getCurrentItem());
            return;
        }

        if (holder instanceof GuiHolders.AdminListingsHolder) {
            event.setCancelled(true);
            handleAdminListingsClick(player, event.getCurrentItem());
            return;
        }

        if (holder instanceof GuiHolders.AdminHistoryHolder) {
            event.setCancelled(true);
            handleAdminHistoryClick(player, event.getCurrentItem());
            return;
        }

        if (holder instanceof GuiHolders.SellHolder) {
            event.setCancelled(true);
            handleSellGuiClick(player, event);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof GuiHolders.SellHolder) {
            SellState state = plugin.getAuctionManager().getSellState(player);
            if (state != null) {
                if (state.isRefreshing()) {
                    state.setRefreshing(false);
                    return;
                }
                plugin.getAuctionManager().removeSellState(player);
                if (state.getItemToSell() != null) {
                    Map<Integer, ItemStack> leftovers = player.getInventory().addItem(state.getItemToSell());
                    for (ItemStack leftover : leftovers.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                    }
                    player.sendMessage(plugin.msg("&cListing creation cancelled. Your item was returned."));
                } else {
                    player.sendMessage(plugin.msg("&cListing creation cancelled."));
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        SellState state = plugin.getAuctionManager().getSellState(player);
        if (state != null) {
            plugin.getAuctionManager().removeSellState(player);
            // Save item for offline player if it was selected
            if (state.getItemToSell() != null) {
                plugin.getDatabaseManager().runAsync(() ->
                        plugin.getDatabaseManager().insertUnclaimedItem(player.getUniqueId(), state.getItemToSell())
                );
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof GuiHolders.AhHolder

                || holder instanceof GuiHolders.MyListingsHolder
                || holder instanceof GuiHolders.HistoryHolder
                || holder instanceof GuiHolders.AdminPlayersHolder
                || holder instanceof GuiHolders.AdminOverviewHolder
                || holder instanceof GuiHolders.AdminListingsHolder
                || holder instanceof GuiHolders.AdminHistoryHolder
                || holder instanceof GuiHolders.SellHolder) {
            event.setCancelled(true);
        }
    }

    private void handleMainAhClick(Player player, ItemStack clicked) {
        if (clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        if (action != null) {
            PlayerBrowseState state = plugin.getAuctionManager().getBrowseState(player);

            switch (action) {
                case "prev_page" -> {
                    state.setPage(state.getPage() - 1);
                    AhGui.open(plugin, player);
                }
                case "next_page" -> {
                    state.setPage(state.getPage() + 1);
                    AhGui.open(plugin, player);
                }
                case "sort" -> {
                    state.setSortMode(state.getSortMode() == SortMode.NEWEST ? SortMode.PRICE : SortMode.NEWEST);
                    state.setPage(0);
                    AhGui.open(plugin, player);
                }
                case "category" -> {
                    state.setCategory(state.getCategory().next());
                    state.setPage(0);
                    AhGui.open(plugin, player);
                }
                case "my_listings" -> MyListingsGui.open(plugin, player, 0);
                case "claim" -> {
                    plugin.getAuctionManager().claimPaymentsAsync(player);
                    plugin.runSync(() -> AhGui.open(plugin, player));
                }
                case "history" -> HistoryGui.open(plugin, player, 0);
                case "admin" -> {
                    if (player.hasPermission("vah.admin")) {
                        AdminPlayersGui.open(plugin, player, 0);
                    }
                }
                case "start_sell" -> {
                    int maxListings = plugin.getConfig().getInt("auction.max-listings-per-player", 10);
                    if (plugin.getAuctionManager().getActiveListingCount(player.getUniqueId()) >= maxListings) {
                        player.sendMessage(plugin.msg("&cYou have reached the maximum number of active listings."));
                        return;
                    }

                    // Clean up any existing sell state first to avoid item loss
                    SellState existing = plugin.getAuctionManager().getSellState(player);
                    if (existing != null) {
                        if (existing.getItemToSell() != null) {
                            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(existing.getItemToSell());
                            for (ItemStack leftover : leftovers.values()) {
                                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                            }
                        }
                    }

                    plugin.getAuctionManager().startSellState(player);
                    SellGui.open(plugin, player);
                }
                default -> {
                }
            }
            return;
        }

        Integer listingId = meta.getPersistentDataContainer().get(listingKey, PersistentDataType.INTEGER);
        if (listingId != null) {
            plugin.getAuctionManager().buyListing(player, listingId);
            player.closeInventory();
        }
    }

    private void handleMyListingsClick(Player player, ItemStack clicked) {
        if (clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(myListingsActionKey, PersistentDataType.STRING);
        if (action != null) {
            switch (action) {
                case "prev" -> MyListingsGui.open(plugin, player, 0);
                case "next" -> MyListingsGui.open(plugin, player, 1);
                case "back" -> AhGui.open(plugin, player);
                default -> {
                }
            }
            return;
        }

        Integer listingId = meta.getPersistentDataContainer().get(cancelListingKey, PersistentDataType.INTEGER);
        if (listingId != null) {
            plugin.getAuctionManager().cancelListingAsync(player, listingId);
            plugin.runSync(() -> MyListingsGui.open(plugin, player, 0));
        }
    }

    private void handleHistoryClick(Player player, ItemStack clicked) {
        if (clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(historyActionKey, PersistentDataType.STRING);
        if (action == null) return;

        if (action.equals("back")) {
            AhGui.open(plugin, player);
            return;
        }

        if (action.startsWith("prev:")) {
            int currentPage = Integer.parseInt(action.split(":")[1]);
            int nextPage = Math.max(0, currentPage - 1);
            HistoryGui.open(plugin, player, nextPage);
            return;
        }

        if (action.startsWith("next:")) {
            int currentPage = Integer.parseInt(action.split(":")[1]);
            HistoryGui.open(plugin, player, currentPage + 1);
        }
    }

    private void handleAdminPlayersClick(Player player, ItemStack clicked) {
        if (!player.hasPermission("vah.admin") || clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(adminPlayersActionKey, PersistentDataType.STRING);
        if (action != null) {
            if (action.equals("back")) {
                AhGui.open(plugin, player);
                return;
            }

            if (action.startsWith("prev:")) {
                int currentPage = Integer.parseInt(action.split(":")[1]);
                AdminPlayersGui.open(plugin, player, Math.max(0, currentPage - 1));
                return;
            }

            if (action.startsWith("next:")) {
                int currentPage = Integer.parseInt(action.split(":")[1]);
                AdminPlayersGui.open(plugin, player, currentPage + 1);
                return;
            }
        }

        String targetRaw = meta.getPersistentDataContainer().get(adminTargetKey, PersistentDataType.STRING);
        if (targetRaw != null) {
            AdminPlayerOverviewGui.open(plugin, player, UUID.fromString(targetRaw));
        }
    }

    private void handleAdminOverviewClick(Player player, ItemStack clicked) {
        if (!player.hasPermission("vah.admin") || clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(adminOverviewActionKey, PersistentDataType.STRING);
        String targetRaw = meta.getPersistentDataContainer().get(adminTargetKey, PersistentDataType.STRING);

        if (action == null || targetRaw == null) return;

        UUID targetUuid = UUID.fromString(targetRaw);

        switch (action) {
            case "view_listings" -> AdminPlayerListingsGui.open(plugin, player, targetUuid, 0);
            case "view_history" -> AdminPlayerHistoryGui.open(plugin, player, targetUuid, 0);
            case "back_players" -> AdminPlayersGui.open(plugin, player, 0);
            default -> {
            }
        }
    }

    private void handleAdminListingsClick(Player player, ItemStack clicked) {
        if (!player.hasPermission("vah.admin") || clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(adminListingsActionKey, PersistentDataType.STRING);
        String targetRaw = meta.getPersistentDataContainer().get(adminTargetKey, PersistentDataType.STRING);

        if (action != null && targetRaw != null) {
            UUID targetUuid = UUID.fromString(targetRaw);

            if (action.equals("back_overview")) {
                AdminPlayerOverviewGui.open(plugin, player, targetUuid);
                return;
            }

            if (action.startsWith("prev:")) {
                int currentPage = Integer.parseInt(action.split(":")[1]);
                AdminPlayerListingsGui.open(plugin, player, targetUuid, Math.max(0, currentPage - 1));
                return;
            }

            if (action.startsWith("next:")) {
                int currentPage = Integer.parseInt(action.split(":")[1]);
                AdminPlayerListingsGui.open(plugin, player, targetUuid, currentPage + 1);
                return;
            }
        }

        Integer listingId = meta.getPersistentDataContainer().get(adminRemoveListingKey, PersistentDataType.INTEGER);
        if (listingId != null) {
            plugin.getAuctionManager().adminRemoveListingAsync(player, listingId);

            if (targetRaw != null) {
                UUID targetUuid = UUID.fromString(targetRaw);
                plugin.runSync(() -> AdminPlayerListingsGui.open(plugin, player, targetUuid, 0));
            }
        }
    }

    private void handleAdminHistoryClick(Player player, ItemStack clicked) {
        if (!player.hasPermission("vah.admin") || clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        String action = meta.getPersistentDataContainer().get(adminHistoryActionKey, PersistentDataType.STRING);
        String targetRaw = meta.getPersistentDataContainer().get(adminTargetKey, PersistentDataType.STRING);

        if (action == null || targetRaw == null) return;

        UUID targetUuid = UUID.fromString(targetRaw);

        if (action.equals("back_overview")) {
            AdminPlayerOverviewGui.open(plugin, player, targetUuid);
            return;
        }

        if (action.startsWith("prev:")) {
            int currentPage = Integer.parseInt(action.split(":")[1]);
            AdminPlayerHistoryGui.open(plugin, player, targetUuid, Math.max(0, currentPage - 1));
            return;
        }

        if (action.startsWith("next:")) {
            int currentPage = Integer.parseInt(action.split(":")[1]);
            AdminPlayerHistoryGui.open(plugin, player, targetUuid, currentPage + 1);
        }
    }

    private void handleSellGuiClick(Player player, InventoryClickEvent event) {
        if (event.getClickedInventory() != null && event.getClickedInventory().getType() == org.bukkit.event.inventory.InventoryType.PLAYER) {
            ItemStack clicked = event.getCurrentItem();
            if (clicked != null && !clicked.getType().isAir()) {
                SellState state = plugin.getAuctionManager().getSellState(player);
                if (state != null) {
                    state.setRefreshing(true);
                    if (state.getItemToSell() == null) {
                        ItemStack itemToSell = clicked.clone();
                        event.getClickedInventory().setItem(event.getSlot(), null);
                        state.setItemToSell(itemToSell);
                    } else {
                        state.setPriceMaterial(clicked.getType());
                    }
                    SellGui.open(plugin, player);
                }
            }
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null) return;

        ItemMeta meta = clicked.getItemMeta();
        if (meta == null) return;

        NamespacedKey actionKey = new NamespacedKey(plugin, "sell_action");
        String action = meta.getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
        if (action == null) return;

        SellState state = plugin.getAuctionManager().getSellState(player);
        if (state == null) return;

        switch (action) {
            case "remove_preview" -> {
                if (state.getItemToSell() != null) {
                    state.setRefreshing(true);
                    Map<Integer, ItemStack> leftovers = player.getInventory().addItem(state.getItemToSell());
                    for (ItemStack leftover : leftovers.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                    }
                    state.setItemToSell(null);
                    SellGui.open(plugin, player);
                }
            }
            case "minus_10" -> {
                state.setRefreshing(true);
                state.setPriceAmount(state.getPriceAmount() - 10);
                SellGui.open(plugin, player);
            }
            case "minus_1" -> {
                state.setRefreshing(true);
                state.setPriceAmount(state.getPriceAmount() - 1);
                SellGui.open(plugin, player);
            }
            case "plus_1" -> {
                state.setRefreshing(true);
                state.setPriceAmount(state.getPriceAmount() + 1);
                SellGui.open(plugin, player);
            }
            case "plus_10" -> {
                state.setRefreshing(true);
                state.setPriceAmount(state.getPriceAmount() + 10);
                SellGui.open(plugin, player);
            }
            case "cycle_material" -> {
                state.setRefreshing(true);
                state.setPriceMaterial(SellGui.getNextCommonMaterial(state.getPriceMaterial()));
                SellGui.open(plugin, player);
            }
            case "chat_material" -> {
                state.setRefreshing(true);
                plugin.getAuctionManager().setAwaitingMaterialInput(player, true);
                player.closeInventory();
                player.sendMessage(plugin.msg("&eType the material name you want to charge in chat (e.g. BREAD, OAK_LOG). Type 'cancel' to exit."));
            }
            case "chat_amount" -> {
                state.setRefreshing(true);
                plugin.getAuctionManager().setAwaitingAmountInput(player, true);
                player.closeInventory();
                player.sendMessage(plugin.msg("&eType the price amount you want to charge in chat. Type 'cancel' to exit."));
            }
            case "cancel" -> {
                player.closeInventory();
            }
            case "confirm" -> {
                int maxListings = plugin.getConfig().getInt("auction.max-listings-per-player", 10);
                if (plugin.getAuctionManager().getActiveListingCount(player.getUniqueId()) >= maxListings) {
                    player.sendMessage(plugin.msg("&cYou have reached the maximum number of active listings."));
                    player.closeInventory();
                    return;
                }

                plugin.getAuctionManager().removeSellState(player);
                plugin.getAuctionManager().createListingAsync(player, state.getItemToSell(), state.getPriceMaterial(), state.getPriceAmount());
                player.closeInventory();
            }
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.LOWEST)
    public void onPlayerChat(org.bukkit.event.player.AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        AuctionManager am = plugin.getAuctionManager();

        if (am.isAwaitingMaterialInput(player)) {
            event.setCancelled(true);
            String message = event.getMessage().trim();

            if (message.equalsIgnoreCase("cancel")) {
                am.setAwaitingMaterialInput(player, false);
                plugin.runSync(() -> SellGui.open(plugin, player));
                return;
            }

            org.bukkit.Material material = org.bukkit.Material.matchMaterial(message);
            if (material == null || !material.isItem()) {
                player.sendMessage(plugin.msg("&cInvalid material name. Please try again (e.g., 'DIAMOND', 'BREAD'), or type 'cancel' to exit."));
                return;
            }

            am.setAwaitingMaterialInput(player, false);
            SellState state = am.getSellState(player);
            if (state != null) {
                state.setPriceMaterial(material);
            }
            plugin.runSync(() -> SellGui.open(plugin, player));
            return;
        }

        if (am.isAwaitingAmountInput(player)) {
            event.setCancelled(true);
            String message = event.getMessage().trim();

            if (message.equalsIgnoreCase("cancel")) {
                am.setAwaitingAmountInput(player, false);
                plugin.runSync(() -> SellGui.open(plugin, player));
                return;
            }

            int amount;
            try {
                amount = Integer.parseInt(message);
            } catch (NumberFormatException e) {
                player.sendMessage(plugin.msg("&cInvalid number. Please type a valid positive integer, or type 'cancel' to exit."));
                return;
            }

            if (amount <= 0) {
                player.sendMessage(plugin.msg("&cAmount must be greater than 0. Please try again, or type 'cancel' to exit."));
                return;
            }

            am.setAwaitingAmountInput(player, false);
            SellState state = am.getSellState(player);
            if (state != null) {
                state.setPriceAmount(amount);
            }
            plugin.runSync(() -> SellGui.open(plugin, player));
        }
    }
}
