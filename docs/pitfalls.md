# Pièges connus (à lire avant de coder)

- **Cobblemon 1.8 en dev** : il faut GraalVM en `localRuntime` (sinon le jeu se fige au chargement, `NoClassDefFoundError: org/graalvm/polyglot/HostAccess`).
- **Serveur de dev** : icu4j (bibliothèque client de Minecraft) est retiré par Loom ; GraalVM en a besoin → `devServerExtra` dans build.gradle. Testé par `tools/ci/server-smoke.sh` en CI.
- **Fonctions Kotlin de Cobblemon depuis Java** : compagnon → `PokemonProperties.Companion.parse(...)` ; paramètres par défaut non générés → les passer tous (`createEntity(level, null)`) ; observables → `subscribe(Priority.NORMAL, e -> { ...; return Unit.INSTANCE; })`.
- **Ne jamais recompiler pendant qu'un jeu de test tourne** (jar verrouillé sous Windows, crash).
- **GameTest et temps réel** : le serveur de test ne se limite pas à 20 ticks par seconde (plus de 1 000 mesurés). Un combat avance en temps réel, donc sa limite doit être en secondes, pas en `timeoutTicks`.
- **GameTest** : deux tests qui touchent le même état global (le mode de l'IA, la config) doivent avoir des `batch` différents, sinon ils tournent en même temps et se marchent dessus.

## Mega Showdown en dev et dans les GameTests (2026-12-22)
- `owo-lib` a besoin de ses jars imbriqués (`NoClassDefFoundError: io/wispforest/endec/util/MapCarrier`), que le mode dev ne charge pas → tâche `extractOwoLibs`.
- `owo-lib` pose la question de l'EULA dans la console : un serveur sans écran attend pour toujours → `eula.txt` écrit avant `runGametest`.
- Ses registres se chargent sur un évènement d'Architectury qui ne part pas sur le serveur de GameTest → `GameTestSetup`.
- Le vrai serveur et le vrai jeu ne sont pas concernés par ces trois points.

## Combats en duo (2026-12-22)
- **Un seul point de passage** : tous les combats passent par `BattleRegistry.startBattle`. `BattleRegistryMixin` y change le format, sans toucher aux mods qui lancent les combats.
- **La capture est refusée hors 1 contre 1** par Cobblemon (`capture.not_single`) : une raison de plus de laisser les sauvages en 1 contre 1.
- **`BattlePokemon.statChanges` n'est jamais rempli** : les hausses et baisses de stats sont dans `contextManager` (`BOOST`, `UNBOOST`), une entrée par cran.
- **Combat entre deux PNJ** : si les deux répondent dans le même tick, le choix du second est effacé et le combat se fige. L'un doit répondre au tick suivant (`DuelGameTest.PatientActor`).
- **Deux Téracristallisations ou Dynamax au même tour** : l'IA Run and Bun peut les demander, Showdown refuse tout le tour (`[Invalid choice]`) et le combat se fige. `TrainerChoices` n'en garde qu'une.
- `[Invalid choice] Can't choose for Team Preview` au début d'un combat : sans effet, Cobblemon le provoque à chaque fois.
- **`onEachTick` et un grand `timeoutTicks`** : GameTest prépare une entrée par tick possible et les relit toutes à chaque tick, donc le serveur rampe. Utiliser `startSequence().thenWaitUntil(...)`.
- **Combat figé au tour 0 en test** : la sortie d'un Pokémon est minutée par l'entité elle-même (`PokemonEntity.after`). Un serveur de test a une distance de simulation nulle : si le Pokémon tombe hors d'un morceau de monde simulé, il ne finit jamais de sortir. Appeler `getPlayerList().setSimulationDistance(10)` (voir `DuelGameTest`). Un vrai jeu simule plusieurs morceaux de monde autour du joueur.
- **`blockGimmick(DYNAMAX)` ne suffit pas** : `maxMoves` reste rempli et Cobblemon croit le Dynamax en cours. Appeler aussi `setMaxMoves(null)`.
- **Remplacement forcé** : l'IA peut envoyer un Pokémon pour une place qui n'est pas demandée, et le combat se fige. Corrigé par `TrainerChoices.onlyAskedSwitches`.
- **Dresseur affiché en peluche** : sans `resourceIdentifier` dans `npcs/trainer.json`, Cobblemon prend le modèle `dummy`. Invisible sur un serveur de test. Les tenues sont dessinées par `tools/skins/make_skins.py`, et l'aspect du PNJ porte le nom du dresseur.
- **PNJ de profil** : `setYHeadRot` ne tourne que la tête, il faut aussi `setYBodyRot`.

## Remplacer un script d'un autre mod
Redéfinir le fichier `data/ccs/molang/...` dans notre mod ne marche pas à coup sûr : l'ordre des données entre deux mods n'est pas garanti (constaté en GameTest avec un paquet intégré, c'est la version de l'autre mod qui gagnait). `Adventure` remplace donc les scripts après chaque chargement de Cobblemon.

## Refuser une capture en combat
`THROWN_POKEBALL_HIT` arrive après que Cobblemon a dépensé le tour du joueur. Pour refuser sans pénalité, il faut agir avant : `EmptyPokeBallEntityMixin`.

## Refuser de l'expérience
Annuler `EXPERIENCE_GAINED_EVENT_PRE` au lieu de mettre l'expérience à zéro : le bonbon n'est alors pas consommé.

## Loom et Lithostitched
Lithostitched 1.8 déclare ses accès au format « classTweaker v2 » : il faut Loom 1.16 ou plus (ici 1.17.21, avec Gradle 9.5). Sa bibliothèque apollib est imbriquée, donc à ajouter à la main en dev.
- **Format d’un défi entre joueurs** : il arrive par le réseau, donc comparer le nom du type de combat, jamais l’objet (`==`).

## Enregistrement toutes les 30 s (2026-12-25)
- Minecraft n'enregistre les joueurs que toutes les 5 min, mais les blocs et coffres en continu. `PlayerSaves` enregistre donc les joueurs toutes les 30 s, comme Cobblemon ses équipes.
- Les fichiers sont écrits hors du fil du jeu : sur le PC de Yann, `PlayerList.saveAll()` y prenait 41 ms en général, une fois 1,1 s. Attendre la fin de l'écriture (`writing.join()`) avant que Minecraft n'écrive les mêmes.
- Ne pas appeler `saveEverything` à la place : il réécrit aussi les entités et les chunks.
- En solo, l'inventaire de l'hôte est relu dans `level.dat`, pas dans `playerdata`.
- Restent à 5 min : succès, statistiques, objets posés au sol et autres entités. Mettre le jeu en pause en solo enregistre tout.
- Duo et Soul Link sont dans le même profil : Duo laisse Soul Link enregistrer.
