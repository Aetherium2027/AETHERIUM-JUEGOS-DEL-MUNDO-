package net.aetherium.juegos.asterion.maze;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MazeGeneratorTest {
    private final MazeGenerator generator = new MazeGenerator();
    private final MazeValidator validator = new MazeValidator();

    @Test
    void generatedMazeIsFullyConnected() {
        MazeGenerator.MazeLayout layout = generator.generate(62, 62, 20261226L);
        assertTrue(validator.isFullyConnected(layout));
        assertEquals(125, layout.width());
        assertEquals(125, layout.depth());
    }

    @Test
    void sameSeedProducesSameLayout() {
        int[][] first = generator.generate(12, 9, 77L).copyGrid();
        int[][] second = generator.generate(12, 9, 77L).copyGrid();
        assertArrayEquals(first, second);
    }

    @Test
    void differentSeedsCanProduceDifferentLayouts() {
        int[][] first = generator.generate(12, 9, 77L).copyGrid();
        int[][] second = generator.generate(12, 9, 78L).copyGrid();
        assertFalse(java.util.Arrays.deepEquals(first, second));
    }


    @Test
    void generatedLayoutHasEntranceExitAndOpenCentralSanctuary() {
        MazeGenerator.MazeLayout layout = generator.generate(62, 62, 20261226L);
        assertFalse(layout.isWall(1, 0), "La entrada norte debe quedar abierta.");
        assertFalse(layout.isWall(layout.width() - 2, layout.depth() - 1),
                "La salida sur debe quedar abierta.");
        int centerX = layout.width() / 2;
        int centerZ = layout.depth() / 2;
        for (int z = centerZ - 4; z <= centerZ + 4; z++) {
            for (int x = centerX - 4; x <= centerX + 4; x++) {
                assertFalse(layout.isWall(x, z), "El santuario central debe estar despejado.");
            }
        }
        assertTrue(validator.isFullyConnected(layout));
    }

    @Test
    void rejectsUnsafeDimensions() {
        assertThrows(IllegalArgumentException.class, () -> generator.generate(1, 10, 1L));
        assertThrows(IllegalArgumentException.class, () -> generator.generate(251, 10, 1L));
    }
}
