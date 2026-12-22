package io.github.yanney.cobblemonduo.mixin;

import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.yanney.cobblemonduo.format.DuoFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Passe les combats de dresseurs et de joueurs en duo, quel que soit le mod qui les lance (voir {@link DuoFormat}). */
@Mixin(value = BattleRegistry.class, remap = false)
public abstract class BattleRegistryMixin {
    @ModifyVariable(method = "startBattle", at = @At("HEAD"), argsOnly = true)
    private static BattleFormat cobblemonduo$doubles(BattleFormat format, @Local(argsOnly = true, ordinal = 0) BattleSide side1,
                                                     @Local(argsOnly = true, ordinal = 1) BattleSide side2) {
        return DuoFormat.choose(format, side1, side2);
    }
}
