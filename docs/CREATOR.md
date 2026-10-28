# Création d'une map Classic

## Démarrage

1. Ouvrir un monde créatif et appuyer sur V pour le catalogue Classic (ou K → Catalogue créatif Classic). Recherche, catégories et pagination sont indépendantes des onglets Legacy4J.
2. Poser les Player Spawners avec un espace libre au-dessus et un sol praticable.
3. Poser les spawners de zombies et de spiders. Une case libre au-dessus de chaque marqueur est nécessaire.
4. Construire les couloirs et placer Restrict pour former des murs invisibles. Il bloque les joueurs en survie et les ennemis. Aucun graphe de blocs Path n'est nécessaire.
5. Placer les doubles coffres, tables d'enchantement et portes vanilla.
6. Appuyer sur K pour démarrer. Tous les joueurs non spectateurs de la dimension participent ; une arrivée en cours de partie attend la prochaine manche.

La création nécessite le niveau opérateur 2. Les modifications du texture kit nécessitent aussi le mode créatif et une partie arrêtée.

## Boutique

Utiliser le bloc d'achat en créatif ouvre son panneau Legacy4J. Viser le bloc permet aussi :

```text
/zrc shop price 12
/zrc shop item
/zrc shop region 10 64 10 12 66 10
```

`shop item` copie l'item tenu et ses données. `shop region` reste disponible pour définir une zone (4096 blocs maximum). Sans zone, tous les blocs d'obstacle directement connectés constituent un groupe. Les blocs et leurs données reviennent en fin de partie.

```text
/zrc prices 10 50
/zrc fog 8 64
/zrc fog off
/zrc start
/zrc stop
/zrc status
/zrc reload
```

Le brouillard n'a que des distances de début/fin et une couleur blanche.

## Texture kit

Utiliser le Texture Kit ou `/zrc kit`. Choisir un slot et un fichier pour y affecter sa texture. Les boutons de forme donnent le bloc ou l'item correspondant. La texture reste partagée par toutes les formes du slot déjà placées.

Glisser des PNG dans l'écran importe les textures dans le monde, à partir du slot sélectionné. Le champ de dossier et les boutons créent des dossiers et déplacent les textures. Un déplacement depuis les presets copie la texture dans le monde sans modifier le preset.

L'éditeur accepte 16, 32 ou 64 pixels de large. Une animation est une bande verticale de frames carrées, jusqu'à 64 frames. Palette, couleur ARGB, dessin et duplication des frames sont disponibles. Glisser une bande PNG dans l'éditeur charge un atlas vertical. Maximum 64 Kio par PNG.

Presets : `config/zombierool_classic/presets/zombierool/`. Ils proviennent uniquement de `textures/block/deco/` de ZombieRool. Catalogue importé : `<monde>/zombierool_classic/texture_kit/catalog/`. Slots actifs : `texture_kit/slot_0.png` à `slot_31.png`.

Le serveur valide les permissions, les chemins, les dimensions et la taille des uploads. Les slots actifs sont transmis aux joueurs. Noms, sons et opacités font partie des données du monde.

## Remise à zéro en jeu

Le journal démarre avant de donner l'équipement de partie. Il conserve le premier état des blocs modifiés, les données des conteneurs des chunks utilisés, les ticks programmés, les entités préexistantes chargées, l'heure et la météo. Il restaure ces données dans le serveur en cours et nettoie les entités créées pendant la partie. Aucun remplacement de fichier région ni redémarrage n'est effectué.

Le journal persiste dans les SavedData : après une interruption, il tente la restauration au prochain démarrage. Les inventaires de création des joueurs déconnectés sont rendus à leur reconnexion. Les fichiers de packs et scripts sont des fichiers de création ; leurs modifications externes ne sont pas annulées par le journal de gameplay.

Les règles fixes restent appliquées hors partie. La compatibilité avec les maps de l'autre mod ZombieRool est hors périmètre.

Les trois spawners sont visibles et sélectionnables uniquement en créatif ; ils n'ont aucune collision et ne gênent pas la navigation des entités. Restrict est visible à 40 % en créatif, invisible et non sélectionnable en survie, tout en conservant sa collision de mur. Les créatifs et spectateurs peuvent le traverser.

## Canaux et défenses

