package io.github.yanney.cobblemonduo.ai;

import java.util.ArrayList;
import java.util.List;

/** Cherche la meilleure paire d'actions pour les Pokémon d'un dresseur, en simulant chaque combinaison. */
final class PairPlanner {
    /** Plus un adversaire fait mal à une cible, plus on s'attend à ce qu'il la vise. Jamais zéro : il peut surprendre. */
    private static final double MIN_WEIGHT = 0.1;

    private PairPlanner() {}

    /**
     * @param own    actions possibles de chaque Pokémon du dresseur ; ils tiennent les premières places du terrain
     * @param others actions attendues des autres places (allié puis adversaires), chacune avec son poids
     * @return pour chaque Pokémon du dresseur, le numéro de l'action choisie
     */
    static int[] best(TurnSimulator simulator, List<List<Move>> own, List<List<Expected>> others) {
        int[] best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int[] choice : combinations(own.stream().map(List::size).toList())) {
            if (sameReserve(own, choice)) {
                continue;
            }
            double score = expectedScore(simulator, own, choice, others);
            if (score > bestScore) {
                bestScore = score;
                best = choice;
            }
        }
        return best;
    }

    private static double expectedScore(TurnSimulator simulator, List<List<Move>> own, int[] choice, List<List<Expected>> others) {
        Move[] moves = new Move[own.size() + others.size()];
        for (int i = 0; i < choice.length; i++) {
            moves[i] = own.get(i).get(choice[i]);
        }
        double sum = 0;
        double weights = 0;
        for (int[] scenario : combinations(others.stream().map(List::size).toList())) {
            double weight = 1;
            for (int i = 0; i < scenario.length; i++) {
                Expected expected = others.get(i).get(scenario[i]);
                moves[own.size() + i] = expected.move();
                weight *= Math.max(MIN_WEIGHT, expected.weight());
            }
            sum += weight * simulator.score(moves);
            weights += weight;
        }
        return sum / weights;
    }

    /** Les deux Pokémon ne peuvent pas être remplacés par le même. */
    private static boolean sameReserve(List<List<Move>> own, int[] choice) {
        return choice.length == 2 && own.get(0).get(choice[0]).reserve() >= 0
                && own.get(0).get(choice[0]).reserve() == own.get(1).get(choice[1]).reserve();
    }

    private static List<int[]> combinations(List<Integer> sizes) {
        List<int[]> result = new ArrayList<>();
        result.add(new int[sizes.size()]);
        for (int i = 0; i < sizes.size(); i++) {
            List<int[]> next = new ArrayList<>();
            for (int[] start : result) {
                for (int value = 0; value < sizes.get(i); value++) {
                    int[] copy = start.clone();
                    copy[i] = value;
                    next.add(copy);
                }
            }
            result = next;
        }
        return result;
    }

    /** Une action qu'on attend d'un autre Pokémon. */
    record Expected(Move move, double weight) {
    }
}
