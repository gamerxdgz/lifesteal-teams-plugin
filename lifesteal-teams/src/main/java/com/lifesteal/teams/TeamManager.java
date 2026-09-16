package com.lifesteal.teams;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class TeamManager {

    /** A pending invite: who was invited, to which team, and when it expires. */
    public record Invite(UUID teamId, UUID inviter, long expiresAtMillis) {}

    private final JavaPlugin plugin;
    private final File teamsFile;

    private final Map<UUID, Team> teamsById = new HashMap<>();
    private final Map<UUID, UUID> playerToTeam = new HashMap<>(); // player UUID -> team UUID
    private final Map<UUID, Invite> pendingInvites = new HashMap<>(); // invitee UUID -> invite
    private final Map<UUID, Inventory> teamStorage = new HashMap<>();

    public TeamManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.teamsFile = new File(plugin.getDataFolder(), "teams.yml");
        load();
    }

    public boolean isInTeam(UUID player) {
        return playerToTeam.containsKey(player);
    }

    public Team getTeam(UUID player) {
        UUID teamId = playerToTeam.get(player);
        if (teamId == null) return null;
        return teamsById.get(teamId);
    }

    public Team getTeamById(UUID teamId) {
        return teamsById.get(teamId);
    }

    public Team createTeam(UUID owner, String name) {
        UUID id = UUID.randomUUID();
        boolean pvpDisabledByDefault = plugin.getConfig().getBoolean("pvp-disabled-by-default", true);
        Team team = new Team(id, name, owner, pvpDisabledByDefault);
        team.setMemberLimit(getServerMaxTeamSize());
        teamsById.put(id, team);
        playerToTeam.put(owner, id);
        save();
        return team;
    }

    public void sendInvite(UUID teamId, UUID inviter, UUID invitee) {
        long expirySeconds = plugin.getConfig().getLong("invite-expiry-seconds", 60);
        pendingInvites.put(invitee, new Invite(teamId, inviter, System.currentTimeMillis() + expirySeconds * 1000));
    }

    public Invite getPendingInvite(UUID invitee) {
        Invite invite = pendingInvites.get(invitee);
        if (invite == null) return null;
        if (System.currentTimeMillis() > invite.expiresAtMillis()) {
            pendingInvites.remove(invitee);
            return null;
        }
        return invite;
    }

    public void clearPendingInvite(UUID invitee) {
        pendingInvites.remove(invitee);
    }

    public boolean addMember(UUID teamId, UUID player) {
        Team team = teamsById.get(teamId);
        if (team == null) return false;
        if (team.getMembers().contains(player) || team.getMembers().size() >= team.getMemberLimit()) return false;

        team.getMembers().add(player);
        playerToTeam.put(player, teamId);
        save();
        return true;
    }

    /** Removes a player from their team. Returns the team they left, or null if they weren't in one. */
    public Team removeMember(UUID player) {
        UUID teamId = playerToTeam.remove(player);
        if (teamId == null) return null;
        Team team = teamsById.get(teamId);
        if (team == null) return null;

        team.getMembers().remove(player);

        if (team.getMembers().isEmpty()) {
            teamsById.remove(teamId);
        } else if (team.isOwner(player)) {
            // Promote the next member in line to owner.
            UUID newOwner = team.getMembers().iterator().next();
            team.setOwner(newOwner);
        }
        save();
        return team;
    }

    public void disbandTeam(UUID teamId) {
        Team team = teamsById.remove(teamId);
        if (team == null) return;
        Inventory storage = teamStorage.remove(teamId);
        if (storage != null) {
            for (org.bukkit.entity.HumanEntity viewer : new ArrayList<>(storage.getViewers())) {
                viewer.closeInventory();
            }
        }
        for (UUID member : team.getMembers()) {
            playerToTeam.remove(member);
        }
        save();
    }

    public void setHome(UUID teamId, Location location) {
        Team team = teamsById.get(teamId);
        if (team == null) return;
        team.setHome(location);
        save();
    }

    public void setPvp(UUID teamId, boolean enabled) {
        Team team = teamsById.get(teamId);
        if (team == null) return;
        team.setPvpEnabled(enabled);
        save();
    }

    public int getServerMaxTeamSize() {
        return Math.max(1, plugin.getConfig().getInt("max-team-size", 6));
    }

    public boolean setMemberLimit(UUID teamId, int limit) {
        Team team = teamsById.get(teamId);
        if (team == null || limit < team.getMembers().size() || limit > getServerMaxTeamSize()) return false;
        team.setMemberLimit(limit);
        save();
        return true;
    }

    public Inventory getTeamStorage(UUID teamId) {
        Team team = teamsById.get(teamId);
        if (team == null) return null;
        Inventory inventory = teamStorage.get(teamId);
        if (inventory == null) {
            TeamStorageHolder holder = new TeamStorageHolder(teamId);
            inventory = Bukkit.createInventory(holder, 54, TeamGUI.STORAGE_TITLE);
            holder.setInventory(inventory);
            inventory.setContents(team.getStorageContents());
            teamStorage.put(teamId, inventory);
        }
        return inventory;
    }

    public void saveTeamStorage(UUID teamId, Inventory inventory) {
        Team team = teamsById.get(teamId);
        if (team == null || inventory == null) return;
        team.setStorageContents(inventory.getContents());
        save();
    }

    public void saveAll() {
        for (Map.Entry<UUID, Inventory> entry : teamStorage.entrySet()) {
            saveTeamStorage(entry.getKey(), entry.getValue());
        }
        save();
    }

    // ---- persistence ----

    private void save() {
        YamlConfiguration config = new YamlConfiguration();
        for (Team team : teamsById.values()) {
            String path = team.getId().toString();
            config.set(path + ".name", team.getName());
            config.set(path + ".owner", team.getOwner().toString());
            config.set(path + ".pvp", team.isPvpEnabled());
            config.set(path + ".member-limit", team.getMemberLimit());

            List<String> memberStrings = new ArrayList<>();
            for (UUID member : team.getMembers()) {
                memberStrings.add(member.toString());
            }
            config.set(path + ".members", memberStrings);

            Location home = team.getHome();
            if (home != null && home.getWorld() != null) {
                config.set(path + ".home.world", home.getWorld().getName());
                config.set(path + ".home.x", home.getX());
                config.set(path + ".home.y", home.getY());
                config.set(path + ".home.z", home.getZ());
                config.set(path + ".home.yaw", home.getYaw());
                config.set(path + ".home.pitch", home.getPitch());
            }

            config.set(path + ".storage", Arrays.asList(team.getStorageContents()));
        }
        try {
            if (!plugin.getDataFolder().exists()) {
                plugin.getDataFolder().mkdirs();
            }
            config.save(teamsFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save teams.yml", e);
        }
    }

    private void load() {
        if (!teamsFile.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(teamsFile);
        for (String key : config.getKeys(false)) {
            UUID teamId;
            try {
                teamId = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }

            String name = config.getString(key + ".name", "Team");
            String ownerStr = config.getString(key + ".owner");
            if (ownerStr == null) continue;
            UUID owner;
            try {
                owner = UUID.fromString(ownerStr);
            } catch (IllegalArgumentException e) {
                continue;
            }

            Team team = new Team(teamId, name, owner, false);
            team.setPvpEnabled(config.getBoolean(key + ".pvp", false));

            team.getMembers().clear();
            for (String memberStr : config.getStringList(key + ".members")) {
                try {
                    UUID member = UUID.fromString(memberStr);
                    team.getMembers().add(member);
                    playerToTeam.put(member, teamId);
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (team.getMembers().isEmpty()) {
                team.getMembers().add(owner);
                playerToTeam.put(owner, teamId);
            }

            int savedLimit = config.getInt(key + ".member-limit", getServerMaxTeamSize());
            team.setMemberLimit(Math.max(team.getMembers().size(),
                    Math.min(savedLimit, getServerMaxTeamSize())));

            List<?> storedItems = config.getList(key + ".storage");
            if (storedItems != null) {
                ItemStack[] contents = new ItemStack[54];
                for (int slot = 0; slot < Math.min(storedItems.size(), contents.length); slot++) {
                    if (storedItems.get(slot) instanceof ItemStack item) {
                        contents[slot] = item;
                    }
                }
                team.setStorageContents(contents);
            }

            String worldName = config.getString(key + ".home.world");
            if (worldName != null) {
                World world = Bukkit.getWorld(worldName);
                if (world != null) {
                    double x = config.getDouble(key + ".home.x");
                    double y = config.getDouble(key + ".home.y");
                    double z = config.getDouble(key + ".home.z");
                    float yaw = (float) config.getDouble(key + ".home.yaw");
                    float pitch = (float) config.getDouble(key + ".home.pitch");
                    team.setHome(new Location(world, x, y, z, yaw, pitch));
                }
            }

            teamsById.put(teamId, team);
        }
    }
}
