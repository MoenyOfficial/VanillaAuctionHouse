package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;

public final class PendingPayment {

    private final int id;
    private final Material material;
    private final int amount;
    private final long createdAt;

    public PendingPayment(int id, Material material, int amount, long createdAt) {
        this.id = id;
        this.material = material;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public Material getMaterial() {
        return material;
    }

    public int getAmount() {
        return amount;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
