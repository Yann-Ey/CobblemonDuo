# Décisions

## Prises par Yann (22/12/2026)
- Combats en duo avec une IA « bien cheatée », façon Pokémon Run and Bun.
- **Dresseurs et joueurs seulement** en duo. Les sauvages restent en 1 contre 1, avec la capture normale.
- Le mod Soul Link utilise ce mod.
- Le mod devient **une aventure normale** : on évolue dans la région, avec des arènes et une limite de niveau.
- La région est **un monde Minecraft normal où apparaissent les villes de Kanto**, et non une carte faite à la main.

## Choix par défaut de Claude (réversibles)
- L'IA vient du mod « Cobblemon Run and Bun AI » (`rbrctai`), installé à côté. Son code n'est ni copié ni embarqué : sa licence est AGPL sur Modrinth et MIT dans le jar.
- Mode cheaté activé par défaut, réglable avec `/duo cheate`.
- Pas de Dynamax pour les dresseurs : il n'existe pas dans Run and Bun, et un joueur a besoin d'un objet pour s'en servir.
- Un camp avec un seul Pokémon debout : le combat reste en 1 contre 1.
- Un combat déjà lancé dans un autre format (deux joueurs contre deux dresseurs, triple…) n'est jamais modifié.
- Un dresseur PNJ avec l'étiquette `cobblemonduo.fidele` garde l'IA de Run and Bun seule, sans coordination.

## Aventure (choix par défaut de Claude, réversibles)
- Les villes viennent du mod « Cobblemon Cities & Structures » (`ccs`), installé à côté et facultatif. Rien n'est copié. Sans lui, la limite de niveau est coupée : le joueur resterait bloqué à 15.
- Limite selon le nombre de badges, dans n'importe quel ordre : 15, 22, 28, 35, 42, 48, 54, 60, 70, puis plus de limite une fois Maître (`levelCaps` dans la config).
- **Champions et Conseil des 4 au niveau de la limite.** Le mod des villes leur donne un niveau minimum fixe (15 pour Pierre, 75 pour Auguste, 85 pour la Ligue), impossible à atteindre avec une limite. Les rivaux et la Team Rocket gardent le leur, sans dépasser la limite.
- Chaque champion a deux équipes de duo : 4 Pokémon sous le niveau 35, 6 ensuite. Le Conseil des 4, les rivaux et les dresseurs des routes gardent les équipes du mod des villes.
- Le réglage « classic » du mod des villes remet ses équipes des jeux d'origine.
- Un Pokémon reçu par échange peut dépasser la limite : les champions montent alors à son niveau.
- La touche de combat de Cobblemon (R) est libérée toute seule au lancement : les raccourcis d'autres mods (Iris, JEI…) restés par défaut dessus sont retirés.
- Les grands moments de la partie sont annoncés au mod B-roll s'il est installé (`BrollMarks`, côté client), pour les repères et les plans extérieurs ; ni paquet réseau ni dépendance en plus.
