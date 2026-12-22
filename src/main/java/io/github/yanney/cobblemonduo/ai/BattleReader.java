package io.github.yanney.cobblemonduo.ai;

import com.cobblemon.mod.common.api.battles.interpreter.BattleContext;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.categories.DamageCategories;
import com.cobblemon.mod.common.api.pokemon.helditem.HeldItemProvider;
import com.cobblemon.mod.common.api.pokemon.stats.Stat;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.api.types.ElementalTypes;
import com.cobblemon.mod.common.battles.MoveTarget;
import com.cobblemon.mod.common.battles.ai.strongBattleAI.AIUtility;
import com.cobblemon.mod.common.battles.interpreter.ContextManager;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import kotlin.Pair;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Traduit un combat de Cobblemon en données simples pour {@link DamageCalculator} et {@link TurnSimulator}. */
final class BattleReader {
    private static final Set<String> RAIN = Set.of("raindance", "rain", "primordialsea", "heavyrain");
    private static final Set<String> SUN = Set.of("sunnyday", "sun", "desolateland", "harshsunlight", "extremelyharshsunlight");
    private static final Set<String> SAND = Set.of("sandstorm");
    /** Puissance supposée des attaques à puissance variable (Balayage, Nœud Herbe…), que Cobblemon donne à 0 ou 1. */
    private static final double VARIABLE_POWER = 60;
    private static final double MAX_AVERAGE_HITS = 5;

    private final PokemonBattle battle;
    private final DamageCalculator calculator;

    BattleReader(PokemonBattle battle) {
        this.battle = battle;
        DamageCalculator.Weather weather = weather(RAIN) ? DamageCalculator.Weather.RAIN
                : weather(SUN) ? DamageCalculator.Weather.SUN : DamageCalculator.Weather.NONE;
        this.calculator = new DamageCalculator(BattleReader::typeMultiplier, weather);
    }

    static double typeMultiplier(String attack, String defence) {
        ElementalType attackType = ElementalTypes.get(attack);
        ElementalType defenceType = ElementalTypes.get(defence);
        return attackType == null || defenceType == null ? 1 : AIUtility.INSTANCE.getDamageMultiplier(attackType, defenceType);
    }

    boolean trickRoom() {
        return has(battle.getContextManager(), BattleContext.Type.ROOM, Set.of("trickroom"));
    }

    /** Dégâts au tirage maximal d'une attaque d'un Pokémon sur un autre. */
    double damage(BattlePokemon attacker, MoveTemplate move, BattlePokemon defender) {
        Pokemon pokemon = attacker.getEffectedPokemon();
        MoveTarget target = move.getTarget();
        String type = move.getEffectiveElementalType(pokemon).getName().toLowerCase(Locale.ROOT);
        double power = power(attacker, move, defender);
        if (move.getName().equals("weatherball") && (weather(RAIN) || weather(SUN) || weather(SAND))) {
            type = weather(RAIN) ? "water" : weather(SUN) ? "fire" : "rock";
            power *= 2;
        }
        Attack attack = new Attack(move.getName(), type, move.getDamageCategory() == DamageCategories.INSTANCE.getPHYSICAL(), power,
                averageHits(move), target == MoveTarget.allAdjacent || target == MoveTarget.allAdjacentFoes);
        return calculator.maxDamage(combatant(attacker), attack, combatant(defender));
    }

    /** Puissance d'une attaque dans la situation actuelle. */
    private static double power(BattlePokemon attacker, MoveTemplate move, BattlePokemon defender) {
        double power = move.getPower() > 1 ? move.getPower() : VARIABLE_POWER;
        return switch (move.getName()) {
            case "eruption", "waterspout", "dragonenergy" -> Math.max(1, power * attacker.getHealth() / Math.max(1, attacker.getMaxHealth()));
            case "facade" -> status(attacker).isEmpty() ? power : power * 2;
            case "hex" -> status(defender).isEmpty() ? power : power * 2;
            case "knockoff" -> item(defender).isEmpty() ? power : power * 1.5;
            case "acrobatics" -> item(attacker).isEmpty() ? power * 2 : power;
            default -> power;
        };
    }

    static boolean damaging(MoveTemplate move) {
        return move.getDamageCategory() != DamageCategories.INSTANCE.getSTATUS();
    }

