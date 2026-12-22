# 🏰 Siege of Aldoria

A Java Swing Tower Defense game set in the medieval fantasy world of Aldoria.

## 🎮 How to Play

### Launch
```bash
java -jar SiegeOfAldoria.jar
# or on Windows
run.bat
```

### Build from source
```bash
build.bat              # Windows (double-clic)
bash build.sh          # → SiegeOfAldoria.jar (utilise JAVA_HOME ou le JDK du PATH)
bash build.sh --exe    # + application native via jpackage
mvn package            # → target/SiegeOfAldoria.jar
```

### Controls

| Touche / Action | Effet |
|---|---|
| `ESPACE` / `ENTREE` | Démarrer la vague / Pause / Reprendre / Chapitre suivant après une victoire |
| `1` … `5` | Sélectionner Archer, Druide, Mage, Canon, Caserne |
| `Clic gauche` (carte) | Poser la tour sélectionnée |
| `Maj` + `Clic gauche` | Poser plusieurs tours du même type à la suite |
| `Clic gauche` (tour) | Ouvrir la fiche de la tour (boutons cliquables) |
| `Clic droit` / `ESC` | Annuler le placement / Fermer la fiche |
| `U` | Améliorer la tour sélectionnée |
| `S` | Vendre la tour sélectionnée |
| `A` | Acheter la capacité spéciale de la tour sélectionnée |
| `T` | Changer le mode de ciblage (Premier → Dernier → Plus fort → Plus proche) |
| `N` | Appeler la vague suivante en avance (or bonus) |
| `X` | Changer la vitesse de jeu (x1 → x2 → x3) |
| `P` | Paramètres (musique, réinitialisation de la progression) |
| `M` | Musique on/off |
| `Q` | Quitter le niveau (en pause, en préparation ou entre deux vagues) |
| `R` | Rejouer le niveau (Défaite / Victoire) |
| `ESC` (Défaite / Victoire) | Revenir à la carte de campagne |

Toutes ces actions ont aussi leur bouton à l'écran, avec la touche indiquée dessus ou dans son infobulle.
La liste des raccourcis se trouve dans les **Paramètres**, la description des ennemis dans le **Bestiaire** (menu).
Pendant un dialogue, `ESPACE` ou un clic passe à la réplique suivante, et `ESC` passe la scène.

## 🎓 Tutoriel

Au premier lancement du chapitre 1, Maëlle guide les premiers gestes : choisir et poser une tour, ouvrir sa fiche, lancer
une vague, mettre en pause. **Passer le tutoriel** le ferme pour de bon ; le bouton **Tutoriel** du menu le relance.

## 📖 Histoire

Une source de la forêt devient noire, et votre avant-poste est le seul encore debout sur la route.
Chaque chapitre s'ouvre et se conclut par un dialogue (joué une seule fois), et les personnages réagissent pendant les vagues.
Les **Chroniques** (menu) rassemblent le royaume, les personnages, les ennemis et les scènes à revoir : leurs pages
arrachées se retrouvent en gagnant des chapitres. L'histoire complète, fin comprise, est dans [`LORE.md`](LORE.md).

## 🗼 Tours

| Tour | Coût | Portée | Dégâts | Cadence | Capacité spéciale (prix) |
|---|---|---|---|---|---|
| **Archer** | 60 | 192 px | 20 | 1.5/s | **Rafale** (40 or) — 5 flèches sur 5 cibles, toutes les 12s |
| **Druide** | 90 | 150 px | 10 | 0.7/s | **Enracinement** (50 or) — immobilise tous les ennemis en portée 2.5s, toutes les 16s |
| **Mage** | 100 | 160 px | 30 | 0.9/s | **Nova** (60 or) — ralentit TOUS les ennemis à 30% pendant 3s, toutes les 18s |
| **Cannon** | 130 | 176 px | 70 | 0.5/s | **Barrage** (70 or) — 3 boulets AoE 2× dégâts, toutes les 15s |
| **Caserne** | 110 | — | — | — | **Fureur** (80 or) — soldats renforcés (2× HP, 1.5× dégâts) |

