package com.lifesteal.teams;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Represents a single team. Kept as a plain data holder -
 * all the logic for creating/joining/etc lives in TeamManager.
 */
public class Team {

    private final UUID id;
    private String name;
    private UUID owner;
    private final Set<UUID> members = new LinkedHashSet<>();
    private Location home;
    private boolean pvpEnabled;
    private int memberLimit;
    private ItemStack[] storageContents = new ItemStack[54];

    public Team(UUID id, String name, UUID owner, boolean pvpDisabledByDefault) {
        this.id = id;
        this.name = name;
        this.owner = owner;
        this.members.add(owner);
        this.pvpEnabled = !pvpDisabledByDefault;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public UUID getOwner() {
        return owner;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
    }

    public Set<UUID> getMembers() {
        return members;
    }

    public boolean isMember(UUID uuid) {
        return members.contains(uuid);
    }

    public boolean isOwner(UUID uuid) {
        return owner.equals(uuid);
    }

    public Location getHome() {
        return home;
    }

    public void setHome(Location home) {
        this.home = home;
    }

    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public void setPvpEnabled(boolean pvpEnabled) {
        this.pvpEnabled = pvpEnabled;
    }

    public int getMemberLimit() {
        return memberLimit;
    }

    public void setMemberLimit(int memberLimit) {
        this.memberLimit = memberLimit;
    }

    public ItemStack[] getStorageContents() {
        return storageContents;
    }

    public void setStorageContents(ItemStack[] storageContents) {
        this.storageContents = storageContents != null && storageContents.length == 54
                ? storageContents : new ItemStack[54];
    }
}
