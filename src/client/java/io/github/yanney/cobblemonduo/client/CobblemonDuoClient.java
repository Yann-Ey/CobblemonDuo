package io.github.yanney.cobblemonduo.client;

import net.fabricmc.api.ClientModInitializer;

/** Partie du mod qui ne tourne que chez le joueur. */
public final class CobblemonDuoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BattleKey.register();
        BrollMarks.register();
    }
}
