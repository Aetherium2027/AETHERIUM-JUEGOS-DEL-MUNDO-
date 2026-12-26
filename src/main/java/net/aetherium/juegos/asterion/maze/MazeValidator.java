package net.aetherium.juegos.asterion.maze;

import java.util.ArrayDeque;

/** Validaciones puras, ejecutables antes de programar cualquier cambio de bloques. */
public final class MazeValidator {
    public boolean isFullyConnected(MazeGenerator.MazeLayout layout) {
        int[][] grid = layout.copyGrid();
        int height = grid.length;
        int width = grid[0].length;
        boolean[][] visited = new boolean[height][width];
        ArrayDeque<int[]> queue = new ArrayDeque<>();

        int startX = 1;
        int startZ = 1;
        if (grid[startZ][startX] != 0) return false;
        queue.add(new int[]{startX, startZ});
        visited[startZ][startX] = true;
        int reached = 0;

        int[][] directions = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        while (!queue.isEmpty()) {
            int[] current = queue.removeFirst();
            reached++;
            for (int[] direction : directions) {
                int nx = current[0] + direction[0];
                int nz = current[1] + direction[1];
                if (nx < 0 || nz < 0 || nx >= width || nz >= height) continue;
                if (!visited[nz][nx] && grid[nz][nx] == 0) {
                    visited[nz][nx] = true;
                    queue.addLast(new int[]{nx, nz});
                }
            }
        }

        int passages = 0;
        for (int[] row : grid) for (int value : row) if (value == 0) passages++;
        return reached == passages;
    }
}
