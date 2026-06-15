package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class AuctionManager {

    private final VanillaAuctionHouse plugin;
    private final DatabaseManager databaseManager;
    private final Map<Integer, Listing> listings = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerBrowseState> browseStates = new ConcurrentHashMap<>();
    private final Set<Integer> reservedListings = ConcurrentHashMap.newKeySet();
    private final Map<UUID, SellState> sellStates = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Boolean> awaitingMaterialInput = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> awaitingAmountInput = new ConcurrentHashMap<>();

    public AuctionManager(VanillaAuctionHouse plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    public SellState getSellState(Player player) {
        return sellStates.get(player.getUniqueId());
    }

    public void startSellState(Player player, ItemStack item) {
        sellStates.put(player.getUniqueId(), new SellState(item));
    }

    public void startSellState(Player player) {
        sellStates.put(player.getUniqueId(), new SellState());
    }

    public void removeSellState(Player player) {
        sellStates.remove(player.getUniqueId());
    }

    public boolean isAwaitingMaterialInput(Player player) {
        return awaitingMaterialInput.containsKey(player.getUniqueId());
    }

    public void setAwaitingMaterialInput(Player player, boolean awaiting) {
        if (awaiting) {
            awaitingMaterialInput.put(player.getUniqueId(), true);
        } else {
            awaitingMaterialInput.remove(player.getUniqueId());
        }
    }

    public boolean isAwaitingAmountInput(Player player) {
        return awaitingAmountInput.containsKey(player.getUniqueId());
    }

    public void setAwaitingAmountInput(Player player, boolean awaiting) {
        if (awaiting) {
            awaitingAmountInput.put(player.getUniqueId(), true);
        } else {
            awaitingAmountInput.remove(player.getUniqueId());
        }
    }

    public void loadListingsAsync() {
        databaseManager.supplyAsync(databaseManager::loadListings).thenAccept(loaded -> {
            plugin.runSync(() -> {
                listings.clear();
                for (Listing listing : loaded) {
                    listings.put(listing.getId(), listing);
                }
                plugin.getLogger().info("Loaded " + loaded.size() + " listings.");
            });
        }).exceptionally(ex -> {
            plugin.getLogger().severe("Failed to load listings: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        });
    }

    public PlayerBrowseState getBrowseState(Player player) {
        return browseStates.computeIfAbsent(player.getUniqueId(), uuid -> new PlayerBrowseState());
    }

    public List<Listing> getFilteredListings(Player player) {
        PlayerBrowseState state = getBrowseState(player);

        List<Listing> result = new ArrayList<>(listings.values());

        result.removeIf(listing -> !state.getCategory().matches(listing.getItem().getType()));

        if (state.getSearchMaterial() != null) {
            Material search = state.getSearchMaterial();
            result.removeIf(listing -> listing.getItem().getType() != search && listing.getPriceMaterial() != search);
        }

        if (state.getSortMode() == SortMode.PRICE) {
            result.sort(Comparator.comparingInt(Listing::getPriceAmount)
                    .thenComparingLong(Listing::getCreatedAt)
                    .reversed());
        } else {
            result.sort(Comparator.comparingLong(Listing::getCreatedAt).reversed());
        }

        return result;
    }

    public List<Listing> getPlayerListings(UUID sellerUuid) {
        List<Listing> result = new ArrayList<>();
        for (Listing listing : listings.values()) {
            if (listing.getSellerUuid().equals(sellerUuid)) {
                result.add(listing);
            }
        }
        result.sort(Comparator.comparingLong(Listing::getCreatedAt).reversed());
        return result;
    }

    public int getActiveListingCount(UUID sellerUuid) {
        int count = 0;
        for (Listing listing : listings.values()) {
            if (listing.getSellerUuid().equals(sellerUuid)) {
                count++;
            }
        }
        return count;
    }

    public Listing getListing(int id) {
        return listings.get(id);
    }

    public void createListingAsync(Player seller, ItemStack item, Material priceMaterial, int priceAmount) {
        int maxListings = plugin.getConfig().getInt("auction.max-listings-per-player", 10);
        if (getActiveListingCount(seller.getUniqueId()) >= maxListings) {
            // Return the item to the player's inventory to avoid losing it
            Map<Integer, ItemStack> leftovers = seller.getInventory().addItem(item);
            for (ItemStack leftover : leftovers.values()) {
                seller.getWorld().dropItemNaturally(seller.getLocation(), leftover);
            }

            seller.sendMessage(plugin.msg("&cYou have reached the maximum number of active listings."));
            return;
        }

        Listing draft = new Listing(
                0,
                seller.getUniqueId(),
                seller.getName(),
                item.clone(),
                priceMaterial,
                priceAmount,
                System.currentTimeMillis()
        );

        databaseManager.supplyAsync(() -> databaseManager.insertListing(draft)).thenAccept(id -> {
            Listing created = new Listing(
                    id,
                    draft.getSellerUuid(),
                    draft.getSellerName(),
                    draft.getItem(),
                    draft.getPriceMaterial(),
                    draft.getPriceAmount(),
                    draft.getCreatedAt()
            );

            plugin.runSync(() -> {
                listings.put(id, created);
                seller.sendMessage(plugin.msg("&aListing created with ID &e" + id + "&a."));
            });
        }).exceptionally(ex -> {
            plugin.runSync(() -> {
                seller.getInventory().addItem(item);
                seller.sendMessage(plugin.msg("&cFailed to create listing. Your item was returned."));
            });
            ex.printStackTrace();
            return null;
        });
    }

    public void cancelListingAsync(Player seller, int listingId) {
        Listing listing = listings.get(listingId);
        if (listing == null) {
            seller.sendMessage(plugin.msg("&cListing not found."));
            return;
        }

        if (!listing.getSellerUuid().equals(seller.getUniqueId())) {
            seller.sendMessage(plugin.msg("&cThat is not your listing."));
            return;
        }

        if (!reservedListings.add(listingId)) {
            seller.sendMessage(plugin.msg("&eThis listing is currently locked (purchase or cancellation in progress)."));
            return;
        }

        databaseManager.runAsync(() -> databaseManager.deleteListing(listingId)).thenRun(() -> {
            plugin.runSync(() -> {
                reservedListings.remove(listingId);
                listings.remove(listingId);

                Player onlineSeller = Bukkit.getPlayer(seller.getUniqueId());
                if (onlineSeller != null && onlineSeller.isOnline()) {
                    Map<Integer, ItemStack> leftovers = onlineSeller.getInventory().addItem(listing.getItem());
                    for (ItemStack leftover : leftovers.values()) {
                        onlineSeller.getWorld().dropItemNaturally(onlineSeller.getLocation(), leftover);
                    }
                    onlineSeller.sendMessage(plugin.msg("&aListing &e#" + listingId + " &acancelled. Item returned."));
                } else {
                    databaseManager.runAsync(() -> databaseManager.insertUnclaimedItem(listing.getSellerUuid(), listing.getItem()));
                }
            });
        }).exceptionally(ex -> {
            plugin.runSync(() -> {
                reservedListings.remove(listingId);
                seller.sendMessage(plugin.msg("&cFailed to cancel listing. Please try again."));
            });
            plugin.getLogger().severe("Failed to delete listing " + listingId + " from database: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        });
    }

    public void adminRemoveListingAsync(Player admin, int listingId) {
        Listing listing = listings.get(listingId);
        if (listing == null) {
            admin.sendMessage(plugin.msg("&cListing not found."));
            return;
        }

        if (!reservedListings.add(listingId)) {
            admin.sendMessage(plugin.msg("&eThis listing is currently locked."));
            return;
        }

        databaseManager.runAsync(() -> databaseManager.deleteListing(listingId)).thenRun(() -> {
            plugin.runSync(() -> {
                reservedListings.remove(listingId);
                listings.remove(listingId);
                admin.sendMessage(plugin.msg("&aRemoved listing &e#" + listingId + "&a."));
            });
        }).exceptionally(ex -> {
            plugin.runSync(() -> {
                reservedListings.remove(listingId);
                admin.sendMessage(plugin.msg("&cFailed to remove listing from database."));
            });
            plugin.getLogger().severe("Failed to admin-remove listing " + listingId);
            ex.printStackTrace();
            return null;
        });
    }

    public void claimPaymentsAsync(Player player) {
        UUID uuid = player.getUniqueId();
        databaseManager.supplyAsync(() -> {
            List<PendingPayment> payments = databaseManager.getPendingPayments(uuid);
            List<UnclaimedItem> items = databaseManager.getUnclaimedItems(uuid);
            return new ClaimData(payments, items);
        }).thenAccept(data -> {
            plugin.runSync(() -> {
                Player onlinePlayer = Bukkit.getPlayer(uuid);
                if (onlinePlayer == null || !onlinePlayer.isOnline()) return;

                List<PendingPayment> payments = data.getPayments();
                List<UnclaimedItem> items = data.getItems();

                if (payments.isEmpty() && items.isEmpty()) {
                    onlinePlayer.sendMessage(plugin.msg("&eYou have nothing to claim."));
                    return;
                }

                int claimedPayments = 0;
                int claimedItems = 0;

                for (PendingPayment payment : payments) {
                    ItemStack paymentItem = new ItemStack(payment.getMaterial(), payment.getAmount());
                    Map<Integer, ItemStack> leftovers = onlinePlayer.getInventory().addItem(paymentItem);
                    for (ItemStack leftover : leftovers.values()) {
                        onlinePlayer.getWorld().dropItemNaturally(onlinePlayer.getLocation(), leftover);
                    }
                    databaseManager.runAsync(() -> databaseManager.deletePayment(payment.getId()));
                    claimedPayments++;
                }

                for (UnclaimedItem item : items) {
                    Map<Integer, ItemStack> leftovers = onlinePlayer.getInventory().addItem(item.getItem());
                    for (ItemStack leftover : leftovers.values()) {
                        onlinePlayer.getWorld().dropItemNaturally(onlinePlayer.getLocation(), leftover);
                    }
                    databaseManager.runAsync(() -> databaseManager.deleteUnclaimedItem(item.getId()));
                    claimedItems++;
                }

                if (claimedPayments > 0 && claimedItems > 0) {
                    onlinePlayer.sendMessage(plugin.msg("&aClaimed &e" + claimedPayments + " &apending payment(s) and &e" + claimedItems + " &aitem(s)."));
                } else if (claimedPayments > 0) {
                    onlinePlayer.sendMessage(plugin.msg("&aClaimed &e" + claimedPayments + " &apending payment(s)."));
                } else {
                    onlinePlayer.sendMessage(plugin.msg("&aClaimed &e" + claimedItems + " &aitem(s)."));
                }
            });
        }).exceptionally(ex -> {
            plugin.runSync(() -> {
                Player onlinePlayer = Bukkit.getPlayer(uuid);
                if (onlinePlayer != null && onlinePlayer.isOnline()) {
                    onlinePlayer.sendMessage(plugin.msg("&cFailed to claim payments/items."));
                }
            });
            ex.printStackTrace();
            return null;
        });
    }

    public void buyListing(Player buyer, int listingId) {
        Listing listing = listings.get(listingId);
        if (listing == null) {
            buyer.sendMessage(plugin.msg("&cThat listing no longer exists."));
            return;
        }

        if (listing.getSellerUuid().equals(buyer.getUniqueId())) {
            buyer.sendMessage(plugin.msg("&cYou cannot buy your own listing."));
            return;
        }

        if (!InventoryUtils.has(buyer.getInventory(), listing.getPriceMaterial(), listing.getPriceAmount())) {
            buyer.sendMessage(plugin.msg("&cYou do not have enough &e" + listing.getPriceMaterial().name() + "&c."));
            return;
        }

        if (!reservedListings.add(listingId)) {
            buyer.sendMessage(plugin.msg("&eThat listing is already being purchased or cancelled."));
            return;
        }

        // Deduct payment first
        InventoryUtils.remove(buyer.getInventory(), listing.getPriceMaterial(), listing.getPriceAmount());

        databaseManager.runAsync(() -> databaseManager.completePurchase(listing, buyer.getUniqueId(), buyer.getName())).thenRun(() -> {
            plugin.runSync(() -> {
                reservedListings.remove(listingId);
                listings.remove(listingId);

                Player onlineBuyer = Bukkit.getPlayer(buyer.getUniqueId());
                if (onlineBuyer != null && onlineBuyer.isOnline()) {
                    Map<Integer, ItemStack> leftovers = onlineBuyer.getInventory().addItem(listing.getItem());
                    for (ItemStack leftover : leftovers.values()) {
                        onlineBuyer.getWorld().dropItemNaturally(onlineBuyer.getLocation(), leftover);
                    }
                    onlineBuyer.sendMessage(plugin.msg("&aPurchase successful."));
                } else {
                    databaseManager.runAsync(() -> databaseManager.insertUnclaimedItem(buyer.getUniqueId(), listing.getItem()));
                }

                Player seller = Bukkit.getPlayer(listing.getSellerUuid());
                if (seller != null && seller.isOnline()) {
                    seller.sendMessage(plugin.msg("&aYour listing &e#" + listing.getId() + " &asold. Use &e/ah claim &ato get paid."));
                }
            });
        }).exceptionally(ex -> {
            plugin.runSync(() -> {
                reservedListings.remove(listingId);

                Player onlineBuyer = Bukkit.getPlayer(buyer.getUniqueId());
                if (onlineBuyer != null && onlineBuyer.isOnline()) {
                    Map<Integer, ItemStack> leftovers = onlineBuyer.getInventory().addItem(new ItemStack(listing.getPriceMaterial(), listing.getPriceAmount()));
                    for (ItemStack leftover : leftovers.values()) {
                        onlineBuyer.getWorld().dropItemNaturally(onlineBuyer.getLocation(), leftover);
                    }
                    onlineBuyer.sendMessage(plugin.msg("&cPurchase failed due to a database error. Your payment has been refunded."));
                } else {
                    databaseManager.runAsync(() -> databaseManager.insertPendingPayment(buyer.getUniqueId(), listing.getPriceMaterial(), listing.getPriceAmount()));
                }
            });
            plugin.getLogger().severe("Critical: purchase DB transaction failed for listing " + listingId);
            ex.printStackTrace();
            return null;
        });
    }

    private static class ClaimData {
        private final List<PendingPayment> payments;
        private final List<UnclaimedItem> items;

        public ClaimData(List<PendingPayment> payments, List<UnclaimedItem> items) {
            this.payments = payments;
            this.items = items;
        }

        public List<PendingPayment> getPayments() {
            return payments;
        }

        public List<UnclaimedItem> getItems() {
            return items;
        }
    }
}
