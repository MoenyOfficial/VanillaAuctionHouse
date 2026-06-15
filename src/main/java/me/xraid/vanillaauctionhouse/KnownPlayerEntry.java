package me.xraid.vanillaauctionhouse;

import java.util.UUID;

public final class KnownPlayerEntry {

    private final UUID uuid;
    private final String name;
    private final long lastSeen;

    public KnownPlayerEntry(UUID uuid, String name, long lastSeen) {
        this.uuid = uuid;
        this.name = name;
        this.lastSeen = lastSeen;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public long getLastSeen() {
        return lastSeen;
    }
}