Clic droit créatif sur une arme murale : sélectionner l'arme dans l'inventaire affiché, saisir le prix, choisir la sortie redstone (désactivée, continue après achat, ou impulsion d'une seconde), puis Enregistrer. Le slot copie l'arme sans la consommer.

Clic droit créatif sur un obstacle : prix, canaux à déverrouiller, Enregistrer. Les réglages se propagent aux blocs d'obstacle directement connectés ; un achat retire ce groupe et débloque ses canaux. Tenir un bloc lors du clic droit permet de choisir son apparence. Aucune saisie de coordonnées n'est nécessaire.

Pendant une partie, les joueurs ne peuvent ouvrir les portes par clic droit, avec aucune des deux mains. Les réparations restent accessibles avec F ; les zombies peuvent toujours attaquer les portes.

Clic droit créatif sur un spawner pour ses canaux, ou viser le marqueur et utiliser :

```text
/zrc spawner "0" "0"
/zrc spawner "1,2" "3"
/zrc shop channels "1,2"
```

Le canal de départ 0 est actif dès le début ; les canaux positifs attendent leur déverrouillage par achat. Un canal d'arrêt positif désactive le spawner une fois déverrouillé. Les achats d'obstacles déverrouillent leurs canaux. Tout est remis à zéro entre les parties.

L'éditeur enregistre les canaux sur le spawner qui a été ouvert, même si le joueur tourne la tête pendant l'édition. Au départ, au moins un spawner ennemi doit être actif ; si tous les points joueurs sont verrouillés, ils servent de repli sans déverrouiller leurs canaux ennemis. Le démarrage recense les marqueurs des chunks chargés pour corriger un ancien index incomplet.

La Barricaded Door utilise deux moitiés, stages 5 à 0 synchronisés et lien entre deux barricades alignées. Le zombie arrache une planche après 60 ticks au contact. À zéro, les ennemis passent mais les joueurs restent bloqués, comme dans ZR. Maintenir F répare une planche par seconde. Maj + clic droit créatif main vide bascule l'ouverture permanente. Les portes vanilla détruites laissent deux blocs invisibles et se restaurent après 60 ticks de F maintenu. Relâcher, s'éloigner ou changer de cible annule la progression.

## Mystery Box, munitions et grenades

Les doubles coffres des chunks chargés sont détectés automatiquement au démarrage. Un seul devient actif et reste un coffre ; les autres sont remplacés par du bois d'épicéa écorcé pendant la partie. Leurs états et inventaires sont restaurés à la fin. Les particules signalent le coffre actif. `/zrc box` permet aussi d'enregistrer un emplacement situé plus loin. L'aperçu utilise un Item Display centré sur les deux blocs et légèrement au-dessus, sans armor stand. La récompense est décidée avant le roulement de trois secondes, puis réservée dix secondes à l'acheteur ; F la prend. Après expiration, elle disparaît sans remboursement.

Viser une interaction affiche le prompt et son coût. Un appui sur F achète immédiatement une arme murale, un obstacle, un tirage de Mystery Box ou une amélioration Pack-a-Punch. Garder F enfoncé ne paie pas plusieurs fois. Seules les réparations demandent un maintien : une seconde par planche, trois secondes par porte vanilla, avec un son lorsque la réparation est validée. Le Pack-a-Punch nécessite un signal redstone. Posséder déjà l'arme d'un mur transforme l'achat en recharge complète au même prix. Pour une arme améliorée, le supplément vaut le prix Pack-a-Punch de la map. Une nouvelle arme remplace celle sélectionnée si les deux slots sont occupés.

Les munitions des guns sont virtuelles : chargeur de base × 6 en réserve. G lance une grenade ; quatre au départ, quatre maximum, une rendue par manche. Les grenades infligent 16 dégâts + 25 % de vie maximale, atténués avec la distance ; elles blessent le lanceur mais jamais ses coéquipiers.

Le texture kit, ses modifications d'image/opacité et la connexion à une sauvegarde n'appellent aucun rechargement global des ressources. Les sprites disposent de régions réservées dans l'atlas : leurs pixels et mipmaps sont mis à jour directement, y compris les animations. Les textures identiques sont conservées. Les packs de guns utilisent aussi des modèles et emplacements préchargés. Aucun monde ni chunk n'est rechargé pour appliquer une texture.

Avec plusieurs emplacements, la Mystery Box se déplace après un seuil aléatoire de 4 à 12 achats comme ZR. Le tirage de déplacement affiche un œil de l'Ender, rembourse la monnaie ou l'objet de troc, puis active un autre coffre ; l'ancien redevient du bois. Avec un seul emplacement, elle reste utilisable sur place.

Un clic droit créatif sur un buyable avec un bloc en main applique uniquement le mimic. Main vide ouvre les réglages. Les fences, vitres fines et barreaux mimics se connectent aux voisins affichés. En créatif, portes vanilla, barricades et obstacles achetables sont traversables.


## Machines à perks et bonus

Le catalogue Classic, catégorie Création, contient cinq machines : Juggernog, Double Tap, Speed Cola, PhD Flopper et Vulture Aid. Chaque item place les deux blocs d'une machine orientée vers le joueur. Prévoir un sol solide et deux cases libres. Alimenter **l'une des deux moitiés** par redstone pour autoriser un achat avec F. Couper le courant bloque les nouveaux achats ; un effet déjà acheté reste acquis jusqu'à la mort ou à la fin de partie. Un perk ne se cumule pas avec lui-même.

En créatif, un clic droit ouvre le panneau Legacy4J de prix pour ce type de machine. Les prix par défaut, en chair putréfiée, sont 25 / 20 / 30 / 20 / 30 dans l'ordre ci-dessus. `/zrc perk price juggernog 25` modifie aussi le prix de toutes les machines Juggernog du monde, partie arrêtée. Un lingot, une patate ou une carotte paie toujours un achat à lui seul.

Les effets : +3 cœurs ; dégâts ×2 ; déplacement +20 % et temps de recharge ×0,65 ; immunité chute/feu/explosion ; 20 % de chance de sac de munitions par ennemi tué. Le sac réservé au tueur donne un chargeur de réserve à son arme tenue (8 flèches pour arc/arbalète).

Un ennemi tué par un participant a 5 % de chance de lâcher un bonus collectif aléatoire. Double Points et Instant Kill durent 30 secondes par défaut ; Nuke tue les ennemis présents et crédite 20 chairs à chaque participant ; Max Ammo remplit chargeurs, réserves, flèches et quatre grenades. `/zrc bonus double_points 45` permet de tester une durée différente ; les autres identifiants sont `instant_kill`, `nuke`, `max_ammo`.

Le pistol est donné au début de partie et au retour après une mort. Les survivants gardent leurs armes et munitions au changement de manche, avec une grenade supplémentaire (maximum quatre). Les outils/armes vanilla et le bouclier distribués en partie ont 60 points de durabilité. Le Pack-a-Punch ne leur ajoute pas Incassable.

L'anglais est la langue de référence ; choisir Français dans les options Minecraft traduit aussi les menus, interactions et compteurs Classic. Les noms des armes de packs restent ceux définis par leur auteur.


## Copier un bloc configuré

En créatif, **Ctrl + clic molette** (ou Ctrl + la touche Copier le bloc configurée dans Minecraft) copie un spawner ou un buyable avec ses paramètres. Les spawners conservent leurs canaux de départ/arrêt ; les obstacles et armes murales conservent prix, canaux, arme avec ses données, mimic et mode redstone. Les zones d'obstacles explicites suivent la nouvelle position. Le signal temporaire d'un achat précédent ne se copie pas. Le clic molette seul garde son comportement normal.

La chair putréfiée réservée au tueur traverse les blocs pendant son attraction dans un rayon de 12 blocs ; elle reste visible et doit atteindre le joueur pour être ramassée. Les autres joueurs ne peuvent toujours pas la collecter.

Le Raygun utilise une explosion compacte : rayon au sol de 2 blocs, rayon sur impact direct de 0,75 bloc et un effet visuel unique. Les roquettes et grenades gardent leur rayon propre.


## Poursuite, réparations et éclairage des tirs

Les zombies poursuivent leur cible même sans ligne de vue. La recherche de trajet vanilla dispose d'un budget de 4096 nœuds et d'une distance de recherche minimale de 192 blocs pour trouver les détours et escaliers ; le ciblage du joueur reste global. La maintenance des chunks garde le trajet choisi au lieu de le remplacer par une direction droite. La moitié supérieure d'une porte est considérée comme un espace de tête, et les ennemis ne se poussent plus entre eux à proximité des portes.

Pour réparer, viser la barricade et maintenir F. Il est ensuite possible de se retourner, de surveiller les zombies et de tirer sans perdre la progression. Relâcher F, s'éloigner à plus de 4,5 blocs ou passer derrière un obstacle interrompt la réparation.

Chaque tir crée un bref éclair de lumière vanilla de niveau 15 près du canon. Cette lumière est partagée en multijoueur, sans dépendance à un mod de lumières dynamiques. Elle disparaît après trois ticks via un tick de bloc sauvegardé, et ne notifie pas les circuits redstone voisins.


La distance maximale de marche est distincte de la proximité du joueur : dans le château, un joueur derrière un mur peut nécessiter un détour d'environ 109 étapes par l'étage et les escaliers. La navigation autorise ce détour même si un ancien zombie conserve un attribut `follow_range` de 96. Le budget reste limité à 4096 nœuds par recherche.
