README.md
Markdown

<div align="center">

<img src="https://img.shields.io/badge/Minecraft-1.16.5--1.21-brightgreen?style=for-the-badge&logo=minecraft" alt="Minecraft Version">
<img src="https://img.shields.io/badge/Java-8%2B-orange?style=for-the-badge&logo=java" alt="Java">
<img src="https://img.shields.io/badge/API-Paper%2FSpigot-blue?style=for-the-badge" alt="API">
<img src="https://img.shields.io/badge/License-Free-purple?style=for-the-badge" alt="License">
<img src="https://img.shields.io/badge/Version-1.0.0-red?style=for-the-badge" alt="Version">

<br><br>
███████╗███████╗███████╗███████╗███╗ ██╗████████╗██╗ █████╗ ██╗ ██╗ ██╗
██╔════╝██╔════╝██╔════╝██╔════╝████╗ ██║╚══██╔══╝██║██╔══██╗██║ ╚██╗██╔╝
█████╗ ███████╗███████╗█████╗ ██╔██╗ ██║ ██║ ██║███████║██║ ╚███╔╝
██╔══╝ ╚════██║╚════██║██╔══╝ ██║╚██╗██║ ██║ ██║██╔══██║██║ ██╔██╗
███████╗███████║███████║███████╗██║ ╚████║ ██║ ██║██║ ██║███████╗██╔╝ ██╗
╚══════╝╚══════╝╚══════╝╚══════╝╚═╝ ╚═══╝ ╚═╝ ╚═╝╚═╝ ╚═╝╚══════╝╚═╝ ╚═╝

text


### 🔥 The Ultimate Free Minecraft Server Plugin 🔥
### *A complete all-in-one server management solution*

<br>

