# PortalSymmetry

*Nether portals that remember where you came from.*

A Paper plugin that fixes the classic multiplayer annoyance: you enter a portal,
and when you come back through the same portal you end up in someone else's base.

Vanilla keeps the 8:1 coordinate ratio but forgets which portal you came from, so
the return search can pick a neighbour's portal instead of yours. PortalSymmetry
remembers the route per player and sends you back to the exact portal you left from.

## Requirements

- Paper (or a fork) 1.21 or newer, including the 26.x line
- Java 21 or newer on the server

## Installation

1. Drop `portalsymmetry-<version>-mc1.21-26.3.jar` into `plugins/`
2. Start the server
3. Optionally tweak `plugins/PortalSymmetry/config.yml`

No client-side mod, no dependencies. The `mc1.21-26.3` part of the filename is
the range of Minecraft versions the jar is built for.

## Commands

| Command | Description |
| --- | --- |
| `/portalsymmetry status` | Show plugin state and your remembered route count |
| `/portalsymmetry reload` | Reload `config.yml` |
| `/portalsymmetry clear` | Forget your own remembered routes |

Alias: `/psym`. Permission: `portalsymmetry.admin` (default: op).

## Configuration

```yaml
enabled: true

# Two portal blocks count as "the same portal" within this many blocks.
match-distance: 4

# Oldest routes are dropped beyond this per-player limit.
max-links-per-player: 32
```

## How it works

The plugin listens to `PlayerPortalEvent` and stores a small per-player list of
`trigger -> target` portal positions in the player's persistent data container,
so routes survive restarts, respawns and dimension changes without a database.

1. On every Nether/Overworld portal trip it records the portal block the player
   left from and the portal block they arrived in.
2. On a later trip from the same portal it redirects the exit to the remembered
   destination, using `setTo`, `setSearchRadius` and `setCanCreatePortal(false)`.
3. If the remembered portal has since been destroyed, it falls back to vanilla
   behaviour instead of trapping the player.

## Building

```bash
./gradlew build
```

The plugin is compiled against `paper-api:1.21.11` with `api-version: '1.21'`,
which produces a single jar that runs on 1.21.x through 26.x.

## Credits

- [NetherPortalFix](https://github.com/TwelveIterations/NetherPortalFix) by
  BlayTheNinth — the original Fabric/Forge/NeoForge mod whose behaviour this
  plugin reproduces on Paper. Its source is All Rights Reserved, so this is an
  independent implementation, not a port of its code.
- [Sulrwin/NetherPortalFix-paper](https://github.com/Sulrwin/NetherPortalFix-paper)
  — an earlier community Paper attempt, useful as a reference for which events
  and APIs make this possible.

## License

MIT — see [LICENSE](LICENSE).