- Les projectiles du **Mage ignorent l'armure** (et le bouclier de Mal'Karath).
- Les lianes du **Druide** n'atteignent pas les volants (sauf la cible directe).
- La fiche de tour affiche en vert les statistiques après amélioration.

### Améliorations
Chaque tour peut être améliorée **jusqu'au niveau 3** (+40 % dégâts, +10 % portée, +15 % cadence par niveau).
La revente rapporte 60 % de l'investissement.  
Les capacités spéciales s'achètent séparément avec `[A]` et s'activent automatiquement une fois achetées.

### Barre de recharge
Une barre colorée sous chaque tour de niveau 3 indique le temps restant avant la prochaine activation de la capacité. Un anneau d'expansion s'affiche à chaque déclenchement.

## ⚔️ Caserne

La Caserne invoque une escouade permanente de soldats mêlée autour d'elle :
- **Niveau 1** : 3 soldats | **Niveau 2** : 4 soldats | **Niveau 3** : 5 soldats
- Les soldats attaquent automatiquement les ennemis terrestres en portée (55 px)
- Ils se **régénèrent** hors combat, mais ne peuvent ni bloquer ni frapper les **volants**
- **Les ennemis s'arrêtent** dès qu'ils entrent au contact d'un soldat et se battent jusqu'à ce que le soldat meure
- Un soldat tué repop après **15 secondes**
- **Fureur** (80 or) : remplace immédiatement toute l'escouade par des soldats améliorés (HP orange)

## 👹 Ennemis

| Ennemi | HP | Vitesse | Récompense | Particularité | Vies perdues |
|---|---|---|---|---|---|
| **Slime** | 45 | Moyenne | 10 or | — | 1 |
| **Goblin** | 55 | Rapide | 11 or | — | 1 |
| **Loup affamé** (dès le chapitre I) | 70 | Très rapide | 11 or | Saute par-dessus le premier soldat | 1 |
| **Orc** | 180 | Moyenne | 15 or | Armure 10 % | 1 |
| **Chamane gobelin** (II) | 140 | Moyenne | 22 or | Soigne 10 % des PV autour de lui toutes les 2,5 s | 1 |
| **Scorpion des sables** (III) | 170 | Moyenne | 20 or | Armure 10 %, plonge sous la route 1,4 s : intouchable | 1 |
| **Troll** | 450 | Lente | 30 or | Armure 20 %, se régénère après 2 s sans dégâts | 2 |
| **Feu follet** (IV) | 115 | Rapide | 16 or | Insensible aux soldats, ralentissements et racines | 1 |
| **Squelette** (IV) | 90 | Moyenne | 12 or | **Sort du sol** entre 10 et 38 % de la route | 1 |
| **Porte-bouclier** (V) | 190 | Lente | 24 or | Armure 10 %, bouclier de 170 que seule la magie traverse | 1 |
| **Golem de lave** (VI) | 270 | Lente | 20 or | Armure 15 %, se brise en deux petits golems (80 PV) | 2 |
| **Dragon** | 900 | Moyenne | 80 or | **Volant** : ignore les soldats | 3 |
| **Ignaros** (boss) | 4500 | Lente | 300 or | Volant, accès de rage (vitesse ×1.6) | 10 |
| **Mal'Karath** (boss final) | 6000 | Très lente | 500 or | Invoque des Slimes, bouclier de Cristal Noir | 20 |

Les PV augmentent à chaque vague et à chaque chapitre ; la vitesse progresse plus doucement (plafonnée à ×1.6).
Les boss résistent aux ralentissements et disposent d'une barre de vie dédiée en haut de l'écran.

## 🌊 Vagues

10 vagues par niveau, propres à chaque chapitre : chacun apporte un nouvel ennemi (deux aux Marécages), qui revient ensuite. Les Dragons arrivent à la vague 7.
La composition se règle dans le tableau `WAVES` de `map/WaveManager.java` (`"wolf4 orc6"` = 4 loups puis 6 orcs).
Au chapitre VI, **Ignaros** surgit à la vague 9 et **Mal'Karath** en personne à la vague 10.

