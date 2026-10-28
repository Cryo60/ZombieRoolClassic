# Assets locaux Classic

Les textures et sons restent exclus du dépôt privé conformément à la demande. Les ressources JSON et modèles sont versionnés.

Quatre marqueurs techniques ont été générés avec le tool ImageGen puis convertis au format final 16×16, sans antialiasing :

- `src/main/resources/assets/zombierool_classic/textures/block/player_spawner.png`
- `src/main/resources/assets/zombierool_classic/textures/block/zombie_spawner.png`
- `src/main/resources/assets/zombierool_classic/textures/block/spider_spawner.png`
- `src/main/resources/assets/zombierool_classic/textures/block/restrict.png`

Prompt commun : « Minecraft block texture, flat pixel art, exact 16 by 16 logical pixel grid, tile fills canvas, no text, no perspective, no gradients, no antialiasing, 4 to 6 colors, chunky readable at 16 pixels. »

Sujets : silhouette de joueur bleu clair sur ardoise, visage de zombie vert sur charbon, petite araignée noire aux yeux rouges sur ardoise, croix rouge sur charbon. L'alpha final de Restrict est 102/255, soit 40 %.

Les barres du HUD et les barricades viennent du dossier `Classic` du Bureau. Les presets sont exclusivement les fichiers carrés ou bandes animées valides du dossier `resources/assets/zombierool/textures/block/deco/` de ZombieRool. Leur index versionné conserve leurs noms et le générateur les copie localement.


Les cinq machines à perks ont une façade générée distincte : Juggernog rouge (cœur/bouclier), Double Tap jaune (deux cartouches), Speed Cola verte (éclair), PhD Flopper violette (étoile d'explosion), Vulture Aid orange (sac de munitions). Prompt : « Flat orthographic front texture for a simple Minecraft vending machine, 16 logical pixels wide by 32 high, edge-to-edge, no text, no background or margins, dark gray metal frame, [colour] body, large [symbol] in the upper half and a simple dispenser in the lower half. Chunky pixel art, readable at 16 pixels. »

Les originaux restent localement dans `local-assets/texture/perks/` (ignoré par Git). `java tools/PreparePerkAssets.java` intègre chaque façade par voisin le plus proche et la sépare en deux PNG **16×16** : `perk_<id>_upper.png` et `perk_<id>_lower.png`. Les modèles JSON orientés conservent la continuité entre les deux blocs ; les autres faces réutilisent le béton vanilla.

Les six nouveaux sprites d'armes du Bureau (`battle_rifle`, `bolt_action_rifle`, `service_rifle`, `bullpup_rifle`, `magnum`, `raygun`) sont conservés à leur résolution originale 16×16. La nouvelle barre de projectiles provient de `Classic/AmmoBar_ResourcePack_1.20.1.zip` ; le générateur donne priorité à cette archive sur l'ancien dossier `ammo`.
