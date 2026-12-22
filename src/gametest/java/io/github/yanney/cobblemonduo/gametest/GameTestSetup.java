package io.github.yanney.cobblemonduo.gametest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

/**
 * Prépare Mega Showdown sur le serveur de tests.
 *
 * <p>Mega Showdown lit ses registres sur un évènement d'Architectury qui n'existe que pour les serveurs dédiés et
 * intégrés. Sur le serveur de GameTest il ne part jamais, et Mega Showdown plante au démarrage. On fait donc
 * l'appel à sa place, par réflexion : le mod ne doit pas dépendre de ses classes.</p>
 */
public final class GameTestSetup implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            try {
                Class.forName("com.github.yajatkaul.mega_showdown.datapack.MegaShowdownDatapackRegister")
                        .getMethod("registerShowdownDatapackItems", MinecraftServer.class).invoke(null, server);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Mega Showdown a changé : revoir GameTestSetup", e);
            }
        });
    }
}
