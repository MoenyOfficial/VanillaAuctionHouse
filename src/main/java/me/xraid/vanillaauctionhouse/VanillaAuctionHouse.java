package me.xraid.vanillaauctionhouse;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;

public final class VanillaAuctionHouse extends JavaPlugin {

    private DatabaseManager databaseManager;
    private AuctionManager auctionManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.databaseManager = new DatabaseManager(this);
        this.databaseManager.init();

        this.auctionManager = new AuctionManager(this, databaseManager);
        this.auctionManager.loadListingsAsync();

        AhCommand ahCommand = new AhCommand(this);
        getCommand("ah").setExecutor(ahCommand);
        getCommand("ah").setTabCompleter(ahCommand);

        getServer().getPluginManager().registerEvents(new AhListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinListener(this), this);

        getLogger().info("VanillaAuctionHouse enabled.");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.shutdown();
        }
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public AuctionManager getAuctionManager() {
        return auctionManager;
    }

    public void runSync(Runnable runnable) {
        Bukkit.getScheduler().runTask(this, runnable);
    }

    public String msg(String message) {
        String prefix = getConfig().getString("messages.prefix", "&6[VAH] &r");
        return ChatColor.translateAlternateColorCodes('&', prefix + message);
    }
}
