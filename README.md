# LifeStealTeams

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> A lightweight, modern team system for Paper Minecraft servers.

Originally created for **GamerXD_GZ SMP**, LifeStealTeams started as a custom plugin built specifically for my own server. It has since grown into a general-purpose team system that can be used on **LifeSteal, SMP, Survival, PvP, Factions, and other team-based Minecraft servers**.

---

## Features

### Teams

* Create and manage teams
* Invite players to your team
* Accept or deny invitations
* Kick team members
* Leave or disband teams
* Configurable team limits
* Per-team member limits

### Team Management

* Clean `/team gui` interface
* Team information
* Team member list
* Team settings
* Team PvP toggle
* Team home
* Team chat

### Shared Storage

* `/teamec` shared Team Ender Chest
* 54 storage slots
* Unique storage for every team
* Shared between all team members
* Persistent across restarts
* YAML-based storage

### Reliability

* Lightweight
* No database required
* No external dependencies
* Persistent team data
* Safe inventory handling
* Server-side team limit enforcement
* Designed with edge cases and data safety in mind

---

## Commands

### Main Command

```text
/team
```

Aliases:

```text
/teams
/party
```

### Team Commands

| Command                 | Description                  |
| ----------------------- | ---------------------------- |
| `/team create <name>`   | Create a team                |
| `/team invite <player>` | Invite a player              |
| `/team accept`          | Accept a team invitation     |
| `/team deny`            | Deny a team invitation       |
| `/team leave`           | Leave your team              |
| `/team kick <player>`   | Kick a team member           |\n| `/team setlimit <size>` | Set your team size limit     |\n| `/team pvp`             | Toggle team PvP              |\n| `/team info`            | View team information        |
| `/team disband`         | Disband your team            |
| `/team home`            | Teleport to the team home    |
| `/team sethome`         | Set the team home            |
| `/team chat <message>`  | Send a team chat message     |
| `/team gui`             | Open the team management GUI |

### Shared Team Storage

```text
/teamec
```

Opens your team's shared 54-slot storage.

---

## Team GUI

Open the team management interface with:

```text
/team gui
```

The GUI provides access to:

```text
Team Information
Team Members
Team PvP
Team Home
Team Ender Chest
Team Settings
```

The interface includes navigation controls, permission checks, and protected GUI elements to prevent accidental item movement or theft.

---

## Team Ender Chest

Every team receives its own shared 54-slot inventory.

```text
/teamec
```

All members of the same team access the same storage.

Storage is:

* Team-specific
* Shared between members
* Persistent across restarts
* Persistent across disconnects
* Stored with the team's data
* Removed when the team is permanently disbanded

The inventory is handled server-side to help prevent common inventory duplication and interaction issues.

---

## Team Settings

Team owners can configure their team's maximum member count through the Team GUI.

The global maximum is configured in:

```yaml
max-team-size: 6
```

Individual teams can use a smaller limit, but never exceed the global maximum.

A team's limit also cannot be lowered below its current member count.

Older teams without a stored limit automatically use the current global maximum.

---

## Team PvP

Team PvP can be enabled or disabled from the Team GUI.

Default behavior:

```yaml
pvp-disabled-by-default: true
```

When disabled, members of the same team cannot damage each other.

---

## Team Homes

Set your team's shared home:

```text
/team sethome
```

Teleport to it:

```text
/team home
```

The team can have one shared home location.

---

## Team Chat

Send messages privately to your team:

```text
/team chat <message>
```

Short alias:

```text
/team c <message>
```

Only members of your team receive team chat messages.

---

## Configuration

LifeStealTeams automatically creates its configuration file at:

```text
plugins/LifeStealTeams/config.yml
```

Example:

```yaml
# Maximum members allowed per team
max-team-size: 6

# How long team invitations remain valid
invite-expiry-seconds: 60

# Team PvP starts disabled
pvp-disabled-by-default: true

messages:
  team-created: '&aTeam &e{team} &acreated!'
  already-in-team: '&cYou are already in a team.'
  not-in-team: '&cYou are not in a team.'
  invite-sent: '&aInvite sent to &e{player}&a.'
  invite-received: '&e{player} &ainvited you to join team &e{team}&a.'
```

---

## Permissions

Main permission:

```text
lifesteal.team.use
```

Default:

```text
true
```

---

## Data and Storage

LifeStealTeams uses lightweight YAML storage instead of an external database.

Team data:

```text
plugins/LifeStealTeams/teams.yml
```

This includes persistent team information such as:

* Team names
* Team owners
* Team members
* Team limits
* Team homes
* Team PvP settings
* Shared team storage

No MySQL, SQLite, MongoDB, or other database is required.

---

## Installation

### 1. Download

Download the latest release from the repository's **Releases** section.

### 2. Install

Place the plugin JAR inside:

```text
plugins/
```

### 3. Start

Start or restart your Paper server.

### 4. Configure

Edit:

```text
plugins/LifeStealTeams/config.yml
```

### 5. Use

Open the team system with:

```text
/team gui
```

---

## Releases

Official releases are published through the repository's **GitHub Releases**.

**[View Releases](../../releases)**

> For the most stable experience, use the latest official release rather than an unreleased development build.

---

## Requirements

* Paper
* Java 21+
* Compatible Minecraft/Paper version

### Tested Environment

The plugin is developed and tested with modern Paper versions.

Compatibility may vary between Minecraft versions because the Paper API can change between releases.

---

## Dependencies

LifeStealTeams does not require external plugins or databases.

It does not require:

* MySQL
* SQLite
* Redis
* PlaceholderAPI
* Vault
* Other team plugins

It is designed to work as a standalone team system.

---

## Performance

LifeStealTeams is designed to stay lightweight and server-friendly.

The plugin uses:

* In-memory team management
* YAML persistence
* Event-driven handling
* No unnecessary repeating tasks
* No external database
* No per-player background loops

The goal is to provide useful team functionality without adding unnecessary server overhead.

---

## Project Structure

```text
LifeStealTeams/
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── lifesteal/
│       │           └── teams/
│       │               ├── LifeStealTeams.java
│       │               ├── Team.java
│       │               ├── TeamCommand.java
│       │               ├── TeamGUI.java
│       │               ├── TeamListener.java
│       │               ├── TeamManager.java
│       │               └── TeamStorageHolder.java
│       │
│       └── resources/
│           ├── config.yml
│           └── plugin.yml
│
└── pom.xml
```

---

## Building From Source

Clone the repository:

```bash
git clone <repository-url>
cd lifesteal-teams
```

Build with Maven:

```bash
mvn clean package
```

The compiled JAR will be generated at:

```text
target/lifesteal-teams-1.0.0.jar
```

---

## Development

LifeStealTeams is built using:

* Java
* Maven
* Paper API
* YAML

The project is structured to remain easy to maintain, modify, and extend.

---

## License

LifeStealTeams is released under the MIT License.

See the [`LICENSE`](LICENSE) file for the complete license.

---

## Disclaimer

LifeStealTeams is an independent community project.

It is not affiliated with or endorsed by Mojang Studios, Microsoft, or PaperMC.

---

## Credits

Originally created for **GamerXD_GZ SMP**.

Developed by **GamerXD_GZ**.

---

<div align="center">

**LifeStealTeams**

</div>
