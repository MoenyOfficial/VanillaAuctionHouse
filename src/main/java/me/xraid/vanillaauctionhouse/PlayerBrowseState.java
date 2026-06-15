package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;

public final class PlayerBrowseState {

    private int page = 0;
    private SortMode sortMode = SortMode.NEWEST;
    private Category category = Category.ALL;
    private Material searchMaterial = null;

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = Math.max(0, page);
    }

    public SortMode getSortMode() {
        return sortMode;
    }

    public void setSortMode(SortMode sortMode) {
        this.sortMode = sortMode;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public Material getSearchMaterial() {
        return searchMaterial;
    }

    public void setSearchMaterial(Material searchMaterial) {
        this.searchMaterial = searchMaterial;
    }
}
