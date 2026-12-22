package io.github.yanney.cobblemonduo.ai;

import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.PassActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionRequest;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobblemon.mod.common.battles.SwitchActionResponse;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import io.github.yanney.cobblemonduo.config.DuoConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce que le mod change aux choix d'un dresseur, quelle que soit son IA. Les sauvages ne sont jamais concernés.
 *
 * <p>L'IA de Run and Bun choisit d'abord, un Pokémon à la fois. Ensuite, en mode « cheaté », {@link Coordinator}
 * revoit les deux choix ensemble.</p>
 */
public final class TrainerChoices {
    /** Un dresseur PNJ avec cette étiquette n'est jamais coordonné : utile pour un adversaire plus facile. */
    public static final String FAITHFUL_TAG = CobblemonDuo.MOD_ID + ".fidele";

    private TrainerChoices() {}

    /** Avant le choix de l'IA : retire le Dynamax s'il est interdit aux dresseurs. */
    public static void beforeChoice(AIBattleActor actor) {
        ShowdownActionRequest request = actor.getRequest();
        if (actor.getType() == ActorType.WILD || DuoConfig.get().trainerDynamax || request == null || request.getActive() == null) {
            return;
        }
        for (ShowdownMoveset moveset : request.getActive()) {
            if (moveset.getCanDynamax()) {
                moveset.blockGimmick(ShowdownMoveset.Gimmick.DYNAMAX);
                // Sinon Cobblemon croit que le Dynamax est en cours : des attaques Dynamax, mais plus le droit de le lancer.
                moveset.setMaxMoves(null);
            }
        }
    }

    /** Après le choix de l'IA, avant l'envoi à Showdown. En cas de doute, renvoie {@code responses} tel quel. */
    public static List<ShowdownActionResponse> afterChoice(AIBattleActor actor, List<ShowdownActionResponse> responses) {
        if (actor.getType() == ActorType.WILD || actor.getRequest() == null) {
            return responses;
        }
        if (actor.getRequest().getActive() == null) {
            return onlyAskedSwitches(actor.getRequest().getForceSwitch(), responses);
        }
        List<ShowdownActionResponse> result = responses;
        if (coordinated(actor)) {
            try {
                result = Coordinator.coordinate(actor, responses);
            } catch (RuntimeException e) {
                // Un tour joué par l'IA seule vaut mieux qu'un combat bloqué.
                CobblemonDuo.LOGGER.error("Coordination impossible ce tour-ci, choix de l'IA gardés", e);
            }
        }
        return onePowerPerTurn(actor, result);
    }

    /**
     * Pendant un remplacement forcé, seules les places demandées changent de Pokémon.
     *
     * <p>Exemple : un Pokémon part avec Dernier Mot juste après le K.O. de son allié. Showdown ne demande qu'un
     * remplaçant, mais l'IA en envoie deux. Showdown refuse, et le combat reste figé.</p>
     */
    public static List<ShowdownActionResponse> onlyAskedSwitches(List<Boolean> asked, List<ShowdownActionResponse> responses) {
        List<ShowdownActionResponse> result = new ArrayList<>(responses);
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i) instanceof SwitchActionResponse && !(i < asked.size() && asked.get(i))) {
                result.set(i, PassActionResponse.INSTANCE);
            }
        }
        return result;
    }

    private static boolean coordinated(AIBattleActor actor) {
        return DuoConfig.get().cheat && actor.getBattle().getFormat().getBattleType().getPokemonPerSide() == 2
                && !(actor instanceof NPCBattleActor npc && npc.getNpc().getTags().contains(FAITHFUL_TAG));
    }

    /**
     * Garde une seule Téracristallisation (ou Méga, Dynamax…) par tour.
     *
     * <p>L'IA décide Pokémon par Pokémon et peut la demander deux fois. Showdown refuse alors tout le tour, et le
     * combat reste figé pour toujours.</p>
     */
    private static List<ShowdownActionResponse> onePowerPerTurn(AIBattleActor actor, List<ShowdownActionResponse> responses) {
        List<ShowdownActionResponse> result = new ArrayList<>(responses);
        boolean used = false;
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i) instanceof MoveActionResponse move && move.getGimmickID() != null) {
                if (used) {
                    // Une attaque Dynamax vise un Pokémon, mais sa version normale peut toucher tout le monde : Showdown refuse alors une cible.
                    ActiveBattlePokemon user = actor.getActivePokemon().get(i);
                    boolean aimed = actor.getRequest().getActive().get(i).getMoves().stream()
                            .filter(known -> known.getId().equals(move.getMoveName())).anyMatch(known -> known.getTargets(user) != null);
                    result.set(i, new MoveActionResponse(move.getMoveName(), aimed ? move.getTargetPnx() : null, null));
                }
                used = true;
            }
        }
        return result;
    }
}
