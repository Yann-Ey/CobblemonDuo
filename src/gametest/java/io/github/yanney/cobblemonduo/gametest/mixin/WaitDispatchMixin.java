package io.github.yanney.cobblemonduo.gametest.mixin;

import com.cobblemon.mod.common.battles.dispatch.WaitDispatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pendant une mesure ({@code -Pduel}), saute les pauses de Cobblemon entre deux messages : elles ne changent pas le résultat. */
@Mixin(value = WaitDispatch.class, remap = false)
public abstract class WaitDispatchMixin {
    @Inject(method = "canProceed", at = @At("HEAD"), cancellable = true)
    private void cobblemonduo$noPause(CallbackInfoReturnable<Boolean> cir) {
        if (Integer.getInteger("cobblemonduo.duel", 0) > 0) {
            cir.setReturnValue(true);
        }
    }
}
