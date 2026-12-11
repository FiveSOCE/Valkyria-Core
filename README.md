# ValkyriaCore

ValkyriaCore is the shared infrastructure and server-presentation foundation for the **Project Valkyria Minecraft plugin ecosystem**. It provides messaging, registered service APIs, player profiles, cooldowns, audit logs, diagnostics, maintenance, rewards, starter kits/guides, join-message ownership, paid repairs and an optional EssentialsX presentation bridge.

## Downloads and compatibility

| Server target | Java | Final JAR name | Download |
| --- | --- | --- | --- |
| **Paper 1.18.2** | 17 | `MiraCore_1.18.2.jar` | [Download legacy 1.18.2 JAR](https://github.com/FiveSOCE/Valkyria-Core/releases/download/dev-1.18.2/MiraCore_1.18.2.jar) |
| **Paper 1.21.11–26.3** | Java 21 baseline; Paper 26.3 requires Java 25 | `ValkyriaCore_1.21.11-26.3.jar` | [Download modern JAR](https://github.com/FiveSOCE/Valkyria-Core/releases/download/valkyria-modern-1.21.11-26.3/ValkyriaCore_1.21.11-26.3.jar) |


**Build status:** The modern 26.3 JAR has passed the configured GitHub Actions compilation checks and its release asset was downloaded and verified by the publication workflow. In-game testing remains outstanding; versions 1.19–1.21.10 are not verified.

**Latest QOL update:** Shared compact number/money API and native Essentials teleport request presentation; live button behavior requires testing.

**Installation:** Back up the plugin's data directory, remove older copies of this plugin and install only the JAR matching your server version. Never install both builds together.

[Legacy source](https://github.com/FiveSOCE/Valkyria-Core/tree/compat/1.18.2) · [Modern source](https://github.com/FiveSOCE/Valkyria-Core) · [All releases](https://github.com/FiveSOCE/Valkyria-Core/releases)

## Rebrand and compatibility bridge

This is the first stage of the Project Valkyria rebrand. The **plugin identity** is `ValkyriaCore`; the admin command is `/valkyriacore` (aliases `/vcore`, `/miracore`, `/mcore`).

- `plugin.yml` declares `provides: [MiraCore]`, allowing unconverted plugins depending on `MiraCore` to resolve their dependency on the new plugin.
- Existing compiled `com.mira.core.*` API classes and the `miracore.*` permission nodes remain temporarily supported while dependent repositories migrate. Do not rename or remove them yet.
- On first startup, ValkyriaCore copies files not already present from `plugins/MiraCore/` into `plugins/ValkyriaCore/`, leaving the original folder intact. Presentation strings in a copied legacy config are updated without rewriting sibling plugin identities.
- **Back up** the server before swapping JARs, and install only one Core JAR. Test dependent plugins and data migration on a staging server.
- Legacy Paper 1.18.2 release files and source remain unchanged; those artifacts still use the original MiraCore identity.

## Dependencies and installation

- **Required:** Paper matching the chosen version; correct Java runtime.
- **Required Valkyria plugins:** None. ValkyriaCore is the shared foundation; it does not require another Valkyria plugin.
- **Optional:** LuckPerms for join prefixes and starter-group permission provisioning.
- **Optional:** EssentialsX for locale/message synchronisation and the paid repair economy. Repairs needing economy payment require a functioning EssentialsX economy.
- **Other Valkyria plugins:** Many declare `depend: [ValkyriaCore]` and will not load if ValkyriaCore does not load first.

## Commands and permissions

| Command | Permission | Function |
| --- | --- | --- |
| `/valkyriacore status` (alias `/mcore`) | `miracore.admin` | Suite module status |
| `/valkyriacore test` | `miracore.admin` | Diagnostic checks |
| `/valkyriacore why <player> <permission>` | `miracore.admin` | Permission investigation |
| `/valkyriacore audit [query]` | `miracore.admin` | Audit history |
| `/valkyriacore profiles` | `miracore.admin` | Player profile information |
| `/valkyriacore maintenance ...` | `miracore.admin` | Schedule or manage maintenance |
| `/valkyriacore updates [refresh]` | `miracore.admin` | Report-only release checker |
| `/valkyriacore essentials [sync]` | `miracore.admin` | EssentialsX presentation settings |
| `/valkyriacore reload` | `miracore.admin` | Reload configuration |
| `/guides` | `miracore.guides` | Open configurable guide library |
| `/rewards` | `miracore.rewards` | Claim queued rewards |
| `/claim <code>` | `miracore.rewards` | Redeem claim codes |
| `/fix hand` | `miracore.fix.hand` | Paid held-item repair |
| `/fix all` | `miracore.fix.all` | Paid inventory repairs and cooldown |

Other permission nodes:

| Node | Default | Meaning |
| --- | --- | --- |
| `miracore.admin` | OP | Administrative suite commands |
| `miracore.maintenance.bypass` | OP | Join during maintenance |
| `miracore.rewards` | Everyone | Rewards and claim codes |
| `miracore.guides` | Everyone | Guides |
| `miracore.fix.hand` | OP | Allow `/fix hand` |
| `miracore.fix.all` | OP | Allow `/fix all` |
| `miracore.fix.cooldown.bypass` | OP | Ignore the `/fix all` cooldown |
| `miracore.cooldowns.bypass` | OP | Bypass pearl/gapple cooldown restrictions |

Configurable integrations and cooldown bypass permissions may add additional access rules. Review `config.yml` for server-specific changes.

## Core Services

ValkyriaCore registers shared services through Bukkit so other Valkyria plugins can retrieve suite functionality without hidden static coupling.

Current responsibilities include:

- shared `Valkyria >>` messaging and presentation
- module registration and health state
- shared cooldown service
- persistent player profiles
- audit history and diagnostics
- notifications and pagination helpers
- BossBar presentation
- maintenance scheduling and server-list MOTD authority
- report-only Valkyria release checking
- persistent reward queue and claim codes
- first-join starter workflow and `/guides`
- server-wide consumable cooldowns
- EssentialsX presentation/message synchronization
- server join-message ownership
- paid `/fix hand` and `/fix all` repair flows

## Join Message Ownership

ValkyriaCore owns the server's public join message.

The default format is:

```text
%rank% %player% Has Joined.
```

`%rank%` uses the player's LuckPerms prefix when available and falls back to the primary group when needed. Legacy Valkyria MOTD join output is suppressed, and the EssentialsX custom join/new-username join messages are synchronized to empty strings so duplicate global join lines are avoided.

Faction-specific member login notifications are controlled separately by MiraFactions.

## Starter Workflow and Guides

The first-join workflow is configuration driven. Server owners can configure:

- player and console commands on first join
- physical guide books
- `/guides` GUI layout
- book names, metadata and pages

The default Valkyria setup includes:

- Factions How To
- Custom Enchants Guide
- Events Guide

The configured starting LuckPerms group can also be ensured access to the starter kit and guide library.

## Shared Consumable Cooldowns

ValkyriaCore currently owns configurable native Paper cooldowns for:

- Ender Pearls — default **3 seconds**
- Enchanted Golden Apples — default **5 minutes**

Active cooldowns use Paper's material cooldown overlay and blocked uses show the remaining time on the action bar.

`miracore.cooldowns.bypass` bypasses these controls.

## Repairs — v0.6.0

ValkyriaCore owns the player-facing repair flow:

- `/fix hand` repairs the damaged item in the player's main hand and charges the configured repair cost.
- `/fix all` repairs damaged inventory equipment/items, charges per damaged item and has a default 5-hour cooldown.
- access is permission controlled so MiraItems vouchers or LuckPerms can grant the repair features permanently.

Repair pricing, permissions and cooldown behaviour remain configurable.

## Rewards

### `/rewards`

ValkyriaCore provides a persistent per-player reward queue with:

- paginated reward browsing
- item/command preview
- partial item delivery when only some stacks fit
- overflow retention under the same reward ID
- safe command reward handling
- audit logging

### `/claim <code>`

Global claim codes are configured in `claim-codes.yml`. Codes can require permissions, expire at an absolute timestamp and queue item plus console-command rewards.

## Maintenance and MOTD

ValkyriaCore is the suite authority for normal and maintenance server-list presentation.

Maintenance supports:

- countdown activation
- immediate force activation
- scheduled future windows
- optional automatic end time
- persisted reason/start/end state
- configurable warning thresholds
- bypass-controlled re-entry
- maintenance-specific MOTD lines

When maintenance activates, connected players are deliberately kicked and bypass permission controls who may reconnect afterward.

## EssentialsX Presentation Bridge

ValkyriaCore can own EssentialsX player-facing message text while EssentialsX remains the command/functionality backend.

The bridge:

- imports EssentialsX message keys
- stores the editable ValkyriaCore master properties file
- preserves administrator edits
- adds newly introduced Essentials keys safely
- deploys the generated Essentials locale override
- can enforce one server-wide locale

Useful commands:

```text
/valkyriacore essentials
/valkyriacore essentials sync
```

## Commands

| Command | Permission | Purpose |
| --- | --- | --- |
| `/valkyriacore status` | `miracore.admin` | Shows registered Valkyria modules and health. |
| `/valkyriacore test` | `miracore.admin` | Runs diagnostics/self-tests. |
| `/valkyriacore why <player> <permission>` | `miracore.admin` | Explains a player's permission result. |
| `/valkyriacore audit [query]` | `miracore.admin` | Views/searches shared audit history. |
| `/valkyriacore profiles` | `miracore.admin` | Shows shared profile information. |
| `/valkyriacore maintenance ...` | `miracore.admin` | Manages maintenance mode and schedules. |
| `/valkyriacore updates [refresh]` | `miracore.admin` | Checks installed Valkyria versions against releases. |
| `/valkyriacore essentials [sync]` | `miracore.admin` | Shows/synchronizes the Essentials presentation bridge. |
| `/valkyriacore reload` | `miracore.admin` | Reloads ValkyriaCore configuration. |
| `/guides` | `miracore.guides` | Opens the permanent guide library. |
| `/rewards` | `miracore.rewards` | Opens queued rewards. |
| `/claim <code>` | `miracore.rewards` | Redeems a claim code into the reward queue. |
| `/fix hand` | configured repair permission | Repairs the held item. |
| `/fix all` | configured repair permission | Repairs eligible damaged items with cooldown/cost enforcement. |

Alias: `/mcore`

## Seasons integration (modern build)

Vault economy reset requires explicit account-scope confirmation; inventories, vanilla Enderchests and XP are cleared on next login for queued UUIDs. Permanent profiles and lifetime statistics retained. Core seasonal statistics only.

Use only on a disposable staging server until full integration testing passes.


## Consolidated startup console

By default ValkyriaCore prints one suite startup summary after server loading. It lists enabled, failed/disabled and degraded installed Valkyria plugins, Core diagnostics, and captured startup warnings. Temporary per-plugin JUL filters suppress recognized routine INFO startup messages only; genuine warnings/errors and stack traces remain immediately visible. Other plugins, pre-Core messages, Paper's own lifecycle logger and nonmatching informational messages are not suppressed. Filters are restored after startup or Core shutdown. No other suite JAR needs replacement for this feature. Set `console.startup-summary: false` in Core config and restart to restore ordinary announcements.

Shared spawn: configure `shared-spawn` in Core config.yml with loaded world and coordinates. `configuredSpawn()` exposes an explicitly configured location to trusted server plugins; null when unset. Does not replace Essentials spawn commands.
