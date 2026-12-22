package io.github.yanney.cobblemonduo.ai;

import java.util.Set;

/**
 * Ce qu'il faut savoir d'un Pokémon pour calculer des dégâts. Les stats comptent déjà les hausses et les baisses du combat.
 *
 * @param types   identifiants des types, comme {@code "ground"}
 * @param ability identifiant du talent, comme {@code "levitate"}
 * @param item    identifiant Showdown de l'objet tenu, ou une chaîne vide
 */
record Combatant(int level, double attack, double defence, double specialAttack, double specialDefence, Set<String> types,
                 String ability, String item, double health, double maxHealth, boolean burned) {
}
