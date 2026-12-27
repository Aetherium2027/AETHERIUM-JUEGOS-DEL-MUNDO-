package net.aetherium.juegos.asterion.maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

/** Funciones deterministas de runtime que nunca modifican el plano base del laberinto. */
public final class MazeRuntimeFeatures {
    private MazeRuntimeFeatures() { }

    /**
     * Selecciona muros interiores que conectan dos pasillos opuestos. Abrirlos solo añade
     * conectividad; al rotar, el plano base vuelve a cerrarlos sin riesgo de cortar la salida.
     */
    public static List<Cell> selectShortcuts(MazeGenerator.MazeLayout layout, int maximum, long seed) {
        if (maximum < 0 || maximum > 16) throw new IllegalArgumentException("Los atajos deben estar entre 0 y 16.");
        List<Cell> candidates = new ArrayList<>();
        for (int z = 1; z < layout.depth() - 1; z++) {
            for (int x = 1; x < layout.width() - 1; x++) {
                if (!layout.isWall(x, z)) continue;
                boolean horizontal = !layout.isWall(x - 1, z) && !layout.isWall(x + 1, z);
                boolean vertical = !layout.isWall(x, z - 1) && !layout.isWall(x, z + 1);
                if (horizontal || vertical) candidates.add(new Cell(x, z));
            }
        }
        Collections.shuffle(candidates, new java.util.Random(seed));
        return List.copyOf(candidates.subList(0, Math.min(maximum, candidates.size())));
    }

    /** Encuentra callejones sin salida como posibles refugios; alterna alturas de referencia 3 y 5. */
    public static List<HideoutSpot> planHideouts(MazeGenerator.MazeLayout layout, int maximum, long seed) {
        if (maximum < 0 || maximum > 32) throw new IllegalArgumentException("La cantidad de refugios debe estar entre 0 y 32.");
        List<HideoutSpot> candidates = new ArrayList<>();
        int centerX = layout.width() / 2, centerZ = layout.depth() / 2;
        for (int z = 1; z < layout.depth() - 1; z++) {
            for (int x = 1; x < layout.width() - 1; x++) {
                if (layout.isWall(x, z) || (Math.abs(x - centerX) <= 4 && Math.abs(z - centerZ) <= 4)) continue;
                int exits = 0;
                if (!layout.isWall(x, z - 1)) exits++;
                if (!layout.isWall(x + 1, z)) exits++;
                if (!layout.isWall(x, z + 1)) exits++;
                if (!layout.isWall(x - 1, z)) exits++;
                if (exits == 1) candidates.add(new HideoutSpot(x, z, 3, 3));
            }
        }
        Collections.shuffle(candidates, new java.util.Random(seed));
        List<HideoutSpot> selected = new ArrayList<>();
        for (int i = 0; i < Math.min(maximum, candidates.size()); i++) {
            HideoutSpot spot = candidates.get(i);
            selected.add(new HideoutSpot(spot.x(), spot.z(), (i % 2 == 0 ? 3 : 5), spot.clearanceHeight()));
        }
        return List.copyOf(selected);
    }

    public static boolean isExitReachable(MazeGenerator.MazeLayout layout, List<Cell> shortcuts) {
        boolean[][] visited = new boolean[layout.depth()][layout.width()];
        ArrayDeque<Cell> queue = new ArrayDeque<>();
        Cell start = new Cell(1, 0);
        Cell goal = new Cell(layout.width() - 2, layout.depth() - 1);
        queue.add(start);
        visited[start.z()][start.x()] = true;
        while (!queue.isEmpty()) {
            Cell current = queue.removeFirst();
            if (current.equals(goal)) return true;
            for (int[] direction : new int[][]{{0,-1},{1,0},{0,1},{-1,0}}) {
                int x = current.x() + direction[0], z = current.z() + direction[1];
                if (x < 0 || z < 0 || x >= layout.width() || z >= layout.depth() || visited[z][x]) continue;
                if (layout.isWall(x, z) && !shortcuts.contains(new Cell(x, z))) continue;
                visited[z][x] = true;
                queue.addLast(new Cell(x, z));
            }
        }
        return false;
    }

    public record Cell(int x, int z) { }
    public record HideoutSpot(int x, int z, int elevation, int clearanceHeight) { }
}
