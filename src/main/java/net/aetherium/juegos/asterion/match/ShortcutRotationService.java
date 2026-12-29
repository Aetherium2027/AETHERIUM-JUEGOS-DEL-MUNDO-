package net.aetherium.juegos.asterion.match;

import net.aetherium.juegos.asterion.arena.ArenaDefinition;
import net.aetherium.juegos.asterion.maze.MazeGenerator;
import net.aetherium.juegos.asterion.maze.MazeRuntimeFeatures;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/**
 * Rotación segura de atajos físicos. Solo abre celdas de muro completas y nunca fuerza
 * chunks; antes de cerrar comprueba jugadores y bloques ajenos.
 */
public final class ShortcutRotationService {
    private final JavaPlugin plugin;
    private final Map<String, Rotation> rotations = new LinkedHashMap<>();

    public ShortcutRotationService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public StartResult start(ArenaDefinition arena, long seed) {
        if (arena == null || !arena.isComplete()) return new StartResult(false, 0, 0, "La arena no tiene límites completos.");
        String key = key(arena.id());
        if (rotations.containsKey(key)) return new StartResult(false, 0, 0, "Los atajos de esta arena ya están activos.");

        World world = Bukkit.getWorld(arena.worldName());
        if (world == null) return new StartResult(false, 0, 0, "El mundo de la arena no está cargado.");
        int cells = plugin.getConfig().getInt("asterion.generation.cells", 62);
        int tile = plugin.getConfig().getInt("asterion.generation.tile-size", 4);
        int wallHeight = plugin.getConfig().getInt("asterion.arena.wall-height", 30);
        int width = (cells * 2 + 1) * tile;
        int depth = (cells * 2 + 1) * tile;
        if (arena.maxX() - arena.minX() + 1 != width || arena.maxZ() - arena.minZ() + 1 != depth
                || arena.maxY() - arena.minY() < wallHeight + 1) {
            return new StartResult(false, 0, 0, "La selección no coincide con el tamaño y altura configurados para Asterion.");
        }

        MazeGenerator.MazeLayout layout = new MazeGenerator().generate(cells, cells, seed);
        int candidateLimit = Math.max(1, Math.min(16,
                plugin.getConfig().getInt("asterion.runtime.shortcuts.candidates", 16)));
        int openCount = Math.max(1, Math.min(candidateLimit,
                plugin.getConfig().getInt("asterion.runtime.shortcuts.open-at-once", 4)));
        int periodSeconds = Math.max(10, Math.min(600,
                plugin.getConfig().getInt("asterion.runtime.shortcuts.rotation-seconds", 60)));
        List<MazeRuntimeFeatures.Cell> candidates = MazeRuntimeFeatures.selectShortcuts(
                layout, candidateLimit, seed ^ 0x4153544552494F4EL);
        if (candidates.isEmpty() || !MazeRuntimeFeatures.isExitReachable(layout, candidates)) {
            return new StartResult(false, 0, candidates.size(), "No se encontraron atajos seguros.");
        }

        Rotation rotation = new Rotation(key, arena, world, candidates, tile, wallHeight,
                configuredWallMaterial(), openCount, periodSeconds * 20);
        int opened = rotation.openNextBatch();
        if (opened == 0) {
            return new StartResult(false, 0, candidates.size(),
                    "No hay atajos candidatos en chunks cargados con muros completos. Acércate al área y vuelve a intentarlo.");
        }
        rotations.put(key, rotation);
        rotation.runTaskTimer(plugin, 20L, 20L);
        return new StartResult(true, opened, candidates.size(),
                "Atajos físicos activos. Rotarán cada " + periodSeconds + " segundos; nunca se forzará la carga de chunks.");
    }

    public StopResult stop(String arenaId) {
        Rotation rotation = rotations.get(key(arenaId));
        if (rotation == null) return StopResult.NOT_ACTIVE;
        rotation.stopRequested = true;
        if (rotation.closeAllOpen()) {
            rotation.cancel();
            rotations.remove(key(arenaId));
            return StopResult.STOPPED;
        }
        return StopResult.WAITING_FOR_SAFE_CLOSE;
    }

    public void setFinalRage(String arenaId, boolean enabled) {
        Rotation rotation = rotations.get(key(arenaId));
        if (rotation == null) return;
        String path = enabled ? "asterion.runtime.shortcuts.final-rage-rotation-seconds"
                : "asterion.runtime.shortcuts.rotation-seconds";
        int seconds = Math.max(10, Math.min(600, plugin.getConfig().getInt(path, enabled ? 30 : 60)));
        rotation.periodTicks = seconds * 20;
        rotation.elapsed = 0;
    }

