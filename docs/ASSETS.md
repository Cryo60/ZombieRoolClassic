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
