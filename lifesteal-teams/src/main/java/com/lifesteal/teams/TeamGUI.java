package com.lifesteal.teams;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple 9-slot inventory menu for managing a team:
 * - Slot 2: toggle PvP on/off
 * - Slot 4: team info (name, members)
 * - Slot 6: teleport to team home
 */
public class TeamGUI {

    public static final String TITLE = ChatColor.DARK_AQUA + "Team Menu";
    public static final String SETTINGS_TITLE = ChatColor.DARK_AQUA + "Team Settings";
    public static final String STORAGE_TITLE = ChatColor.DARK_AQUA + "Team Ender Chest";

    public enum MenuType { MAIN, SETTINGS }

    public static class MenuHolder implements org.bukkit.inventory.InventoryHolder {
        private final MenuType type;
        private Inventory inventory;

        public MenuHolder(MenuType type) { this.type = type; }
        public MenuType getType() { return type; }
        public void setInventory(Inventory inventory) { this.inventory = inventory; }
        @Override public Inventory getInventory() { return inventory; }
    }

    public static void open(Player player, TeamManager teamManager, JavaPlugin plugin) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.getConfig().getString("messages.not-in-team", "&cYou are not in a team.")));
            return;
        }

        MenuHolder holder = new MenuHolder(MenuType.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 27, TITLE);
        holder.setInventory(inv);

        // PvP toggle
        Material pvpMaterial = team.isPvpEnabled() ? Material.RED_WOOL : Material.LIME_WOOL;
        ItemStack pvpItem = new ItemStack(pvpMaterial);
        ItemMeta pvpMeta = pvpItem.getItemMeta();
        pvpMeta.setDisplayName(ChatColor.YELLOW + "Team PvP: " +
                (team.isPvpEnabled() ? ChatColor.RED + "ON" : ChatColor.GREEN + "OFF"));
        List<String> pvpLore = new ArrayList<>();
        pvpLore.add(ChatColor.GRAY + "Click to toggle whether");
        pvpLore.add(ChatColor.GRAY + "teammates can hurt each other.");
        pvpMeta.setLore(pvpLore);
        pvpItem.setItemMeta(pvpMeta);
        inv.setItem(10, pvpItem);

        // Team info
        ItemStack infoItem = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta infoMeta = infoItem.getItemMeta();
        infoMeta.setDisplayName(ChatColor.AQUA + team.getName());
        List<String> infoLore = new ArrayList<>();
        infoLore.add(ChatColor.GRAY + "Members: " + team.getMembers().size() + " / " + team.getMemberLimit());
        for (var memberId : team.getMembers()) {
            String name = Bukkit.getOfflinePlayer(memberId).getName();
            infoLore.add(ChatColor.WHITE + "- " + (name != null ? name : memberId.toString()));
        }
        infoMeta.setLore(infoLore);
        infoItem.setItemMeta(infoMeta);
        inv.setItem(13, infoItem);

        // Team home
        ItemStack homeItem = new ItemStack(Material.RED_BED);
        ItemMeta homeMeta = homeItem.getItemMeta();
        homeMeta.setDisplayName(ChatColor.GOLD + "Team Home");
        List<String> homeLore = new ArrayList<>();
        homeLore.add(team.getHome() != null
                ? ChatColor.GRAY + "Click to teleport"
                : ChatColor.RED + "Not set yet");
        homeMeta.setLore(homeLore);
        homeItem.setItemMeta(homeMeta);
        inv.setItem(16, homeItem);

        ItemStack storageItem = new ItemStack(Material.ENDER_CHEST);
        ItemMeta storageMeta = storageItem.getItemMeta();
        storageMeta.setDisplayName(ChatColor.LIGHT_PURPLE + "Team Ender Chest");
        storageMeta.setLore(List.of(ChatColor.GRAY + "Open shared team storage."));
        storageItem.setItemMeta(storageMeta);
        inv.setItem(11, storageItem);

        ItemStack settingsItem = new ItemStack(Material.COMPARATOR);
        ItemMeta settingsMeta = settingsItem.getItemMeta();
        settingsMeta.setDisplayName(ChatColor.BLUE + "Team Settings");
        settingsMeta.setLore(List.of(ChatColor.GRAY + "Members: " + team.getMembers().size() + " / " + team.getMemberLimit(),
            ChatColor.GRAY + "Owner controls"));
        settingsItem.setItemMeta(settingsMeta);
        inv.setItem(15, settingsItem);

        player.openInventory(inv);
    }

    public static void openSettings(Player player, TeamManager teamManager, JavaPlugin plugin) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.getConfig().getString("messages.not-in-team", "&cYou are not in a team.")));
            return;
        }
        MenuHolder holder = new MenuHolder(MenuType.SETTINGS);
        Inventory inv = Bukkit.createInventory(holder, 27, SETTINGS_TITLE);
        holder.setInventory(inv);

        ItemStack decrease = new ItemStack(Material.RED_CONCRETE);
        ItemMeta decreaseMeta = decrease.getItemMeta();
        decreaseMeta.setDisplayName(ChatColor.RED + "Decrease member limit");
        decrease.setItemMeta(decreaseMeta);
        inv.setItem(11, decrease);

        ItemStack info = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta infoMeta = info.getItemMeta();
        infoMeta.setDisplayName(ChatColor.AQUA + "Members: " + team.getMembers().size() + " / " + team.getMemberLimit());
        infoMeta.setLore(List.of(ChatColor.GRAY + "The owner can change this limit."));
        info.setItemMeta(infoMeta);
        inv.setItem(13, info);

        ItemStack increase = new ItemStack(Material.GREEN_CONCRETE);
        ItemMeta increaseMeta = increase.getItemMeta();
        increaseMeta.setDisplayName(ChatColor.GREEN + "Increase member limit");
        increase.setItemMeta(increaseMeta);
        inv.setItem(15, increase);
        player.openInventory(inv);
    }

    public static void openStorage(Player player, TeamManager teamManager, JavaPlugin plugin) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&',
                    plugin.getConfig().getString("messages.not-in-team", "&cYou are not in a team.")));
            return;
        }
        Inventory inventory = teamManager.getTeamStorage(team.getId());
        if (inventory == null) {
            player.sendMessage(ChatColor.RED + "Team storage is unavailable.");
            return;
        }
        player.openInventory(inventory);
    }
}
