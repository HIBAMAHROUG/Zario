# Rapport technique et théorique — SuperZario

## 1. Résumé du projet

SuperZario est un jeu de plateforme 2D à défilement horizontal développé en Kotlin pour Android. Le joueur traverse des niveaux générés de façon déterministe, collecte des pièces, évite des pièges, affronte des ennemis et des boss, puis débloque des épisodes et des personnages. L’univers est inspiré de la Tunisie et de la culture amazighe : Matmata, le désert, les lacs de sel et une forteresse.

Le projet est actuellement une **transition partielle vers la 3D**. L’épisode 1 utilise une scène OpenGL ES 2.0 superposée à la logique de jeu existante. Les épisodes 2 à 20 restent dessinés avec Android Canvas. Le rendu OpenGL est une première intégration technique, pas encore un moteur 3D complet avec des modèles de personnages détaillés.

## 2. État fonctionnel vérifié

| Élément | État observé dans le code |
|---|---|
| Plateforme | Android, Kotlin, Gradle |
| API Android | `minSdk 24`, `targetSdk 34`, `compileSdk 34` |
| Langage/JVM | Kotlin ciblant Java 17 |
| Nombre d’épisodes | 20 |
| Nombre de personnages | 9 |
| Physique | boucle fixe à 60 pas par seconde, collisions sur grille |
| Progression | préférences Android persistantes par épisode |
| Rendu des épisodes 2–20 | Canvas 2D |
| Rendu de l’épisode 1 | OpenGL ES 2.0 pour le monde, Canvas pour le HUD et les commandes |
| Test sur tablette | l’activité de jeu a été observée à environ 59–60 images/s dans les journaux SurfaceFlinger |
| Crash OpenGL identifié | corrigé : les buffers de sommets sont maintenant des buffers directs en ordre natif |

La mesure de 59–60 images/s provient des journaux de présentation des surfaces sur la tablette; elle n’est pas encore un profilage de performances complet et ne garantit pas cette cadence dans toutes les situations.

## 3. Architecture logicielle

Le code est organisé autour de quelques responsabilités principales :

- `MainActivity` : menu principal et accès au sélecteur d’épisodes; affiche également le crédit arabe « تم تطويره بواسطة إدريس ».
- `EpisodeActivity` : sélection de l’épisode déverrouillé et du personnage disponible.
- `GameActivity` : cycle de vie de la partie, superposition de l’introduction/pause/résultat, musique et sauvegarde des fins d’épisode.
- `GameView` : boucle de jeu, entrées tactiles et clavier, règles, ennemis, collisions et rendu Canvas.
- `GameGLView` : rendu OpenGL ES 2.0 actif pour l’épisode 1; reçoit la position du joueur et la position de caméra par `onWorldUpdate`.
- `Level` : génération procédurale de la grille, des obstacles, des pièces, des ennemis et des boss.
- `Physics` : déplacement d’un corps et résolution des collisions horizontales et verticales avec les cases solides.
- `Entities` : corps physiques, ennemis et projectiles.
- `Support` : registre des personnages, textes narratifs, sauvegarde et effets sonores/musique.

Le jeu sépare donc la **simulation** et son **affichage** : le monde OpenGL de l’épisode 1 ne décide pas de la physique. La simulation reste dans `GameView`; ce dernier transmet les coordonnées au renderer via le listener de `GameActivity`. Cette séparation permet de remplacer graduellement les rendus sans réécrire en même temps les règles du jeu.

## 4. Modèle théorique du jeu

### 4.1 Espace de jeu

Le niveau est une grille de 12 rangées. Chaque cellule contient un symbole décrivant son rôle :

| Symbole | Sens | Solide pour les collisions |
|---|---|---|
| espace | vide | non |
| `#` | sol | oui |
| `B` | brique destructible | oui |
| `P` | plateforme | oui |
| `^` | pics | non; inflige des dégâts au contact |
| `c` | pièce | non; collectée au contact |

Les coordonnées physiques sont exprimées en unités de grille, pas en pixels. Le joueur commence à `x = 2`, juste au-dessus du sol. Le rendu convertit ensuite les unités de monde en coordonnées écran.

### 4.2 Génération procédurale

La fonction `Level.generate(ep)` initialise un générateur pseudo-aléatoire avec la graine `ep × 7919`. Ainsi, un épisode donné produit le même agencement à chaque lancement, ce qui facilite la reproduction des parties et le débogage.

