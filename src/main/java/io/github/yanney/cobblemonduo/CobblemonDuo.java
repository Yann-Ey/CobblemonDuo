package io.github.yanney.cobblemonduo;

import io.github.yanney.cobblemonduo.adventure.Adventure;
import io.github.yanney.cobblemonduo.command.DuoCommand;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import io.github.yanney.cobblemonduo.trainer.TrainerBattles;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Point d'entrée du mod « Cobblemon Duo » (voir {@code docs/conception.md}).
 *
 * <p>Aucune logique de jeu ici : ce fichier branche chaque système au bon moment.</p>
 */
public final class CobblemonDuo implements ModInitializer {

    /** Identifiant du mod, utilisé pour les ressources, les données et les traductions. */
    public static final String MOD_ID = "cobblemonduo";

    /** Logger commun du mod (ne jamais utiliser System.out). */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Construit un identifiant dans l'espace de noms du mod. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        DuoConfig.load();
        TrainerBattles.register();
        Adventure.register();
        DuoCommand.register();
        PlayerSaves.register();
        LOGGER.info("Cobblemon Duo chargé.");
    }
}