    public boolean isActive(String arenaId) {
        return rotations.containsKey(key(arenaId));
    }

    public String status(String arenaId) {
        Rotation rotation = rotations.get(key(arenaId));
        if (rotation == null) return "Atajos inactivos.";
        return "Atajos activos: " + rotation.openCells.size() + " abiertos de "
                + rotation.candidates.size() + " candidatos; rotación cada "
                + (rotation.periodTicks / 20) + " segundos.";
    }

    private Material configuredWallMaterial() {
        Material material = Material.matchMaterial(plugin.getConfig().getString(
                "asterion.generation.wall-material", "STONE_BRICKS"));
        if (material == null || !material.isBlock() || material.isAir()) {
            throw new IllegalStateException("El material de muro configurado no es válido.");
        }
        return material;
    }

    private static String key(String id) { return id.toLowerCase(Locale.ROOT); }

    public void shutdown() {
        for (Rotation rotation : new ArrayList<>(rotations.values())) {
            if (!rotation.closeAllOpen()) {
                plugin.getLogger().warning("Atajos de " + rotation.arena.id()
                        + " quedaron abiertos porque había jugadores o bloques ajenos en la puerta. Revisa la arena antes de reiniciar.");
            }
            rotation.cancel();
        }
        rotations.clear();
    }

    public enum StopResult { STOPPED, WAITING_FOR_SAFE_CLOSE, NOT_ACTIVE }
    public record StartResult(boolean started, int opened, int candidates, String message) { }

    private final class Rotation extends BukkitRunnable {
        private final String key;
        private final ArenaDefinition arena;
        private final World world;
        private final List<MazeRuntimeFeatures.Cell> candidates;
        private final int tile, wallHeight, openCount;
        private int periodTicks;
        private final Material wallMaterial;
        private final List<MazeRuntimeFeatures.Cell> openCells = new ArrayList<>();
        private final Set<Long> ticketedChunks = new HashSet<>();
        private int cursor;
        private int elapsed;
        private boolean stopRequested;

        private Rotation(String key, ArenaDefinition arena, World world,
                         List<MazeRuntimeFeatures.Cell> candidates, int tile, int wallHeight,
                         Material wallMaterial, int openCount, int periodTicks) {
            this.key = key;
            this.arena = arena;
            this.world = world;
            this.candidates = candidates;
            this.tile = tile;
            this.wallHeight = wallHeight;
            this.wallMaterial = wallMaterial;
            this.openCount = openCount;
            this.periodTicks = periodTicks;
        }

        private int openNextBatch() {
            int opened = 0;
            int examined = 0;
            while (opened < openCount && examined < candidates.size()) {
                MazeRuntimeFeatures.Cell cell = candidates.get(cursor);
                cursor = (cursor + 1) % candidates.size();
                examined++;
                if (!cellLoaded(cell) || !isCompleteWall(cell)) continue;
                if (openCell(cell)) {
                    openCells.add(cell);
                    retainChunkTickets(cell);
                    opened++;
                }
            }
            return opened;
        }

        @Override public void run() {
            if (stopRequested) {
                if (closeAllOpen()) {
                    cancel();
                    rotations.remove(key);
                }
                return;
            }
            elapsed += 20;
            if (elapsed < periodTicks) return;
            if (!closeAllOpen()) return;
            elapsed = 0;
            if (openNextBatch() == 0) elapsed = periodTicks - 20;
        }

        private boolean closeAllOpen() {
            boolean allClosed = true;
            Iterator<MazeRuntimeFeatures.Cell> iterator = openCells.iterator();
            while (iterator.hasNext()) {
                MazeRuntimeFeatures.Cell cell = iterator.next();
                if (closeCell(cell)) iterator.remove();
                else allClosed = false;
            }
            releaseUnusedChunkTickets();
            return allClosed;
        }

        private boolean openCell(MazeRuntimeFeatures.Cell cell) {
            if (!cellLoaded(cell) || !isCompleteWall(cell)) return false;
            retainChunkTickets(cell);
            int minX = arena.minX() + cell.x() * tile;
            int minZ = arena.minZ() + cell.z() * tile;
            for (int dx = 0; dx < tile; dx++) {
                for (int dz = 0; dz < tile; dz++) {
                    for (int dy = 0; dy < wallHeight; dy++) {
                        world.getBlockAt(minX + dx, arena.minY() + 2 + dy, minZ + dz)
                                .setType(Material.AIR, false);
                    }
                }
            }
            return true;
        }

