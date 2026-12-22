package io.github.yanney.cobblemonduo.trainer;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleFledEvent;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.api.npc.NPCClass;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleStartResult;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Fait apparaître les dresseurs du mod (PNJ de Cobblemon) et lance leurs combats. */
public final class TrainerBattles {
    /** Étiquette posée sur les dresseurs du mod : ils s'en vont après leur combat. */
    public static final String TAG = CobblemonDuo.MOD_ID + ".trainer";
    private static final int MAX_LEVEL = 100;
    /** La meilleure IA de Cobblemon, au cas où celle de Run and Bun serait désactivée dans ses propres réglages. */
    private static final int SKILL = 5;

    private TrainerBattles() {}

    /** Fait partir les dresseurs du mod une fois leur combat fini. */
    public static void register() {
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.LOWEST, (Consumer<BattleVictoryEvent>) event -> leave(event.getBattle()));
        CobblemonEvents.BATTLE_FLED.subscribe(Priority.LOWEST, (Consumer<BattleFledEvent>) event -> leave(event.getBattle()));
    }

    private static void leave(PokemonBattle battle) {
        for (BattleActor actor : battle.getActors()) {
            if (actor instanceof NPCBattleActor npc && npc.getNpc().getTags().contains(TAG)) {
                npc.getNpc().discard();
            }
        }
    }

    /**
     * Crée un dresseur avec son équipe complète, sans lancer de combat.
     *
     * @param level niveau de tous ses Pokémon
     * @return le PNJ, ou {@code null} si sa définition est introuvable ou si le monde a refusé l'entité
     */
    public static NPCEntity spawn(ServerLevel world, Vec3 pos, float yaw, DuoConfig.Trainer trainer, int level) {
        NPCClass npcClass = NPCClasses.getByIdentifier(CobblemonDuo.id("trainer"));
        if (npcClass == null) {
            CobblemonDuo.LOGGER.error("Définition du dresseur absente (data/.../npcs/trainer.json)");
            return null;
        }
        NPCEntity npc = new NPCEntity(world);
        npc.setNpc(npcClass);
        npc.moveTo(pos.x, pos.y, pos.z, yaw, 0F);
        npc.setYHeadRot(yaw);
        npc.setYBodyRot(yaw);
        npc.initialize(level);
        npc.setSkill(SKILL);
        npc.setCustomName(Component.literal(trainer.name));
        // La tenue porte le nom du dresseur ; sans tenue à ce nom, il garde celle par défaut.
        npc.getAppliedAspects().add(trainer.id);
        npc.updateAspects();
        npc.addTag(TAG);
        npc.setPersistenceRequired();
        NPCPartyStore party = new NPCPartyStore(npc);
        for (String line : trainer.team) {
            party.add(createPokemon(line, level));
        }
        npc.setParty(party);
        return world.addFreshEntity(npc) ? npc : null;
    }

    /** Lance le combat ; {@code DuoFormat} le passe en duo. L'équipe du dresseur est soignée, pas celle du joueur. */
    public static BattleStartResult challenge(ServerPlayer player, NPCEntity npc) {
        if (npc.getParty() != null) {
            npc.getParty().heal();
        }
        return BattleBuilder.INSTANCE.pvn(player, npc, null, BattleFormat.Companion.getGEN_9_SINGLES(),
                false, false, Cobblemon.INSTANCE.getStorage().getParty(player));
    }

    /** Niveau des Pokémon du dresseur : moyenne de l'équipe du joueur + écart du dresseur, entre 1 et 100. */
    public static int levelFor(ServerPlayer player, DuoConfig.Trainer trainer) {
        int sum = 0;
        int count = 0;
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            sum += pokemon.getLevel();
            count++;
        }
        return scaledLevel(sum, count, trainer.levelOffset);
    }

    /** Calcul pur de {@link #levelFor}, séparé pour les tests unitaires. */
    static int scaledLevel(int levelSum, int count, int offset) {
        int average = count == 0 ? 1 : Math.round((float) levelSum / count);
        return Math.max(1, Math.min(MAX_LEVEL, average + offset));
    }

    /** Crée un Pokémon de dresseur à partir d'une ligne de la config. */
    public static Pokemon createPokemon(String line, int level) {
        PokemonProperties properties = PokemonProperties.Companion.parse(line);
        properties.setLevel(level);
        return properties.create();
    }
}
