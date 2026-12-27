package net.aetherium.juegos.asterion.maze;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MazeRuntimeFeaturesTest {
    private final MazeGenerator generator = new MazeGenerator();

    @Test
    void shortcutsAreDeterministicAndNeverExceedSixteen() {
        var layout = generator.generate(30, 30, 20261227L);
        var first = MazeRuntimeFeatures.selectShortcuts(layout, 16, 77L);
        var second = MazeRuntimeFeatures.selectShortcuts(layout, 16, 77L);
        assertEquals(first, second);
        assertTrue(first.size() <= 16);
        assertTrue(MazeRuntimeFeatures.isExitReachable(layout, first));
    }

    @Test
    void hideoutsAreDeadEndsAndUseOnlyConfiguredElevations() {
        var layout = generator.generate(30, 30, 20261227L);
        var hideouts = MazeRuntimeFeatures.planHideouts(layout, 12, 12L);
        assertTrue(hideouts.size() <= 12);
        assertTrue(hideouts.stream().allMatch(h -> h.elevation() == 3 || h.elevation() == 5));
        assertTrue(hideouts.stream().allMatch(h -> !layout.isWall(h.x(), h.z())));
    }

    @Test
    void invalidFeatureLimitsAreRejected() {
        var layout = generator.generate(8, 8, 1L);
        assertThrows(IllegalArgumentException.class, () -> MazeRuntimeFeatures.selectShortcuts(layout, 17, 1L));
        assertThrows(IllegalArgumentException.class, () -> MazeRuntimeFeatures.planHideouts(layout, 33, 1L));
    }
}
