package me.xraid.vanillaauctionhouse;

import org.bukkit.inventory.ItemStack;

public final class UnclaimedItem {
    private final int id;
    private final ItemStack item;
    private final long createdAt;

    public UnclaimedItem(int id, ItemStack item, long createdAt) {
        this.id = id;
        this.item = item;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public ItemStack getItem() {
        return item;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
