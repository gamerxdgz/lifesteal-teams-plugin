package com.lifesteal.teams;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

public class TeamListener implements Listener {

    private final JavaPlugin plugin;
    private final TeamManager teamManager;

    public TeamListener(JavaPlugin plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    private String msg(String key) {
        String raw = plugin.getConfig().getString("messages." + key, "");
        return ChatColor.translateAlternateColorCodes('&', raw);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getView().getTopInventory().getHolder() instanceof TeamStorageHolder storageHolder) {
            Team team = teamManager.getTeam(player.getUniqueId());
            if (team == null || !team.getId().equals(storageHolder.getTeamId())) {
                event.setCancelled(true);
                player.closeInventory();
            }
            return;
        }

        if (!(event.getView().getTopInventory().getHolder() instanceof TeamGUI.MenuHolder menuHolder)) {
            return;
        }
        event.setCancelled(true);
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.closeInventory();
            return;
        }

        int slot = event.getRawSlot();

        if (menuHolder.getType() == TeamGUI.MenuType.SETTINGS) {
            if (slot != 11 && slot != 15) return;
            if (!team.isOwner(player.getUniqueId())) {
                player.sendMessage(msg("not-team-owner"));
                return;
            }
            int newLimit = team.getMemberLimit() + (slot == 11 ? -1 : 1);
            if (!teamManager.setMemberLimit(team.getId(), newLimit)) {
                player.sendMessage(msg("invalid-member-limit"));
                return;
            }
            TeamGUI.openSettings(player, teamManager, plugin);
            return;
        }

        if (slot == 10) {
            // PvP toggle - only the owner can change it.
            if (!team.isOwner(player.getUniqueId())) {
                player.sendMessage(msg("not-team-owner"));
                return;
            }
            boolean newState = !team.isPvpEnabled();
            teamManager.setPvp(team.getId(), newState);
            player.sendMessage(newState ? msg("pvp-enabled") : msg("pvp-disabled"));
            TeamGUI.open(player, teamManager, plugin);
        } else if (slot == 11) {
            TeamGUI.openStorage(player, teamManager, plugin);
        } else if (slot == 15) {
            TeamGUI.openSettings(player, teamManager, plugin);
        } else if (slot == 16) {
            if (team.getHome() == null) {
                player.sendMessage(msg("home-not-set"));
                return;
            }
            player.closeInventory();
            player.sendMessage(msg("teleporting-home"));
            player.teleport(team.getHome());
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof TeamStorageHolder storageHolder) {
            if (!(event.getWhoClicked() instanceof Player player)) {
                event.setCancelled(true);
                return;
            }
            Team team = teamManager.getTeam(player.getUniqueId());
            if (team == null || !team.getId().equals(storageHolder.getTeamId())) {
                event.setCancelled(true);
            }
        } else if (event.getView().getTopInventory().getHolder() instanceof TeamGUI.MenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Inventory inventory = event.getView().getTopInventory();
        if (inventory.getHolder() instanceof TeamStorageHolder storageHolder) {
            teamManager.saveTeamStorage(storageHolder.getTeamId(), inventory);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Inventory inventory = event.getPlayer().getOpenInventory().getTopInventory();
        if (inventory.getHolder() instanceof TeamStorageHolder storageHolder) {
            teamManager.saveTeamStorage(storageHolder.getTeamId(), inventory);
        }
    }

    /**
     * Prevents team members from damaging each other while team PvP is disabled.
     */
    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player damager = resolvePlayerDamager(event);
        if (damager == null || damager.equals(victim)) return;

        Team victimTeam = teamManager.getTeam(victim.getUniqueId());
        if (victimTeam == null) return;

        if (victimTeam.isMember(damager.getUniqueId()) && !victimTeam.isPvpEnabled()) {
            event.setCancelled(true);
        }
    }

    private Player resolvePlayerDamager(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p) {
            return p;
        }
        // Handle projectiles (arrows, tridents, etc) fired by a player.
        if (event.getDamager() instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }
}
