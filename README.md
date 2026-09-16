# LifeStealTeams

A lightweight team system for LifeSteal Minecraft servers.

LifeStealTeams provides team management, shared team storage, team homes, team chat, team PvP controls, and a GUI-based team menu.

## Features

* Team creation and management
* Team invitations
* Team member limits
* Per-team member limits
* Shared 54-slot Team Ender Chest
* Persistent team storage
* Team homes
* Team chat
* Team PvP toggle
* Team GUI
* Team settings
* Owner and member permissions
* YAML-based data persistence
* Lightweight and dependency-free

## Commands

### Team Commands

```text
/team create <name>
/team invite <player>
/team accept
/team deny
/team leave
/team kick <player>
/team disband
/team home
/team sethome
/team chat <message>
/team gui
/team help
```

Aliases:

```text
/teams
/party
```

### Team Ender Chest

```text
/teamec
```

Opens the shared 54-slot storage for your team.

All members of the same team share the same storage.

## Team Storage

Each team has its own persistent 54-slot storage.

Storage is:

* Shared between team members
* Saved across server restarts
* Saved independently for each team
* Restricted to members of that team

## Team Limits

The server configuration contains a global maximum team size.

Each individual team can have its own member limit, but it can never exceed the server-wide maximum.

Existing teams without a saved team-specific limit automatically use the configured global maximum.

## Configuration

Main configuration file:

```text
plugins/LifeStealTeams/config.yml
```

Example:

```yaml
max-team-size: 6
invite-expiry-seconds: 60
pvp-disabled-by-default: true
```

## Permissions

```text
lifesteal.team.use
```

Default:

```text
true
```

Additional permissions may be added in future versions.

## Requirements

* Paper
* Java 21+
* No external database required

## Compatibility

**Currently tested on:**

```text
Paper 26.2
Minecraft 26.2
Java 21
```

Paper/Minecraft versions other than **26.2 have not been officially tested**.

Compatibility with other versions is not guaranteed.

## Data

LifeStealTeams stores its persistent data in:

```text
plugins/LifeStealTeams/teams.yml
```

This includes team information and persistent shared team storage.

**Always back up your server before updating the plugin.**

## Installation

1. Stop your Minecraft server.
2. Place `lifesteal-teams-1.0.0.jar` into the server's `plugins` folder.
3. Start the server.
4. Configure `plugins/LifeStealTeams/config.yml` if needed.
5. Restart the server after configuration changes when necessary.

Do not place multiple copies of LifeStealTeams in the `plugins` folder.

## Important

This plugin is currently developed and tested primarily for the author's own LifeSteal SMP environment.

Always test updates on a backup/test server before installing them on a production server.

## License

LifeStealTeams is provided under the license included with this repository.

Copyright © 2026 GamerXD_GZ. All rights reserved.
