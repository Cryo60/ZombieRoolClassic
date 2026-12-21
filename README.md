# ZombieRool Classic

ZombieRool Classic is a standalone round-based zombie survival mod for **Minecraft Java Edition 1.20.1**, **Forge 47.4.10 or later**, and **Java 17**. It requires **Legacy4J 1.8.6 LTS** and **Factory API 2.2.9**.

When I was a kid, I ran my own version of ZombieRool for my friends in Minecraft: Xbox 360 Edition. I made myself invisible, spawned zombies by hand, and watched my friends try to survive. Classic brings that minigame to Java Edition, with Legacy4J menus and the mod running the waves.

[ZombieRool](https://github.com/Cryo60/ZombieRool) is my main project, with a broader set of survival and map-making systems. Classic runs as a separate mod and uses maps made for Classic.

## Install and play

1. Download the mod JAR from the [latest GitHub release](https://github.com/Cryo60/ZombieRoolClassic/releases/latest).
2. Put it in the `mods` folder of a Forge 1.20.1 profile alongside the Forge builds of Legacy4J and Factory API.
3. Launch Minecraft and open **Castle**, **Classic**, **Pizzeria**, or **Village** in **Singleplayer**. The release JAR imports these four maps on first launch and leaves existing saves in place.
4. Press **K** to open the Classic menu and choose **Start game**. The chat prompt shows your configured key.

## Controls

- **K** opens the Classic menu.
- **V** opens the Classic creative catalogue for weapons, map tools, and the Texture Kit. You can also reach it through the Classic menu or the **Classic** button in the creative inventory. Click for one item or Shift-click for a stack.
- **Left click** fires your weapon. Hold to fire automatic weapons.
- **R** reloads. Guns also reload automatically when empty. The virtual reserve holds up to six base magazines.
- **F** buys wall weapons, clears obstacles, collects Mystery Box weapons, or upgrades your weapon. Hold **F** to repair doors and barricades.
- **G** throws a grenade. You start with four and recover one per round, up to four.

## Survive the rounds

You start with three hearts, a pistol, and two weapon slots. **Mule Kick** unlocks a third slot. Eliminated players lose their match gear and return at the next round if the team survives. When the whole team goes down, the match ends. The match journal restores the map and pre-match inventories without requiring a disconnect.

Enemies drop one to four pieces of rotten flesh. Flesh moves toward the player who made the kill and is credited when collected. **Double Points** doubles the amount. Enemies also have a 10% chance to drop a carrot, an iron ingot, or a potato. One of these items can pay for a purchase through barter.

Spend flesh on wall weapons, obstacles, perks, the **Mystery Box** (10 flesh by default), or **Pack-a-Punch** (50 flesh by default). Pack-a-Punch doubles firearm damage on the first upgrade and improves compatible vanilla weapons. Upgrades can reach tier five, with each additional tier costing 30 flesh. Operators can check the balance with `/zrc flesh` or grant flesh with `/zrc flesh add 1000`.

Zombies use Minecraft movement and attacks and target the nearest eligible player. They survive sunlight and can still burn. Spiders are small jumping crawlers. Destroyed vanilla doors can be repaired in 1.5 seconds, and barricaded doors are repaired one plank at a time. The Legacy4J HUD shows ammunition and grenades in place of food and armor.

## Create a map

- In Creative, place a **Player Spawner** and at least one **Zombie Spawner** or **Spider Spawner**, then start from the Classic menu or with `/zrc start`. Set up at least one enemy spawner that is active at the start. Spawner markers have no collision. Use **Restrict** for barriers that are invisible during play and visible in Creative.
- Configure **Buyable Weapon** and **Buyable Obstacle** blocks in Creative. Wall buys support Classic and compatible vanilla weapons. Perk machines are two blocks tall and require redstone power.
- Link floor spikes, ceiling electricity, or wall-mounted fire traps to a powered controller by channel. Set the price, duration, and cooldown on the controller.
- Use the **Texture Kit** to import PNGs with drag and drop, edit pixels and animations, and configure sounds and opacity. Its 32 slots support blocks, stairs, slabs, fences, walls, panes, doors, heads, water, and items. World textures sync to connected players.
- Configure built-in firearms and add custom ones in the world's `zombierool_classic/guns/` directory, then run `/zrc reload`. Weapon pack sprites must be exactly **16×16**. Use Lua to script map events.

[Creator guide](docs/CREATOR.md) · [Java and Lua API and weapon packs](docs/API.md) · [Examples](examples/)

Classic fixes match rules for day and night, natural mob spawning, fire spread, PvP, and mob damage to the map. The game keeps `keepInventory` enabled and clears match gear on elimination.

## Development

Open the project in IntelliJ IDEA with Java 17 and the Gradle wrapper. Use the shared Classic run configurations or generate Forge's IntelliJ configurations with `genIntellijRuns`. Regenerate the native configurations after Mixin changes so they include `--mixin.config classic.mixins.json`. To test with a separate client folder, pass `-Pclassic_run_directory=run-ui-qa` to `runClient`.

~~~powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
~~~

Distribute the full JAR from `build/libs/`, which includes LuaJ. The file ending in `-slim.jar` is the development artifact. Effortless Building, Embeddium, and Oculus are external test dependencies. Embeddium and Oculus are excluded from Gradle server runs and can be disabled for the development client with `-Pclassic_render_mods=false`.

The repository tracks code, models, translations, definitions, and the preset list. Local PNGs and audio are excluded. To prepare assets from your local sources, run:

~~~powershell
python tools/prepare_assets.py --guns "C:/path/to/Classic/item" --zombierool "D:/Dev/ZombieRool" --minecraft "C:/path/to/client-1.20.1.jar"
java tools/PreparePerkAssets.java
~~~

Perk artwork goes in `local-assets/texture/perks/`.
