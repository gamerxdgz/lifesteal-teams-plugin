package com.lifesteal.teams;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class LifeStealTeams extends JavaPlugin implements Listener {
    private final Map<String, Team> teams = new HashMap<>();
    private final Map<UUID, String> invites = new HashMap<>();
    private final Map<UUID, Long> inviteTimes = new HashMap<>();
    private File dataFile;
    private YamlConfiguration data;

    @Override public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "teams.yml");
        loadTeams();
        Bukkit.getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("team")).setExecutor(this);
        Objects.requireNonNull(getCommand("teamec")).setExecutor(this);
        getLogger().info("LifeStealTeams enabled with " + teams.size() + " teams.");
    }

    @Override public void onDisable() { saveTeams(); }

    private String key(String name) { return name.toLowerCase(Locale.ROOT); }
    private Team teamOf(UUID id) {
        for (Team team : teams.values()) if (team.members.contains(id)) return team;
        return null;
    }
    private int maxSize() { return Math.max(2, getConfig().getInt("max-team-size", 6)); }
    private long inviteExpiry() { return Math.max(5, getConfig().getLong("invite-expiry-seconds", 60)); }
    private String color(String s) { return ChatColor.translateAlternateColorCodes('&', s); }
    private void msg(CommandSender sender, String text) {
        sender.sendMessage(color(getConfig().getString("messages.prefix", "&8[&bTeams&8] ") + text));
    }
    private void msg(Player player, String text) { msg((CommandSender) player, text); }

    private void loadTeams() {
        if (!dataFile.exists()) {
            try { getDataFolder().mkdirs(); dataFile.createNewFile(); }
            catch (IOException e) { getLogger().severe("Could not create teams.yml: " + e.getMessage()); }
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = data.getConfigurationSection("teams");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            try {
                Team t = new Team(s.getString("name", id), UUID.fromString(s.getString("owner")));
                for (String member : s.getStringList("members")) t.members.add(UUID.fromString(member));
                t.members.add(t.owner);
                t.maxSize = Math.max(t.members.size(), Math.min(maxSize(), s.getInt("max-size", maxSize())));
                t.pvp = s.getBoolean("pvp", !getConfig().getBoolean("pvp-disabled-by-default", true));
                t.home = readLocation(s.getConfigurationSection("home"));
                // Load storage by indexed slots to preserve empty positions.
                t.storage = new ItemStack[54];
                ConfigurationSection inv = s.getConfigurationSection("storage");
                if (inv != null) for (String slot : inv.getKeys(false)) {
                    int n = Integer.parseInt(slot);
                    if (n >= 0 && n < 54) t.storage[n] = inv.getItemStack(slot);
                }
                teams.put(key(t.name), t);
            } catch (Exception ex) { getLogger().warning("Skipped invalid team entry " + id + ": " + ex.getMessage()); }
        }
    }

    private void saveTeams() {
        if (data == null) data = new YamlConfiguration();
        data.set("teams", null);
        for (Team t : teams.values()) {
            String path = "teams." + key(t.name);
            data.set(path + ".name", t.name);
            data.set(path + ".owner", t.owner.toString());
            data.set(path + ".members", t.members.stream().map(UUID::toString).toList());
            data.set(path + ".max-size", t.maxSize);
            data.set(path + ".pvp", t.pvp);
            writeLocation(path + ".home", t.home);
            data.set(path + ".storage", null);
            for (int i = 0; i < t.storage.length; i++) if (t.storage[i] != null && t.storage[i].getType() != Material.AIR)
                data.set(path + ".storage." + i, t.storage[i]);
        }
        try { data.save(dataFile); }
        catch (IOException e) { getLogger().severe("Could not save teams.yml: " + e.getMessage()); }
    }

    private Location readLocation(ConfigurationSection s) {
        if (s == null) return null;
        var world = Bukkit.getWorld(s.getString("world", ""));
        if (world == null) return null;
        return new Location(world, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                (float) s.getDouble("yaw"), (float) s.getDouble("pitch"));
    }
    private void writeLocation(String path, Location l) {
        data.set(path, null);
        if (l == null || l.getWorld() == null) return;
        data.set(path + ".world", l.getWorld().getName()); data.set(path + ".x", l.getX());
        data.set(path + ".y", l.getY()); data.set(path + ".z", l.getZ());
        data.set(path + ".yaw", l.getYaw()); data.set(path + ".pitch", l.getPitch());
    }

    private static final class Team {
        final String name; final UUID owner; final Set<UUID> members = new LinkedHashSet<>();
        int maxSize; boolean pvp; Location home; ItemStack[] storage = new ItemStack[54];
        Team(String name, UUID owner) { this.name = name; this.owner = owner; members.add(owner); }
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("lifesteal.team.use")) { msg(sender, "&cYou do not have permission."); return true; }
        if (command.getName().equalsIgnoreCase("teamec")) {
            if (!(sender instanceof Player p)) { msg(sender, "&cPlayers only."); return true; }
            openStorage(p); return true;
        }
        if (args.length == 0) { help(sender); return true; }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("accept") || sub.equals("deny")) {
            if (!(sender instanceof Player p)) return true;
            String invited = invites.remove(p.getUniqueId());
            Long time = inviteTimes.remove(p.getUniqueId());
            if (invited == null || time == null || System.currentTimeMillis() - time > inviteExpiry() * 1000) {
                msg(p, "&cYou have no active invitation."); return true;
            }
            Team t = teams.get(invited);
            if (t == null) { msg(p, "&cThat team no longer exists."); return true; }
            if (sub.equals("deny")) { msg(p, "&7Invitation declined."); return true; }
            if (teamOf(p.getUniqueId()) != null) { msg(p, "&cLeave your current team first."); return true; }
            if (t.members.size() >= t.maxSize) { msg(p, "&cThat team is full."); return true; }
            t.members.add(p.getUniqueId()); saveTeams(); broadcast(t, "&a" + p.getName() + " joined the team."); return true;
        }
        if (sub.equals("create")) {
            if (!(sender instanceof Player p) || args.length < 2) { msg(sender, "&cUsage: /team create <name>"); return true; }
            if (teamOf(p.getUniqueId()) != null) { msg(p, "&cYou are already in a team."); return true; }
            String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            if (!name.matches("[A-Za-z0-9_]{3,16}")) { msg(p, "&cTeam names must be 3-16 characters (letters, numbers, underscore)."); return true; }
            if (teams.containsKey(key(name))) { msg(p, "&cThat team name is already taken."); return true; }
            Team t = new Team(name, p.getUniqueId()); t.maxSize = maxSize();
            t.pvp = !getConfig().getBoolean("pvp-disabled-by-default", true);
            teams.put(key(name), t); saveTeams(); msg(p, "&aTeam &e" + name + " &acreated!"); return true;
        }
        if (sub.equals("invite")) {
            if (!(sender instanceof Player p) || args.length != 2) { msg(sender, "&cUsage: /team invite <player>"); return true; }
            Team t = teamOf(p.getUniqueId()); if (t == null) { msg(p, "&cYou are not in a team."); return true; }
            if (!t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the team owner can invite players."); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) { msg(p, "&cThat player must be online."); return true; }
            if (teamOf(target.getUniqueId()) != null) { msg(p, "&cThat player is already in a team."); return true; }
            if (t.members.size() >= t.maxSize) { msg(p, "&cYour team is full."); return true; }
            invites.put(target.getUniqueId(), key(t.name)); inviteTimes.put(target.getUniqueId(), System.currentTimeMillis());
            msg(p, "&aInvite sent to &e" + target.getName() + "&a.");
            msg(target, "&e" + p.getName() + " &ainvited you to &e" + t.name + "&a. Use /team accept."); return true;
        }
        if (sub.equals("leave")) {
            if (!(sender instanceof Player p)) return true;
            Team t = teamOf(p.getUniqueId()); if (t == null) { msg(p, "&cYou are not in a team."); return true; }
            if (t.owner.equals(p.getUniqueId())) { msg(p, "&cThe owner must use /team disband."); return true; }
            t.members.remove(p.getUniqueId()); saveTeams(); broadcast(t, "&e" + p.getName() + " left the team."); msg(p, "&aYou left " + t.name + "."); return true;
        }
        if (sub.equals("kick")) {
            if (!(sender instanceof Player p) || args.length != 2) { msg(sender, "&cUsage: /team kick <player>"); return true; }
            Team t = teamOf(p.getUniqueId()); if (t == null || !t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the team owner can kick members."); return true; }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            if (target.getUniqueId().equals(t.owner) || !t.members.remove(target.getUniqueId())) { msg(p, "&cThat player is not a kickable team member."); return true; }
            saveTeams(); broadcast(t, "&e" + target.getName() + " was removed from the team."); return true;
        }
        if (sub.equals("disband")) {
            if (!(sender instanceof Player p)) return true;
            Team t = teamOf(p.getUniqueId()); if (t == null || !t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the team owner can disband the team."); return true; }
            teams.remove(key(t.name)); saveTeams(); msg(p, "&cTeam disbanded."); return true;
        }
        if (sub.equals("sethome") || sub.equals("home")) {
            if (!(sender instanceof Player p)) return true;
            Team t = teamOf(p.getUniqueId()); if (t == null) { msg(p, "&cYou are not in a team."); return true; }
            if (sub.equals("sethome")) {
                if (!t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the owner can set the team home."); return true; }
                t.home = p.getLocation().clone(); saveTeams(); msg(p, "&aTeam home updated.");
            } else {
                if (t.home == null || t.home.getWorld() == null) { msg(p, "&cYour team has no home set."); return true; }
                p.teleport(t.home); msg(p, "&aTeleported to your team home.");
            }
            return true;
        }
        if (sub.equals("chat") || sub.equals("c")) {
            if (!(sender instanceof Player p) || args.length < 2) { msg(sender, "&cUsage: /team chat <message>"); return true; }
            Team t = teamOf(p.getUniqueId()); if (t == null) { msg(p, "&cYou are not in a team."); return true; }
            broadcast(t, "&b[Team] &f" + p.getName() + ": &7" + String.join(" ", Arrays.copyOfRange(args, 1, args.length))); return true;
        }
        if (sub.equals("gui")) { if (sender instanceof Player p) openGui(p); else msg(sender, "&cPlayers only."); return true; }
        if (sub.equals("setlimit")) {\n            if (!(sender instanceof Player p) || args.length != 2) { msg(sender, "&cUsage: /team setlimit <size>"); return true; }\n            Team t = teamOf(p.getUniqueId());\n            if (t == null || !t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the owner can change the team limit."); return true; }\n            int limit; try { limit = Integer.parseInt(args[1]); } catch (NumberFormatException ex) { msg(p, "&cEnter a whole number."); return true; }\n            if (limit < t.members.size() || limit > maxSize()) { msg(p, "&cLimit must be between " + t.members.size() + " and " + maxSize() + "."); return true; }\n            t.maxSize = limit; saveTeams(); msg(p, "&aTeam limit set to &e" + limit + "&a."); return true;\n        }\n        if (sub.equals("pvp")) {
            if (!(sender instanceof Player p)) return true;
            Team t = teamOf(p.getUniqueId()); if (t == null || !t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the owner can change team PvP."); return true; }
            t.pvp = !t.pvp; saveTeams(); broadcast(t, "&eTeam PvP is now " + (t.pvp ? "&aenabled" : "&cdisabled") + "&e."); return true;
        }
        if (sub.equals("info")) {
            if (!(sender instanceof Player p)) return true;
            Team t = teamOf(p.getUniqueId()); if (t == null) { msg(p, "&cYou are not in a team."); return true; }
            showInfo(p, t); return true;
        }
        help(sender); return true;
    }

    private void help(CommandSender s) {
        msg(s, "&b/team create <name> &7| &binvite <player> &7| &baccept/deny");
        msg(s, "&b/team leave/kick <player>/disband &7| &bhome/sethome");
        msg(s, "&b/team chat <message> &7| &bpvp &7| &bsetlimit <size> &7| &binfo &7| &bgui &7| &bteamec");
    }
    private void broadcast(Team t, String text) {
        for (UUID id : t.members) { Player p = Bukkit.getPlayer(id); if (p != null) msg(p, text); }
    }
    private void showInfo(Player p, Team t) {
        msg(p, "&bTeam: &f" + t.name + " &7(" + t.members.size() + "/" + t.maxSize + ")");
        msg(p, "&bOwner: &f" + Optional.ofNullable(Bukkit.getOfflinePlayer(t.owner).getName()).orElse("Unknown"));
        msg(p, "&bMembers: &f" + String.join(", ", t.members.stream().map(id -> Optional.ofNullable(Bukkit.getOfflinePlayer(id).getName()).orElse("Unknown")).toList()));
        msg(p, "&bPvP: " + (t.pvp ? "&aEnabled" : "&cDisabled"));
    }

    private ItemStack item(Material type, String name, String... lore) {
        ItemStack stack = new ItemStack(type); ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(color(name)); meta.setLore(Arrays.stream(lore).map(this::color).toList());
        stack.setItemMeta(meta); return stack;
    }
    private void openGui(Player p) {
        Team t = teamOf(p.getUniqueId());
        Inventory inv = Bukkit.createInventory(null, 27, color("&0Team Menu"));
        if (t == null) inv.setItem(13, item(Material.BOOK, "&bNo team", "&7Create one with /team create <name>"));
        else {
            inv.setItem(10, item(Material.PLAYER_HEAD, "&bTeam Information", "&7View members and details"));
            inv.setItem(12, item(Material.IRON_SWORD, "&eTeam PvP: " + (t.pvp ? "&aON" : "&cOFF"), "&7Owner only: click to toggle"));
            inv.setItem(14, item(Material.COMPASS, "&aTeam Home", "&7Click to teleport"));
            inv.setItem(16, item(Material.ENDER_CHEST, "&dShared Team Storage", "&7Open the 54-slot team chest"));
            inv.setItem(22, item(Material.BARRIER, "&cLeave Team", "&7Owner must disband instead"));
        }
        p.openInventory(inv);
    }
    private void openStorage(Player p) {
        Team t = teamOf(p.getUniqueId());
        if (t == null) { msg(p, "&cYou are not in a team."); return; }
        Inventory inv = Bukkit.createInventory(null, 54, color("&0Team Storage: " + t.name));
        for (int i = 0; i < 54; i++) if (t.storage[i] != null) inv.setItem(i, t.storage[i].clone());
        p.openInventory(inv);
    }

    @EventHandler public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = e.getView().getTitle();
        if (title.equals(color("&0Team Menu"))) {
            e.setCancelled(true); Team t = teamOf(p.getUniqueId()); if (t == null) return;
            switch (e.getRawSlot()) {
                case 10 -> showInfo(p, t);
                case 12 -> {
                    if (!t.owner.equals(p.getUniqueId())) { msg(p, "&cOnly the owner can change this."); return; }
                    t.pvp = !t.pvp; saveTeams(); openGui(p);
                }
                case 14 -> { if (t.home != null && t.home.getWorld() != null) p.teleport(t.home); else msg(p, "&cNo team home set."); }
                case 16 -> openStorage(p);
                case 22 -> { if (t.owner.equals(p.getUniqueId())) msg(p, "&cUse /team disband."); else { t.members.remove(p.getUniqueId()); saveTeams(); p.closeInventory(); msg(p, "&aYou left the team."); } }
            }
        } else if (title.startsWith(color("&0Team Storage: "))) {
            Team t = teamOf(p.getUniqueId()); if (t == null) { e.setCancelled(true); return; }
            Bukkit.getScheduler().runTask(this, () -> {
                if (!p.isOnline()) return;
                Inventory top = e.getView().getTopInventory();
                if (top.getSize() == 54) { for (int i = 0; i < 54; i++) t.storage[i] = top.getItem(i) == null ? null : top.getItem(i).clone(); saveTeams(); }
            });
        }
    }
    @EventHandler public void onInventoryClose(InventoryCloseEvent e) {
        String title = e.getView().getTitle();
        if (!title.startsWith(color("&0Team Storage: "))) return;
        Player p = (Player) e.getPlayer(); Team t = teamOf(p.getUniqueId()); if (t == null) return;
        Inventory top = e.getView().getTopInventory();
        if (top.getSize() == 54) { for (int i = 0; i < 54; i++) t.storage[i] = top.getItem(i) == null ? null : top.getItem(i).clone(); saveTeams(); }
    }
    @EventHandler public void onQuit(PlayerQuitEvent e) { invites.remove(e.getPlayer().getUniqueId()); inviteTimes.remove(e.getPlayer().getUniqueId()); }
    @EventHandler public void onTeamDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim) || !(e.getDamager() instanceof Player attacker)) return;
        Team a = teamOf(attacker.getUniqueId()), b = teamOf(victim.getUniqueId());
        if (a != null && a == b && !a.pvp) e.setCancelled(true);
    }
}
