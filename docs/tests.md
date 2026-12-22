# Tests

## Automatiques
- `./gradlew test` : calcul des dégâts et choix de la meilleure paire d'actions.
- `./gradlew runGametest` : dresseur en duo joué jusqu'au bout, deux joueurs contre deux dresseurs joué jusqu'au bout, sauvage en 1 contre 1, joueur avec un seul Pokémon, duel entre joueurs, équipes de dresseurs valides.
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

## À faire dans un vrai jeu
- [ ] Un combat complet avec `/duo dresseur pluie` : choix des cibles, animations, départ du dresseur.
- [ ] Un duel entre deux vrais joueurs.
- [ ] La difficulté ressentie.
