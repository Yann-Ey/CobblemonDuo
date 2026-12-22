# Cobblemon Duo

Les combats contre les dresseurs et entre joueurs se jouent en 2 contre 2, contre une IA façon Pokémon Run and Bun dont les deux Pokémon se coordonnent. Les Pokémon sauvages restent en 1 contre 1.

## Installer
Minecraft 1.21.1, Fabric, Java 21, avec dans `mods/` :
- Fabric API et Cobblemon 1.8.4 ;
- [Cobblemon Run and Bun AI](https://modrinth.com/mod/cobblemon-recobbled-advanced-trainer-ai) et ses dépendances ;
- le jar de ce mod.

## Commandes
| Commande | Effet |
|---|---|
| `/duo` | menu cliquable des réglages |
| `/duo dresseur <id>` | défie une des équipes |
| `/duo dresseurs`, `joueurs`, `cheate`, `dynamax` | active ou désactive un réglage |

Équipes : `pluie`, `soleil`, `sable`, `distorsion`, `vent`, `seisme`, `bouclier`, `patron`. Elles se changent dans `config/cobblemonduo.json`.

## Développer
Lire `AGENTS.md`, `docs/conception.md`, `docs/decisions.md`, `docs/pitfalls.md` et `docs/tests.md`.
