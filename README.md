# RIM162D

I feel like I'm talking to myself every day in this empty repository, a bit like schizophrenia. Maybe someday in the future, after my Minecraft stuff — or whatever these short videos are — blows up, someone might finally come across my repository. I look forward to that day coming, but it definitely won't be now. I guess I'm like Sisyphus waiting for this outcome. I don't know whether Sisyphus was happy, and I don't know either whether what I'm doing counts as happy or not. But this mod is finished after all, and I've perfectly solved the pain point where missiles could clearly fire arcing and parabolic shots, but often missed because the hit detection only worked in a straight line. Haha.

## About

RIM162D is a Mk 29 eight-cell missile mount for Minecraft 1.20.1 Forge. It scans for targets on its own and launches missiles from two groups of four tubes. The missiles follow arcing, parabolic trajectories, and the hit check runs along several flight curves and pitch angles instead of a straight line only, so targets behind low cover are not missed by default.

### Features

- **Automatic defense** — scans up to 256 blocks, picks the nearest reachable target, and engages without ammo or redstone.
- **Eight reloadable cells** — eight shots per engagement, one every 20 ticks; the full magazine auto-reloads 160 ticks after the last shot.
- **Curved-trajectory missiles** — launch curves and pitch angles (about -42° to 89°) are checked against terrain first. Fully sealed-in targets stop the shot; targets behind low walls can be engaged on a curve.
- **Damage** — 200 magic damage inside a 2-block radius, falling to 100 at 4 blocks and 0 at 6 blocks. Players, tamed pets, teammates, riders and vehicles are protected.
- **Configuration** — `serverconfig/rim162d-server.toml` for damage, speed, scan radius and target rules; `config/rim162d-client.toml` for particle level. Data-pack tags can protect extra entities.

### Requirements

Minecraft 1.20.1, Forge 47.x, Java 17. No third-party dependencies. For multiplayer, install the same version on both client and server.

### Installation

1. Put the JAR in the `mods` folder on both sides and launch the game.
2. Craft it from the recipe below, or use `/give @s rim162d:mk29`.
3. Place it on an open 5×5 area with clear space above; leave at least 5 blocks between devices.

| | | |
|---|---|---|
| Dispenser | Amethyst Shard | Dispenser |
| Dispenser | Copper Ingot | Dispenser |
| Iron Ingot | Redstone Block | Iron Ingot |

**Author:** Lorenzo Oliver Ellis · **License:** CC BY-NC-SA 4.0
