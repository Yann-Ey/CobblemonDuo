package io.github.yanney.cobblemonduo.ai;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Ce que le dresseur retient d'un tour à l'autre : qui vient d'arriver, et qui s'est abrité au tour d'avant. */
final class TurnMemory {
    private static final int NEVER = -10;

    private int turn = NEVER;
    private Set<UUID> before = new HashSet<>();
    private Set<UUID> now = new HashSet<>();
    private final Map<UUID, Integer> arrivals = new HashMap<>();
    private final Map<UUID, Integer> protections = new HashMap<>();

    /** À appeler au début de chaque choix, avec tous les Pokémon présents sur le terrain. */
    void see(int turn, Set<UUID> active) {
        if (turn == this.turn) {
            return;
        }
        this.turn = turn;
        before = now;
        now = new HashSet<>(active);
        for (UUID id : now) {
            if (!before.contains(id)) {
                arrivals.put(id, turn);
            }
        }
    }

    /** Vrai si le Pokémon n'a encore joué aucun tour depuis son arrivée. */
    boolean justArrived(UUID id) {
        return !before.contains(id);
    }

    int turnsOnField(UUID id) {
        return turn - arrivals.getOrDefault(id, turn);
    }

    void protectedNow(UUID id) {
        protections.put(id, turn);
    }

    /** Vrai si le Pokémon s'est abrité au tour précédent : recommencer raterait deux fois sur trois. */
    boolean protectedLastTurn(UUID id) {
        return protections.getOrDefault(id, NEVER) == turn - 1;
    }
}
