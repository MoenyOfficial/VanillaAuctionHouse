package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public final class SaleHistoryEntry {

    private final int id;
    private final String buyerName;
    private final String sellerName;
    private final ItemStack item;
    private final Material priceMaterial;
    private final int priceAmount;
    private final long boughtAt;

    public SaleHistoryEntry(int id, String buyerName, String sellerName, ItemStack item, Material priceMaterial, int priceAmount, long boughtAt) {
        this.id = id;
        this.buyerName = buyerName;
        this.sellerName = sellerName;
        this.item = item.clone();
        this.priceMaterial = priceMaterial;
        this.priceAmount = priceAmount;
        this.boughtAt = boughtAt;
    }

    public int getId() {
        return id;
    }

    public String getBuyerName() {
        return buyerName;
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

    public long getBoughtAt() {
        return boughtAt;
    }
}
