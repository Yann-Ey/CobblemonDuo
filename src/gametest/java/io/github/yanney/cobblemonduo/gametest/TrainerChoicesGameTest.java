package io.github.yanney.cobblemonduo.gametest;

import com.cobblemon.mod.common.battles.PassActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.SwitchActionResponse;
import io.github.yanney.cobblemonduo.ai.TrainerChoices;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;
import java.util.UUID;

/** Corrections des choix d'une IA. En GameTest, car les classes de Cobblemon ne se chargent pas dans JUnit. */
public class TrainerChoicesGameTest implements FabricGameTest {
    /** Vu en simulation : une place vide mais pas demandée envoyait un deuxième Pokémon, et le combat se figeait. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void onlyTheAskedPlaceIsReplaced(GameTestHelper helper) {
        ShowdownActionResponse first = new SwitchActionResponse(UUID.randomUUID());
        ShowdownActionResponse second = new SwitchActionResponse(UUID.randomUUID());
        helper.assertTrue(List.of(first, PassActionResponse.INSTANCE)
                .equals(TrainerChoices.onlyAskedSwitches(List.of(true, false), List.of(first, second))), "la place non demandée doit passer");
        helper.assertTrue(List.of(first, second)
                .equals(TrainerChoices.onlyAskedSwitches(List.of(true, true), List.of(first, second))), "les deux places demandées changent");
        helper.succeed();
    }
}
