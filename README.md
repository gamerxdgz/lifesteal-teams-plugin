# LifeStealTeams

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
![Minecraft](https://img.shields.io/badge/Minecraft-26.2-62B47A)
![Paper](https://img.shields.io/badge/Paper-26.2-ED7D31)
![Java](https://img.shields.io/badge/Java-21-ED8B00)

A lightweight and modern team system designed for LifeSteal Minecraft servers.

LifeStealTeams adds team management, shared team storage, team homes, team chat, team PvP controls, team settings, and a fully interactive team GUI.

## Features

* Team creation and management
* Team invitations
* Accept and deny team invitations
* Team member limits
* Per-team member limits
* Shared 54-slot Team Ender Chest
* Persistent team storage
* Team-specific storage
* Team homes
* Team chat
* Team PvP toggle
* Interactive team GUI
* Team information menu
* Team member management
* Team settings
* Owner-only settings
* Automatic owner transfer when applicable
* YAML-based persistence
* Lightweight implementation
* No external database required
* No unnecessary dependencies

## Commands

### Team

```text
/team
/team help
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
```

### Aliases

```text
/teams
/party
```

### Team Ender Chest

```text
/teamec
```

Opens your team's shared 54-slot storage.

Every member of the same team accesses the same storage.

## Team Ender Chest

LifeStealTeams provides a shared 54-slot storage system for every team.

### Storage features

* 54 inventory slots
* Shared between team members
* Separate storage for every team
* Persistent across server restarts
* Persistent across player disconnects
* Team-specific access
* Stored alongside team data
* No database required

Items stored by one team member can be accessed by other members of the same team.

Players who are not members of the team cannot access its storage.

## Team Settings

Team owners can manage settings through the Team Settings section of the team menu.

### Team Member Limit

Each team can have its own member limit.

The per-team limit:

* Cannot exceed the server-wide maximum
* Cannot be lower than the current number of team members
* Is enforced server-side
* Applies to team joining
* Works with existing teams

The global maximum is configured in:

```text
plugins/LifeStealTeams/config.yml
```

Example:

```yaml
max-team-size: 6
```

If a team does not have a saved individual limit, it uses the configured global maximum.

## Team GUI

Open the team menu with:

```text
/team gui
```

The GUI provides access to team features including:

* Team Information
* Team Members
* Team PvP
* Team Home
* Team Ender Chest
* Team Settings

The menu is designed to keep team management simple without requiring every action to be performed through commands.

Team owners receive access to owner-only settings while regular members receive appropriate member-level options.

## Team PvP

Team PvP can be controlled through the team menu.

When team PvP is disabled, members of the same team cannot damage each other.

Projectile-based attacks are also handled by the team PvP system.

The default setting can be configured in:

```yaml
pvp-disabled-by-default: true
```

## Team Homes

Team owners can set the team's home:

```text
/team sethome
```

Members can teleport to the team home with:

```text
/team home
```

If no team home has been configured, the plugin informs the player instead of attempting an invalid teleport.

## Team Chat

Send a message to your team with:

```text
/team chat <message>
```

Example:

```text
/team chat meet at spawn
```

Team chat messages are only sent to members of that team.

## Configuration

The configuration file is located at:

```text
plugins/LifeStealTeams/config.yml
```

Example configuration:

```yaml
# LifeStealTeams configuration

# Maximum members allowed per team (including the owner)
max-team-size: 6

# How long, in seconds, a team invite stays valid before expiring
invite-expiry-seconds: 60

# Should PvP be disabled between team members by default?
pvp-disabled-by-default: true
```

Messages can also be customized through the `messages` section of the configuration.

## Permissions

### Main Permission

```text
lifesteal.team.use
```

Default:

```text
true
```

This permission controls access to the main team system.

Additional permissions may be added in future versions.

## Data Storage

LifeStealTeams stores persistent data in:

```text
plugins/LifeStealTeams/teams.yml
```

Team data includes information such as:

* Team names
* Team owners
* Team members
* Team homes
* Team PvP settings
* Team member limits
* Shared team storage

### Backups

Always create a backup of your server before updating plugins or modifying persistent plugin data.

## Installation

1. Download the latest release.
2. Stop your Minecraft server.
3. Place the JAR inside the server's `plugins` folder.
4. Start the server.
5. Check the console for any errors.
6. Use `/team help` in-game to view the available commands.

Do not place multiple copies of LifeStealTeams in the `plugins` folder.

## Releases

Official plugin releases are available in the repository's **Releases** section.

**[View GitHub Releases](../../releases)**

> The `main` branch may contain development changes that have not been officially released. For a stable version, use the latest release.

## Requirements

* Minecraft 26.2
* Paper 26.2
* Java 21 or newer

No external database is required.

## Compatibility

### Tested

* **Minecraft:** 26.2
* **Paper:** 26.2
* **Java:** 21

> **26.2 is currently the only Minecraft/Paper version tested for this plugin.**

Other Minecraft, Paper, Spigot, or Bukkit versions may work, but they are **not officially tested or guaranteed to be compatible**.

## Dependencies

LifeStealTeams does not require an external database or additional plugin dependencies for its core functionality.

## Performance

LifeStealTeams is designed to remain lightweight.

The plugin uses:

* In-memory team state
* YAML persistence
* Event-driven functionality
* No unnecessary repeating tasks
* No external database
* No heavy background processing

## Project Structure

The main plugin package is:

```text
com.lifesteal.teams
```

Main components include:

```text
LifeStealTeams
Team
TeamManager
TeamCommand
TeamGUI
TeamListener
TeamStorageHolder
```

## Building From Source

Clone the repository and enter the project directory:

```bash
git clone <repository-url>
cd lifesteal-teams
```

Build the plugin with Maven:

```bash
mvn clean package
```

The compiled JAR will be generated inside:

```text
target/
```

The default artifact is:

```text
lifesteal-teams-1.0.0.jar
```

## Development

LifeStealTeams is currently developed and tested primarily around Minecraft/Paper 26.2.

When making changes, it is recommended to:

1. Build the plugin with Maven.
2. Test on a backup/test server.
3. Verify existing team functionality.
4. Test team storage persistence.
5. Test GUI interactions.
6. Test team limits.
7. Check the server console for errors.

## License

LifeStealTeams is licensed under the **MIT License**.

Copyright © 2026 GamerXD_GZ.

See [`LICENSE`](LICENSE) for the complete license text.

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## Disclaimer

LifeStealTeams is provided **"as is"**, without warranty of any kind.

Always test new releases on a backup or development server before using them on a production server.

## Credits

Developed by **GamerXD_GZ**.

Built for LifeSteal Minecraft servers.
