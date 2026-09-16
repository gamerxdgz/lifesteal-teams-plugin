package com.lifesteal.teams;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class TeamCommand implements CommandExecutor, TabCompleter {

    private final JavaPlugin plugin;
    private final TeamManager teamManager;

    public TeamCommand(JavaPlugin plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    private String msg(String key) {
        String raw = plugin.getConfig().getString("messages." + key, "");
        return ChatColor.translateAlternateColorCodes('&', raw);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("teamec")) {
            TeamGUI.openStorage(player, teamManager, plugin);
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /team create|invite|accept|deny|leave|kick|disband|home|sethome|chat|gui");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> handleCreate(player, args);
            case "invite" -> handleInvite(player, args);
            case "accept" -> handleAccept(player);
            case "deny" -> handleDeny(player);
            case "leave" -> handleLeave(player);
            case "kick" -> handleKick(player, args);
            case "disband" -> handleDisband(player);
            case "home" -> handleHome(player);
            case "sethome" -> handleSetHome(player);
            case "chat", "c" -> handleChat(player, args);
            case "gui", "menu" -> TeamGUI.open(player, teamManager, plugin);
            default -> sender.sendMessage(ChatColor.YELLOW + "Unknown subcommand.");
        }
        return true;
    }

    private void handleCreate(Player player, String[] args) {
        if (teamManager.isInTeam(player.getUniqueId())) {
            player.sendMessage(msg("already-in-team"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /team create <name>");
            return;
        }
        String name = args[1];
        if (name.length() > 16) {
            name = name.substring(0, 16);
        }
        Team team = teamManager.createTeam(player.getUniqueId(), name);
        player.sendMessage(msg("team-created").replace("{team}", team.getName()));
    }

    private void handleInvite(Player player, String[] args) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        if (!team.isOwner(player.getUniqueId())) {
            player.sendMessage(msg("not-team-owner"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /team invite <player>");
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            player.sendMessage(msg("player-not-found"));
            return;
        }
        if (target.equals(player)) {
            player.sendMessage(msg("cannot-invite-self"));
            return;
        }
        if (teamManager.isInTeam(target.getUniqueId())) {
            player.sendMessage(msg("player-already-in-team"));
            return;
        }
        if (team.getMembers().size() >= team.getMemberLimit()) {
            player.sendMessage(msg("team-full"));
            return;
        }

        teamManager.sendInvite(team.getId(), player.getUniqueId(), target.getUniqueId());
        player.sendMessage(msg("invite-sent").replace("{player}", target.getName()));
        target.sendMessage(msg("invite-received")
                .replace("{player}", player.getName())
                .replace("{team}", team.getName()));
    }

    private void handleAccept(Player player) {
        TeamManager.Invite invite = teamManager.getPendingInvite(player.getUniqueId());
        if (invite == null) {
            player.sendMessage(msg("no-pending-invite"));
            return;
        }
        teamManager.clearPendingInvite(player.getUniqueId());

        Team team = teamManager.getTeamById(invite.teamId());
        if (team == null) {
            player.sendMessage(msg("invite-expired"));
            return;
        }
        if (teamManager.isInTeam(player.getUniqueId())) {
            player.sendMessage(msg("already-in-team"));
            return;
        }

        boolean added = teamManager.addMember(team.getId(), player.getUniqueId());
        if (!added) {
            player.sendMessage(msg("team-full"));
            return;
        }

        player.sendMessage(msg("joined-team").replace("{team}", team.getName()));
        broadcastToTeam(team, msg("player-joined-broadcast").replace("{player}", player.getName()), player);
    }

    private void handleDeny(Player player) {
        TeamManager.Invite invite = teamManager.getPendingInvite(player.getUniqueId());
        if (invite == null) {
            player.sendMessage(msg("no-pending-invite"));
            return;
        }
        teamManager.clearPendingInvite(player.getUniqueId());
        player.sendMessage(ChatColor.YELLOW + "Invite declined.");
    }

    private void handleLeave(Player player) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        teamManager.removeMember(player.getUniqueId());
        player.sendMessage(msg("left-team"));
        broadcastToTeam(team, msg("player-left-broadcast").replace("{player}", player.getName()), player);
    }

    private void handleKick(Player player, String[] args) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        if (!team.isOwner(player.getUniqueId())) {
            player.sendMessage(msg("not-team-owner"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /team kick <player>");
            return;
        }

        // Look up the target by matching against the team's own member list,
        // instead of Bukkit.getOfflinePlayer(String) - that call can trigger a
        // blocking web lookup to Mojang for a name the server hasn't cached,
        // which freezes the server for a moment. Since we only ever need to
        // kick someone who's already a member, searching the member list is
        // both faster and safer.
        UUID targetId = null;
        for (UUID memberId : team.getMembers()) {
            String memberName = Bukkit.getOfflinePlayer(memberId).getName();
            if (memberName != null && memberName.equalsIgnoreCase(args[1])) {
                targetId = memberId;
                break;
            }
        }
        if (targetId == null) {
            player.sendMessage(msg("player-not-found"));
            return;
        }
        if (targetId.equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "You can't kick yourself - use /team leave or /team disband instead.");
            return;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(targetId);
        teamManager.removeMember(targetId);

        if (target.isOnline() && target.getPlayer() != null) {
            target.getPlayer().sendMessage(msg("kicked-from-team"));
        }
        broadcastToTeam(team, msg("player-kicked-broadcast").replace("{player}", args[1]), null);
    }

    private void handleDisband(Player player) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        if (!team.isOwner(player.getUniqueId())) {
            player.sendMessage(msg("not-team-owner"));
            return;
        }
        broadcastToTeam(team, msg("team-disbanded"), null);
        teamManager.disbandTeam(team.getId());
    }

    private void handleHome(Player player) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        Location home = team.getHome();
        if (home == null) {
            player.sendMessage(msg("home-not-set"));
            return;
        }
        player.sendMessage(msg("teleporting-home"));
        player.teleport(home);
    }

    private void handleSetHome(Player player) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        if (!team.isOwner(player.getUniqueId())) {
            player.sendMessage(msg("not-team-owner"));
            return;
        }
        teamManager.setHome(team.getId(), player.getLocation());
        player.sendMessage(msg("home-set"));
    }

    private void handleChat(Player player, String[] args) {
        Team team = teamManager.getTeam(player.getUniqueId());
        if (team == null) {
            player.sendMessage(msg("not-in-team"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /team chat <message>");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < args.length; i++) {
            if (i > 1) sb.append(' ');
            sb.append(args[i]);
        }
        String formatted = ChatColor.AQUA + "[Team] " + ChatColor.WHITE + player.getName()
                + ChatColor.GRAY + ": " + ChatColor.RESET + sb;
        broadcastToTeam(team, formatted, null);
    }

    private void broadcastToTeam(Team team, String message, Player exclude) {
        for (UUID memberId : team.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null && member.isOnline() && !member.equals(exclude)) {
                member.sendMessage(message);
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("create", "invite", "accept", "deny", "leave", "kick", "disband", "home", "sethome", "chat", "gui", "menu")
                    .stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("invite") || args[0].equalsIgnoreCase("kick"))) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                names.add(p.getName());
            }
            return names.stream()
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
