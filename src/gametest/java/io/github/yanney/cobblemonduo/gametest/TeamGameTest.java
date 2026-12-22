package io.github.yanney.cobblemonduo.gametest;

import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import io.github.yanney.cobblemonduo.trainer.TrainerBattles;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Une faute de frappe dans une équipe donnerait un Pokémon au hasard ou sans attaque : on vérifie chaque ligne. */
public class TeamGameTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyTeamLineIsValid(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (DuoConfig.Trainer trainer : DuoConfig.get().trainers) {
            if (trainer.team.size() < 4) {
                problems.add("équipe trop petite : " + trainer.id);
            }
            for (String line : trainer.team) {
                problems.addAll(problems(line));
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join(" ; ", problems));
        helper.succeed();
    }

    /** Ce qui cloche dans une ligne d'équipe ; vide si tout est bon. */
    static List<String> problems(String line) {
        List<String> problems = new ArrayList<>();
        Pokemon pokemon = TrainerBattles.createPokemon(line, 60);
        String species = pokemon.getSpecies().getResourceIdentifier().getPath();
        List<String> moves = pokemon.getMoveSet().getMoves().stream().map(move -> move.getName()).sorted().toList();
        List<String> wanted = List.of(line.replaceAll(".*moves=(\\S+).*", "$1").split(",")).stream().sorted().toList();
        if (!species.equals(line.split(" ")[0])) {
            problems.add("espèce inconnue : " + line);
        } else if (!pokemon.getSpecies().getImplemented()) {
            problems.add("Pokémon sans modèle : " + species);
        }
        if (!moves.equals(wanted)) {
            problems.add("attaques de " + species + " : " + moves);
        }
        if (pokemon.heldItem().isEmpty()) {
            problems.add("objet tenu inconnu : " + line);
        }
        if (!pokemon.getAbility().getName().equals(line.replaceAll(".*ability=(\\S+).*", "$1"))) {
            problems.add("talent de " + species + " : " + pokemon.getAbility().getName());
        }
        return problems;
    }

    /** Vu dans un vrai jeu : sans apparence déclarée, Cobblemon affiche une peluche à la place du dresseur. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyTrainerHasItsOutfit(GameTestHelper helper) {
        for (DuoConfig.Trainer trainer : DuoConfig.get().trainers) {
            NPCEntity npc = TrainerBattles.spawn(helper.getLevel(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))),
                    0F, trainer, 50);
            helper.assertTrue(npc.getResourceIdentifier().equals(CobblemonDuo.id("trainer")), "apparence : " + npc.getResourceIdentifier());
            helper.assertTrue(npc.getAspects().contains(trainer.id), "tenue non portée : " + trainer.id);
            helper.assertTrue(TeamGameTest.class.getResource("/assets/cobblemonduo/textures/npcs/trainer/" + trainer.id + ".png") != null,
                    "tenue absente : " + trainer.id);
            npc.discard();
        }
        helper.succeed();
    }
}
