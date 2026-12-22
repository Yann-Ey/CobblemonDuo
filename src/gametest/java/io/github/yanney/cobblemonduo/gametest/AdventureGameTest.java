package io.github.yanney.cobblemonduo.gametest;

import com.bedrockk.molang.runtime.MoLangRuntime;
import com.bedrockk.molang.runtime.value.DoubleValue;
import com.bedrockk.molang.runtime.value.StringValue;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonEntities;
import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.battles.model.actor.AIBattleActor;
import com.cobblemon.mod.common.api.molang.MoLangFunctions;
import com.cobblemon.mod.common.api.npc.NPCClasses;
import com.cobblemon.mod.common.api.pokeball.PokeBalls;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.experience.SidemodExperienceSource;
import com.cobblemon.mod.common.api.scripting.CobblemonScripts;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.battles.BattleTypes;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.entity.pokeball.EmptyPokeBallEntity;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.util.MoLangExtensionsKt;
import io.github.yanney.cobblemonduo.adventure.LevelCap;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** L'aventure avec le vrai mod des villes : limite de niveau, badges, et équipes de ses champions. */
public class AdventureGameTest implements FabricGameTest {
    private static final List<String> LEADERS = List.of("brock", "misty", "lt_surge", "erika", "koga", "sabrina", "blaine", "clair");
    /** Niveau minimum donné à chacun par le mod des villes (dialogues), que la limite doit remplacer. */
    private static final List<Integer> THEIR_MINIMUM = List.of(15, 25, 35, 45, 65, 55, 75, 75);
    private static final BlockPos PLAYER = new BlockPos(1, 1, 4);
    private static final BlockPos OPPONENT = new BlockPos(6, 1, 4);

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBadgeExistsInTheCitiesMod(GameTestHelper helper) {
        ServerPlayer player = SimulatedPlayer.join(helper, PLAYER);
        DuoConfig config = DuoConfig.get();
        for (int won = 0; won < config.badges.size(); won++) {
            helper.assertTrue(LevelCap.of(player) == config.levelCaps.get(won), won + " badges : limite " + LevelCap.of(player));
            helper.assertTrue(LevelCap.toggle(player, config.badges.get(won).advancement), "badge absent : " + config.badges.get(won).advancement);
        }
        helper.assertTrue(LevelCap.of(player) == 70, "limite avec tous les badges : " + LevelCap.of(player));
        helper.assertTrue(LevelCap.toggle(player, config.championAdvancement) && LevelCap.of(player) == 100, "Maître encore limité");
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void experienceStopsAtTheCap(GameTestHelper helper) {
        ServerPlayer player = SimulatedPlayer.join(helper, PLAYER);
        Pokemon pokemon = own(player, "eevee level=14");
        pokemon.addExperience(new SidemodExperienceSource("test"), 1_000_000);
        helper.assertTrue(pokemon.getLevel() == 15, "niveau sans badge : " + pokemon.getLevel());
        ItemStack candies = new ItemStack(CobblemonItems.RARE_CANDY, 5);
        CobblemonItems.RARE_CANDY.applyToPokemon(player, candies, pokemon);
        helper.assertTrue(pokemon.getLevel() == 15 && candies.getCount() == 5, "le bonbon a servi à la limite");
        LevelCap.toggle(player, DuoConfig.get().badges.getFirst().advancement);
        CobblemonItems.RARE_CANDY.applyToPokemon(player, candies, pokemon);
        helper.assertTrue(pokemon.getLevel() == 16 && candies.getCount() == 4, "le bonbon ne sert plus après un badge");
        pokemon.addExperience(new SidemodExperienceSource("test"), 1_000_000);
        helper.assertTrue(pokemon.getLevel() == 22, "niveau avec un badge : " + pokemon.getLevel());
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "capture")
    public void captureIsRefusedAboveTheCap(GameTestHelper helper) {
        DuoGameTest.floor(helper);
        ServerPlayer player = SimulatedPlayer.join(helper, PLAYER);
        PokemonEntity strong = wild(helper, 16, new BlockPos(3, 1, 1));
        PokemonEntity weak = wild(helper, 15, new BlockPos(3, 1, 6));
        EmptyPokeBallEntity refused = throwAt(helper, player, strong);
        EmptyPokeBallEntity accepted = throwAt(helper, player, weak);
        helper.succeedWhen(() -> {
            helper.assertTrue(accepted.getCapturingPokemon() == weak, "la Ball n'a pas touché le Pokémon permis");
            helper.assertTrue(refused.isRemoved() && refused.getCapturingPokemon() == null, "la Ball n'a pas été rendue");
            helper.assertItemEntityPresent(refused.getPokeBall().item(), new BlockPos(3, 1, 1), 3);
            strong.discard();
            weak.discard();
            accepted.discard();
            SimulatedPlayer.leave(player);
        });
    }

    /** Chaque ligne des équipes de champions, comme pour les dresseurs du mod. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyLeaderLineIsValid(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String leader : LEADERS) {
            List<String> lines = lines(leader);
            helper.assertTrue(lines.size() == 10, leader + " : " + lines.size() + " Pokémon écrits");
            lines.forEach(line -> TeamGameTest.problems(line).forEach(problem -> problems.add(leader + ", " + problem)));
        }
        helper.assertTrue(problems.isEmpty(), String.join(" ; ", problems));
        helper.succeed();
    }

    /** L'équipe réellement donnée par le mod des villes : la nôtre, dans l'ordre, au niveau de la limite. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void leadersUseOurTeamsAtTheCap(GameTestHelper helper) {
        ServerPlayer player = SimulatedPlayer.join(helper, PLAYER);
        own(player, "eevee level=10");
        DuoConfig config = DuoConfig.get();
        for (int badges = 0; badges < config.badges.size(); badges++) {
            int cap = LevelCap.of(player);
            for (String leader : LEADERS) {
                NPCEntity npc = leader(helper, leader);
                List<Pokemon> team = new ArrayList<>();
                npc.getPartyForChallenge(List.of(player)).forEach(team::add);
                List<String> expected = cap < 35 ? lines(leader).subList(0, 4) : lines(leader).subList(4, 10);
                List<String> species = team.stream().map(pokemon -> pokemon.getSpecies().getResourceIdentifier().getPath()).toList();
                helper.assertTrue(species.equals(expected.stream().map(line -> line.split(" ")[0]).toList()), leader + " à " + cap + " : " + species);
                helper.assertTrue(team.stream().allMatch(pokemon -> pokemon.getLevel() == cap || pokemon.getLevel() == cap - 1),
                        leader + " à " + cap + " : niveaux " + team.stream().map(Pokemon::getLevel).toList());
                npc.discard();
            }
            LevelCap.toggle(player, config.badges.get(badges).advancement);
        }
        // La Ligue garde ses équipes, mais son niveau minimum (85) doit redescendre à la limite (70).
        NPCEntity elite = npc(helper, "elite_lance");
        elite.getData().getMap().put("min_level", new DoubleValue(85));
        List<Integer> levels = new ArrayList<>();
        elite.getPartyForChallenge(List.of(player)).forEach(pokemon -> levels.add(pokemon.getLevel()));
        helper.assertTrue(levels.size() == 6 && levels.stream().allMatch(level -> level == 69 || level == 70), "Conseil des 4 : " + levels);
        elite.discard();
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    /** Le combat lancé par le script du mod des villes, puis sa récompense. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "leader")
    public void leaderFightsInDoublesAndGivesTheBadge(GameTestHelper helper) {
        DuoGameTest.floor(helper);
        ServerPlayer player = SimulatedPlayer.join(helper, PLAYER);
        own(player, "eevee level=15");
        own(player, "pidgey level=15");
        NPCEntity npc = leader(helper, "brock");
        npc.getData().getMap().put("advancement", new StringValue("ccs:kanto/pewter/brock"));
        run(npc, player, "ccs:battle__start");
        PokemonBattle battle = BattleRegistry.INSTANCE.getBattleByParticipatingPlayer(player);
        helper.assertTrue(battle != null, "le script n'a pas lancé de combat");
        String type = battle.getFormat().getBattleType().getName();
        String ai = ((AIBattleActor) battle.getActor(npc.getUUID())).getBattleAI().getClass().getSimpleName();
        battle.stop();
        helper.assertTrue(type.equals(BattleTypes.INSTANCE.getDOUBLES().getName()), "format : " + type);
        helper.assertTrue(ai.equals("RunBunAI"), "IA : " + ai);
        run(npc, player, "ccs:battle__win");
        helper.assertTrue(LevelCap.badges(player) == 1 && LevelCap.of(player) == 22, "badge non compté, limite " + LevelCap.of(player));
        npc.discard();
        SimulatedPlayer.leave(player);
        helper.succeed();
    }

    private static void run(NPCEntity npc, ServerPlayer player, String script) {
        MoLangRuntime runtime = MoLangFunctions.INSTANCE.setup(new MoLangRuntime());
        MoLangExtensionsKt.withNPCValue(runtime, "npc", npc);
        MoLangExtensionsKt.withPlayerValue(runtime, "player", player);
        CobblemonScripts.run(ResourceLocation.parse(script), runtime);
    }

    private static NPCEntity leader(GameTestHelper helper, String leader) {
        NPCEntity npc = npc(helper, "leader_" + leader);
        npc.getData().getMap().put("min_level", new DoubleValue(THEIR_MINIMUM.get(LEADERS.indexOf(leader))));
        return npc;
    }

    private static NPCEntity npc(GameTestHelper helper, String trainerId) {
        NPCEntity npc = new NPCEntity(helper.getLevel());
        npc.setNpc(NPCClasses.getByIdentifier(ResourceLocation.parse("ccs:npc")));
        npc.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(OPPONENT)));
        npc.initialize(1);
        npc.getData().getMap().put("trainer_id", new StringValue(trainerId));
        helper.getLevel().addFreshEntity(npc);
        return npc;
    }

    /** Les lignes d'équipe du fichier de ce champion : les 4 du début d'aventure, puis les 6 de la suite. */
    private static List<String> lines(String leader) {
        String path = "/data/cobblemonduo/molang/cities/teams__leader_" + leader + ".molang";
        try (var stream = AdventureGameTest.class.getResourceAsStream(path)) {
            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            return Pattern.compile("'(\\S+ ability=[^']+)'").matcher(text).results().map(match -> match.group(1)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Pokemon own(ServerPlayer player, String line) {
        Pokemon pokemon = PokemonProperties.Companion.parse(line).create();
        Cobblemon.INSTANCE.getStorage().getParty(player).add(pokemon);
        return pokemon;
    }

    private static PokemonEntity wild(GameTestHelper helper, int level, BlockPos pos) {
        PokemonEntity wild = PokemonProperties.Companion.parse("snorlax level=" + level).createEntity(helper.getLevel(), null);
        wild.setNoAi(true);
        wild.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
        helper.getLevel().addFreshEntity(wild);
        return wild;
    }

    private static EmptyPokeBallEntity throwAt(GameTestHelper helper, ServerPlayer player, PokemonEntity target) {
        EmptyPokeBallEntity ball = new EmptyPokeBallEntity(PokeBalls.getPokeBall(), helper.getLevel(), player, CobblemonEntities.EMPTY_POKEBALL);
        Vec3 from = target.position().add(-2, 1, 0);
        ball.setPos(from);
        ball.setDeltaMovement(new Vec3(0.8, 0, 0));
        helper.getLevel().addFreshEntity(ball);
        return ball;
    }
}
