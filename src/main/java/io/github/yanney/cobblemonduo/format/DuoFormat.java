package io.github.yanney.cobblemonduo.format;

import com.cobblemon.mod.common.api.battles.model.actor.ActorType;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.BattleTypes;
import io.github.yanney.cobblemonduo.config.DuoConfig;

/** Décide quels combats passent en 2 contre 2. */
public final class DuoFormat {
    private static final int SLOTS = 2;

    private DuoFormat() {}

    /**
     * Le format à utiliser pour ce combat : le même en 2 contre 2, ou {@code format} inchangé.
     *
     * <p>Restent en 1 contre 1 : les sauvages (capture normale) et les combats où un camp n'a qu'un Pokémon debout.
     * Les règles du format demandé (niveau imposé, clauses…) sont gardées.</p>
     */
    public static BattleFormat choose(BattleFormat format, BattleSide side1, BattleSide side2) {
        // Par le nom : le format d'un défi arrive par le réseau, son type est un autre objet que celui de Cobblemon.
        boolean singles = format.getBattleType().getName().equals(BattleTypes.INSTANCE.getSINGLES().getName());
        if (!singles || !ready(side1) || !ready(side2)) {
            return format;
        }
        boolean trainer = side1.getActors()[0].getType() == ActorType.NPC || side2.getActors()[0].getType() == ActorType.NPC;
        DuoConfig config = DuoConfig.get();
        if (!(trainer ? config.trainerDoubles : config.playerDoubles)) {
            return format;
        }
        return format.copy(format.getMod(), BattleTypes.INSTANCE.getDOUBLES(), format.getRuleSet(), format.getGen(),
                format.getAdjustLevel());
    }

    private static boolean ready(BattleSide side) {
        BattleActor[] actors = side.getActors();
        return actors.length == 1 && actors[0].getType() != ActorType.WILD
                && actors[0].getPokemonList().stream().filter(pokemon -> pokemon.getHealth() > 0).count() >= SLOTS;
    }
}