        private boolean closeCell(MazeRuntimeFeatures.Cell cell) {
            if (!cellLoaded(cell) || playerInside(cell)) return false;
            int minX = arena.minX() + cell.x() * tile;
            int minZ = arena.minZ() + cell.z() * tile;
            for (int dx = 0; dx < tile; dx++) {
                for (int dz = 0; dz < tile; dz++) {
                    for (int dy = 0; dy < wallHeight; dy++) {
                        Material type = world.getBlockAt(minX + dx, arena.minY() + 2 + dy, minZ + dz).getType();
                        if (!type.isAir() && type != wallMaterial) return false;
                    }
                }
            }
            for (int dx = 0; dx < tile; dx++) {
                for (int dz = 0; dz < tile; dz++) {
                    for (int dy = 0; dy < wallHeight; dy++) {
                        Block block = world.getBlockAt(minX + dx, arena.minY() + 2 + dy, minZ + dz);
                        if (block.getType().isAir()) block.setType(wallMaterial, false);
                    }
                }
            }
            return true;
        }

        private boolean isCompleteWall(MazeRuntimeFeatures.Cell cell) {
            if (!cellLoaded(cell)) return false;
            int minX = arena.minX() + cell.x() * tile;
            int minZ = arena.minZ() + cell.z() * tile;
            for (int dx = 0; dx < tile; dx++) {
                for (int dz = 0; dz < tile; dz++) {
                    for (int dy = 0; dy < wallHeight; dy++) {
                        if (world.getBlockAt(minX + dx, arena.minY() + 2 + dy, minZ + dz).getType() != wallMaterial) return false;
                    }
                }
            }
            return true;
        }

        private boolean cellLoaded(MazeRuntimeFeatures.Cell cell) {
            int minX = arena.minX() + cell.x() * tile;
            int minZ = arena.minZ() + cell.z() * tile;
            int maxX = minX + tile - 1, maxZ = minZ + tile - 1;
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                    if (!world.isChunkLoaded(cx, cz)) return false;
                }
            }
            return true;
        }

        private boolean playerInside(MazeRuntimeFeatures.Cell cell) {
            int minX = arena.minX() + cell.x() * tile;
            int minZ = arena.minZ() + cell.z() * tile;
            int maxX = minX + tile - 1, maxZ = minZ + tile - 1;
            int minY = arena.minY() + 2, maxY = minY + wallHeight - 1;
            for (Player player : world.getPlayers()) {
                if (player.getLocation().getBlockX() >= minX && player.getLocation().getBlockX() <= maxX
                        && player.getLocation().getBlockZ() >= minZ && player.getLocation().getBlockZ() <= maxZ
                        && player.getLocation().getBlockY() >= minY && player.getLocation().getBlockY() <= maxY) return true;
            }
            return false;
        }

        private void retainChunkTickets(MazeRuntimeFeatures.Cell cell) {
            int minX = arena.minX() + cell.x() * tile;
            int minZ = arena.minZ() + cell.z() * tile;
            int maxX = minX + tile - 1, maxZ = minZ + tile - 1;
            for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                    long packed = ((long) cx << 32) | (cz & 0xffffffffL);
                    if (ticketedChunks.add(packed)) world.addPluginChunkTicket(cx, cz, plugin);
                }
            }
        }

        private void releaseUnusedChunkTickets() {
            Iterator<Long> iterator = ticketedChunks.iterator();
            while (iterator.hasNext()) {
                long packed = iterator.next();
                int cx = (int) (packed >> 32);
                int cz = (int) packed;
                boolean stillNeeded = false;
                for (MazeRuntimeFeatures.Cell cell : openCells) {
                    int minX = arena.minX() + cell.x() * tile;
                    int minZ = arena.minZ() + cell.z() * tile;
                    int maxX = minX + tile - 1, maxZ = minZ + tile - 1;
                    if ((minX >> 4) <= cx && (maxX >> 4) >= cx
                            && (minZ >> 4) <= cz && (maxZ >> 4) >= cz) {
                        stillNeeded = true;
                        break;
                    }
                }
                if (!stillNeeded) {
                    world.removePluginChunkTicket(cx, cz, plugin);
                    iterator.remove();
                }
            }
        }
    }
}