    /** Précision entre 0 et 1. Cobblemon donne -1 aux attaques qui ne ratent jamais. */
    static double accuracy(MoveTemplate move) {
        return move.getAccuracy() <= 0 ? 1 : Math.min(1, move.getAccuracy() / 100);
    }

    Unit unit(BattlePokemon pokemon, boolean foe) {
        String status = status(pokemon);
        String ability = ability(pokemon);
        double canAct = switch (status) {
            case "slp" -> 0.35;
            case "frz" -> 0.2;
            case "par" -> 0.75;
            default -> 1;
        };
        boolean survives = ability.equals("sturdy") || item(pokemon).equals("focussash");
        return new Unit(pokemon.getHealth(), Math.max(1, pokemon.getMaxHealth()), speed(pokemon), foe, survives, canAct);
    }

    private double speed(BattlePokemon pokemon) {
        double speed = stat(pokemon, Stats.SPEED);
        if (status(pokemon).equals("par")) {
            speed *= 0.5;
        }
        if (item(pokemon).equals("choicescarf")) {
            speed *= 1.5;
        }
        if (has(pokemon.getActor().getSide().getContextManager(), BattleContext.Type.TAILWIND, Set.of("tailwind"))) {
            speed *= 2;
        }
        boolean boosted = switch (ability(pokemon)) {
            case "swiftswim" -> weather(RAIN);
            case "chlorophyll" -> weather(SUN);
            case "sandrush" -> weather(SAND);
            default -> false;
        };
        return boosted ? speed * 2 : speed;
    }

    private Combatant combatant(BattlePokemon pokemon) {
        Set<String> types = new LinkedHashSet<>();
        for (ElementalType type : pokemon.getEffectedPokemon().getTypes()) {
            types.add(type.getName().toLowerCase(Locale.ROOT));
        }
        return new Combatant(pokemon.getEffectedPokemon().getLevel(), stat(pokemon, Stats.ATTACK), stat(pokemon, Stats.DEFENCE),
                stat(pokemon, Stats.SPECIAL_ATTACK), stat(pokemon, Stats.SPECIAL_DEFENCE), types, ability(pokemon), item(pokemon),
                pokemon.getHealth(), pokemon.getMaxHealth(), status(pokemon).equals("brn"));
    }

    /** Une stat avec les crans gagnés ou perdus pendant le combat : +1 = ×1,5 ; -1 = ÷1,5. */
    private static double stat(BattlePokemon pokemon, Stat stat) {
        int stage = count(pokemon, BattleContext.Type.BOOST, stat) - count(pokemon, BattleContext.Type.UNBOOST, stat);
        stage = Math.max(-6, Math.min(6, stage));
        double factor = stage >= 0 ? (2.0 + stage) / 2 : 2.0 / (2 - stage);
        return pokemon.getEffectedPokemon().getStat(stat) * factor;
    }

    private static int count(BattlePokemon pokemon, BattleContext.Type type, Stat stat) {
        Collection<BattleContext> contexts = pokemon.getContextManager().get(type);
        return contexts == null ? 0 : (int) contexts.stream().filter(context -> stat.getShowdownId().equals(context.getId())).count();
    }

    private boolean weather(Set<String> ids) {
        return has(battle.getContextManager(), BattleContext.Type.WEATHER, ids);
    }

    private static boolean has(ContextManager manager, BattleContext.Type type, Set<String> ids) {
        Collection<BattleContext> contexts = manager.get(type);
        return contexts != null && contexts.stream().anyMatch(context -> ids.contains(context.getId()));
    }

    static String ability(BattlePokemon pokemon) {
        return pokemon.getEffectedPokemon().getAbility().getName();
    }

    private static String item(BattlePokemon pokemon) {
        String id = HeldItemProvider.provideShowdownId(pokemon);
        return id == null ? "" : id;
    }

    private static String status(BattlePokemon pokemon) {
        var status = pokemon.getEffectedPokemon().getStatus();
        return status == null ? "" : status.getStatus().getShowdownName();
    }

    private static double averageHits(MoveTemplate move) {
        Pair<Integer, Integer> hits = AIUtility.INSTANCE.getMultiHitMoves().get(move.getName());
        return hits == null ? 1 : Math.min(MAX_AVERAGE_HITS, (hits.getFirst() + hits.getSecond()) / 2.0);
    }
}
