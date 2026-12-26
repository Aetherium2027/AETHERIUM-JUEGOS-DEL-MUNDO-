package net.aetherium.juegos.asterion.maze;

import net.aetherium.juegos.asterion.arena.ArenaDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * Plan compacto: cada entrada representa una celda lógica de muro expandida
 * a un prisma. No consulta ni modifica el mundo.
 */
public final class MazeBuildPlan {
    private final List<WallPrism> walls;
    private final int wallHeight;
    private final int tileSize;
    private final long blockCount;

    private MazeBuildPlan(List<WallPrism> walls, int wallHeight, int tileSize, long blockCount) {
        this.walls = List.copyOf(walls);
        this.wallHeight = wallHeight;
        this.tileSize = tileSize;
        this.blockCount = blockCount;
    }

    public static MazeBuildPlan create(ArenaDefinition arena, MazeGenerator.MazeLayout layout,
                                       int wallHeight, int tileSize) {
        if (!arena.isComplete()) throw new IllegalArgumentException("La arena no tiene dos esquinas.");
        if (wallHeight < 3 || wallHeight > 64) throw new IllegalArgumentException("Altura de muro fuera de rango (3-64).");
        if (tileSize < 1 || tileSize > 8) throw new IllegalArgumentException("Tamaño de celda fuera de rango (1-8).");
        int requiredWidth = layout.width() * tileSize;
        int requiredDepth = layout.depth() * tileSize;
        int arenaWidth = arena.maxX() - arena.minX() + 1;
        int arenaDepth = arena.maxZ() - arena.minZ() + 1;
        if (arenaWidth != requiredWidth || arenaDepth != requiredDepth) {
            throw new IllegalArgumentException("La base debe medir exactamente " + requiredWidth + "x" + requiredDepth
                    + " bloques para este laberinto.");
        }
        if (arena.maxY() - arena.minY() < wallHeight) {
            throw new IllegalArgumentException("La selección necesita al menos " + (wallHeight + 1)
                    + " bloques de altura incluyendo el suelo.");
        }

        List<WallPrism> walls = new ArrayList<>();
        long blocks = 0;
        for (int gz = 0; gz < layout.depth(); gz++) {
            for (int gx = 0; gx < layout.width(); gx++) {
                if (!layout.isWall(gx, gz)) continue;
                int minX = arena.minX() + gx * tileSize;
                int minZ = arena.minZ() + gz * tileSize;
                walls.add(new WallPrism(minX, minZ, tileSize));
                blocks += (long) tileSize * tileSize * wallHeight;
            }
        }
        return new MazeBuildPlan(walls, wallHeight, tileSize, blocks);
    }

    public List<WallPrism> walls() { return walls; }
    public int wallHeight() { return wallHeight; }
    public int tileSize() { return tileSize; }
    public long blockCount() { return blockCount; }

    public record WallPrism(int minX, int minZ, int size) { }
}
