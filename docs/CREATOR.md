# Build a Classic map

## Set up the arena

1. Open a Creative world and press **V** to open the Classic catalogue.
2. Place a **Player Spawner** on a clear floor and at least one **Zombie Spawner** or **Spider Spawner**. Leave two blocks of headroom for zombies.
3. Build your rooms and passages. Use **Restrict** for walls that block players and enemies during a match while staying invisible in Survival.
4. Place wall buys, obstacles, barricades, and perk machines where you want players to find them.
5. Press **K** and choose **Start game**. You can also use `/zrc start`. Match difficulty is set to Normal.

Editing map settings requires Creative mode and operator permissions. Stop the match before changing the Texture Kit or machine settings.

## Shops and spawner channels

Right-click a **Buyable Weapon** in Creative to choose the item, price, and redstone output. Right-click a **Buyable Obstacle** to set its price and the channels it opens. Connected obstacle blocks can be removed as one purchase. Hold a block while setting up an obstacle to choose its appearance.

Right-click a spawner to set its start and stop channels. A start channel of **0** makes it active from the first round. Positive start channels activate when an obstacle purchase unlocks them. A positive stop channel disables the spawner once that channel opens. Set at least one enemy spawner to start active.

~~~text
/zrc spawner "0" "0"
/zrc spawner "1,2" "3"
/zrc shop channels "1,2"
/zrc spawners
~~~

`/zrc spawners` is useful when a wave stalls. It lists configured spawners and shows which are ready, waiting for a channel, or obstructed. Players hold **F** to repair doors and barricades during a match.

## Machines, perks, and traps

Double chests can act as Mystery Box locations. An enchanting table can act as Pack-a-Punch. Power the upgrade machine and perk machines with redstone. An **Alpha Activator** relays its redstone input to **Alpha Receivers** in the same dimension.

Pack-a-Punch costs 50 flesh by default. The next four upgrades cost 30 flesh each. Set the initial machine prices with `/zrc prices 10 50` for Mystery Box and Pack-a-Punch, respectively. Right-click a perk machine in Creative to set its price.

Place spike traps on floors, electric traps on ceilings, and fire traps on walls. Give each trap the same channel as its **Trap Controller**, then set the price, active duration, and cooldown on the controller. Power the controller with redstone. Trap channels are separate from spawner channels. A trap can hurt the player who activates it, and PhD Flopper protects that player.

## Textures and weapons

Open the **Texture Kit** from the Classic catalogue or with `/zrc kit`. Import PNGs into the world's library, then choose the shape to place. The library has 32 slots. Textures use a width of 16, 32, or 64 pixels. Animations use a vertical strip of square frames, with up to 64 frames and 64 KiB per PNG.

To add a weapon, copy the [rifle example](examples/guns/retro_rifle.json) into the world's `zombierool_classic/guns/` folder. Give it a unique ID and put its 16×16 PNG in `guns/textures/` with the same ID. Run `/zrc reload`. The client receives the weapon settings and texture from the server.

## Test and reset

Use `/zrc start`, `/zrc status`, and `/zrc stop` while testing. Stopping a match restores changes tracked by the match journal, including blocks, containers, and pre-match inventories. External edits to scripts and weapon packs stay in place.

See the [API guide](API.md) for Lua events and weapon pack fields.
