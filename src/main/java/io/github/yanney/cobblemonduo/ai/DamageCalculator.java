package io.github.yanney.cobblemonduo.ai;

import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;

/**
 * Formule de dégâts de Pokémon (génération 9), avec les talents et objets qui changent le plus un combat.
 *
 * <p>Calcul pur : il ne connaît ni Minecraft ni Cobblemon. La table des types lui est donnée.</p>
 */
final class DamageCalculator {
    private static final double SPREAD = 0.75;
    private static final double SAME_TYPE = 1.5;
    private static final double WEATHER_UP = 1.5;
    private static final double WEATHER_DOWN = 0.5;

    /** Talents qui annulent un type d'attaque. */
    private static final Map<String, String> IMMUNITIES = Map.ofEntries(
            Map.entry("levitate", "ground"), Map.entry("eartheater", "ground"),
            Map.entry("flashfire", "fire"), Map.entry("wellbakedbody", "fire"),
            Map.entry("waterabsorb", "water"), Map.entry("stormdrain", "water"), Map.entry("dryskin", "water"),
            Map.entry("voltabsorb", "electric"), Map.entry("lightningrod", "electric"), Map.entry("motordrive", "electric"),
            Map.entry("sapsipper", "grass"));
    /** Attaques dont les dégâts sont égaux au niveau du lanceur. */
    private static final Set<String> LEVEL_DAMAGE = Set.of("seismictoss", "nightshade");

    /** Attaques spéciales calculées sur la Défense. */
    private static final Set<String> HITS_DEFENCE = Set.of("psyshock", "psystrike", "secretsword");

    private final ToDoubleBiFunction<String, String> typeChart;
    private final Weather weather;

    /** Météo du combat, pour les attaques Eau et Feu. */
    enum Weather { NONE, RAIN, SUN }

    /** @param typeChart multiplicateur d'un type d'attaque contre un type de défenseur */
    DamageCalculator(ToDoubleBiFunction<String, String> typeChart, Weather weather) {
        this.typeChart = typeChart;
        this.weather = weather;
    }

    /** Dégâts au tirage maximal, sans coup critique. Showdown tire ensuite entre 85 % et 100 % de cette valeur. */
    double maxDamage(Combatant attacker, Attack attack, Combatant defender) {
        double effectiveness = effectiveness(attack, defender);
        if (effectiveness == 0) {
            return 0;
        }
        if (LEVEL_DAMAGE.contains(attack.id())) {
            return attacker.level();
        }
        double offence = switch (attack.id()) {
            case "bodypress" -> attacker.defence();
            case "foulplay" -> defender.attack();
            default -> attack.physical() ? attacker.attack() : attacker.specialAttack();
        } * offenceFactor(attacker, attack);
        double defence = (attack.physical() || HITS_DEFENCE.contains(attack.id()) ? defender.defence() : defender.specialDefence())
                * defenceFactor(defender, attack);
        double power = attack.power();
        if (attacker.ability().equals("technician") && power <= 60) {
            power *= 1.5;
        }
        double damage = (2.0 * attacker.level() / 5 + 2) * power * offence / Math.max(1, defence) / 50 + 2;
        if (attack.spread()) {
            damage *= SPREAD;
        }
        if (attacker.types().contains(attack.type())) {
            damage *= attacker.ability().equals("adaptability") ? 2 : SAME_TYPE;
        }
        return damage * effectiveness * weatherFactor(attack) * finalFactor(attacker, defender, effectiveness) * attack.hits();
    }

    private double effectiveness(Attack attack, Combatant defender) {
        if (attack.type().equals(IMMUNITIES.get(defender.ability()))) {
            return 0;
        }
        double result = 1;
        for (String type : defender.types()) {
            result *= typeChart.applyAsDouble(attack.type(), type);
        }
        return defender.ability().equals("wonderguard") && result <= 1 ? 0 : result;
    }

    private double weatherFactor(Attack attack) {
        return switch (weather) {
            case NONE -> 1;
            case RAIN -> attack.type().equals("water") ? WEATHER_UP : attack.type().equals("fire") ? WEATHER_DOWN : 1;
            case SUN -> attack.type().equals("fire") ? WEATHER_UP : attack.type().equals("water") ? WEATHER_DOWN : 1;
        };
    }

    private static double offenceFactor(Combatant attacker, Attack attack) {
        double factor = 1;
        if (attack.physical()) {
            if (attacker.ability().equals("hugepower") || attacker.ability().equals("purepower")) {
                factor *= 2;
            }
            if (attacker.item().equals("choiceband")) {
                factor *= 1.5;
            }
            if (attacker.burned() && !attacker.ability().equals("guts") && !attack.id().equals("facade")) {
                factor *= 0.5;
            }
        } else if (attacker.item().equals("choicespecs")) {
            factor *= 1.5;
        }
        return factor;
    }

    private static double defenceFactor(Combatant defender, Attack attack) {
        if (attack.physical()) {
            return defender.ability().equals("furcoat") ? 2 : 1;
        }
        return defender.item().equals("assaultvest") ? 1.5 : 1;
    }

    private static double finalFactor(Combatant attacker, Combatant defender, double effectiveness) {
        double factor = attacker.item().equals("lifeorb") ? 1.3 : 1;
        boolean full = defender.health() >= defender.maxHealth();
        return switch (defender.ability()) {
            case "multiscale", "shadowshield" -> full ? factor * 0.5 : factor;
            case "filter", "solidrock", "prismarmor" -> effectiveness > 1 ? factor * 0.75 : factor;
            default -> factor;
        };
    }
}
