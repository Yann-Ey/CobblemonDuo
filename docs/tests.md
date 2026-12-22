# Tests

## Automatiques
- `./gradlew test` : calcul des dégâts et choix de la meilleure paire d'actions.
- `./gradlew runGametest` : dresseur en duo joué jusqu'au bout, deux joueurs contre deux dresseurs joué jusqu'au bout, sauvage en 1 contre 1, joueur avec un seul Pokémon, duel entre joueurs, équipes de dresseurs valides. Pour l'aventure, avec le vrai mod des villes : limite à chaque badge, expérience et bonbons arrêtés à la limite, capture refusée au-dessus, équipes des 8 champions à chaque palier, combat de champion lancé en duo par le script du mod des villes et badge compté.
- `./gradlew runGametest -Pduel=200` : mesure du mode cheaté (hors CI, environ 5 minutes).

## Mesure du mode cheaté (22/12/2026)
Même équipe des deux côtés, niveau 50, chaque équipe jouée une fois de chaque côté. L'adversaire est l'IA de Run and Bun seule.

Deux séries, mêmes réglages : 73 à 37, puis 102 à 82. **Total : 175 à 119, soit 59,5 % de victoires (± 5,6 points)** pour le mode cheaté. Les combats encore en cours à la fin de chaque série ne sont pas comptés.

| Équipe | Cheaté | IA seule |
|---|---|---|
| sable | 29 | 9 |
| distorsion | 29 | 8 |
| seisme | 23 | 13 |
| patron | 21 | 13 |
| pluie | 21 | 18 |
| bouclier | 19 | 16 |
| soleil | 19 | 19 |
| vent | 14 | 23 |

Environ 37 combats par équipe : trop peu pour conclure équipe par équipe, mais `vent` et `soleil` sont les premières à regarder pour améliorer la coordination. La mesure oppose deux IA, elle ne dit pas la difficulté ressentie par un joueur.

## Vu dans un vrai jeu (22/12/2026, un joueur, client sous Linux sans écran)
- [x] Menu `/duo` lisible en français.
- [x] Combat complet contre Hélios en duo : choix des attaques, des cibles et des remplaçants, fin du combat, départ du dresseur.
- [x] Chaque dresseur a sa tenue et fait face au joueur. Les deux étaient faux avant cet essai (peluche, corps de profil).
- [x] Un Pokémon sauvage reste en 1 contre 1.

## Aventure vue dans un vrai jeu (22/12/2026, un joueur piloté, version 0.2.0)
- [x] Argenta apparaît dans un monde normal, avec son arène et Pierre.
- [x] Pierre se bat en duo avec notre équipe, niveaux 14 et 15. Deux combats joués au hasard jusqu'au bout : une défaite avec des Pokémon de base, une victoire avec une équipe eau et plante.
- [x] La victoire donne le badge et la limite passe de 15 à 22. `/duo badges` et le titre s'affichent.

## Pas encore vu
- [ ] Un duel entre deux vrais joueurs.
- [ ] La difficulté ressentie par un vrai joueur, et le son.
- [ ] Les sept autres arènes, la Ligue, et une aventure entière.
- [ ] Une capture refusée pendant un combat (testée hors combat seulement).
