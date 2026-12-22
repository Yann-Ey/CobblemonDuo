package io.github.yanney.cobblemonduo.ai;

/**
 * Une attaque qui fait des dégâts.
 *
 * @param hits   nombre moyen de coups
 * @param spread touche plusieurs Pokémon à la fois (dégâts réduits d'un quart)
 */
record Attack(String id, String type, boolean physical, double power, double hits, boolean spread) {
}
