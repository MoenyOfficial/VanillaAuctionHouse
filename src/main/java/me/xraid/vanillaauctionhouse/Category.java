package me.xraid.vanillaauctionhouse;

import org.bukkit.Material;

public enum Category {
    ALL,
    BLOCKS,
    TOOLS,
    WEAPONS,
    ARMOR,
    FOOD,
    MISC;

    public boolean matches(Material material) {
        if (this == ALL) {
            return true;
        }

        String name = material.name();

        return switch (this) {
            case BLOCKS -> material.isBlock();
            case TOOLS -> name.endsWith("_PICKAXE") || name.endsWith("_AXE") || name.endsWith("_SHOVEL")
                    || name.endsWith("_HOE") || name.endsWith("_SHEARS") || name.equals("FLINT_AND_STEEL");
            case WEAPONS -> name.endsWith("_SWORD") || name.equals("BOW") || name.equals("CROSSBOW")
                    || name.equals("TRIDENT") || name.equals("MACE");
            case ARMOR -> name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                    || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")
                    || name.equals("ELYTRA") || name.equals("SHIELD");
            case FOOD -> material.isEdible();
            case MISC -> !material.isBlock()
                    && !name.endsWith("_PICKAXE") && !name.endsWith("_AXE") && !name.endsWith("_SHOVEL")
                    && !name.endsWith("_HOE") && !name.endsWith("_SHEARS") && !name.equals("FLINT_AND_STEEL")
                    && !name.endsWith("_SWORD") && !name.equals("BOW") && !name.equals("CROSSBOW")
                    && !name.equals("TRIDENT") && !name.equals("MACE")
                    && !name.endsWith("_HELMET") && !name.endsWith("_CHESTPLATE")
                    && !name.endsWith("_LEGGINGS") && !name.endsWith("_BOOTS")
                    && !name.equals("ELYTRA") && !name.equals("SHIELD")
                    && !material.isEdible();
            default -> true;
        };
    }

    public Category next() {
        Category[] values = values();
        int nextIndex = (ordinal() + 1) % values.length;
        return values[nextIndex];
    }
}
