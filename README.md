# ZombieRool Classic

Mod autonome Minecraft **1.20.1 / Forge 47.4.10 / Java 17**. Legacy4J **1.8.6 LTS** et Factory API **2.2.9** sont requis. La compatibilité avec les maps du mod ZombieRool original est hors périmètre.

## Jouer et créer

- **K** : menu Classic, avec les panneaux et la navigation natifs de Legacy4J.
- **V** : catalogue créatif Classic indépendant (armes, création, texture kit, recherche et pages). Il est aussi accessible depuis K et le bouton « Classic » de l'inventaire créatif. Clic pour un item, Maj + clic pour une pile.
- **R** : recharger ; rechargement automatique à zéro. Réserve virtuelle = chargeur de base × 6.
- **F** : acheter, récupérer l'arme tirée par la Mystery Box, améliorer ou réparer (maintenir).
- **G** : grenade. Quatre au départ, maximum quatre ; une récupérée à chaque manche.
- **Clic gauche** : tirer ; maintien pour les armes automatiques. Appuyer sur F pour acheter au mur, enlever un obstacle, améliorer ou utiliser la Mystery Box. Maintenir F uniquement pour réparer.
- En créatif, placer un **Player Spawner** et un **Zombie Spawner** ou **Spider Spawner**, puis démarrer depuis le menu ou `/zrc start`.
- Les joueurs éliminés perdent leur équipement de partie et reviennent à la manche suivante. Si toute l'équipe est éliminée, la partie se termine.
- Le journal remet la map et les inventaires de création à leur état d'avant partie **sans déconnexion**.

Les zombies utilisent les déplacements et attaques Minecraft et ciblent le joueur valide le plus proche sans limite de distance. Ils ne brûlent pas au soleil, mais restent vulnérables au feu. Les spiders sont de petits crawlers bondissants sans gaz. **Restrict** est un mur invisible en survie, visible à 40 % en créatif ; les marqueurs de spawners n'ont aucune collision. Aucun bloc Path n'est nécessaire.

La chair apparaît au sol et doit être ramassée par le tueur ; les autres joueurs ne peuvent pas la prendre. Le HUD conserve la hotbar, l'XP et les cœurs Legacy4J ; munitions et grenades remplacent nourriture et armure. Les manches ne produisent pas de messages dans le chat ni de compteur d'ennemis. Le son `next_wave_zombie` se termine avant la reprise des apparitions.

## Achats

La chair tombe au sol puis glisse progressivement vers son propriétaire dans un rayon de douze blocs ; le crédit reste lié au ramassage et les autres joueurs ne peuvent pas la prendre. Aucun XP ne tombe. Deux slots d'armes sont autorisés en partie ; le pistol est redonné au début de chaque manche. Les portes vanilla détruites deviennent des passages invisibles bloquant les joueurs et se réparent en trois secondes avec F. Les Barricaded Doors reprennent les stages 5 à 0 de ZR et se réparent planche par planche, avec un son à chaque réparation.

Commande opérateur : `/zrc flesh add 1000` ajoute mille chairs au compte ; `/zrc flesh` affiche le solde. Le compte est remis à zéro au début de chaque partie.

Prix par défaut : **10 chairs** pour la Mystery Box et **50** pour le Pack-a-Punch. **Un seul lingot de fer, une patate ou une carotte** peut payer n'importe quel achat ; l'item est consommé. Le troc tenu en main est prioritaire.

Les **Buyable Weapon** et **Buyable Obstacle** ont un panneau de réglages en créatif. Les ventes acceptent les armes Classic et l'arsenal Minecraft. Le Pack-a-Punch double les dégâts des guns et améliore les armes Minecraft compatibles, une seule fois.

## Texture kit et extensions

Le **Texture Kit** offre 32 slots, des dossiers, les presets des décors ZombieRool, l'import PNG par glisser-déposer, un éditeur de pixels et d'animations, les sons et l'opacité. Formes : cube, escalier, dalle, barrière, muret, vitre, porte, tête, eau et item. Les textures du monde sont envoyées aux joueurs du serveur.

Les sprites du Bureau sont intégrés localement pour Pistol, Assault Rifle, Heavy Rifle, Light Rifle, Sniper Rifle, Rocket Launcher et Grenade, ainsi que Battle Rifle, Bolt Action Rifle, Service Rifle, Bullpup Rifle (rafales de trois), Magnum et Raygun. Les sons de tir Minecraft sont provisoires. Les PNG des packs de guns doivent mesurer **exactement 16×16** ; cette limite ne concerne pas le texture kit.

Le catalogue créatif Classic fonctionne sans le système d'onglets de Legacy4J. La musique vanilla est remplacée par `zombie_soundtrack` en boucle dans le monde, jamais dans le menu. Les sons fournis pour les achats, le début de partie, les explosions et les tirs améliorés sont intégrés.

[Guide de création](docs/CREATOR.md) · [API Java, Lua et guns](docs/API.md) · [Exemples](examples/)

Les machines à perks occupent deux blocs et nécessitent du courant redstone pour acheter. Les cinq perks, les quatre bonus collectifs, la barre de projectiles et la prise en charge des armes/outils vanilla sont détaillés dans le guide de création. Les menus et interactions disposent des traductions anglaise et française.

## Règles fixes

Pas de cycle jour/nuit, pas de spawn naturel, aucun mob autre que les ennemis Classic, pas de propagation du feu, pas de PvP ni de destruction des décors par les mobs. `keepInventory` reste activé pour le moteur mais l'inventaire de partie est explicitement vidé à la mort. Les modifications contraires aux règles sont refusées.

## Développement

IntelliJ IDEA : ouvrir ce dossier avec le wrapper Gradle et Java 17. Configurations **Classic - Client**, **Classic - Serveur**, **Classic - Compiler**. `gradlew.bat genIntellijRuns` génère les lancements natifs Forge.

Après une modification des mixins, régénérer les lancements natifs IntelliJ avec `genIntellijRuns` : leur configuration doit contenir `--mixin.config classic.mixins.json`. Le lancement partagé **Classic - Client** utilise directement Gradle. Pour isoler un essai client, `-Pclassic_run_directory=run-ui-qa` utilise un autre dossier de jeu.

```powershell
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```

JAR complet : `build/libs/zombierool-classic-0.1.0.jar`, avec LuaJ embarqué. Ne pas distribuer le JAR `slim` seul. Effortless Building, Embeddium et Oculus restent des dépendances de test externes. Les deux derniers sont exclus des lancements Gradle serveur ; `-Pclassic_render_mods=false` les désactive aussi pour le client.

Les dossiers `texture`, `textures`, `sound` et `sounds` restent exclus de Git, y compris dans les presets. Pour préparer les assets locaux après un clone :

```powershell
python tools/prepare_assets.py --guns "C:/chemin/Classic/item" --zombierool "D:/Dev/ZombieRool" --minecraft "C:/chemin/client-1.20.1.jar"
```

Pour les façades des perks conservées localement, exécuter aussi `java tools/PreparePerkAssets.java`. Les originaux sont dans `local-assets/texture/perks/`.

Le code, les modèles, les langues, les définitions et la liste des presets sont versionnés ; les images et sons privés ne le sont pas.
