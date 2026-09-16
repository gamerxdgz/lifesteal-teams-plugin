package com.lifesteal.teams;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public class TeamStorageHolder implements InventoryHolder {

    private final UUID teamId;
    private Inventory inventory;

    public TeamStorageHolder(UUID teamId) {
        this.teamId = teamId;
    }

    public UUID getTeamId() {
        return teamId;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}