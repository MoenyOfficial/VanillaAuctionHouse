package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class Listing {

    private final int id;
    private final UUID sellerUuid;
    private final String sellerName;
    private final ItemStack item;
    private final Material priceMaterial;
    private final int priceAmount;
    private final long createdAt;

    public Listing(int id, UUID sellerUuid, String sellerName, ItemStack item, Material priceMaterial, int priceAmount, long createdAt) {
        this.id = id;
        this.sellerUuid = sellerUuid;
        this.sellerName = sellerName;
        this.item = item.clone();
        this.priceMaterial = priceMaterial;
        this.priceAmount = priceAmount;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public UUID getSellerUuid() {
        return sellerUuid;
    }

    public String getSellerName() {
        return sellerName;
    }

    public ItemStack getItem() {
        return item.clone();
    }

    public Material getPriceMaterial() {
        return priceMaterial;
    }

    public int getPriceAmount() {
        return priceAmount;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
