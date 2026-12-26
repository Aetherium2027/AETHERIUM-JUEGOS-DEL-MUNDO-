package net.aetherium.juegos.asterion.arena;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArenaDefinitionTest {
    @Test
    void incompleteArenaDoesNotExposeBounds() {
        ArenaDefinition arena = new ArenaDefinition("test");
        assertFalse(arena.isComplete());
        assertThrows(IllegalStateException.class, arena::volume);
    }

    @Test
    void loadedCornersProduceInclusiveBoundsAndVolume() {
        ArenaDefinition arena = new ArenaDefinition("test");
        arena.load("world", new Integer[]{10, 20, 30}, new Integer[]{14, 22, 36});

        assertTrue(arena.isComplete());
        assertEquals(10, arena.minX());
        assertEquals(14, arena.maxX());
        assertEquals(20, arena.minY());
        assertEquals(22, arena.maxY());
        assertEquals(30, arena.minZ());
        assertEquals(36, arena.maxZ());
        assertEquals(5L * 3L * 7L, arena.volume());
    }

    @Test
    void reversedCornersAreNormalized() {
        ArenaDefinition arena = new ArenaDefinition("test");
        arena.load("world", new Integer[]{14, 22, 36}, new Integer[]{10, 20, 30});

        assertEquals(10, arena.minX());
        assertEquals(20, arena.minY());
        assertEquals(30, arena.minZ());
        assertEquals(105L, arena.volume());
    }

    @Test
    void incompletePersistedCornerRemainsIncomplete() {
        ArenaDefinition arena = new ArenaDefinition("test");
        arena.load("world", new Integer[]{1, null, 3}, new Integer[]{4, 5, 6});

        assertFalse(arena.isComplete());
        assertThrows(IllegalStateException.class, arena::volume);
    }
}
