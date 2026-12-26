package net.aetherium.juegos.asterion.maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Generador lógico determinista de un laberinto perfecto mediante DFS iterativo.
 * Devuelve una matriz donde 1 representa muro y 0 representa paso.
 * No toca el mundo Bukkit: la colocación física se realizará en un servicio por lotes.
 */
public final class MazeGenerator {
    private static final int[][] DIRECTIONS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    public MazeLayout generate(int cellsWide, int cellsDeep, long seed) {
        if (cellsWide < 2 || cellsDeep < 2 || cellsWide > 250 || cellsDeep > 250) {
            throw new IllegalArgumentException("Las dimensiones deben estar entre 2 y 250 celdas.");
        }

        int width = cellsWide * 2 + 1;
        int depth = cellsDeep * 2 + 1;
        int[][] grid = new int[depth][width];
        for (int z = 0; z < depth; z++) {
            java.util.Arrays.fill(grid[z], 1);
        }

        boolean[][] visited = new boolean[cellsDeep][cellsWide];
        SplittableRandom random = new SplittableRandom(seed);
        ArrayDeque<Cell> stack = new ArrayDeque<>();
        stack.push(new Cell(0, 0));
        visited[0][0] = true;
        grid[1][1] = 0;

        while (!stack.isEmpty()) {
            Cell current = stack.peek();
            List<Integer> candidates = new ArrayList<>(4);
            for (int direction = 0; direction < DIRECTIONS.length; direction++) {
                int nx = current.x + DIRECTIONS[direction][0];
                int nz = current.z + DIRECTIONS[direction][1];
                if (nx >= 0 && nz >= 0 && nx < cellsWide && nz < cellsDeep && !visited[nz][nx]) {
                    candidates.add(direction);
                }
            }

            if (candidates.isEmpty()) {
                stack.pop();
                continue;
            }

            int direction = candidates.get(random.nextInt(candidates.size()));
            int nx = current.x + DIRECTIONS[direction][0];
            int nz = current.z + DIRECTIONS[direction][1];
            int gridX = current.x * 2 + 1;
            int gridZ = current.z * 2 + 1;
            grid[gridZ + DIRECTIONS[direction][1]][gridX + DIRECTIONS[direction][0]] = 0;
            grid[nz * 2 + 1][nx * 2 + 1] = 0;
            visited[nz][nx] = true;
            stack.push(new Cell(nx, nz));
        }

        // Accesos exteriores: entrada norte y salida sur.
        grid[0][1] = 0;
        grid[depth - 1][width - 2] = 0;

        // Santuario central abierto de 9x9 celdas lógicas (36x36 bloques con tile-size 4).
        int centerX = width / 2;
        int centerZ = depth / 2;
        for (int z = centerZ - 4; z <= centerZ + 4; z++) {
            for (int x = centerX - 4; x <= centerX + 4; x++) {
                grid[z][x] = 0;
            }
        }

        return new MazeLayout(grid, cellsWide, cellsDeep, seed);
    }

    private record Cell(int x, int z) { }

    public static final class MazeLayout {
        private final int[][] grid;
        private final int cellsWide;
        private final int cellsDeep;
        private final long seed;

        private MazeLayout(int[][] grid, int cellsWide, int cellsDeep, long seed) {
            this.grid = grid;
            this.cellsWide = cellsWide;
            this.cellsDeep = cellsDeep;
            this.seed = seed;
        }

        public int width() { return grid[0].length; }
        public int depth() { return grid.length; }
        public int cellsWide() { return cellsWide; }
        public int cellsDeep() { return cellsDeep; }
        public long seed() { return seed; }
        public boolean isWall(int x, int z) { return grid[z][x] == 1; }

        public int[][] copyGrid() {
            int[][] copy = new int[grid.length][];
            for (int i = 0; i < grid.length; i++) copy[i] = grid[i].clone();
            return copy;
        }
    }
}