La longueur du corps principal vaut `90 + 6 × numéro d’épisode` cases. Les arènes de boss ajoutent 22 cases, les autres épisodes en ajoutent 6. À intervalles successifs, le générateur choisit parmi des fosses, des pics, des plateformes avec pièces, des ennemis, des escaliers de briques ou des groupes de pièces.

La difficulté varie principalement par la largeur potentielle des fosses et le type d’ennemis disponibles. Les types de chauves-souris apparaissent à partir de l’épisode 11 et les soldats à partir de l’épisode 16.

### 4.3 Simulation physique

La boucle de jeu est un accumulateur à pas fixe :

$$
\Delta t = \frac{1}{60}\;\text{s}
$$

Le temps réel écoulé est accumulé, puis la simulation exécute zéro ou plusieurs mises à jour de durée `Δt`. Le temps ajouté par une seule image est plafonné à 0,1 seconde afin de limiter les grands sauts de simulation après une pause de l’ordonnanceur.

En déplacement normal, la vitesse horizontale est directement déterminée par l’entrée du joueur. La vitesse verticale suit une intégration d’Euler semi-implicite :

$$
v_y^{n+1} = \min(v_y^n + g\Delta t, 25), \qquad
y^{n+1} = y^n + v_y^{n+1}\Delta t
$$

où `g = 40` unités/s². Un saut applique une vitesse verticale initiale de `−16` unités/s; le signe négatif correspond au haut de l’écran dans le repère logique. La hauteur du saut est réduite si le bouton est relâché tôt. Le personnage Yazir reçoit un coefficient de saut de 1,12 et une possibilité de double saut.

La résolution des collisions est effectuée séparément sur les axes X et Y. Après chaque déplacement, les cellules recouvertes par le rectangle du corps sont testées; en cas de contact, la position est corrigée au bord de la cellule et la vitesse sur cet axe est annulée. Cette méthode est simple et adaptée aux plateformes à grille, mais elle ne fait pas encore de balayage continu contre les collisions très rapides.

### 4.4 Caméra

La caméra Canvas suit le joueur en le maintenant environ à 35 % de la largeur visible, puis borne son défilement aux extrémités du niveau. Le renderer OpenGL lisse également sa position par interpolation vers la caméra logique. Le but est de réduire les secousses lorsque le joueur avance tout en gardant un contexte visible devant lui.

## 5. Règles de partie

- Le joueur commence avec trois vies.
- Les pièces sont collectées lorsqu’elles intersectent le rectangle du joueur.
- Une chute sous la limite du monde retire une vie et replace le joueur à la dernière position sûre enregistrée; une courte invulnérabilité est appliquée.
- Les pics et les contacts avec des ennemis peuvent retirer une vie. Une période d’invulnérabilité empêche les dégâts répétés instantanés.
- Un saut sur un ennemi peut le blesser et rebondir le joueur.
- Les projectiles amicaux blessent les ennemis; les projectiles hostiles blessent le joueur, sauf lorsque la protection correspondante est active.
- Le drapeau de fin termine un épisode normal. Dans un épisode de boss, il n’est franchissable pour gagner qu’après la mort du boss.
- Une victoire attribue de une à trois étoiles selon les vies restantes; une défaite attribue zéro étoile.
- Les ennemis ordinaires donnent deux pièces lorsqu’ils sont vaincus; un boss donne cinquante pièces.

Les boss sont placés aux épisodes 5, 10, 15 et 20. Le boss 5 est le Scorpion géant, les épisodes 10 et 15 utilisent la Sorcière du Sel et l’épisode 20 le Mauvais Empereur. Les boss possèdent plusieurs points de vie et leur comportement évolue par phases à mesure qu’ils sont blessés.

## 6. Personnages et capacités

Les personnages sont sélectionnés selon la progression. Les seuils de déblocage et capacités déclarées sont les suivants :

| Personnage | Débloqué à | Action actuelle |
|---|---:|---|
| Zario | épisode 1 | lance une pierre; projectile amical, recharge de 0,45 s |
| Yazir | épisode 3 | saut plus haut, double saut et bond spécial; recharge du bond de 1,2 s |
| X | épisode 6 | déplacement normal plus rapide et dash invulnérable; recharge de 1 s |
| Le Boxeur | épisode 9 | attaque rapprochée qui peut briser les briques; recharge de 0,45 s |
| La Vache | épisode 12 | forme solide protectrice pendant 2 s; recharge de 3,5 s |
| Nahla | épisode 14 | projectile de flamme plus rapide, recharge de 0,28 s |
| Amine | épisode 16 | protection/invulnérabilité pendant 1,8 s; recharge de 3 s |
| Samira | épisode 18 | action de type marteau reposant actuellement sur l’attaque de mêlée et la destruction de briques; recharge de 0,7 s |
| Rayan | épisode 20 | dash plus long avec invulnérabilité brève; recharge de 0,75 s |

