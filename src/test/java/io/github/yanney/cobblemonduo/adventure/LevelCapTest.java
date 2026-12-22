package io.github.yanney.cobblemonduo.adventure;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LevelCapTest {
    private static final List<Integer> CAPS = List.of(15, 22, 120);

    @Test
    void risesWithBadgesAndKeepsTheLastStep() {
        assertEquals(15, LevelCap.forBadges(CAPS, 0, false, 100));
        assertEquals(22, LevelCap.forBadges(CAPS, 1, false, 100));
        assertEquals(100, LevelCap.forBadges(CAPS, 2, false, 100), "jamais au-dessus du maximum de Cobblemon");
        assertEquals(22, LevelCap.forBadges(CAPS.subList(0, 2), 8, false, 100));
    }

    @Test
    void championHasNoCap() {
        assertEquals(100, LevelCap.forBadges(CAPS, 0, true, 100));
        assertEquals(100, LevelCap.forBadges(List.of(), 3, false, 100));
    }
}
