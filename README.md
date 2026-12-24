# SuperFlight

An unofficial fork of [ProjecT MACH](https://www.curseforge.com/minecraft/mc-mods/project-mach) by YppahnU982.

Realistic high-speed elytra flight for Fabric with hover, supersonic stages, Overdrive, a cockpit HUD and radar, survival progression, and high-speed chunk streaming.

## Requirements

- Minecraft `26.4.1`
- Fabric Loader `>= 0.20.0`
- Fabric API
- Java 25+

Optional compatibility:

- **Distant Horizons** or **Voxy** - distant terrain on the radar, and collision with it during high-speed chunk skipping
- **Yes Steve Model** - respects self-model visibility settings
- **Xaero's Minimap / World Map** - keeps high-speed tracked player positions in sync

## Getting Started

1. Craft the **Mach Drive Unit** in a 3x3 crafting grid:
   - Corners: 4x Netherite Ingot
   - Edges: 4x Diamond Block
   - Center: 1x Nether Star
2. Equip it in your chestplate slot (it cannot be used alongside an elytra-type accessory item).
3. Double-tap **Jump** to hover or take off.
4. Press `R` to open the **Control Panel** for upgrades, keybinds, audio, visual offsets, flight logs, and tuning.

## Features

- **Multi-stage flight**: Hover, Cruise, Stage 1 (Mach 1), Stage 2 (supersonic), Stage 3 (**Overdrive**), and **Border Leap** at MK 6.
- **Flight control modes**: Switch between **Maneuver** (pitch, roll, and yaw stick flight) and **Aim** (direct look steering) in the Control Panel, with optional **Speed Lock** and **Autopilot**.
- **Survival progression**: Upgrade your core from **MK 1** to **MK 6** and level four subsystem tracks (Heat Capacity, Cooling, Fuel Tank, and Fuel Regeneration) using materials and XP. Creative mode unlocks all tiers without fuel or heat limits.
- **Cockpit HUD & Radar**: Displays speed, altitude, flight stage, fuel/heat telemetry, and an HSD terrain/pilot radar with your coordinates and its range underneath, in Mach and Vanilla visual styles.
- **Horizon guide**: A faint horizon line with compass marks and their X/Z directions shows which way is up when there is nothing else to see, and gets stronger in steep climbs, dives, and banks. Set it to Off, Faint, Subtle, or Strong on page 2 of the Control Panel.
- **Dynamic camera & audio**: Cycle Shoulder, Chase, and Flyby camera views, adjust zoom, customize VFX positions, and tune thruster, wind, sonic boom, and voice callout volumes.
- **High-speed world streaming**: Automatic Chunk Skip (configurable per dimension and speed threshold) and landing safety rescue keep high-speed travel smooth.

## Default Controls

| Input | Action |
| --- | --- |
| `R` | Open Control Panel |
| `Double-tap Space` | Hover / launch |
| `W` / `S` | Throttle up / throttle down, air brake, or cancel Overdrive at idle |
| `A` / `D` | Yaw left / right |
| `Mouse` | Pitch and roll |
| `V` | Overdrive Boost |
| `X` | Manual gear downshift |
| `Double-tap W` | Toggle Speed Lock |
| `F5` | Cycle camera mode (Shoulder / Chase / Flyby) |
| `B` | Cycle camera distance |
| `F9` | Toggle first-person hand visibility |

Autopilot, Speed Lock, and all flight axes can be bound or adjusted in the Control Panel.

## Commands

`/sf` works as a short form of `/superflight`.

- `/superflight status` - Show core fuel, heat, and status.
- `/superflight charge` - Refuel the core using fuel items in your inventory (coal, charcoal, blaze powder, blaze rods, dried kelp blocks, coal blocks, or lava buckets).
- `/superflight skip <overworld|nether|end|all> <true|false>` - Toggle Chunk Skip per dimension. Available in your own world; on servers, use the Control Panel.

Operator commands (permission level 2):

- `/superflight fill` - Refill fuel, clear heat, and bring the core online.
- `/superflight upgrade <mk|heatcap|cool|fuel|regen>` - Raise the core tier or an upgrade by one level, free of charge.
- `/superflight upgrade max` - Max out the core tier and every upgrade.
- `/superflight set <mk|heatcap|cool|fuel|regen|all|mileage|heat|fuelpct> <value>` - Set progression, mileage, heat, or fuel directly.
- `/superflight cheat <fuel|heat|crash> <on|off>` - Turn infinite fuel, no heat, or no fall and crash damage on or off for yourself. Cheats switch off when you log out or lose operator status.

Operators can do the same from the Control Panel. Hold `Shift` on the first page for free upgrades, a full refill, and a button that maxes everything. The cheats are at the top of page 5.

On servers running SuperFlight, flight tuning on page 5 (speed, thrust, hover, overdrive, and handling) is for operators only. Everyone else flies with the default values, and their own saved settings return when they leave. Radar, camera, landing, and Chunk Skip settings stay available to everyone.

## Configuration

Settings are saved in `config/superflight/config.yml` (split into `client` and `server` sections). Most options can be edited directly in-game through the Control Panel (`R`).

## Credits

SuperFlight is based on [ProjecT MACH](https://github.com/YppahnU982desuwa/project-mach) by **YppahnU982**, who made the original mod and its art and audio. SuperFlight is not affiliated with or endorsed by the original author.

## License

Original SuperFlight work is All Rights Reserved. See [LICENSE](LICENSE).

Third-party work keeps its own license, listed in [THIRD_PARTY_LICENSES.txt](licenses/THIRD_PARTY_LICENSES.txt):

- ProjecT MACH's published source code: [MIT](licenses/ProjecT-MACH-MIT.txt)
- ProjecT MACH's assets, including modified versions: [CC BY-NC-SA 4.0](licenses/ProjecT-MACH-ASSETS.txt)
- Bundled fonts: [SIL Open Font License 1.1](licenses/OFL.txt)
