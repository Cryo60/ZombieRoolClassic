# Classic API and weapon packs

## Lua scripts

Save a `.lua` file in `<world>/zombierool_classic/scripts/` and run `/zrc reload`. Classic loads up to eight scripts of 64 KiB each, in alphabetical order, with a separate environment for each script.

~~~lua
function on_wave_start(wave, player)
    classic.message("Round " .. wave)
end
~~~

Available callbacks include `on_game_start`, `on_wave_start`, `on_wave_end`, `on_player_death`, and `on_shot`. Each receives the round number and the player's Minecraft name. Shared events pass an empty player name.

- `classic.wave()` returns the round number.
- `classic.enemies()` counts active enemies and enemies waiting to spawn.
- `classic.message(text)` broadcasts a message of up to 256 characters.
- `classic.give(player, id, count)` gives permitted supplies or one weapon from a built-in or custom gun definition. Use the weapon definition's ID.
- `classic.api_version` reports the API supported by the installed version.

Scripts have execution and API call limits. The sandbox exposes gameplay functions and limits access to the host. See the [round script example](examples/scripts/waves.lua).

## Weapon packs

Place a JSON definition at `<world>/zombierool_classic/guns/<id>.json` and its **16×16 PNG** at `<world>/zombierool_classic/guns/textures/<id>.png`. Run `/zrc reload` to apply the definition. A world can have up to 64 custom weapons.

Start with [retro_rifle.json](examples/guns/retro_rifle.json). The definition can set the weapon's display name, damage, magazine size, reload and cooldown in ticks, range, spread, and automatic fire. The ID uses lowercase letters, digits, and underscores. Classic sends custom definitions and textures to connected clients.

## Java addons

Use `me.cryo.zombieroolclassic.api.ClassicApi` on the server thread. Read `ClassicApi.API_VERSION` before using version-specific features.

~~~java
var state = ClassicApi.state(level);
var weapon = ClassicApi.createWeapon(level, "pistol");
~~~

`ClassicApi` also provides methods for starting and stopping matches, listing weapons, managing points, and reloading packs. Addons can subscribe to `ClassicEvents` on Forge's event bus for match, wave, elimination, shot, purchase, and pack reload events. Purchase events can adjust the price or cancel the purchase before payment.
