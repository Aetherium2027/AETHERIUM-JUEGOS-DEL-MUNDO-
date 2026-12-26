package net.aetherium.juegos.asterion.maze;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Colocación incremental en el hilo principal. Nunca reemplaza bloques existentes:
 * solo ocupa aire. Si el chunk aún no está cargado, espera sin forzarlo.
 */
public final class MazeBuildService {
    private final JavaPlugin plugin;
    private final Map<UUID, BuildTask> active = new HashMap<>();

    public MazeBuildService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public synchronized boolean isBuilding(UUID id) {
        return active.containsKey(id);
    }

    public synchronized void start(UUID owner, World world, int baseX, int baseY, int baseZ,
                                   MazeBuildPlan plan, Material wallMaterial, int blocksPerTick,
                                   Runnable onComplete, java.util.function.Consumer<String> onProgress) {
        if (active.containsKey(owner)) throw new IllegalStateException("Ya hay una construcción activa para esta arena.");
        if (blocksPerTick < 1 || blocksPerTick > 10000) throw new IllegalArgumentException("Límite por tick inválido.");
        BuildTask task = new BuildTask(owner, world, baseX, baseY, baseZ, plan, wallMaterial,
                blocksPerTick, onComplete, onProgress);
        active.put(owner, task);
        task.runTaskTimer(plugin, 1L, 1L);
    }

    public synchronized void cancelAll() {
        for (BuildTask task : active.values()) task.cancel();
        active.clear();
    }

    private final class BuildTask extends BukkitRunnable {
        private final UUID owner;
        private final World world;
        private final int baseX, baseY, baseZ, budget;
        private final MazeBuildPlan plan;
        private final Material material;
        private final Runnable onComplete;
        private final java.util.function.Consumer<String> onProgress;
        private int prismIndex, localX, localZ, yOffset;
        private long placed, skipped;
        private long lastNotice;

        private BuildTask(UUID owner, World world, int baseX, int baseY, int baseZ,
                          MazeBuildPlan plan, Material material, int budget,
                          Runnable onComplete, java.util.function.Consumer<String> onProgress) {
            this.owner = owner; this.world = world; this.baseX = baseX; this.baseY = baseY; this.baseZ = baseZ;
            this.plan = plan; this.material = material; this.budget = budget;
            this.onComplete = onComplete; this.onProgress = onProgress;
        }

        @Override
        public void run() {
            int processed = 0;
            while (prismIndex < plan.walls().size() && processed < budget) {
                MazeBuildPlan.WallPrism prism = plan.walls().get(prismIndex);
                int x = baseX + prism.minX() - baseX + localX;
                int z = baseZ + prism.minZ() - baseZ + localZ;
                int y = baseY + 1 + yOffset;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    if (placed == 0) {
                        // Espera sin cargar chunks de forma forzada.
                        return;
                    }
                    onProgress.accept("Construcción pausada: hay chunks sin cargar. No se forzará su carga.");
                    return;
                }
                Block block = world.getBlockAt(x, y, z);
                if (block.getType() == Material.AIR) {
                    block.setType(material, false);
                    placed++;
                } else {
                    skipped++;
                }
                processed++;
                advance(prism);
            }
            if (prismIndex >= plan.walls().size()) {
                cancel();
                synchronized (MazeBuildService.this) { active.remove(owner); }
                onProgress.accept("Laberinto terminado. Bloques colocados: " + placed + "; protegidos/omitidos: " + skipped + ".");
                onComplete.run();
                return;
            }
            if (System.currentTimeMillis() - lastNotice > 5000L) {
                lastNotice = System.currentTimeMillis();
                onProgress.accept("Construcción: " + placed + " bloques colocados; " + skipped + " omitidos.");
            }
        }

        private void advance(MazeBuildPlan.WallPrism prism) {
            yOffset++;
            if (yOffset >= plan.wallHeight()) {
                yOffset = 0;
                localX++;
                if (localX >= prism.size()) {
                    localX = 0;
                    localZ++;
                    if (localZ >= prism.size()) {
                        localZ = 0;
                        prismIndex++;
                    }
                }
            }
        }

        @Override
        public synchronized void cancel() {
            super.cancel();
            synchronized (MazeBuildService.this) { active.remove(owner); }
        }
    }
}
