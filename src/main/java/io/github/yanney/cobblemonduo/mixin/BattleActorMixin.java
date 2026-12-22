package io.github.yanney.cobblemonduo.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import io.github.yanney.cobblemonduo.ai.TrainerChoices;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Laisse le mod revoir ensemble les choix des deux Pokémon d'un dresseur, juste avant leur envoi à Showdown. */
@Mixin(value = BattleActor.class, remap = false)
public abstract class BattleActorMixin {
    @ModifyVariable(method = "setActionResponses", at = @At("HEAD"), argsOnly = true)
    private List<ShowdownActionResponse> cobblemonduo$coordinate(List<ShowdownActionResponse> responses) {
        return (Object) this instanceof AIBattleActor actor ? TrainerChoices.afterChoice(actor, responses) : responses;
    }
}
