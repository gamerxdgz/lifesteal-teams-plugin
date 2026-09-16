package com.lifesteal.teams;

import org.bukkit.plugin.java.JavaPlugin;

public class LifeStealTeams extends JavaPlugin {

    private TeamManager teamManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.teamManager = new TeamManager(this);

        TeamCommand teamCommand = new TeamCommand(this, teamManager);
        getCommand("team").setExecutor(teamCommand);
        getCommand("team").setTabCompleter(teamCommand);
        getCommand("teamec").setExecutor(teamCommand);
        getCommand("teamec").setTabCompleter(teamCommand);

        getServer().getPluginManager().registerEvents(new TeamListener(this, teamManager), this);

        getLogger().info("LifeStealTeams enabled.");
    }

    @Override
    public void onDisable() {
        if (teamManager != null) {
            teamManager.saveAll();
        }
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }
}
