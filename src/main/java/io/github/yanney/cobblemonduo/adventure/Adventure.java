package io.github.yanney.cobblemonduo.adventure;

import com.bedrockk.molang.runtime.value.DoubleValue;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.molang.ExpressionLike;
import com.cobblemon.mod.common.api.molang.function.PlayerMoLangFunctions;
import com.cobblemon.mod.common.api.scripting.CobblemonScripts;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Le mode aventure : les villes de Kanto viennent du mod « Cobblemon Cities &amp; Structures », installé à côté.
 * Ici, on règle ses champions sur la limite de niveau et on dit au joueur où il en est.
 */
public final class Adventure {
    /** Espace de noms du mod qui apporte les villes et les arènes. */
    private static final String CITIES_NAMESPACE = "ccs";
    /** La limite du joueur, lisible dans les scripts : {@code q.player.duo_level_cap} (0 : pas de limite). */
    private static final String CAP_FUNCTION = "duo_level_cap";
    private static final int CHECK_PERIOD = 20;

    /** Dernière limite annoncée à chaque joueur connecté. */
    private static final Map<UUID, Integer> announced = new HashMap<>();

    private Adventure() {}

    public static void register() {
        LevelCap.register();
        PlayerMoLangFunctions.INSTANCE.getCustom().add(player -> Map.of(CAP_FUNCTION,
                params -> new DoubleValue(player instanceof ServerPlayer serverPlayer ? LevelCap.of(serverPlayer) : LevelCap.NONE)));
        CobblemonScripts.INSTANCE.getObservable().subscribe(Priority.NORMAL, (Consumer<CobblemonScripts>) Adventure::replaceCitiesScripts);
        // Comparer la limite chaque seconde suit toutes les façons de gagner un badge (champion, commande, autre mod).
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % CHECK_PERIOD == 0) {
                server.getPlayerList().getPlayers().forEach(Adventure::announceNewCap);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> announced.remove(handler.getPlayer().getUUID()));
    }

    /**
     * Met nos scripts ({@code data/cobblemonduo/molang/cities}) à la place de ceux du même nom du mod des villes.
     *
     * <p>Fait après chaque chargement, et non en redéfinissant ses fichiers : l'ordre des données entre deux mods
     * n'est pas garanti.</p>
     */
    private static void replaceCitiesScripts(CobblemonScripts loaded) {
        Map<ResourceLocation, ExpressionLike> scripts = loaded.getScripts();
        for (ResourceLocation ours : List.copyOf(scripts.keySet())) {
            ResourceLocation theirs = ResourceLocation.fromNamespaceAndPath(CITIES_NAMESPACE, ours.getPath());
            if (ours.getNamespace().equals(CobblemonDuo.MOD_ID) && scripts.containsKey(theirs)) {
                scripts.put(theirs, scripts.get(ours));
            }
        }
    }

    private static void announceNewCap(ServerPlayer player) {
        int cap = LevelCap.of(player);
        Integer before = announced.put(player.getUUID(), cap);
        if (cap == LevelCap.NONE) {
            return;
        }
        if (before == null) {
            player.sendSystemMessage(Component.translatable("message.cobblemonduo.welcome", cap).withStyle(ChatFormatting.GRAY));
        } else if (cap > before && before != LevelCap.NONE) {
            // Dans le chat aussi : après une arène, le dialogue du champion s'ouvre par-dessus le titre.
            player.sendSystemMessage(Component.translatable("message.cobblemonduo.new_cap", cap).withStyle(ChatFormatting.GOLD));
            player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("message.cobblemonduo.new_cap", cap)
                    .withStyle(ChatFormatting.GOLD)));
            player.connection.send(new ClientboundSetSubtitleTextPacket(LevelCap.isChampion(player)
                    ? Component.translatable("message.cobblemonduo.champion")
                    : Component.translatable("message.cobblemonduo.badge_count", LevelCap.badges(player), DuoConfig.get().badges.size())));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 1F);
        }
    }

    /** Les badges du joueur, sa limite et la suivante. */
    public static Component progress(ServerPlayer player) {
        DuoConfig config = DuoConfig.get();
        if (!LevelCap.hasGyms(player.getServer())) {
            return Component.translatable("message.cobblemonduo.no_gyms").withStyle(ChatFormatting.RED);
        }
        int cap = LevelCap.of(player);
        MutableComponent text = (cap == LevelCap.NONE ? Component.translatable("message.cobblemonduo.no_cap")
                : Component.translatable("message.cobblemonduo.cap", cap)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        MutableComponent list = Component.empty().append(text);
        for (DuoConfig.Badge badge : config.badges) {
            boolean won = LevelCap.has(player, badge.advancement);
            list.append(Component.literal("\n" + (won ? "✔ " : "✘ ")).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY))
                    .append(Component.literal(badge.name).withStyle(won ? ChatFormatting.WHITE : ChatFormatting.GRAY));
        }
        return list;
    }
}
