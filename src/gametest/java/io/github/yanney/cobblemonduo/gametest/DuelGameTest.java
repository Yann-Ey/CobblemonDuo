package io.github.yanney.cobblemonduo.gametest;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.BattleTypes;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import io.github.yanney.cobblemonduo.ai.TrainerChoices;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import io.github.yanney.cobblemonduo.trainer.TrainerBattles;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Mesure du mode « cheaté » : dresseur coordonné contre dresseur « fidèle », même équipe des deux côtés.
 *
 * <p>Trop long et trop aléatoire pour la CI : ne tourne qu'avec {@code ./gradlew runGametest -Pduel=<combats>}.</p>
 */
public class DuelGameTest implements FabricGameTest {
    private static final int COUNT = Integer.getInteger("cobblemonduo.duel", 0);
    private static final Duration LIMIT = Duration.ofSeconds(240);
    private static final Duration START_LIMIT = Duration.ofSeconds(8);
    private static final Duration WARM_UP = Duration.ofSeconds(5);
    private static final int LEVEL = 50;
    private static final int AT_ONCE = 12;
    private static final int SPACING = 20;

    /** Choix à envoyer au prochain tick. */
    private static final List<Runnable> ANSWERS = new ArrayList<>();

    @GameTest(template = EMPTY_STRUCTURE, batch = "duel", timeoutTicks = 10_000_000)
    public void coordinatedAgainstFaithful(GameTestHelper helper) {
        if (COUNT == 0) {
            helper.succeed();
            return;
        }
        for (int lane = 0; lane < AT_ONCE; lane++) {
            for (int side = 0; side <= 6; side += 6) {
                BlockPos pos = helper.absolutePos(new BlockPos(lane % 4 * SPACING + side, 1, lane / 4 * SPACING));
                helper.getLevel().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            }
        }
        // Sans joueur à côté, les Pokémon ne bougent plus et Cobblemon attend chaque animation jusqu'au délai maximal.
        ServerPlayer witness = SimulatedPlayer.join(helper, new BlockPos(3, 1, 1));
        Map<PokemonBattle, NPCEntity> running = new HashMap<>();
        int[] result = new int[2]; // victoires coordonnées, victoires fidèles
        CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.HIGHEST, (Consumer<BattleVictoryEvent>) event -> {
            NPCEntity coordinated = running.remove(event.getBattle());
            if (coordinated != null) {
                boolean won = event.getWinners().stream().anyMatch(actor -> actor instanceof NPCBattleActor npc && npc.getNpc() == coordinated);
                result[won ? 0 : 1]++;
                CobblemonDuo.LOGGER.info("DUEL {} : {} en {} tours", coordinated.getName().getString(), won ? "coordonné" : "fidèle",
                        event.getBattle().getTurn());
            }
        });
        List<DuoConfig.Trainer> trainers = DuoConfig.get().trainers;
        Map<PokemonBattle, Long> begun = new HashMap<>();
        Map<PokemonBattle, Integer> order = new HashMap<>();
        int[] neverBegan = {0};
        int[] next = {0};
        long start = System.nanoTime();
        helper.startSequence().thenWaitUntil(() -> {
            witness.serverLevel().getChunkSource().move(witness);
            List<Runnable> due = new ArrayList<>(ANSWERS);
            ANSWERS.clear();
            due.forEach(Runnable::run);
            // Un combat simulé sur trois environ ne démarre pas (sortie des Pokémon jamais finie, avant tout choix d'une IA) : on le rejoue.
            for (PokemonBattle battle : List.copyOf(running.keySet())) {
                if (battle.getTurn() == 0 && System.nanoTime() - begun.get(battle) > START_LIMIT.toNanos()) {
                    neverBegan[0]++;
                    battle.getActors().forEach(actor -> ((NPCBattleActor) actor).getNpc().discard());
                    running.remove(battle);
                    battle.stop();
                    start(helper, trainers, order.get(battle), running, begun, order);
                }
            }
            // Les Pokémon ne sortent pas dans un endroit du monde pas encore chargé.
            while (System.nanoTime() - start > WARM_UP.toNanos() && next[0] < COUNT && running.size() < AT_ONCE) {
                start(helper, trainers, next[0]++, running, begun, order);
            }
            helper.assertTrue(next[0] == COUNT && running.isEmpty() || System.nanoTime() - start > LIMIT.toNanos(), "combats en cours");
        }).thenExecute(() -> {
            CobblemonDuo.LOGGER.info("DUEL : coordonné {} - {} fidèle, {} non finis, {} démarrages ratés et rejoués",
                    result[0], result[1], running.size(), neverBegan[0]);
            running.forEach((battle, npc) -> CobblemonDuo.LOGGER.warn("DUEL {} non fini, tour {}, derniers messages :\n{}",
                    npc.getName().getString(), battle.getTurn(), String.join("\n", battle.getShowdownMessages().subList(
                            Math.max(0, battle.getShowdownMessages().size() - 3), battle.getShowdownMessages().size()))));
            SimulatedPlayer.leave(witness);
        }).thenSucceed();
    }

    private static void start(GameTestHelper helper, List<DuoConfig.Trainer> trainers, int i, Map<PokemonBattle, NPCEntity> running,
                              Map<PokemonBattle, Long> begun, Map<PokemonBattle, Integer> order) {
        // Chaque combat a sa place, comme dans une vraie partie.
        int lane = i % AT_ONCE;
        DuoConfig.Trainer trainer = trainers.get(i / 2 % trainers.size());
        NPCEntity coordinated = spawn(helper, trainer, lane % 4 * SPACING, lane / 4 * SPACING);
        NPCEntity faithful = spawn(helper, trainer, lane % 4 * SPACING + 6, lane / 4 * SPACING);
        faithful.addTag(TrainerChoices.FAITHFUL_TAG);
        // Chaque équipe est jouée une fois de chaque côté.
        BattleSide one = side(i % 2 == 0 ? coordinated : faithful);
        BattleSide two = side(i % 2 == 0 ? faithful : coordinated);
        if (BattleRegistry.startBattle(BattleFormat.Companion.getGEN_9_SINGLES(), one, two, false) instanceof SuccessfulBattleStart start
                && start.getBattle().getFormat().getBattleType() == BattleTypes.INSTANCE.getDOUBLES()) {
            running.put(start.getBattle(), coordinated);
            begun.put(start.getBattle(), System.nanoTime());
            order.put(start.getBattle(), i);
        } else {
            CobblemonDuo.LOGGER.error("DUEL {} : combat non démarré en duo", trainer.id);
        }
    }

    private static BattleSide side(NPCEntity npc) {
        return new BattleSide(new BattleActor[]{new PatientActor(npc)});
    }

    private static NPCEntity spawn(GameTestHelper helper, DuoConfig.Trainer trainer, int x, int z) {
        return TrainerBattles.spawn(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 1, z))), 90F, trainer, LEVEL);
    }

    /**
     * Un dresseur qui répond au tick suivant. Entre deux PNJ, Cobblemon envoie le tour dès que plus personne ne doit
     * choisir : si le premier répond aussitôt, le choix du second est effacé et le combat se fige.
     */
    private static final class PatientActor extends NPCBattleActor {
        private PatientActor(NPCEntity npc) {
            super(npc, npc.getParty(), 5);
        }

        @Override
        public void onChoiceRequested() {
            ANSWERS.add(super::onChoiceRequested);
        }
    }
}
