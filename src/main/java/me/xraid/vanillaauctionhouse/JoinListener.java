package me.xraid.vanillaauctionhouse;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public final class JoinListener implements Listener {

    private final VanillaAuctionHouse plugin;

    public JoinListener(VanillaAuctionHouse plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        plugin.getDatabaseManager().supplyAsync(() -> {
            int payments = plugin.getDatabaseManager().countPendingPayments(uuid);
            int items = plugin.getDatabaseManager().countUnclaimedItems(uuid);
            return new int[]{payments, items};
        }).thenAccept(counts -> {
            int payments = counts[0];
            int items = counts[1];
            if (payments > 0 || items > 0) {
                plugin.runSync(() -> {
                    if (event.getPlayer().isOnline()) {
                        event.getPlayer().sendMessage(plugin.msg("&aYou have things to claim! Use &e/ah claim &ato retrieve:"));
                        if (payments > 0) {
                            event.getPlayer().sendMessage(plugin.msg(" &8- &e" + payments + " &apending payment(s)"));
                        }
                        if (items > 0) {
                            event.getPlayer().sendMessage(plugin.msg(" &8- &e" + items + " &acancelled/unclaimed item(s)"));
                        }
                    }
                });
            }
        }).exceptionally(ex -> {
            ex.printStackTrace();
            return null;
        });
    }
}
