# Vanta Client 0.1.0 (Minecraft 1.21.11, Fabric)

**Status: source only. It has not been compiled or run.** Expect some errors on the first build.

## Build
Needs JDK 21 or newer and an internet connection. In this folder:

    Windows:      gradlew.bat build
    macOS/Linux:  bash gradlew build

The mod is `build/libs/vanta-client-0.1.0.jar` (not the `-sources` one).
Without a local setup: upload the folder to a GitHub repository (including `.github`),
open the Actions tab and download the `vanta-client` artifact from the finished run.

If it fails, copy the lines containing `error:` and send them to me.

## Install
1. Install Fabric Loader for 1.21.11.
2. Put Fabric API for 1.21.11 and the Vanta jar in your `mods` folder.

## Controls
- **Right Shift**: menu. Left or right click a card for its settings; click the switch to toggle.
- **Edit HUD**: drag to move, scroll to resize, right-click to remove.
- **C**: hold to zoom (the Zoom module must be driven by its key, not the switch).
- Configs page: profiles, clipboard import/export, reset.

Settings are in `config/vanta/`. A broken file is renamed to `*.corrupt-<time>`.

## Single-player modules (marked "SP" in the menu)
These never run on a server or a world opened to LAN:
Crystal Macro, Crystal Aura, Auto Surround, Anchor Macro, Auto Totem, KillAura, Aim Assist,
Auto Clicker, Fly, Speed, No Fall, Step, Spider, Player ESP, Entity ESP, Storage ESP, Ore ESP,
Obsidian ESP, Bed and Portal ESP, Piston ESP, Hole ESP.

Everything else also works in multiplayer. Server rules vary, so check them.

## Modules written
- Crystal: Crystal Damage, Crystal Counter, Crystal Visualizer (visible crystals only), Placement Preview, Macro, Aura, Auto Surround
- Anchor: Anchor HUD (charge, self damage), Anchor Supplies, Anchor Macro
- Totem: Totem Status, Pop Counter, Durability Warning, Auto Totem
- Sword: Target HUD, Attack Cooldown, Combo Counter, KillAura, Aim Assist, Auto Clicker
- Axe: Shield Status, Weapon Info
- Mace: Smash Damage, Fall Distance, Wind Charge HUD, Landing Prediction
- Movement: Sprint, Speed Meter, Fly, Speed, No Fall, Step, Spider
- ESP: see the single-player list
- Exploration: Coordinates, World Info, Block Info
- Inventory: Armor HUD, Inventory HUD, Potion HUD, Item Count
- Render: Watermark, Module List, Clock, Zoom, Fullbright, Custom Crosshair

## Not made yet
Freecam, Stash Finder, Base Finder, chunk and light-level overlays, Long Jump, Elytra utilities,
Skeleton ESP, custom nametags, damage indicators, particle and weather options, camera settings,
inventory sorting and search, shulker preview, totem profiles, reach and hitbox displays,
combat statistics, crystal prediction and optimizer, anchor placement preview and optimizer.

## Limits
- Damage numbers are estimates: no enchantments, Resistance or difficulty scaling.
- ESP and previews are flat screen overlays, so they may drift slightly with view bobbing.
- Totem pops are counted since joining and reset on disconnect.
