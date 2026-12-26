<p align="center">
  <img src="docs/logo.png" width="256" alt="Logo de Cobblemon Duo">
</p>

# Cobblemon Duo

Les combats contre les dresseurs et entre joueurs se jouent en 2 contre 2, contre une IA façon Pokémon Run and Bun dont les deux Pokémon se coordonnent. Les Pokémon sauvages restent en 1 contre 1.

## Installer
Minecraft 1.21.1, Fabric, Java 21, avec dans `mods/` :
- Fabric API et Cobblemon 1.8.4 ;
- [Cobblemon Run and Bun AI](https://modrinth.com/mod/cobblemon-recobbled-advanced-trainer-ai) et ses dépendances ;
- le jar de ce mod.

### Pour l'aventure (facultatif)
[Cobblemon Cities & Structures](https://modrinth.com/mod/cobblemon-cities-structures) et ses dépendances : CobbleFurnies (avec Athena), CobbleDollars et Lithostitched. Il faut Fabric API 0.116.18 ou plus récent, et un **nouveau monde**.

Les villes de Kanto apparaissent dans le monde. Tes Pokémon s'arrêtent au niveau 15, et la limite monte à chaque badge. Les champions se battent en duo, au niveau de cette limite.

## Commandes
| Commande | Effet |
|---|---|
| `/duo` | menu cliquable des réglages |
| `/duo dresseur <id>` | défie une des équipes |
| `/duo badges` | tes badges et ta limite de niveau (ouvert à tous) |
| `/duo badge <id>` | donne ou retire un badge |
| `/duo dresseurs`, `joueurs`, `cheate`, `dynamax`, `limite` | active ou désactive un réglage |

Équipes : `pluie`, `soleil`, `sable`, `distorsion`, `vent`, `seisme`, `bouclier`, `patron`. Elles se changent dans `config/cobblemonduo.json`.

## Développer
Lire `AGENTS.md`, `docs/conception.md`, `docs/decisions.md`, `docs/pitfalls.md` et `docs/tests.md`.

## Logo

Posipi et Négapi, oreilles croisées, photographiés dans le jeu avec le Studio photo de [BrollStudio](https://github.com/Yann-Ey/BrollStudio). Leurs modèles viennent de [Cobblemon](https://modrinth.com/mod/cobblemon), sous licence [CC BY-NC 3.0](https://creativecommons.org/licenses/by-nc/3.0/deed.fr) : pas d'usage commercial du logo.
