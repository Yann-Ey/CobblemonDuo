package io.github.yanney.cobblemonduo.mixin;

import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonduo.adventure.LevelCap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Refuse la capture d'un sauvage au-dessus de la limite de niveau et rend la Ball.
 *
 * <p>L'évènement de Cobblemon ({@code THROWN_POKEBALL_HIT}) arrive trop tard : en combat, le tour du joueur est déjà
 * dépensé quand on l'annule.</p>
 */
@Mixin(EmptyPokeBallEntity.class)
public abstract class EmptyPokeBallEntityMixin {
    @Shadow(remap = false)
    private void drop() {}

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void cobblemonduo$refuseAboveCap(EntityHitResult hit, CallbackInfo ci) {
        if (((Projectile) (Object) this).getOwner() instanceof ServerPlayer player && hit.getEntity() instanceof PokemonEntity wild
                && wild.getPokemon().isWild() && LevelCap.isAbove(player, wild.getPokemon().getLevel())) {
            player.displayClientMessage(Component.translatable("message.cobblemonduo.capture_refused",
                    wild.getPokemon().getLevel(), LevelCap.of(player)).withStyle(ChatFormatting.RED), true);
            drop();
            ci.cancel();
        }
    }
}
