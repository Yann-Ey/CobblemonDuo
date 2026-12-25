package io.github.yanney.cobblemonduo.gametest;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.storage.party.NPCPartyStore;
import com.cobblemon.mod.common.battles.BattleBuilder;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.BattleStartResult;
import com.cobblemon.mod.common.battles.BattleTypes;
import com.cobblemon.mod.common.battles.PassActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionRequest;
import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.ai.RandomBattleAI;
import com.cobblemon.mod.common.entity.npc.NPCBattleActor;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

/** Quels combats passent en duo, et un combat de dresseur en duo joué jusqu'au bout contre l'IA de Run and Bun. */
public class DuoGameTest implements FabricGameTest {
    private static final Duration BATTLE_LIMIT = Duration.ofMinutes(5);
    private static final int LEVEL = 50;
    private static final List<String> TEAM = List.of(
            "garchomp moves=earthquake,dragonclaw,rockslide,protect",
            "togekiss moves=airslash,dazzlinggleam,followme,protect",
            "metagross moves=meteormash,zenheadbutt,bulletpunch,protect",
            "gyarados moves=waterfall,icefang,dragondance,protect");

    /** Le combat complet. Le duo est constaté dans le journal de Showdown, pas seulement demandé. */
    // thenWaitUntil et non onEachTick, limite en secondes et non en ticks : voir docs/pitfalls.md (« GameTest et temps réel »).
    @GameTest(template = EMPTY_STRUCTURE, batch = "trainer", timeoutTicks = 1_000_000)
    public void trainerBattleIsDoublesUntilTheEnd(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 1, 4), TEAM);
        NPCEntity npc = trainer(helper, TEAM);
        PokemonBattle battle = started(helper, challenge(player, npc), player);
        helper.assertTrue(battle.getFormat().getBattleType() == BattleTypes.INSTANCE.getDOUBLES(), "le combat n'est pas en duo");
        String ai = ((AIBattleActor) battle.getActor(npc.getUUID())).getBattleAI().getClass().getSimpleName();
        helper.assertTrue(ai.equals("RunBunAI"), "l'IA du dresseur est " + ai);
        long start = System.nanoTime();
        helper.startSequence().thenWaitUntil(() -> {
            player.serverLevel().getChunkSource().move(player);
            playRandomly(player);
            helper.assertTrue(battle.getEnded() || refusal(battle) != null
                    || System.nanoTime() - start > BATTLE_LIMIT.toNanos(), "combat en cours");
        }).thenExecute(() -> {
            helper.assertTrue(refusal(battle) == null, "Showdown a refusé un choix : " + refusal(battle));
            helper.assertTrue(battle.getEnded(), "le combat n'est pas fini après " + BATTLE_LIMIT);
            List<String> log = Stream.concat(battle.getShowdownMessages().stream(), battle.getBattleLog().stream())
                    .flatMap(String::lines).distinct().toList();
            npc.discard();
            SimulatedPlayer.leave(player);
            CobblemonDuo.LOGGER.info("Journal du combat :\n{}", String.join("\n", log));
            helper.assertTrue(log.contains("|gametype|doubles"), "Showdown n'a pas joué en duo");
            helper.assertTrue(log.stream().anyMatch(line -> line.startsWith("|win|")), "personne n'a gagné");
        }).thenSucceed();
    }

    /** Deux joueurs contre deux dresseurs, un Pokémon chacun : le combat des arènes du Soul Link. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "multi", timeoutTicks = 1_000_000)
    public void twoPlayersAgainstTwoTrainers(GameTestHelper helper) {
        floor(helper);
        List<ServerPlayer> players = List.of(player(helper, new BlockPos(1, 1, 2), TEAM.subList(0, 2)),
                player(helper, new BlockPos(1, 1, 5), TEAM.subList(2, 4)));
        List<NPCEntity> npcs = List.of(trainer(helper, TEAM.subList(0, 2), new BlockPos(6, 1, 2)),
                trainer(helper, TEAM.subList(2, 4), new BlockPos(6, 1, 5)));
        BattleSide playerSide = new BattleSide(players.stream().map(player -> new PlayerBattleActor(player.getUUID(),
                Cobblemon.INSTANCE.getStorage().getParty(player).toBattleTeam(false, false, null))).toArray(BattleActor[]::new));
        BattleSide npcSide = new BattleSide(npcs.stream().map(npc -> new NPCBattleActor(npc, npc.getParty(), 5)).toArray(BattleActor[]::new));
        PokemonBattle battle = started(helper, BattleRegistry.startBattle(BattleFormat.Companion.getGEN_9_MULTI(), playerSide, npcSide, false),
                players.getFirst());
        helper.assertTrue(battle.getFormat().getBattleType() == BattleTypes.INSTANCE.getMULTI(), "le format du combat a été changé");
        npcs.forEach(npc -> {
            String ai = ((AIBattleActor) battle.getActor(npc.getUUID())).getBattleAI().getClass().getSimpleName();
            helper.assertTrue(ai.equals("RunBunAI"), "l'IA du dresseur est " + ai);
        });
        long start = System.nanoTime();
        helper.startSequence().thenWaitUntil(() -> {
            players.forEach(player -> player.serverLevel().getChunkSource().move(player));
            players.forEach(DuoGameTest::playRandomly);
            helper.assertTrue(battle.getEnded() || refusal(battle) != null
                    || System.nanoTime() - start > BATTLE_LIMIT.toNanos(), "combat en cours");
        }).thenExecute(() -> {
            helper.assertTrue(refusal(battle) == null, "Showdown a refusé un choix : " + refusal(battle));
            helper.assertTrue(battle.getEnded(), "le combat n'est pas fini après " + BATTLE_LIMIT);
            npcs.forEach(NPCEntity::discard);
            players.forEach(SimulatedPlayer::leave);
            CobblemonDuo.LOGGER.info("Combat à quatre dresseurs fini en {} tours", battle.getTurn());
        }).thenSucceed();
    }

    /** Un choix refusé par Showdown fige le combat. {@code null} s'il n'y en a pas. */
    private static String refusal(PokemonBattle battle) {
        // Cobblemon provoque lui-même une erreur sans effet (« Team Preview ») au début de chaque combat.
        return battle.getShowdownMessages().stream().filter(line -> line.contains("|error|") && !line.contains("Team Preview"))
                .findFirst().orElse(null);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "wild")
    public void wildBattleStaysSingles(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 1, 4), TEAM);
        PokemonEntity wild = PokemonProperties.Companion.parse("eevee level=20").createEntity(helper.getLevel(), null);
        wild.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 1, 4))));
        helper.getLevel().addFreshEntity(wild);
        BattleStartResult result = BattleBuilder.INSTANCE.pve(player, wild);
        expectType(helper, result, player, BattleTypes.INSTANCE.getSINGLES().getName());
        wild.discard();
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "alone")
    public void playerWithOnePokemonStaysSingles(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = player(helper, new BlockPos(1, 1, 4), TEAM.subList(0, 1));
        NPCEntity npc = trainer(helper, TEAM);
        expectType(helper, challenge(player, npc), player, BattleTypes.INSTANCE.getSINGLES().getName());
        npc.discard();
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "players")
    public void playersFightInDoubles(GameTestHelper helper) {
        floor(helper);
        ServerPlayer one = player(helper, new BlockPos(1, 1, 4), TEAM);
        ServerPlayer two = player(helper, new BlockPos(6, 1, 4), TEAM);
        expectType(helper, BattleBuilder.INSTANCE.pvp1v1(one, two), one, BattleTypes.INSTANCE.getDOUBLES().getName());
        SimulatedPlayer.leave(one);
        SimulatedPlayer.leave(two);
        helper.succeed();
    }

    /** Un défi lancé par la roue envoie son format par le réseau : ses objets ne sont plus ceux de Cobblemon. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "challenge")
    public void challengesFromTheWheelAreDoubles(GameTestHelper helper) {
        floor(helper);
        ServerPlayer one = player(helper, new BlockPos(1, 1, 4), TEAM);
        ServerPlayer two = player(helper, new BlockPos(6, 1, 4), TEAM);
        RegistryFriendlyByteBuf network = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        BattleFormat received = BattleFormat.Companion.loadFromBuffer(BattleFormat.Companion.getGEN_9_SINGLES().saveToBuffer(network));
        expectType(helper, BattleBuilder.INSTANCE.pvp1v1(one, two, null, null, received), one,
                BattleTypes.INSTANCE.getDOUBLES().getName());
        SimulatedPlayer.leave(one);
        SimulatedPlayer.leave(two);
        helper.succeed();
    }

    private static void expectType(GameTestHelper helper, BattleStartResult result, ServerPlayer player, String type) {
        PokemonBattle battle = started(helper, result, player);
        String actual = battle.getFormat().getBattleType().getName();
        battle.stop();
        helper.assertTrue(actual.equals(type), "format du combat : " + actual);
    }

    static PokemonBattle started(GameTestHelper helper, BattleStartResult result, ServerPlayer player) {
        helper.assertTrue(result instanceof SuccessfulBattleStart, "le combat n'a pas démarré : " + result);
        PokemonBattle battle = BattleRegistry.INSTANCE.getBattleByParticipatingPlayer(player);
        helper.assertTrue(battle != null, "combat introuvable");
        return battle;
    }

    private static BattleStartResult challenge(ServerPlayer player, NPCEntity npc) {
        return BattleBuilder.INSTANCE.pvn(player, npc, null, BattleFormat.Companion.getGEN_9_SINGLES(), false, false,
                Cobblemon.INSTANCE.getStorage().getParty(player));
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos pos, List<String> team) {
        ServerPlayer player = SimulatedPlayer.join(helper, pos);
        team.forEach(line -> Cobblemon.INSTANCE.getStorage().getParty(player)
                .add(PokemonProperties.Companion.parse(line + " level=" + LEVEL).create()));
        return player;
    }

    private static NPCEntity trainer(GameTestHelper helper, List<String> team) {
        return trainer(helper, team, new BlockPos(6, 1, 4));
    }

    private static NPCEntity trainer(GameTestHelper helper, List<String> team, BlockPos pos) {
        NPCEntity npc = new NPCEntity(helper.getLevel());
        npc.setNpc(NPCClasses.getByIdentifier(CobblemonDuo.id("trainer")));
        npc.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
        npc.initialize(LEVEL);
        NPCPartyStore party = new NPCPartyStore(npc);
        team.forEach(line -> party.add(PokemonProperties.Companion.parse(line + " level=" + LEVEL).create()));
        npc.setParty(party);
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    static void floor(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** Joue un coup au hasard dès que Cobblemon attend le choix du joueur. */
    private static void playRandomly(ServerPlayer player) {
        PokemonBattle battle = BattleRegistry.INSTANCE.getBattleByParticipatingPlayer(player);
        if (battle == null || battle.getEnded()) {
            return;
        }
        BattleActor actor = battle.getActor(player);
        if (actor == null || !actor.getMustChoose()) {
            return;
        }
        ShowdownActionRequest request = actor.getRequest();
        if (request == null || request.getWait()) {
            return;
        }
        RandomBattleAI ai = new RandomBattleAI();
        actor.setActionResponses(request.iterate(actor.getActivePokemon(),
                (active, moves, force) -> active.isAlive() || force
                        ? ai.choose(active, battle, actor.getSide(), moves, force) : PassActionResponse.INSTANCE));
    }
}
