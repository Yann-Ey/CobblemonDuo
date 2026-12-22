package io.github.yanney.cobblemonduo.ai;

/**
 * Une action possible pour un Pokémon, vue par {@link TurnSimulator}.
 *
 * @param targets  places visées ; vide pour une action sans dégâts
 * @param damage   dégâts selon le Pokémon touché (un nombre par {@link Unit}), ou {@code null}
 * @param flinch   empêche la cible d'agir si elle n'a pas encore joué (Bluff)
 * @param reserve  Pokémon envoyé, pour un changement ; sinon -1
 * @param value    ce que vaut l'action en plus de ses effets simulés (négatif : elle coûte)
 */
record Move(Kind kind, int priority, double accuracy, int[] targets, double[] damage, boolean flinch, int reserve, double value) {
    enum Kind { ATTACK, PROTECT, REDIRECT, STATUS, SWITCH, NOTHING }

    static final int SWITCH_PRIORITY = 100;
    private static final int[] NOBODY = {};

    static Move attack(int priority, double accuracy, int[] targets, double[] damage, boolean flinch) {
        return new Move(Kind.ATTACK, priority, accuracy, targets, damage, flinch, -1, 0);
    }

    static Move protect(double value) {
        return new Move(Kind.PROTECT, 4, 1, NOBODY, null, false, -1, value);
    }

    static Move redirect(double value) {
        return new Move(Kind.REDIRECT, 2, 1, NOBODY, null, false, -1, value);
    }

    static Move status(int priority, double value) {
        return new Move(Kind.STATUS, priority, 1, NOBODY, null, false, -1, value);
    }

    static Move switchTo(int reserve, double value) {
        return new Move(Kind.SWITCH, SWITCH_PRIORITY, 1, NOBODY, null, false, reserve, value);
    }

    static Move nothing() {
        return new Move(Kind.NOTHING, 0, 1, NOBODY, null, false, -1, 0);
    }

    /** La même action, avec une valeur augmentée. */
    Move plus(double bonus) {
        return new Move(kind, priority, accuracy, targets, damage, flinch, reserve, value + bonus);
    }
}
