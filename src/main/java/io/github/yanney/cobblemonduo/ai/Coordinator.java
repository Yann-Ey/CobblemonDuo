package io.github.yanney.cobblemonduo.ai;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.InBattleMove;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.MoveTarget;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobblemon.mod.common.battles.SwitchActionResponse;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import io.github.yanney.cobblemonduo.CobblemonDuo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.IntStream;

/**
 * Le mode « cheaté » : revoit ensemble les choix que l'IA a faits séparément pour les deux Pokémon d'un dresseur.
 *
 * <p>Il liste les actions possibles, y compris celles de l'IA, les simule contre ce que l'adversaire peut faire de pire,
 * et garde la meilleure paire. Il connaît toute l'équipe adverse, comme l'IA de Run and Bun, mais jamais le choix du
 * joueur pour le tour en cours, et ne change ni les stats ni la chance.</p>
 */
final class Coordinator {
    /** Avantage du choix de l'IA : on ne la contredit que pour un gain net (100 = tous les PV d'un adversaire). */
    private static final double LOYALTY = 20;
    /** Valeur d'une attaque de statut choisie par l'IA : la simulation d'un tour ne voit pas ce qu'elle rapporte. */
    private static final double STATUS_VALUE = 50;
    private static final double FIELD_VALUE = 75;
    /** Valeur d'une attaque choisie par l'IA que la simulation ne sait pas jouer. */
    private static final double UNKNOWN_VALUE = 40;
    /** S'abriter ou se mettre en avant sans raison fait perdre un tour. */
    private static final double PASSIVE_COST = -45;
    private static final double SWITCH_COST = -60;
    private static final int TURNS_BEFORE_SWITCH = 3;
    private static final double HEALTH_TO_SWITCH = 0.3;
    /** Showdown tire les dégâts entre 85 % et 100 % : on compte sur le minimum pour nous, sur la moyenne pour l'adversaire. */
    private static final double OWN_ROLL = 0.85;
    private static final double FOE_ROLL = 0.925;

    private static final Map<AIBattleActor, TurnMemory> MEMORIES = Collections.synchronizedMap(new WeakHashMap<>());

    private final AIBattleActor actor;
    private final BattleReader reader;
    private final TurnMemory memory;
    /** Terrain : nos Pokémon, puis l'allié d'un autre dresseur s'il y en a un, puis les adversaires. */
    private final List<ActiveBattlePokemon> field = new ArrayList<>();
    /** Mêmes places que {@link #field}, puis notre réserve. */
    private final List<BattlePokemon> pokemon = new ArrayList<>();
    private final int ownCount;
    private final int foeStart;

    private Coordinator(AIBattleActor actor) {
        this.actor = actor;
        PokemonBattle battle = actor.getBattle();
        this.reader = new BattleReader(battle);
        field.addAll(actor.getActivePokemon());
        ownCount = field.size();
        actor.getSide().getActivePokemon().stream().filter(active -> active.getActor() != actor).forEach(field::add);
        foeStart = field.size();
        field.addAll(actor.getSide().getOppositeSide().getActivePokemon());
        field.forEach(active -> pokemon.add(active.getBattlePokemon()));
        actor.getPokemonList().stream().filter(BattlePokemon::canBeSentOut).forEach(pokemon::add);

        memory = MEMORIES.computeIfAbsent(actor, key -> new TurnMemory());
        Set<UUID> present = new HashSet<>();
        IntStream.range(0, field.size()).filter(this::standing).forEach(place -> present.add(pokemon.get(place).getUuid()));
        memory.see(battle.getTurn(), present);
    }

