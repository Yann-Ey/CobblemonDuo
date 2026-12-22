package io.github.yanney.cobblemonduo.ai;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DamageCalculatorTest {
    private static final Attack EARTHQUAKE = new Attack("earthquake", "ground", true, 100, 1, false);
    private final DamageCalculator calculator = new DamageCalculator((attack, defence) -> switch (defence) {
        case "fire" -> 2;
        case "flying" -> 0;
        default -> 1;
    }, DamageCalculator.Weather.NONE);

    /** Exemple calculé à la main : (2×50/5+2) × 100 × 150/100 / 50 + 2 = 68, ×1,5 pour le même type, ×2 en super efficace. */
    @Test
    void followsTheOfficialFormula() {
        assertEquals(68, calculator.maxDamage(mon("normal", "", ""), EARTHQUAKE, mon("normal", "", "")), 0.01);
        assertEquals(102, calculator.maxDamage(mon("ground", "", ""), EARTHQUAKE, mon("normal", "", "")), 0.01);
        assertEquals(204, calculator.maxDamage(mon("ground", "", ""), EARTHQUAKE, mon("fire", "", "")), 0.01);
    }

    @Test
    void knowsImmunitiesItemsAndSpread() {
        assertEquals(0, calculator.maxDamage(mon("ground", "", ""), EARTHQUAKE, mon("flying", "", "")));
        assertEquals(0, calculator.maxDamage(mon("ground", "", ""), EARTHQUAKE, mon("fire", "levitate", "")));
        assertEquals(68 * 1.3, calculator.maxDamage(mon("normal", "", "lifeorb"), EARTHQUAKE, mon("normal", "", "")), 0.01);
        assertEquals(68 * 0.75, calculator.maxDamage(mon("normal", "", ""), new Attack("earthquake", "ground", true, 100, 1, true),
                mon("normal", "", "")), 0.01);
    }

    private static Combatant mon(String type, String ability, String item) {
        return new Combatant(50, 150, 100, 100, 100, Set.of(type), ability, item, 200, 200, false);
    }
}