Les capacités ne sont pas toutes également distinctes dans l’implémentation actuelle : l’action de Samira partage le mécanisme de mêlée/destruction des briques, et la protection d’Amine réutilise le minuteur de solidification. Les valeurs sont des paramètres présents dans le code, mais aucun processus formel d’équilibrage ou test statistique n’est inclus.

## 7. Commandes

### Écran tactile

Les quatre zones tactiles sont dessinées en bas de l’écran : gauche, droite, saut et action. Le bouton de pause se trouve en haut à droite. Les entrées sont calculées sur les contacts actifs, ce qui permet d’appuyer simultanément sur déplacement et saut/action.

### Clavier ou émulateur

| Action | Touches |
|---|---|
| Aller à gauche | flèche gauche ou `A` |
| Aller à droite | flèche droite ou `D` |
| Sauter | flèche haut, `W` ou espace |
| Capacité | centre du pavé, `X` ou Entrée |
| Pause | `P` ou Échap |

Un tampon de saut, une fenêtre de tolérance après avoir quitté une plateforme (coyote time) et les vibrations haptiques ne sont pas encore implémentés.

## 8. Rendu et passage à OpenGL ES

### Canvas — épisodes 2 à 20

Le rendu Canvas dessine les gradients du ciel, le soleil, les étoiles du thème de forteresse, les nuages, les collines en parallaxe, les maisons de Matmata, la grille, le drapeau, les ennemis, les projectiles, le personnage et l’interface. Les personnages sont des formes dessinées à partir de primitives Android; ils ne sont pas des modèles 3D importés.

### OpenGL ES 2.0 — épisode 1

`GameGLView` crée un contexte ES 2.0 et un programme shader avec positions, normales, matrices modèle/vue/projection et éclairage diffus. Le monde dessine un sous-ensemble des cellules visibles avec des cubes et fait interpoler la caméra vers la position envoyée par la simulation.

La surface Canvas de `GameView` est conservée au-dessus du monde GL pour les contrôles et le HUD. Le reste de la logique (mouvement, collecte, collisions, dégâts, ennemis, fin et sauvegarde) reste celui du moteur de jeu existant.

Un plantage matériel de l’épisode 1 a été diagnostiqué dans les logs : `glVertexAttribPointer` exigeait des buffers directs en ordre natif, mais le renderer fournissait des buffers alloués sur le tas. Les tableaux de sommets et normales utilisent maintenant `ByteBuffer.allocateDirect(...).order(ByteOrder.nativeOrder()).asFloatBuffer()`.

**Limites actuelles de la scène GL :** le joueur est encore représenté par deux cubes superposés; les ennemis, boss, drapeau et projectiles ne sont pas encore convertis en objets OpenGL; le renderer ne reflète pas encore les pièces collectées dans l’état mutable du niveau; les ombres projetées et modèles squelettiques animés ne sont pas implémentés. Les épisodes 2 à 20 restent Canvas.

## 9. Progression et persistance

`SaveManager` utilise `SharedPreferences` Android dans l’espace privé de l’application. Il enregistre :

- l’épisode maximum déverrouillé;
- le nombre total de pièces;
- le meilleur nombre d’étoiles de chaque épisode.

La fin d’un épisode ajoute les pièces obtenues, met à jour le meilleur score et déverrouille l’épisode suivant jusqu’à l’épisode 20. La réinitialisation efface ces données locales. Il n’y a pas de synchronisation cloud ni de sauvegarde chiffrée à distance.

## 10. Audio

Les effets courts sont produits par `ToneGenerator` avec quelques tons distincts pour le saut, la collecte et les dégâts. La musique est chargée de façon optionnelle à partir de ressources Android `raw` nommées `music_theme_1` à `music_theme_4`. Si la ressource correspondant au thème n’existe pas, aucune musique n’est démarrée.

Le code contient un interrupteur global `GameAudio.enabled`, mais l’interface ne propose pas encore de réglages séparés pour musique et effets, ni de curseurs de volume. Le projet ne documente pas de fichiers musicaux ou d’effets externes sous licence; tout fichier audio ajouté devra avoir une origine et une licence vérifiables.