**Created with ❤️ by [OSSIQN](https://github.com/ossiqn)**
**#𝐌.𝐊.𝐀 𝟏𝟖𝟖𝟏–𝟏𝟗𝟑∞**

<br>

[📥 Download](#-installation) • [📖 Commands](#-commands) • [🔧 Configuration](#-configuration) • [💬 Support](#-support)

</div>

---

## 📌 What is EssentialX?

**EssentialX** is a powerful, lightweight, and completely **free** all-in-one Minecraft server plugin built for **Paper/Spigot** servers running versions **1.16.5 through 1.21**.

It combines everything you need to run a professional Minecraft server — from economy and homes to moderation and teleportation — all in a single, optimized plugin with **zero lag** and **full customization**.

> ⚡ No premium. No paywalls. No limits. Just pure performance.

---

## ✨ Features

<table>
<tr>
<td>

### 🌍 Warp System
- `/warp`, `/setwarp`, `/delwarp`, `/warps`
- Stores owner, location & creation date
- Saved in `warps.yml`

</td>
<td>

### 🎁 Kit System
- `/kit`, `/createkit`, `/deletekit`, `/kits`
- Per-kit cooldown with countdown
- Saved in `kits.yml`

</td>
</tr>
<tr>
<td>

### 💰 Economy System
- Full **Vault API** integration
- `/balance`, `/pay`, `/baltop`
- `/eco give/take/set/reset`
- Backed up in `economy.yml`

</td>
<td>

### 🏠 Home System
- `/home`, `/sethome`, `/delhome`, `/homes`
- Permission-based home limits
- `essentialx.home.max.5`

</td>
</tr>
<tr>
<td>

### 🛡️ Moderation System
- `/ban`, `/unban`, `/mute`, `/unmute`
- `/kick`, `/warn`, `/clear`, `/invsee`
- SQLite database for all records
- Auto-blocks banned players on join

</td>
<td>

### 🌀 Teleportation
- `/tp`, `/tphere`, `/back`
- `/spawn`, `/setspawn`
- `/rtp`, `/wild`, `/tpr`
- Configurable safe random teleport

</td>
</tr>
<tr>
<td>

### 💬 Messaging System
- `/msg`, `/r`, `/ignore`
- `/socialspy` for staff
- Full private message support
- Ignore list per player

</td>
<td>

### 🎭 Player Tools
- `/fly`, `/god`, `/heal`, `/feed`
- `/hat`, `/nick`, `/realname`
- `/afk` with tablist indicator
- `/ping`, `/seen`, `/whois`

</td>
</tr>
<tr>
<td>

### 📢 Broadcast System
- `/broadcast`, `/alert` (title-based)
- `/motd` update command
- Fully colored output

</td>
<td>

### 📊 Server Info
- `/tps`, `/lag`, `/uptime`
- `/list`, `/whois`
- Real-time server statistics

</td>
</tr>
</table>

---

## 📋 Requirements

| Requirement | Version |
|-------------|---------|
| ☕ Java | 8 or higher |
| 🖥️ Server Software | Paper / Spigot |
| 🎮 Minecraft | 1.16.5 - 1.21 |
| 💳 Vault | Latest |
| 💾 Economy Plugin | EssentialsX Eco / CMI / Any Vault-compatible |

---

## 📥 Installation

```bash
# 1. Clone the repository
git clone https://github.com/ossiqn/EssentialX.git

# 2. Navigate to directory
cd EssentialX

# 3. Build with Maven
mvn clean package

# 4. Copy the JAR to your plugins folder
cp target/EssentialX.jar /your-server/plugins/
Or simply download the latest release and drop it into your plugins/ folder.

⚠️ Make sure Vault is installed before starting the server!

📁 File Structure
text

plugins/EssentialX/
├── config.yml       # Main configuration & messages
├── warps.yml        # All warp locations
├── kits.yml         # Kit contents & cooldowns
├── homes.yml        # Player home locations
├── spawn.yml        # Spawn location
├── economy.yml      # Economy backup data
└── database.db      # SQLite (bans, mutes, warns, seen)
🔧 Configuration
All messages and settings are fully customizable in config.yml:

YAML

prefix: '&8[&6EssentialX&8]&r'

messages:
  no-permission: '&cYou do not have permission.'
  teleport-success: '&aTeleported successfully.'
  kit-cooldown: '&cWait &e{time}&c before using this kit.'
  # ... and many more

spawn:
  teleport-on-join: false
  teleport-on-first-join: true

rtp:
  min-distance: 100
  max-distance: 5000
  max-attempts: 10
  world: world

economy:
  starting-balance: 100.0
📖 Commands
<details> <summary><b>🌍 Warp Commands</b></summary>
Command	Permission	Description
/warp <name>	essentialx.warp	Teleport to a warp
/setwarp <name>	essentialx.setwarp	Create a warp
/delwarp <name>	essentialx.delwarp	Delete a warp
/warps	essentialx.warps	List all warps
</details><details> <summary><b>🎁 Kit Commands</b></summary>
Command	Permission	Description
/kit <name>	essentialx.kit	Receive a kit
/createkit <name> <cooldown>	essentialx.createkit	Create a kit from inventory
/deletekit <name>	essentialx.deletekit	Delete a kit
/kits	essentialx.kits	List all kits
</details><details> <summary><b>💰 Economy Commands</b></summary>
Command	Permission	Description
/balance [player]	essentialx.balance	Check balance
/pay <player> <amount>	essentialx.pay	Pay a player
/baltop	essentialx.baltop	Top 10 balances
/eco give <player> <amount>	essentialx.eco	Give money
/eco take <player> <amount>	essentialx.eco	Take money
/eco set <player> <amount>	essentialx.eco	Set balance
/eco reset <player>	essentialx.eco	Reset balance
</details><details> <summary><b>🏠 Home Commands</b></summary>
Command	Permission	Description
/home [name]	essentialx.home	Go to home
/sethome <name>	essentialx.sethome	Set a home
/delhome <name>	essentialx.delhome	Delete a home
/homes	essentialx.homes	List your homes
Home Limit Permissions:

Permission	Homes Allowed
essentialx.home.max.1	1 home
essentialx.home.max.3	3 homes
essentialx.home.max.5	5 homes
essentialx.home.max.10	10 homes
essentialx.home.max.unlimited	Unlimited
</details><details> <summary><b>🛡️ Moderation Commands</b></summary>
Command	Permission	Description
/kick <player> [reason]	essentialx.kick	Kick a player
/ban <player> [reason]	essentialx.ban	Ban a player
/unban <player>	essentialx.unban	Unban a player
/mute <player> <duration> [reason]	essentialx.mute	Mute a player
/unmute <player>	essentialx.unmute	Unmute a player
/warn <player> <reason>	essentialx.warn	Warn a player
/clear [player]	essentialx.clear	Clear inventory
/invsee <player>	essentialx.invsee	View inventory
Mute Duration Format:

text

/mute Player 1h30m Spamming
/mute Player 2d Toxic behavior
/mute Player 30s Testing
</details><details> <summary><b>🌀 Teleport Commands</b></summary>
Command	Permission	Description
/tp <player>	essentialx.tp	Teleport to player
/tphere <player>	essentialx.tphere	Bring player to you
/back	essentialx.back	Return to last location
/spawn	essentialx.spawn	Go to spawn
/setspawn	essentialx.setspawn	Set spawn location
/rtp	essentialx.rtp	Random teleport
/wild	essentialx.rtp	Alias for /rtp
/tpr	essentialx.rtp	Alias for /rtp
</details><details> <summary><b>🎭 Player Commands</b></summary>
Command	Permission	Description
/fly [player]	essentialx.fly	Toggle flight
/god [player]	essentialx.god	Toggle god mode
/heal [player]	essentialx.heal	Heal player
/feed [player]	essentialx.feed	Feed player
/hat	essentialx.hat	Wear item as hat
/nick <name>	essentialx.nick	Set nickname
/realname <nick>	essentialx.realname	Find real name
/afk	essentialx.afk	Toggle AFK
/ping [player]	essentialx.ping	Check ping
/seen <player>	essentialx.seen	Last seen info
/whois <player>	essentialx.whois	Player info
</details><details> <summary><b>💬 Messaging Commands</b></summary>
Command	Permission	Description
/msg <player> <message>	essentialx.msg	Private message
/r <message>	essentialx.reply	Reply to last message
/ignore <player>	essentialx.ignore	Toggle ignore
/socialspy	essentialx.socialspy	View private messages
</details><details> <summary><b>📢 Broadcast & Server Commands</b></summary>
Command	Permission	Description
/broadcast <message>	essentialx.broadcast	Broadcast message
/alert <message>	essentialx.alert	Title alert to all
/motd <message>	essentialx.motd	Update MOTD
/list	essentialx.list	List online players
/uptime	essentialx.uptime	Server uptime
/tps	essentialx.tps	Server TPS
/lag	essentialx.tps	Alias for /tps
</details>
🔑 Permissions
YAML

essentialx.*          # All permissions (admin)
essentialx.warp       # Use warps
essentialx.setwarp    # Create warps
essentialx.kit        # Use kits
essentialx.home       # Use homes
essentialx.sethome    # Set homes
essentialx.ban        # Ban players
essentialx.mute       # Mute players
essentialx.eco        # Economy admin
essentialx.fly        # Toggle flight
essentialx.god        # Toggle god mode
essentialx.socialspy  # View private messages
# ... and many more in plugin.yml
🗄️ Database
EssentialX uses SQLite for persistent storage of:

Table	Stores
bans	UUID, player name, reason, banned by, timestamp
mutes	UUID, player name, reason, duration, timestamp
warnings	UUID, player name, reason, warned by, timestamp
seen	UUID, player name, last seen timestamp
🏗️ Building from Source
Bash

# Requirements: Java 8+, Maven 3.6+

git clone https://github.com/ossiqn/EssentialX.git
cd EssentialX
mvn clean package

# Output: target/EssentialX.jar
Dependencies (auto-downloaded by Maven):

Spigot API 1.16.5
Vault API 1.7
SQLite JDBC 3.36.0.3
📊 Stats
text

Total Commands  : 50+
Permission Nodes: 50+
Config Messages : 60+
Database Tables : 4
File Configs    : 6
Lines of Code   : ~2100
🤝 Contributing
Contributions are welcome! Feel free to:

🍴 Fork the repository
🌿 Create a feature branch (git checkout -b feature/AmazingFeature)
💾 Commit your changes (git commit -m 'Add AmazingFeature')
📤 Push to the branch (git push origin feature/AmazingFeature)
🔃 Open a Pull Request
📜 License
This project is completely free and open source.
Published for free by OSSIQN — use it, modify it, share it.

text

EssentialX - Free Minecraft Plugin
Published for free by OSSIQN
#𝐌.𝐊.𝐀 𝟏𝟖𝟖𝟏–𝟏𝟗𝟑∞
💬 Support
<div align="center">
Having issues? Found a bug? Want a feature?

GitHub Issues
GitHub Discussions

</div>
<div align="center">
Made with ❤️ by OSSIQN

#𝐌.𝐊.𝐀 𝟏𝟖𝟖𝟏–𝟏𝟗𝟑∞

EssentialX — Because every server deserves the best. For free.

⭐ Star this repo if you found it useful! ⭐

</div> ```