- **Aperçu** : la composition de la prochaine vague est affichée dans la barre latérale.
- **Bonus de fin de vague** : `20 + 5 × n° de vague` pièces d'or.
- **Vague anticipée** (`N`) : dès que tous les ennemis d'une vague sont sortis, appelez la suivante pour `10 + 3 × ennemis restants` pièces d'or.

## ⚡ Vitesse de jeu

Appuyez sur `[X]` pendant une vague, ou cliquez sur le bouton de vitesse à droite du rempart, pour passer de ×1 à ×2 puis ×3.

## 🗺️ Niveaux

| Niveau | Nom | Difficulté | Or de départ |
|---|---|---|---|
| 1 | Forêt d'Aldoria | Facile | 150 |
| 2 | Plaines du Roi | Facile+ | 190 |
| 3 | Désert Brûlant | Moyen | 230 |
| 4 | Marécages Sombres | Difficile | 270 |
| 5 | Forteresse | Difficile+ | 310 |
| 6 | Mont du Dragon | Expert (boss) | 350 |

Chaque niveau a son propre décor. Le Désert Brûlant et la Forteresse ont **deux entrées** qui se
rejoignent ; les Marécages Sombres et le Mont du Dragon ont une **fourche** : les ennemis au sol alternent entre les deux routes, boss et dragons gardent la route
principale. Les plaques « Entrée » / « Sortie » ne s'affichent qu'entre les vagues.
Terminer un niveau avec 2 ou 3 étoiles donne +25 / +50 or au départ du suivant.
Étoiles : 3 ★ avec 15 vies ou plus, 2 ★ avec 8 vies ou plus, 1 ★ sinon.

## 💾 Sauvegarde

La progression (niveaux débloqués, étoiles, records) et le réglage de la musique sont sauvegardés automatiquement dans
`~/.siegeofaldoria/save.properties`. Elle peut être réinitialisée depuis les **Paramètres** (`P`).

## 🏰 Interface

Le style (pierre, étendard bleu, parchemin, or) est centralisé dans `ui/Theme.java`. Les boutons sont déclarés pendant
le rendu (`ui/Hits.java`) : leur zone de clic suit toujours leur dessin.
Polices : **Grenze** et **Grenze Gotisch** (Omnibus-Type), licence SIL OFL, voir `assets/fonts/OFL.txt`.

## 🎨 Générer des assets avec Gemini

