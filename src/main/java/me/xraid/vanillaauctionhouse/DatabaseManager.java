package me.xraid.vanillaauctionhouse;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public final class DatabaseManager {

    private final VanillaAuctionHouse plugin;
    private HikariDataSource dataSource;
    private Path tradesLogFile;

    public DatabaseManager(VanillaAuctionHouse plugin) {
        this.plugin = plugin;
    }

    public void init() {
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            this.tradesLogFile = plugin.getDataFolder().toPath().resolve("trades.log");

            String dbType = plugin.getConfig().getString("database.type", "sqlite");
            HikariConfig config = new HikariConfig();

            if (dbType.equalsIgnoreCase("mysql")) {
                String host = plugin.getConfig().getString("database.host", "localhost");
                int port = plugin.getConfig().getInt("database.port", 3306);
                String database = plugin.getConfig().getString("database.name", "vah");
                String username = plugin.getConfig().getString("database.username", "root");
                String password = plugin.getConfig().getString("database.password", "");

                config.setDriverClassName("com.mysql.cj.jdbc.Driver");
                config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
                config.setUsername(username);
                config.setPassword(password);
                config.setMaximumPoolSize(10);
                config.setMinimumIdle(2);
                config.setPoolName("VAH-Hikari-MySQL");
                config.setConnectionTimeout(10000);
                config.setIdleTimeout(600000);
                config.setMaxLifetime(1800000);
            } else {
                config.setDriverClassName("org.sqlite.JDBC");
                config.setJdbcUrl("jdbc:sqlite:" + plugin.getDataFolder().toPath().resolve("database.db").toAbsolutePath());
                config.setMaximumPoolSize(1);
                config.setPoolName("VAH-Hikari-SQLite");
            }

            this.dataSource = new HikariDataSource(config);

            createTables();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    public <T> java.util.concurrent.CompletableFuture<T> supplyAsync(Supplier<T> supplier) {
        return java.util.concurrent.CompletableFuture.supplyAsync(supplier);
    }

    public java.util.concurrent.CompletableFuture<Void> runAsync(Runnable runnable) {
        return java.util.concurrent.CompletableFuture.runAsync(runnable);
    }

    private Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    private void createTables() throws SQLException {
        boolean isSQLite = plugin.getConfig().getString("database.type", "sqlite").equalsIgnoreCase("sqlite");
        String autoIncrement = isSQLite ? "INTEGER PRIMARY KEY AUTOINCREMENT" : "INT PRIMARY KEY AUTO_INCREMENT";

        String listings = String.format("""
                CREATE TABLE IF NOT EXISTS vah_listings (
                    id %s,
                    seller_uuid VARCHAR(36) NOT NULL,
                    seller_name VARCHAR(64) NOT NULL,
                    item_data LONGTEXT NOT NULL,
                    price_material VARCHAR(64) NOT NULL,
                    price_amount INT NOT NULL,
                    created_at BIGINT NOT NULL
                )
                """, autoIncrement);

        String payments = String.format("""
                CREATE TABLE IF NOT EXISTS vah_payments (
                    id %s,
                    seller_uuid VARCHAR(36) NOT NULL,
                    material VARCHAR(64) NOT NULL,
                    amount INT NOT NULL,
                    created_at BIGINT NOT NULL
                )
                """, autoIncrement);

        String history = String.format("""
                CREATE TABLE IF NOT EXISTS vah_history (
                    id %s,
                    buyer_uuid VARCHAR(36) NOT NULL,
                    buyer_name VARCHAR(64) NOT NULL,
                    seller_uuid VARCHAR(36) NOT NULL,
                    seller_name VARCHAR(64) NOT NULL,
                    item_data LONGTEXT NOT NULL,
                    price_material VARCHAR(64) NOT NULL,
                    price_amount INT NOT NULL,
                    bought_at BIGINT NOT NULL
                )
                """, autoIncrement);

        String unclaimed = String.format("""
                CREATE TABLE IF NOT EXISTS vah_unclaimed_items (
                    id %s,
                    player_uuid VARCHAR(36) NOT NULL,
                    item_data LONGTEXT NOT NULL,
                    created_at BIGINT NOT NULL
                )
                """, autoIncrement);

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(listings);
            statement.executeUpdate(payments);
            statement.executeUpdate(history);
            statement.executeUpdate(unclaimed);
        }
    }

    public List<Listing> loadListings() {
        List<Listing> result = new ArrayList<>();
        String sql = "SELECT * FROM vah_listings";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Listing listing = new Listing(
                        rs.getInt("id"),
                        UUID.fromString(rs.getString("seller_uuid")),
                        rs.getString("seller_name"),
                        ItemSerialization.deserialize(rs.getString("item_data")),
                        Material.valueOf(rs.getString("price_material")),
                        rs.getInt("price_amount"),
                        rs.getLong("created_at")
                );
                result.add(listing);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load listings", e);
        }

        return result;
    }

    public int insertListing(Listing listing) {
        String sql = "INSERT INTO vah_listings (seller_uuid, seller_name, item_data, price_material, price_amount, created_at) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, listing.getSellerUuid().toString());
            ps.setString(2, listing.getSellerName());
            ps.setString(3, ItemSerialization.serialize(listing.getItem()));
            ps.setString(4, listing.getPriceMaterial().name());
            ps.setInt(5, listing.getPriceAmount());
            ps.setLong(6, listing.getCreatedAt());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            throw new SQLException("No generated key returned");
        } catch (Exception e) {
            throw new RuntimeException("Failed to insert listing", e);
        }
    }

    public boolean deleteListing(int id) {
        String sql = "DELETE FROM vah_listings WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete listing", e);
        }
    }

    public void completePurchase(Listing listing, UUID buyerUuid, String buyerName) {
        String deleteListing = "DELETE FROM vah_listings WHERE id = ?";
        String insertPayment = "INSERT INTO vah_payments (seller_uuid, material, amount, created_at) VALUES (?, ?, ?, ?)";
        String insertHistory = "INSERT INTO vah_history (buyer_uuid, buyer_name, seller_uuid, seller_name, item_data, price_material, price_amount, bought_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);

            try (PreparedStatement deletePs = connection.prepareStatement(deleteListing);
                 PreparedStatement paymentPs = connection.prepareStatement(insertPayment);
                 PreparedStatement historyPs = connection.prepareStatement(insertHistory)) {

                deletePs.setInt(1, listing.getId());
                int affected = deletePs.executeUpdate();
                if (affected == 0) {
                    throw new SQLException("Listing no longer exists in database");
                }

                paymentPs.setString(1, listing.getSellerUuid().toString());
                paymentPs.setString(2, listing.getPriceMaterial().name());
                paymentPs.setInt(3, listing.getPriceAmount());
                paymentPs.setLong(4, System.currentTimeMillis());
                paymentPs.executeUpdate();

                historyPs.setString(1, buyerUuid.toString());
                historyPs.setString(2, buyerName);
                historyPs.setString(3, listing.getSellerUuid().toString());
                historyPs.setString(4, listing.getSellerName());
                historyPs.setString(5, ItemSerialization.serialize(listing.getItem()));
                historyPs.setString(6, listing.getPriceMaterial().name());
                historyPs.setInt(7, listing.getPriceAmount());
                historyPs.setLong(8, System.currentTimeMillis());
                historyPs.executeUpdate();

                connection.commit();
                appendTradeLog(buyerName, listing);
            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to complete purchase", e);
        }
    }

    public List<PendingPayment> getPendingPayments(UUID sellerUuid) {
        List<PendingPayment> result = new ArrayList<>();
        String sql = "SELECT * FROM vah_payments WHERE seller_uuid = ? ORDER BY id ASC";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, sellerUuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new PendingPayment(
                            rs.getInt("id"),
                            Material.valueOf(rs.getString("material")),
                            rs.getInt("amount"),
                            rs.getLong("created_at")
                    ));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load pending payments", e);
        }

        return result;
    }

    public int countPendingPayments(UUID sellerUuid) {
        String sql = "SELECT COUNT(*) FROM vah_payments WHERE seller_uuid = ?";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, sellerUuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to count pending payments", e);
        }

        return 0;
    }

    public void deletePayment(int paymentId) {
        String sql = "DELETE FROM vah_payments WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, paymentId);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete payment", e);
        }
    }

    public List<SaleHistoryEntry> getSellerHistory(UUID sellerUuid, int offset, int limit) {
        List<SaleHistoryEntry> result = new ArrayList<>();
        String sql = "SELECT * FROM vah_history WHERE seller_uuid = ? ORDER BY id DESC LIMIT ? OFFSET ?";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, sellerUuid.toString());
            ps.setInt(2, limit);
            ps.setInt(3, offset);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new SaleHistoryEntry(
                            rs.getInt("id"),
                            rs.getString("buyer_name"),
                            rs.getString("seller_name"),
                            ItemSerialization.deserialize(rs.getString("item_data")),
                            Material.valueOf(rs.getString("price_material")),
                            rs.getInt("price_amount"),
                            rs.getLong("bought_at")
                    ));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load seller history", e);
        }

        return result;
    }

    public int countSellerHistory(UUID sellerUuid) {
        String sql = "SELECT COUNT(*) FROM vah_history WHERE seller_uuid = ?";

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, sellerUuid.toString());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to count seller history", e);
        }

        return 0;
    }

    public List<KnownPlayerEntry> getKnownPlayers(int offset, int limit) {
        List<KnownPlayerEntry> result = new ArrayList<>();

        String sql = """
                SELECT player_uuid, player_name, MAX(last_seen) AS last_seen
                FROM (
                    SELECT seller_uuid AS player_uuid, seller_name AS player_name, created_at AS last_seen FROM vah_listings
                    UNION ALL
                    SELECT seller_uuid AS player_uuid, seller_name AS player_name, bought_at AS last_seen FROM vah_history
                    UNION ALL
                    SELECT buyer_uuid AS player_uuid, buyer_name AS player_name, bought_at AS last_seen FROM vah_history
                ) p
                GROUP BY player_uuid, player_name
                ORDER BY last_seen DESC
                LIMIT ? OFFSET ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new KnownPlayerEntry(
                            UUID.fromString(rs.getString("player_uuid")),
                            rs.getString("player_name"),
                            rs.getLong("last_seen")
                    ));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load known players", e);
        }

        return result;
    }

    private void appendTradeLog(String buyerName, Listing listing) {
        try {
            String line = System.currentTimeMillis()
                    + " | buyer=" + buyerName
                    + " | seller=" + listing.getSellerName()
                    + " | listingId=" + listing.getId()
                    + " | price=" + listing.getPriceAmount() + "x" + listing.getPriceMaterial().name()
                    + System.lineSeparator();

            Files.writeString(
                    tradesLogFile,
                    line,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to write trades.log: " + e.getMessage());
        }
    }

    public void insertUnclaimedItem(UUID playerUuid, ItemStack item) {
        String sql = "INSERT INTO vah_unclaimed_items (player_uuid, item_data, created_at) VALUES (?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, ItemSerialization.serialize(item));
            ps.setLong(3, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to insert unclaimed item", e);
        }
    }

    public List<UnclaimedItem> getUnclaimedItems(UUID playerUuid) {
        List<UnclaimedItem> result = new ArrayList<>();
        String sql = "SELECT * FROM vah_unclaimed_items WHERE player_uuid = ? ORDER BY id ASC";
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        result.add(new UnclaimedItem(
                                rs.getInt("id"),
                                ItemSerialization.deserialize(rs.getString("item_data")),
                                rs.getLong("created_at")
                        ));
                    } catch (Exception e) {
                        plugin.getLogger().severe("Failed to deserialize unclaimed item with ID " + rs.getInt("id") + ": " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to get unclaimed items", e);
        }
        return result;
    }

    public int countUnclaimedItems(UUID playerUuid) {
        String sql = "SELECT COUNT(*) FROM vah_unclaimed_items WHERE player_uuid = ?";
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to count unclaimed items", e);
        }
        return 0;
    }

    public void deleteUnclaimedItem(int id) {
        String sql = "DELETE FROM vah_unclaimed_items WHERE id = ?";
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete unclaimed item", e);
        }
    }

    public void insertPendingPayment(UUID playerUuid, Material material, int amount) {
        String sql = "INSERT INTO vah_payments (seller_uuid, material, amount, created_at) VALUES (?, ?, ?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, material.name());
            ps.setInt(3, amount);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("Failed to insert pending payment", e);
        }
    }
}
