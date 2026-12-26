package net.aetherium.juegos.asterion.maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Generador lógico determinista DFS con accesos exteriores y santuario central conectado.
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
        connectSanctuaryToMaze(grid, centerX, centerZ, centerX - 4, centerZ - 4,
                centerX + 4, centerZ + 4);

        return new MazeLayout(grid, cellsWide, cellsDeep, seed);
    }


    /** Abre el camino más corto desde el santuario hasta un pasillo exterior existente. */
    private static void connectSanctuaryToMaze(int[][] grid, int startX, int startZ,
                                                int minX, int minZ, int maxX, int maxZ) {
        int height = grid.length;
        int width = grid[0].length;
        int[][] parentX = new int[height][width];
        int[][] parentZ = new int[height][width];
        for (int z = 0; z < height; z++) {
            java.util.Arrays.fill(parentX[z], -2);
            java.util.Arrays.fill(parentZ[z], -2);
        }
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startZ});
        parentX[startZ][startX] = -1;
        int[][] directions = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        int targetX = -1, targetZ = -1;
        while (!queue.isEmpty()) {
            int[] current = queue.removeFirst();
            int x = current[0], z = current[1];
            if ((x < minX || x > maxX || z < minZ || z > maxZ) && grid[z][x] == 0) {
                targetX = x; targetZ = z; break;
            }
            for (int[] direction : directions) {
                int nx = x + direction[0], nz = z + direction[1];
                if (nx < 0 || nz < 0 || nx >= width || nz >= height || parentX[nz][nx] != -2) continue;
                parentX[nz][nx] = x;
                parentZ[nz][nx] = z;
                queue.addLast(new int[]{nx, nz});
            }
        }
        if (targetX < 0) throw new IllegalStateException("No se pudo conectar el santuario con el laberinto.");
        int x = targetX, z = targetZ;
        while (x >= 0 && z >= 0) {
            grid[z][x] = 0;
            int previousX = parentX[z][x];
            int previousZ = parentZ[z][x];
            if (previousX < 0 || previousZ < 0) break;
            x = previousX; z = previousZ;
        }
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
