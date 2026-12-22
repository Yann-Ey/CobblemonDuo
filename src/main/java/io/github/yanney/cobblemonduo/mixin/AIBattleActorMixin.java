package io.github.yanney.cobblemonduo.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import io.github.yanney.cobblemonduo.ai.TrainerChoices;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prépare la demande de choix avant que l'IA du dresseur ne la lise (voir {@link TrainerChoices}). */
@Mixin(value = AIBattleActor.class, remap = false)
public abstract class AIBattleActorMixin {
    @Inject(method = "onChoiceRequested", at = @At("HEAD"))
    private void cobblemonduo$beforeChoice(CallbackInfo ci) {
        TrainerChoices.beforeChoice((AIBattleActor) (Object) this);
    }
}