## 11. Direction artistique

La structure des thèmes suit quatre zones de cinq épisodes : Matmata, désert, lac de sel et forteresse. Les couleurs, les décors et certains types d’ennemis varient avec le thème. Le crédit arabe reste affiché au lancement du menu principal.

Cette identité est déjà présente dans les noms, la narration et le décor Canvas, mais elle n’est pas encore un système d’art complet partagé entre tous les écrans. La scène OpenGL actuelle est encore une scène de prototypage et n’a pas les matériaux, silhouettes et animations nécessaires au niveau de finition visé.

## 12. Qualité, risques et travaux à poursuivre

### Points positifs

- Simulation déterministe de niveau grâce à une graine associée à l’épisode.
- Séparation exploitable entre simulation et rendu pour une migration progressive.
- Pas physique fixe de 60 Hz.
- Progression locale conservée entre les lancements.
- Épisode 1 OpenGL compilé, installé et lancé sur la tablette après correction des buffers.
- Journaux de la tablette montrant des surfaces proches de 60 FPS pendant l’observation.

### Limites importantes

1. **Rendu hybride** : seule la première scène utilise OpenGL; les autres épisodes restent Canvas.
2. **Modèles provisoires** : les cubes de la scène GL ne sont pas encore des personnages ou décors détaillés.
3. **Deux surfaces par partie en épisode 1** : GLSurfaceView et SurfaceView Canvas sont empilés; leur composition et leur cycle de vie doivent être testés sur plusieurs versions Android et rotations.
4. **État du monde dupliqué** : le renderer construit une grille à partir de l’épisode et reçoit la position du joueur, mais ne reçoit pas encore tous les changements de simulation (pièces prises, briques cassées, ennemis, boss).
5. **Boucle et rendu** : la simulation est fixe, mais le thread Canvas et le renderer OpenGL ont leur propre cadence; il reste à vérifier leur synchronisation et la durée de vie sur pause/reprise.
6. **Contrôles avancés** : pas de jump buffering ni de coyote time.
7. **Tests automatisés** : aucune suite de tests unitaires ou instrumentés n’est encore configurée pour les règles, les sauvegardes ou la compatibilité des écrans.
8. **Qualité de production** : pas encore de profilage GPU/CPU soutenu, de test de chauffe/batterie, ni de mesure FPS instrumentée sur plusieurs minutes.

## 13. Plan technique recommandé

1. Stabiliser l’épisode 1 sur la tablette : vérifier le menu de démarrage, la pause/reprise, les entrées simultanées, les changements d’application et le retour depuis pause; journaliser les erreurs GL.
2. Établir un contrat d’état partagé entre le moteur de simulation et le renderer, afin que les objets dessinés reflètent les collisions, pièces, ennemis et changements de blocs réels.
3. Remplacer le personnage-cube par un modèle construit à partir de primitives articulées, puis ajouter les poses idle/course/saut/action pilotées par l’état du joueur.
4. Convertir les éléments de décor et les ennemis en rendu GL sans toucher d’abord à la physique ni à la progression.
5. Porter les épisodes par lots de thèmes (Matmata, désert, sel, forteresse) et comparer les résultats à la génération actuelle.
6. Ajouter les contrôles de confort, les effets de contact et les paramètres audio après la stabilisation du rendu.
7. Mesurer les temps CPU/GPU, les images perdues, la mémoire et la consommation sur la tablette cible; définir des seuils d’acceptation reproductibles.

Chaque étape devrait conserver un APK installable et vérifier explicitement les invariants : épisode accessible, trois vies au départ, collecte, boss verrouillant sa sortie, étoiles, pièces et personnage sélectionné.

## 14. Conclusion

SuperZario possède déjà un noyau de plateforme jouable avec 20 épisodes, neuf personnages, progression locale, pièges, ennemis et boss. La première intégration OpenGL ES fonctionne techniquement et le crash de buffer a été corrigé. Toutefois, il est important de qualifier honnêtement l’étape actuelle : **le jeu n’est pas encore entièrement en 3D**. L’épisode 1 dispose d’un renderer GLES2 de prototype; la simulation reste 2D et les épisodes 2 à 20 utilisent encore Canvas.

La stratégie la moins risquée consiste à conserver la simulation et les sauvegardes, puis à migrer le rendu progressivement en validant chaque thème sur la tablette avant de poursuivre.