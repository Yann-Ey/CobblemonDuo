package io.github.yanney.cobblemonduo.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le jeu d'équipe attendu, sur des situations écrites à la main. Places 0 et 1 : dresseur ; 2 et 3 : adversaire. */
class PairPlannerTest {
    private static final List<List<PairPlanner.Expected>> IDLE = List.of(idle(), idle());

    @Test
    void doesNotWasteTwoAttacksOnTheSameTarget() {
        // Chacun peut mettre K.O. n'importe quel adversaire : ils doivent choisir deux cibles différentes.
        // (Précision de 90 % : à 100 %, Showdown renvoie la deuxième attaque sur l'autre adversaire et les deux plans se valent.)
        List<Move> each = List.of(hit(2, 100, 0.9), hit(3, 100, 0.9));
        int[] best = PairPlanner.best(simulator(100, 100, 100, 100), List.of(each, each), IDLE);
        assertNotEquals(best[0], best[1]);
    }

    @Test
    void focusesFireWhenOnlyTwoAttacksMakeAKnockOut() {
        List<Move> each = List.of(hit(2, 55), hit(3, 55));
        int[] best = PairPlanner.best(simulator(100, 100, 100, 100), List.of(each, each), IDLE);
        assertEquals(best[0], best[1]);
    }

    @Test
    void protectsTheAllyFromEarthquake() {
        Move earthquake = Move.attack(0, 1, new int[]{1, 2, 3}, new double[]{0, 100, 90, 90}, false);
        List<Move> first = List.of(earthquake, hit(2, 60));
        List<Move> second = List.of(hit(3, 60), Move.protect(-10));
        assertArrayEquals(new int[]{0, 1}, PairPlanner.best(simulator(100, 100, 100, 100), List.of(first, second), IDLE));
    }

    @Test
    void knocksOutTheDangerousFoeBeforeItPlays() {
        // Deux K.O. possibles, un seul attaquant utile : l'adversaire qui fait mal passe d'abord.
        List<Move> first = List.of(hit(2, 100), hit(3, 100));
        List<Move> second = List.of(Move.nothing());
        List<List<PairPlanner.Expected>> foes = List.of(idle(), List.of(new PairPlanner.Expected(hit(0, 80), 0.8)));
        assertArrayEquals(new int[]{1, 0}, PairPlanner.best(simulator(200, 100, 100, 100), List.of(first, second), foes));
    }

    @Test
    void flinchStopsAFoeThatHasNotPlayed() {
        Unit[] units = {new Unit(100, 100, 50, false, false, 1), new Unit(100, 100, 50, false, false, 1),
                new Unit(100, 100, 200, true, false, 1), new Unit(100, 100, 200, true, false, 1)};
        Move[] moves = {Move.attack(3, 1, new int[]{2}, new double[]{0, 0, 10, 10}, true), Move.nothing(), hit(1, 100), Move.nothing()};
        double withFakeOut = new TurnSimulator(units, false).score(moves);
        moves[0] = hit(2, 10);
        assertTrue(withFakeOut > new TurnSimulator(units, false).score(moves) + 100);
    }

    @Test
    void theSameReserveIsNotSentTwice() {
        Unit[] units = {unit(false, 100, 10), unit(false, 100, 10), unit(true, 100, 5), unit(true, 100, 5), unit(false, 100, 10)};
        List<Move> each = List.of(Move.nothing(), Move.switchTo(4, 50));
        int[] best = PairPlanner.best(new TurnSimulator(units, false), List.of(each, each), IDLE);
        assertEquals(1, best[0] + best[1]);
    }

    @Test
    void trickRoomLetsTheSlowestPlayFirst() {
        Unit[] units = {unit(false, 100, 10), unit(false, 100, 10), unit(true, 100, 90), unit(true, 100, 90)};
        Move[] moves = {hit(2, 100), Move.nothing(), hit(0, 100), Move.nothing()};
        assertTrue(new TurnSimulator(units, true).score(moves) > new TurnSimulator(units, false).score(moves));
    }

    private static List<PairPlanner.Expected> idle() {
        return List.of(new PairPlanner.Expected(Move.nothing(), 1));
    }

    /** Nos Pokémon sont plus rapides. */
    private static TurnSimulator simulator(double own1, double own2, double foe1, double foe2) {
        return new TurnSimulator(new Unit[]{unit(false, own1, 100), unit(false, own2, 90), unit(true, foe1, 50), unit(true, foe2, 40)}, false);
    }

    private static Unit unit(boolean foe, double health, double speed) {
        return new Unit(health, health, speed, foe, false, 1);
    }

    private static Move hit(int target, double damage) {
        return hit(target, damage, 1);
    }

    private static Move hit(int target, double damage, double accuracy) {
        return Move.attack(0, accuracy, new int[]{target}, new double[]{damage, damage, damage, damage}, false);
    }
}
