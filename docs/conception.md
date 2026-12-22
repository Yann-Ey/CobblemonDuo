# Conception

Version complète : https://claude.ai/artifact/SxXyvDaDSuKN22y4iBn1QX

## En gros
1. `BattleRegistryMixin` voit passer tous les combats et demande à `DuoFormat` s'il faut les jouer en 2 contre 2.
2. Le mod `rbrctai` choisit une action pour chaque Pokémon du dresseur, comme dans Run and Bun.
3. En mode cheaté, `Coordinator` revoit les deux choix ensemble avant l'envoi au moteur de combat.

## Le mode cheaté
- `BattleReader` lit l'état réel du combat (l'équipe du joueur est connue, c'est la triche) et `DamageCalculator` estime les dégâts.
- `PairPlanner` essaie toutes les paires d'actions, `TurnSimulator` joue le tour, et la meilleure note gagne. Le choix de l'IA d'origine a un bonus (`LOYALTY`) : on ne le change que si le gain est net.
- Une erreur ou un choix refusé ramène toujours au choix de l'IA d'origine.

## L'aventure
Le mod « Cobblemon Cities & Structures » pose les villes, les arènes et la Ligue dans le monde. Notre mod ajoute :
- `adventure/LevelCap` : la limite de niveau selon les badges, qui sont les progrès donnés par ce mod ;
- `adventure/Adventure` : l'annonce des nouvelles limites, `/duo badges`, et le remplacement des scripts d'équipe des champions par ceux de `data/cobblemonduo/molang/cities` ;
- `q.player.duo_level_cap` : la limite, lisible dans n'importe quel script Cobblemon.

## Pour un autre mod
Rien à appeler : déclarer `cobblemonduo` en dépendance, puis lancer un combat normal avec un `NPCBattleActor`. En 1 contre 1, il passe en duo. En `GEN_9_MULTI`, le format est gardé et chaque dresseur tient compte de son allié sans connaître son choix.
