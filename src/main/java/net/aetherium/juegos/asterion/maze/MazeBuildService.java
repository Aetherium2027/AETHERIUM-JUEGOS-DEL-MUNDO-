package net.aetherium.juegos.asterion.maze;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Constructor incremental, reanudable y seguro frente a bloques ya existentes. */
public final class MazeBuildService {
    private static final int CHECKPOINT_EVERY = 2048;
    private final JavaPlugin plugin;
    private final File journalFolder;
    private final Map<UUID, BuildTask> active = new HashMap<>();

    public MazeBuildService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.journalFolder = new File(plugin.getDataFolder(), "build-journals");
        if (!journalFolder.exists() && !journalFolder.mkdirs()) {
            plugin.getLogger().severe("No se pudo crear la carpeta de diarios de construcción.");
        }
    }

    public synchronized boolean isBuilding(UUID id) { return active.containsKey(id); }
    public synchronized boolean hasPending(String arenaId) { return journalFile(arenaId).isFile(); }

    public synchronized PendingBuild pending(String arenaId) {
        File file = journalFile(arenaId);
        if (!file.isFile()) return null;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        try {
            if (yaml.getInt("format-version", 0) != 3) throw new IllegalStateException("Versión de diario no compatible.");
            MazeBuildPlan.Materials materials = new MazeBuildPlan.Materials(
                    requiredMaterial(yaml.getString("materials.floor")),
                    requiredMaterial(yaml.getString("materials.wall")),
                    requiredMaterial(yaml.getString("materials.gate")),
                    requiredMaterial(yaml.getString("materials.sanctuary")),
                    requiredMaterial(yaml.getString("materials.decoration")));
            String storedArenaId = yaml.getString("arena-id");
            String worldName = yaml.getString("world-name");
            if (storedArenaId == null || !storedArenaId.equalsIgnoreCase(arenaId)
                    || worldName == null || worldName.isBlank()) {
                throw new IllegalStateException("Identidad de arena o mundo ausente en el diario.");
            }
            int cells = yaml.getInt("cells");
            int tileSize = yaml.getInt("tile-size");
            int wallHeight = yaml.getInt("wall-height");
            if (cells < 2 || cells > 250 || tileSize < 1 || tileSize > 8
                    || wallHeight < 3 || wallHeight > 64) {
                throw new IllegalStateException("Parámetros fuera de rango en el diario.");
            }
            return new PendingBuild(storedArenaId,
                    UUID.fromString(yaml.getString("world-uuid")), worldName,
                    yaml.getInt("base-y"), yaml.getInt("min-x"), yaml.getInt("min-z"),
                    yaml.getLong("seed"), cells, tileSize,
                    wallHeight, materials, yaml.getInt("prism-index"),
                    yaml.getInt("local-x"), yaml.getInt("local-z"), yaml.getInt("y-offset"),
                    yaml.getLong("placed"), yaml.getLong("skipped"));
        } catch (RuntimeException ex) {
            throw new IllegalStateException("El diario de '" + arenaId + "' está dañado o incompleto. No se reanudará.", ex);
        }
    }

    public synchronized void start(UUID owner, String arenaId, World world, int baseY,
                                   int minX, int minZ, long seed, int cells, MazeBuildPlan plan,
                                   int blocksPerTick, Runnable onComplete, Consumer<String> onProgress) {
        if (active.containsKey(owner)) throw new IllegalStateException("Ya hay una construcción activa para este administrador.");
        if (hasPending(arenaId)) throw new IllegalStateException("Esta arena tiene una construcción pendiente. Usa /asterion arena reanudar " + arenaId + ".");
        validateBudget(blocksPerTick);
        BuildTask task = new BuildTask(owner, arenaId, world, baseY, minX, minZ, seed, cells,
                plan, blocksPerTick, 0, 0, 0, 0, 0, 0, onComplete, onProgress);
        task.persist();
        if (task.persistenceFailed) throw new IllegalStateException("No se pudo crear el diario; construcción cancelada.");
        active.put(owner, task);
        task.runTaskTimer(plugin, 1L, 1L);
    }

    public synchronized void resume(UUID owner, PendingBuild pending, World world, MazeBuildPlan plan,
                                    int blocksPerTick, Runnable onComplete, Consumer<String> onProgress) {
        if (active.containsKey(owner)) throw new IllegalStateException("Ya hay una construcción activa para este administrador.");
        validateBudget(blocksPerTick);
        if (pending.prismIndex() < 0 || pending.prismIndex() > plan.prisms().size()
                || pending.placed() < 0 || pending.skipped() < 0) {
            throw new IllegalStateException("El cursor del diario está fuera de rango. No se reanudará.");
        }
        if (pending.prismIndex() < plan.prisms().size()) {
            MazeBuildPlan.BlockPrism prism = plan.prisms().get(pending.prismIndex());
            if (pending.localX() < 0 || pending.localX() >= prism.sizeX()
                    || pending.localZ() < 0 || pending.localZ() >= prism.sizeZ()
                    || pending.yOffset() < 0 || pending.yOffset() >= prism.sizeY()) {
                throw new IllegalStateException("El cursor del diario está fuera de rango. No se reanudará.");
            }
        }
        if (!world.getUID().equals(pending.worldUuid())) throw new IllegalArgumentException("El mundo no coincide con el diario.");
        BuildTask task = new BuildTask(owner, pending.arenaId(), world, pending.baseY(),
                pending.minX(), pending.minZ(), pending.seed(), pending.cells(), plan,
                blocksPerTick, pending.prismIndex(), pending.localX(), pending.localZ(),
                pending.yOffset(), pending.placed(), pending.skipped(), onComplete, onProgress);
        active.put(owner, task);
        task.persist();
        if (task.persistenceFailed) throw new IllegalStateException("No se pudo actualizar el diario; reanudación cancelada.");
        task.runTaskTimer(plugin, 1L, 1L);
    }

    public synchronized void cancelAll() {
        for (BuildTask task : new ArrayList<>(active.values())) task.cancel();
        active.clear();
    }

    private static Material requiredMaterial(String name) {
        Material material = Material.matchMaterial(name == null ? "" : name);
        if (material == null || !material.isBlock() || material.isAir()) {
            throw new IllegalStateException("Material inválido en el diario: " + name);
        }
        return material;
    }

    private static void validateBudget(int blocksPerTick) {
        if (blocksPerTick < 1 || blocksPerTick > 10000) throw new IllegalArgumentException("Límite por tick inválido.");
    }

    private File journalFile(String arenaId) {
        if (arenaId == null || !arenaId.matches("[a-zA-Z0-9_-]{2,32}")) {
            throw new IllegalArgumentException("ID de arena inválido para el diario.");
        }
        return new File(journalFolder, arenaId.toLowerCase(java.util.Locale.ROOT) + ".yml");
    }

    public record PendingBuild(String arenaId, UUID worldUuid, String worldName, int baseY,
                               int minX, int minZ, long seed, int cells, int tileSize,
                               int wallHeight, MazeBuildPlan.Materials materials, int prismIndex,
                               int localX, int localZ, int yOffset, long placed, long skipped) { }

    private final class BuildTask extends BukkitRunnable {
        private final UUID owner;
        private final String arenaId;
        private final World world;
        private final int baseY, minX, minZ, cells, budget;
        private final long seed;
        private final MazeBuildPlan plan;
        private final Runnable onComplete;
        private final Consumer<String> onProgress;
        private int prismIndex, localX, localZ, yOffset, sinceCheckpoint;
        private long placed, skipped, lastNotice;
        private boolean persistenceFailed;

        private BuildTask(UUID owner, String arenaId, World world, int baseY, int minX, int minZ,
                          long seed, int cells, MazeBuildPlan plan, int budget,
                          int prismIndex, int localX, int localZ, int yOffset, long placed, long skipped,
                          Runnable onComplete, Consumer<String> onProgress) {
            this.owner = owner; this.arenaId = arenaId; this.world = world; this.baseY = baseY;
            this.minX = minX; this.minZ = minZ; this.seed = seed; this.cells = cells;
            this.plan = plan; this.budget = budget; this.prismIndex = prismIndex;
            this.localX = localX; this.localZ = localZ; this.yOffset = yOffset;
            this.placed = placed; this.skipped = skipped;
            this.onComplete = onComplete; this.onProgress = onProgress;
        }

        @Override public void run() {
            int processed = 0;
            while (prismIndex < plan.prisms().size() && processed < budget) {
                MazeBuildPlan.BlockPrism prism = plan.prisms().get(prismIndex);
                int x = prism.minX() + localX;
                int z = prism.minZ() + localZ;
                int y = prism.minY() + yOffset;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    if (sinceCheckpoint > 0) persist();
                    if (System.currentTimeMillis() - lastNotice > 5000L) {
                        lastNotice = System.currentTimeMillis();
                        onProgress.accept("Construcción pausada: carga los chunks del área. Diario guardado; no se forzará su carga.");
                    }
                    return;
                }
                Block block = world.getBlockAt(x, y, z);
                if (block.getType().isAir()) {
                    block.setType(prism.material(), false);
                    placed++;
                } else skipped++;
                processed++;
                sinceCheckpoint++;
                advance(prism);
                if (sinceCheckpoint >= CHECKPOINT_EVERY) persist();
                if (persistenceFailed) return;
            }
            if (prismIndex >= plan.prisms().size()) {
                persist();
                if (persistenceFailed) return;
                synchronized (MazeBuildService.this) { active.remove(owner); }
                super.cancel();
                if (!journalFile(arenaId).delete()) plugin.getLogger().warning("No se pudo eliminar el diario completado de " + arenaId);
                onProgress.accept("Asterion terminado. Colocados: " + placed + "; bloques existentes protegidos: " + skipped + ".");
                onComplete.run();
                return;
            }
            if (System.currentTimeMillis() - lastNotice > 5000L) {
                lastNotice = System.currentTimeMillis();
                onProgress.accept("Construcción: " + placed + " colocados; " + skipped + " bloques existentes protegidos.");
            }
        }

        private void advance(MazeBuildPlan.BlockPrism prism) {
            if (++yOffset >= prism.sizeY()) {
                yOffset = 0;
                if (++localX >= prism.sizeX()) {
                    localX = 0;
                    if (++localZ >= prism.sizeZ()) {
                        localZ = 0;
                        prismIndex++;
                    }
                }
            }
        }

        private void persist() {
            if (persistenceFailed) return;
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("format-version", 3);
            yaml.set("arena-id", arenaId);
            yaml.set("world-uuid", world.getUID().toString());
            yaml.set("world-name", world.getName());
            yaml.set("base-y", baseY);
            yaml.set("min-x", minX);
            yaml.set("min-z", minZ);
            yaml.set("seed", seed);
            yaml.set("cells", cells);
            yaml.set("tile-size", plan.tileSize());
            yaml.set("wall-height", plan.wallHeight());
            yaml.set("materials.floor", plan.materials().floor().name());
            yaml.set("materials.wall", plan.materials().wall().name());
            yaml.set("materials.gate", plan.materials().gate().name());
            yaml.set("materials.sanctuary", plan.materials().sanctuary().name());
            yaml.set("materials.decoration", plan.materials().decoration().name());
            yaml.set("prism-index", prismIndex);
            yaml.set("local-x", localX);
            yaml.set("local-z", localZ);
            yaml.set("y-offset", yOffset);
            yaml.set("placed", placed);
            yaml.set("skipped", skipped);
            File target = journalFile(arenaId);
            File temporary = new File(journalFolder, target.getName() + ".tmp");
            try {
                yaml.save(temporary);
                try {
                    java.nio.file.Files.move(temporary.toPath(), target.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                            java.nio.file.StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                    java.nio.file.Files.move(temporary.toPath(), target.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                sinceCheckpoint = 0;
            } catch (IOException ex) {
                plugin.getLogger().severe("No se pudo guardar el diario de " + arenaId + ": " + ex.getMessage());
                persistenceFailed = true;
                super.cancel();
                synchronized (MazeBuildService.this) { active.remove(owner); }
            }
        }

        @Override public synchronized void cancel() {
            persist();
            super.cancel();
            synchronized (MazeBuildService.this) { active.remove(owner); }
        }
    }
}