### Avec l'abonnement Gemini (Windows, sans clé API)
1. Installer [Python](https://www.python.org/downloads/) (cocher « Add python.exe to PATH »).
2. Double-cliquer sur **`tools\assets.bat`** :
   - **1** copie le prompt d'un asset dans le presse-papiers → le coller dans [gemini.google.com](https://gemini.google.com) ;
   - télécharger l'image et la renommer avec le nom de l'asset (ex. `goblin_walk.png`) ;
   - **2** importe les images du dossier Téléchargements : fond magenta rendu transparent, filigrane Gemini effacé,
     recadrage et mise à la taille exacte du jeu ;
   - **4** reconstruit le jeu (`build.bat`, JDK 17+ requis).

Tous les prompts sont aussi lisibles dans [`tools/PROMPTS_GEMINI.md`](tools/PROMPTS_GEMINI.md).

### Avec une clé API (optionnel)
```bash
pip install google-genai pillow
export GEMINI_API_KEY="ta_cle"        # https://aistudio.google.com/apikey
python tools/gemini_assets.py goblin_walk troll_walk
```

Les planches de marche font 8 colonnes × 4 lignes (bas, haut, gauche, droite). Le jeu charge automatiquement
`goblin_walk.png`, `troll_walk.png`, `dragon_fly.png`, `ignaros.png`, `malkarath.png` et `units/soldier_walk.png` (soldats de la Caserne, tournés vers leur cible), en plus de l'Orc et du Slime.
Les planches `wolf_walk`, `shaman_walk`, `scorpion_walk`, `wisp_walk`, `skeleton_walk`, `shieldbearer_walk` et `golem_walk` sont provisoires,
dessinées par `tools/mob_sprites.py` ; importer une image du même nom les remplace. Le bouclier du porte-bouclier est dessiné par le jeu.
Les tours utilisent une planche 3 × 1 (niveaux 1, 2, 3) en vue de trois-quarts : `towers/archer.png`, `mage.png`,
`cannon.png`, `caserne.png`, `druide.png` (une tour sans image garde son dessin vectoriel). Le sprite du niveau 1 sert
aussi d'icône dans la boutique.
Les cartes (forêt : niveaux 1-2, désert : 3, marais `swamp` : 4, forteresse `fortress` : 5, volcan : 6) utilisent, par thème, dans `assets/tiles/` :
- `<thème>_ground/_path/_deco/_water.png` : textures de base (sol, chemin, décor, eau), import de `tiles_<thème>`
  (4 carrés) — à faire en premier pour un nouveau thème ;
- `<thème>_road.png` : chemin auto-raccordé (horizontal, vertical, 4 virages, puis 4 embranchements en T et une croix
  composés automatiquement par le script), import de `<thème>_road` (planche 3 × 2) ;
- `<thème>_litter1.png, 2…` (optionnel) : débris posés sur ~13 % des cases libres ; ceux de la forêt (rochers moussus,
  fougère, cailloux, rondins) sont générés par `tools/forest_litter.py` à partir de l'image `forest_eau` ;
- `<thème>_groundvar.png` : variantes de sol carrées posées par taches (planche horizontale, côté = hauteur),
  import de `<thème>_sol` (planche 2 × 2) ;
- `<thème>_decal1.png, 2…` : pour les thèmes listés dans `DECALS` (`gemini_assets.py`), la planche `<thème>_sol` est
  découpée objet par objet ; le jeu pose chacun entier, jamais sur la route, un bassin, un arbre ou une porte ;
- `<thème>_pool1/2.png` : bassins (étang, oasis, cratère de lave…), import de `<thème>_eau` (`volcano_lave` pour le volcan) ;
- `<thème>_marsh.png` (marais) : grand marécage tiré de la mare de `<thème>_eau` ; dans la forteresse, `_pool2` est le tronçon
  de la douve, répété sur toute la hauteur de la carte et franchi par la route ;
- `fortress_mark_*.png` (impacts de boulets, fissures) : dessinées par `tools/fortress_marks.py`, à plat sur les dalles, sans bloquer de case ;
- objets des planches 8 × 5 `<thème>_objets` (fond magenta) : pour le volcan, `_obstacle1…` va sur les
  cases bloquées et `_prop1…` au milieu de cases constructibles (l'objet disparaît quand on y bâtit). Pour les autres biomes, `_obj_<nom>.png` sert aux scènes composées à la main dans `GameMap.scenes()` : une case décorée y est bloquée,
  une case nue est constructible. Échelles par objet dans `NAMED_OBJECTS`, contrastes sol / route dans `TONES` ;
- `<thème>_gate_entry/exit.png` : portail d'entrée et porte du royaume, import de `<thème>_portes` (fond magenta).
  Images conservées mais plus affichées : seules les plaques « Entrée » / « Sortie » marquent les bords de la route.
Le script recadre les tuiles, recale la largeur du chemin, nettoie les bords des droites (touffes en dents de scie)
et retourne un virage mal orienté par Gemini.
Les tuiles en T et la croix sont composées à partir des deux droites : le pavé du bras efface la bordure qu'il traverse.
Les tours sont agrandies et posées sur un socle de pierre sombre à liseré bleu royal, avec un fanion (`util/TowerArt.java`) ; ces couleurs sont réservées aux tours actives.
Le liseré pourpre laissé par le fond magenta est retiré à l'import ; `gemini_assets.py --despill` le retire des sprites déjà en place.
Tours et unités reçoivent une ombre portée au sol et un mince contour sombre (`util/Relief.java`), ajoutés par le jeu : inutile de les peindre.
Ordre de dessin : sol, bassins, détails au sol, route, puis arbres et objets. Un bassin trop large est réduit pour ne jamais toucher la route.

## 🔧 Prérequis

- Java 17+ (testé sur Java 21 et 26)
- Java Swing pur ; seule dépendance : JLayer (lecture MP3), incluse dans le JAR