    /** Les réponses à envoyer à Showdown, ou {@code responses} si rien de mieux n'est possible. */
    static List<ShowdownActionResponse> coordinate(AIBattleActor actor, List<ShowdownActionResponse> responses) {
        if (responses.size() != actor.getActivePokemon().size()) {
            return responses;
        }
        List<ShowdownActionResponse> result = new Coordinator(actor).choose(responses);
        List<ShowdownMoveset> movesets = actor.getRequest().getActive();
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i) != responses.get(i)
                    && !result.get(i).isValid(actor.getActivePokemon().get(i), i < movesets.size() ? movesets.get(i) : null, false)) {
                CobblemonDuo.LOGGER.warn("Coordination : choix refusé par Cobblemon ({}), choix de l'IA gardés", result.get(i));
                return responses;
            }
        }
        return result;
    }

    private List<ShowdownActionResponse> choose(List<ShowdownActionResponse> responses) {
        if (IntStream.range(foeStart, field.size()).noneMatch(this::standing)) {
            return responses;
        }
        List<List<Option>> options = new ArrayList<>();
        for (int place = 0; place < ownCount; place++) {
            options.add(options(place, responses.get(place)));
        }
        List<List<PairPlanner.Expected>> others = new ArrayList<>();
        for (int place = ownCount; place < field.size(); place++) {
            others.add(place < foeStart ? List.of(new PairPlanner.Expected(Move.nothing(), 1)) : expected(place));
        }
        Unit[] units = new Unit[pokemon.size()];
        for (int i = 0; i < units.length; i++) {
            boolean foe = i >= foeStart && i < field.size();
            units[i] = pokemon.get(i) == null ? new Unit(0, 1, 0, foe, false, 0) : reader.unit(pokemon.get(i), foe);
        }
        int[] best = PairPlanner.best(new TurnSimulator(units, reader.trickRoom()),
                options.stream().map(list -> list.stream().map(Option::move).toList()).toList(), others);
        if (best == null) {
            return responses;
        }
        List<ShowdownActionResponse> result = new ArrayList<>();
        for (int place = 0; place < ownCount; place++) {
            Option option = options.get(place).get(best[place]);
            if (option.response() != responses.get(place)) {
                CobblemonDuo.LOGGER.debug("Coordination : {} remplacé par {}", responses.get(place), option.response());
            }
            if (option.move().kind() == Move.Kind.PROTECT) {
                memory.protectedNow(pokemon.get(place).getUuid());
            }
            result.add(option.response());
        }
        return result;
    }

    /** Actions possibles d'un de nos Pokémon. La première est toujours celle de l'IA. */
    private List<Option> options(int place, ShowdownActionResponse chosen) {
        List<ShowdownMoveset> movesets = actor.getRequest().getActive();
        ShowdownMoveset moveset = place < movesets.size() ? movesets.get(place) : null;
        if (!standing(place) || moveset == null || !(chosen instanceof MoveActionResponse || chosen instanceof SwitchActionResponse)) {
            return List.of(new Option(chosen, Move.nothing()));
        }
        List<Option> all = new ArrayList<>();
        all.add(new Option(chosen, chosenMove(place, chosen).plus(LOYALTY)));
        if (moveset.hasActiveGimmick() || moveset.getMoves().size() == 1) {
            return all; // Dynamax en cours, ou attaque imposée (charge, repos…)
        }
        for (InBattleMove usable : moveset.getMoves()) {
            if (usable.canBeUsed()) {
                addMove(all, place, usable);
            }
        }
        if (!moveset.getTrapped()) {
            addSwitches(all, place);
        }
        return all;
    }

    /** Traduit le choix de l'IA. Ce que la simulation ne sait pas jouer reçoit une valeur fixe. */
    private Move chosenMove(int place, ShowdownActionResponse chosen) {
        if (chosen instanceof SwitchActionResponse change) {
            for (int i = field.size(); i < pokemon.size(); i++) {
                if (pokemon.get(i).getUuid().equals(change.getNewPokemonId())) {
                    return Move.switchTo(i, 0);
                }
            }
            return Move.nothing();
        }
        MoveActionResponse response = (MoveActionResponse) chosen;
        String id = response.getMoveName();
        MoveTemplate template = Moves.getByName(id);
        if (template == null) {
            return Move.status(0, UNKNOWN_VALUE);
        }
        if (MoveFacts.PROTECT.contains(id)) {
            return memory.protectedLastTurn(pokemon.get(place).getUuid()) ? Move.nothing() : Move.protect(PASSIVE_COST);
        }
        if (MoveFacts.REDIRECT.contains(id)) {
            return Move.redirect(PASSIVE_COST);
        }
        if (!BattleReader.damaging(template)) {
            return Move.status(template.getPriority(), MoveFacts.FIELD.contains(id) ? FIELD_VALUE : STATUS_VALUE);
        }
        int[] targets = targets(place, template.getTarget(), response.getTargetPnx());
        if (targets == null || MoveFacts.ONLY_IF_CHOSEN.contains(id)) {
            return Move.status(template.getPriority(), UNKNOWN_VALUE);
        }
        return attack(place, template, targets, OWN_ROLL);
    }

    private void addMove(List<Option> all, int place, InBattleMove usable) {
        String id = usable.getId();
        UUID uuid = pokemon.get(place).getUuid();
        MoveTemplate template = Moves.getByName(id);
        if (template == null || MoveFacts.ONLY_IF_CHOSEN.contains(id)
                || MoveFacts.FIRST_TURN.contains(id) && !memory.justArrived(uuid)) {
            return;
        }
        if (MoveFacts.PROTECT.contains(id)) {
            if (!memory.protectedLastTurn(uuid)) {
                all.add(new Option(new MoveActionResponse(id, null, null), Move.protect(PASSIVE_COST)));
            }
        } else if (MoveFacts.REDIRECT.contains(id)) {
            all.add(new Option(new MoveActionResponse(id, null, null), Move.redirect(PASSIVE_COST)));
        } else if (BattleReader.damaging(template)) {
            if (single(usable.getTarget())) {
                for (int foe = foeStart; foe < field.size(); foe++) {
                    if (standing(foe)) {
                        all.add(new Option(new MoveActionResponse(id, field.get(foe).getPNX(), null),
                                attack(place, template, new int[]{foe}, OWN_ROLL)));
                    }
                }
            } else {
                int[] targets = targets(place, usable.getTarget(), null);
                if (targets != null) {
                    all.add(new Option(new MoveActionResponse(id, null, null), attack(place, template, targets, OWN_ROLL)));
                }
            }
        }
    }

    /** Un Pokémon en danger peut laisser sa place, mais pas faire des allers-retours. */
    private void addSwitches(List<Option> all, int place) {
        BattlePokemon current = pokemon.get(place);
        if (memory.turnsOnField(current.getUuid()) < TURNS_BEFORE_SWITCH
                || current.getHealth() < current.getMaxHealth() * HEALTH_TO_SWITCH) {
            return;
        }
        for (int reserve = field.size(); reserve < pokemon.size(); reserve++) {
            all.add(new Option(new SwitchActionResponse(pokemon.get(reserve).getUuid()), Move.switchTo(reserve, SWITCH_COST)));
        }
    }

    /** Ce qu'un adversaire peut faire de pire contre chacune de nos places, avec le poids de chaque possibilité. */
    private List<PairPlanner.Expected> expected(int place) {
        List<PairPlanner.Expected> result = new ArrayList<>();
        if (standing(place)) {
            for (int victim = 0; victim < foeStart; victim++) {
                if (!standing(victim)) {
                    continue;
                }
                Move worst = null;
                double worstShare = 0;
                for (com.cobblemon.mod.common.api.moves.Move known : pokemon.get(place).getMoveSet().getMoves()) {
                    MoveTemplate template = known.getTemplate();
                    if (known.getCurrentPp() <= 0 || !BattleReader.damaging(template) || MoveFacts.ONLY_IF_CHOSEN.contains(known.getName())
                            || MoveFacts.FIRST_TURN.contains(known.getName()) && !memory.justArrived(pokemon.get(place).getUuid())) {
                        continue;
                    }
                    int[] targets = single(template.getTarget()) ? new int[]{victim} : targets(place, template.getTarget(), null);
                    if (targets == null) {
                        continue;
                    }
                    Move move = attack(place, template, targets, FOE_ROLL);
                    double share = Math.min(1, move.damage()[victim] / pokemon.get(victim).getHealth()) * move.accuracy();
                    if (worst == null || share > worstShare) {
                        worst = move;
                        worstShare = share;
                    }
                }
                if (worst != null) {
                    result.add(new PairPlanner.Expected(worst, worstShare));
                }
            }
        }
        return result.isEmpty() ? List.of(new PairPlanner.Expected(Move.nothing(), 1)) : result;
    }

    private Move attack(int user, MoveTemplate template, int[] targets, double roll) {
        BattlePokemon attacker = pokemon.get(user);
        double[] damage = new double[pokemon.size()];
        for (int i = 0; i < damage.length; i++) {
            BattlePokemon defender = pokemon.get(i);
            if (defender == null || defender == attacker || defender.getHealth() <= 0) {
                continue;
            }
            boolean ally = foe(user) == foe(i);
            damage[i] = ally && BattleReader.ability(defender).equals("telepathy") ? 0 : roll * reader.damage(attacker, template, defender);
        }
        return Move.attack(template.getPriority(), BattleReader.accuracy(template), targets, damage, template.getName().equals("fakeout"));
    }

    /** Places touchées par une attaque, ou {@code null} si sa cible est inconnue ou tirée au hasard. */
    private int[] targets(int user, MoveTarget target, String pnx) {
        if (target == MoveTarget.allAdjacent) {
            return IntStream.range(0, field.size()).filter(place -> place != user && standing(place)).toArray();
        }
        if (target == MoveTarget.allAdjacentFoes) {
            return IntStream.range(0, field.size()).filter(place -> foe(place) != foe(user) && standing(place)).toArray();
        }
        if (single(target) && pnx != null) {
            int[] aimed = IntStream.range(0, field.size()).filter(place -> pnx.equals(field.get(place).getPNX())).toArray();
            return aimed.length == 1 ? aimed : null;
        }
        return null;
    }

    private static boolean single(MoveTarget target) {
        return target == MoveTarget.normal || target == MoveTarget.any || target == MoveTarget.adjacentFoe;
    }

    private boolean foe(int unit) {
        return unit >= foeStart && unit < field.size();
    }

    private boolean standing(int place) {
        BattlePokemon occupant = pokemon.get(place);
        return occupant != null && occupant.getHealth() > 0;
    }

    /** Une réponse possible à Showdown, et ce qu'elle fait dans la simulation. */
    private record Option(ShowdownActionResponse response, Move move) {
    }
}
