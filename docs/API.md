# API ZombieRool Classic, version 1

## API Java

Point d'entrée : `me.cryo.zombieroolclassic.api.ClassicApi`. Les classes d'implémentation ne sont pas une API stable. Vérifier `ClassicApi.API_VERSION` pour les addons.

Les opérations se font sur le thread du serveur logique ; depuis un autre thread, utiliser `server.execute(...)`. Les méthodes rejettent les appels hors thread. Les collections renvoyées sont des copies immuables.

```java
var state = ClassicApi.state(level);
if (!state.active()) ClassicApi.start(level);
var pistol = ClassicApi.createWeapon(level, "pistol");
player.getInventory().add(pistol);
ClassicApi.whiteFog(level, true, 8, 64);
ClassicApi.reloadPacks(level);
ClassicApi.stop(level); // Restaure la map sans déconnexion.
```

`state` expose la manche, le nombre d'ennemis, l'intermission en ticks et les UUID des participants et éliminés. `weapons(level)` renvoie les définitions natives et personnalisées. `createWeapon` refuse un identifiant inconnu.

`points(player)` et `addPoints(player, amount)` accèdent à la monnaie virtuelle de partie. `unlockedChannels(level)` renvoie une copie des canaux ouverts ; `unlockChannels(level, "1,2")` en ouvre pendant une partie. Les munitions et grenades sont dématérialisées ; les dons Lua de monnaie, troc ou grenades alimentent directement leurs compteurs.

### Événements Forge

S'abonner à `MinecraftForge.EVENT_BUS` pour les classes de `ClassicEvents` :

- `MatchStarted` : la partie est prête.
- `Wave` : début ou fin de manche, selon `started`.
- `PlayerEliminated` : joueur attendant une manche suivante.
- `Shot` : tir exécuté, joueur et identifiant de l'arme.
- `Purchase` : **annulable avant paiement**, avec `player()`, `kind()`, `item()`, `price()` et `setPrice(0..100000)`.
- `PacksReloaded` : définitions rechargées.
- `MatchEnded` : map et joueurs déjà restaurés ; expose la manche finale.

```java
@SubscribeEvent
public void discount(ClassicEvents.Purchase event) {
    if (event.kind() == ClassicEvents.PurchaseKind.MYSTERY_BOX)
        event.setPrice(Math.max(0, event.price() - 2));
}
```

`ClassicApi.tryPayment` suit les événements et les règles de troc. L'appeler seulement après validation complète de la récompense ou de la zone : il débite immédiatement en cas de succès. Il ne donne pas la récompense à la place de l'addon. Une annulation ne débite rien.

## API Lua

Scripts `.lua` : `<monde>/zombierool_classic/scripts/`, puis `/zrc reload`. Huit scripts de 64 Kio maximum, chargés par ordre alphabétique dans des environnements séparés.

Callbacks : `on_game_start(wave, player)`, `on_wave_start(wave, player)`, `on_wave_end(wave, player)`, `on_player_death(wave, player)` et `on_shot(wave, player)`. `player` contient le nom Minecraft, ou une chaîne vide pour les événements collectifs.

```lua
function on_wave_start(wave, player)
    classic.message("Manche " .. wave)
end
```

- `classic.api_version` : `1`.
- `classic.wave()` : manche courante.
- `classic.enemies()` : ennemis actifs et restant à faire apparaître.
- `classic.message(text)` : message collectif, 256 caractères maximum.
- `classic.give(playerName, itemId, count)` : don de 1 à 64 items, résultat booléen. Refus si inventaire plein ou spectateur. Pour un gun, utiliser son identifiant simple ; un seul gun est donné.

Items autorisés : guns natifs ou de packs, `minecraft:rotten_flesh`, `minecraft:iron_nugget`, `minecraft:gunpowder`, `minecraft:arrow`, `minecraft:iron_ingot`, `minecraft:potato`, `minecraft:carrot`, `zombierool_classic:grenade`.

Pas d'API Java, réseau, fichiers, modules, `os`, `io` ou `debug`. Limites : 20000 instructions par callback et 32 événements par tick et dimension. Une erreur désactive le script jusqu'au rechargement. Les scripts sont des extensions locales de création, pas un interpréteur général de contenu distant non vérifié.

## Packs de guns

Définition : `<monde>/zombierool_classic/guns/<id>.json`. Sprite : `guns/textures/<id>.png`. Jusqu'à 64 définitions personnalisées. Voir [l'exemple](../examples/guns/retro_rifle.json).

```json
{
  "id": "retro_rifle",
  "name": "Retro Rifle",
  "action": "hitscan",
  "damage": 7,
  "cooldown": 8,
  "magazine": 12,
  "reload_ticks": 32,
  "range": 64,
  "spread": 0.5,
  "automatic": false
}
```

Sprite **exactement 16×16**, PNG décodable, au plus 64 Kio. Modèle item 2D rétro ; aucun modèle 3D, shader ou code Java dans le pack.

Actions : `hitscan` ou `rocket`. Bornes : dégâts `]0,100]`, cooldown `[2,200]` ticks, chargeur `[1,100]`, rechargement `[1,200]` ticks, portée `[1,128]`, dispersion `[0,15]`. Identifiant : `[a-z0-9_]{1,48}`, sans remplacer une arme native. Les refus apparaissent dans les logs et ne bloquent pas les autres packs.

Définitions et sprites sont synchronisés à la connexion et au rechargement. Les packs utilisent un item générique avec identifiant NBT et variante de modèle attribuée par le serveur, sans redémarrage des registres.
