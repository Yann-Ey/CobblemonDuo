package io.github.yanney.cobblemonduo.ai;

/**
 * Un Pokémon du combat pour {@link TurnSimulator}.
 *
 * @param speed    vitesse réelle, tout compris
 * @param foe      vrai pour un Pokémon de l'adversaire du dresseur
 * @param survives survit à un coup mortel s'il a tous ses PV (Ceinture Force, Fermeté)
 * @param canAct   chance d'agir ce tour-ci (sommeil, gel, paralysie)
 */
record Unit(double health, double maxHealth, double speed, boolean foe, boolean survives, double canAct) {
}
