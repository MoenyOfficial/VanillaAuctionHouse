package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.HashMap;
import java.util.Map;

public final class InventoryUtils {

    private InventoryUtils() {
    }

    public static int count(PlayerInventory inventory, Material material) {
        int total = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == material) {
                total += item.getAmount();
            }
        }
        return total;
    }

    public static boolean has(PlayerInventory inventory, Material material, int amount) {
        return count(inventory, material) >= amount;
    }

    public static void remove(PlayerInventory inventory, Material material, int amount) {
        int remaining = amount;

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType() != material) {
                continue;
            }

            int stackAmount = item.getAmount();
            if (stackAmount <= remaining) {
                inventory.setItem(slot, null);
                remaining -= stackAmount;
            } else {
                item.setAmount(stackAmount - remaining);
                inventory.setItem(slot, item);
                return;
            }

            if (remaining <= 0) {
                return;
            }
        }
    }

    public static Map<Integer, ItemStack> addOrDrop(PlayerInventory inventory, ItemStack itemToGive) {
        return inventory.addItem(itemToGive);
    }

    public static boolean canFit(PlayerInventory inventory, ItemStack item) {
        int room = 0;
        for (ItemStack slotItem : inventory.getStorageContents()) {
            if (slotItem == null || slotItem.getType() == Material.AIR) {
                room += item.getMaxStackSize();
            } else if (slotItem.isSimilar(item)) {
                room += Math.max(0, slotItem.getMaxStackSize() - slotItem.getAmount());
            }
            if (room >= item.getAmount()) {
                return true;
            }
        }
        return room >= item.getAmount();
    }

    public static ItemStack getFillerItem() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            item.setItemMeta(meta);
        }
        return item;
    }

    public static String formatMaterialName(Material material) {
        String name = material.name().toLowerCase().replace('_', ' ');
        String[] words = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
            }
        }
        return sb.toString().trim();
    }
}
