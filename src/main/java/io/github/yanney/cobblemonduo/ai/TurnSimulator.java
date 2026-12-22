package io.github.yanney.cobblemonduo.ai;

import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.IntStream;

/**
 * Joue un tour à l'avance et le note du point de vue du dresseur.
 *
 * <p>Tout le jeu d'équipe vient de là. Frapper deux fois un Pokémon déjà K.O. ne rapporte rien, donc le tir se
 * répartit. Un Séisme à côté d'un allié qui s'abrite ne coûte rien, donc le combo apparaît. Un K.O. avant que
 * l'adversaire joue évite ses dégâts, donc les cibles dangereuses passent en premier.</p>
 *
 * <p>Calcul pur. Les précisions sont des probabilités : on garde pour chaque Pokémon une chance d'être debout.</p>
 */
final class TurnSimulator {
    /** Valeur de 100 % des PV et d'un K.O., chez l'adversaire puis chez le dresseur. */
    private static final double FOE_HEALTH = 100;
    private static final double FOE_KO = 90;
    private static final double OWN_HEALTH = 80;
    private static final double OWN_KO = 80;
    /** Sous cette chance d'être debout, une place est considérée comme vide. */
    private static final double GONE = 0.01;

    private final Unit[] units;
    private final boolean trickRoom;

    /** @param units les Pokémon sur le terrain d'abord (la place {@code i} est tenue par {@code units[i]}), puis la réserve */
    TurnSimulator(Unit[] units, boolean trickRoom) {
        this.units = units;
        this.trickRoom = trickRoom;
    }

    /** @param moves l'action de chaque place du terrain, dans l'ordre des places */
    double score(Move[] moves) {
        int field = moves.length;
        double[] health = Arrays.stream(units).mapToDouble(Unit::health).toArray();
        double[] standing = Arrays.stream(units).mapToDouble(unit -> unit.health() > 0 ? 1 : 0).toArray();
        double[] able = Arrays.stream(units).mapToDouble(Unit::canAct).toArray();
        int[] occupant = IntStream.range(0, field).toArray();
        boolean[] protectedPlace = new boolean[field];
        int[] redirect = {-1, -1}; // par camp : 0 = dresseur, 1 = adversaire
        double total = 0;

        for (int place : order(moves)) {
            Move move = moves[place];
            int user = place;
            double chance = standing[user] * able[user];
            if (chance < GONE) {
                continue;
            }
            total += move.value() * chance;
            switch (move.kind()) {
                case PROTECT -> protectedPlace[place] = true;
                case REDIRECT -> redirect[units[user].foe() ? 1 : 0] = place;
                case SWITCH -> occupant[place] = move.reserve();
                case ATTACK -> {
                    for (int aimed : move.targets()) {
                        int target = aimed;
                        if (move.targets().length == 1) {
                            target = finalTarget(aimed, units[user].foe(), redirect, occupant, standing);
                        }
                        if (!protectedPlace[target]) {
                            hit(occupant[target], move, chance * move.accuracy(), health, standing, able);
                        }
                    }
                }
                default -> { }
            }
        }
        for (int i = 0; i < units.length; i++) {
            Unit unit = units[i];
            if (unit.health() <= 0) {
                continue;
            }
            double lost = (unit.health() - standing[i] * health[i]) / unit.maxHealth();
            double fallen = 1 - standing[i];
            total += unit.foe() ? FOE_HEALTH * lost + FOE_KO * fallen : -OWN_HEALTH * lost - OWN_KO * fallen;
        }
        return total;
    }

    private Integer[] order(Move[] moves) {
        Integer[] places = IntStream.range(0, moves.length).boxed().toArray(Integer[]::new);
        Comparator<Integer> bySpeed = Comparator.comparingDouble(place -> units[place].speed());
        // À vitesse égale l'adversaire passe avant : le dresseur ne compte pas sur la chance.
        Arrays.sort(places, Comparator.<Integer>comparingInt(place -> -moves[place].priority())
                .thenComparing(trickRoom ? bySpeed : bySpeed.reversed())
                .thenComparing(place -> !units[place].foe()));
        return places;
    }

    /** Une attaque à une cible suit Par Ici, et passe sur l'autre adversaire si sa cible est déjà K.O. */
    private int finalTarget(int aimed, boolean fromFoe, int[] redirect, int[] occupant, double[] standing) {
        boolean targetIsFoe = units[occupant[aimed]].foe();
        if (targetIsFoe == fromFoe) {
            return aimed;
        }
        int magnet = redirect[targetIsFoe ? 1 : 0];
        if (magnet >= 0 && standing[occupant[magnet]] >= GONE) {
            return magnet;
        }
        if (standing[occupant[aimed]] < GONE) {
            for (int place = 0; place < occupant.length; place++) {
                if (units[occupant[place]].foe() == targetIsFoe && standing[occupant[place]] >= GONE) {
                    return place;
                }
            }
        }
        return aimed;
    }

    private void hit(int unit, Move move, double chance, double[] health, double[] standing, double[] able) {
        if (standing[unit] < GONE) {
            return;
        }
        double damage = move.damage()[unit];
        if (damage <= 0) {
            return;
        }
        if (units[unit].survives() && health[unit] >= units[unit].maxHealth()) {
            damage = Math.min(damage, health[unit] - 1);
        }
        if (damage >= health[unit]) {
            standing[unit] *= 1 - chance;
        } else {
            health[unit] -= damage * chance;
        }
        if (move.flinch()) {
            able[unit] *= 1 - chance;
        }
    }
}
