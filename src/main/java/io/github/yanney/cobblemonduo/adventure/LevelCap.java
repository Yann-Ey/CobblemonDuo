package io.github.yanney.cobblemonduo.adventure;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.ExperienceGainedEvent;
import com.cobblemon.mod.common.api.pokemon.experience.CommandExperienceSource;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Consumer;

/**
 * Limite de niveau de l'aventure : elle monte avec le nombre de badges, dans n'importe quel ordre.
 *
 * <p>Un badge est un progrès (« advancement ») donné par le mod qui apporte les arènes. Sans ce mod, aucun badge
 * n'existe et la limite est coupée : sinon le joueur resterait bloqué au premier palier.</p>
 */
public final class LevelCap {
    /** Valeur de {@link #of} quand rien ne limite le joueur. */
    public static final int NONE = 0;

    private LevelCap() {}

    /** Arrête l'expérience à la limite. Les commandes d'opérateur ne sont pas limitées. */
    public static void register() {
        CobblemonEvents.EXPERIENCE_GAINED_EVENT_PRE.subscribe(Priority.LOWEST, (Consumer<ExperienceGainedEvent.Pre>) event -> {
            Pokemon pokemon = event.getPokemon();
            ServerPlayer player = pokemon.getOwnerPlayer();
            if (player == null || event.getSource() instanceof CommandExperienceSource) {
                return;
            }
            int cap = of(player);
            if (cap == NONE) {
                return;
            }
            int room = pokemon.getExperienceGroup().getExperience(cap) - pokemon.getExperience();
            if (pokemon.getLevel() >= cap || room <= 0) {
                event.cancel(); // annulé et non mis à zéro : Cobblemon ne consomme alors pas le bonbon
                player.displayClientMessage(Component.translatable("message.cobblemonduo.capped", pokemon.getDisplayName(false), cap)
                        .withStyle(ChatFormatting.GOLD), true);
            } else if (event.getExperience() > room) {
                event.setExperience(room);
            }
        });
    }

    /** La limite de ce joueur, ou {@link #NONE}. */
    public static int of(ServerPlayer player) {
        DuoConfig config = DuoConfig.get();
        if (!config.levelCap || !hasGyms(player.getServer())) {
            return NONE;
        }
        return forBadges(config.levelCaps, badges(player), isChampion(player), Cobblemon.INSTANCE.getConfig().getMaxPokemonLevel());
    }

    /** Vrai si un sauvage de ce niveau est trop fort pour être capturé par ce joueur. */
    public static boolean isAbove(ServerPlayer player, int level) {
        int cap = of(player);
        return cap != NONE && level > cap;
    }

    /** Nombre de badges gagnés. */
    public static int badges(ServerPlayer player) {
        return (int) DuoConfig.get().badges.stream().filter(badge -> has(player, badge.advancement)).count();
    }

    /** Vrai une fois la Ligue battue : plus de limite que celle de Cobblemon. */
    public static boolean isChampion(ServerPlayer player) {
        return has(player, DuoConfig.get().championAdvancement);
    }

    /** Vrai si ce joueur a obtenu ce progrès. */
    public static boolean has(ServerPlayer player, String advancement) {
        AdvancementHolder holder = find(player.getServer(), advancement);
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    /** Donne ce progrès, ou le retire s'il est déjà obtenu. Faux s'il n'existe pas. */
    public static boolean toggle(ServerPlayer player, String advancement) {
        AdvancementHolder holder = find(player.getServer(), advancement);
        if (holder == null) {
            return false;
        }
        boolean done = has(player, advancement);
        for (String criterion : holder.value().criteria().keySet()) {
            if (done) {
                player.getAdvancements().revoke(holder, criterion);
            } else {
                player.getAdvancements().award(holder, criterion);
            }
        }
        return true;
    }

    /** Vrai si le mod qui apporte les arènes est installé. */
    public static boolean hasGyms(MinecraftServer server) {
        return DuoConfig.get().badges.stream().anyMatch(badge -> find(server, badge.advancement) != null);
    }

    private static AdvancementHolder find(MinecraftServer server, String advancement) {
        ResourceLocation id = ResourceLocation.tryParse(advancement);
        return id == null ? null : server.getAdvancements().get(id);
    }

    /** Calcul pur, séparé pour les tests unitaires. Une liste trop courte garde son dernier palier. */
    static int forBadges(List<Integer> caps, int badges, boolean champion, int maxLevel) {
        if (champion || caps.isEmpty()) {
            return maxLevel;
        }
        return Math.max(1, Math.min(maxLevel, caps.get(Math.min(badges, caps.size() - 1))));
    }
}
