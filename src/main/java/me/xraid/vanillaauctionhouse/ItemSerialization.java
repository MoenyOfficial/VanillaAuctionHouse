package me.xraid.vanillaauctionhouse;

import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

public final class ItemSerialization {

    private ItemSerialization() {
    }

    public static String serialize(ItemStack itemStack) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(output);
        dataOutput.writeObject(itemStack);
        dataOutput.close();
        return Base64.getEncoder().encodeToString(output.toByteArray());
    }

    public static ItemStack deserialize(String base64) throws IOException, ClassNotFoundException {
        ByteArrayInputStream input = new ByteArrayInputStream(Base64.getDecoder().decode(base64));
        BukkitObjectInputStream dataInput = new BukkitObjectInputStream(input);
        ItemStack item = (ItemStack) dataInput.readObject();
        dataInput.close();
        return item;
    }
}
