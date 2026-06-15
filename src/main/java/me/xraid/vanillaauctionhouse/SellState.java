package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public final class SellState {
    private ItemStack itemToSell;
    private Material priceMaterial = Material.DIAMOND;
    private int priceAmount = 1;
    private boolean refreshing = false;

    public SellState() {
        this.itemToSell = null;
    }

    public SellState(ItemStack itemToSell) {
        this.itemToSell = itemToSell != null ? itemToSell.clone() : null;
    }

    public ItemStack getItemToSell() {
        return itemToSell;
    }

    public void setItemToSell(ItemStack itemToSell) {
        this.itemToSell = itemToSell != null ? itemToSell.clone() : null;
    }

    public Material getPriceMaterial() {
        return priceMaterial;
    }

    public void setPriceMaterial(Material priceMaterial) {
        this.priceMaterial = priceMaterial;
    }

    public int getPriceAmount() {
        return priceAmount;
    }

    public void setPriceAmount(int priceAmount) {
        this.priceAmount = Math.max(1, priceAmount);
    }

    public boolean isRefreshing() {
        return refreshing;
    }

    public void setRefreshing(boolean refreshing) {
        this.refreshing = refreshing;
    }
}
