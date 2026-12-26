package net.aetherium.juegos.asterion.maze;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Colocación incremental: nunca reemplaza bloques existentes ni fuerza la carga de chunks. */
public final class MazeBuildService {
    private final JavaPlugin plugin;
    private final Map<UUID, BuildTask> active = new HashMap<>();

    public MazeBuildService(JavaPlugin plugin) { this.plugin = plugin; }

    public synchronized boolean isBuilding(UUID id) { return active.containsKey(id); }

    public synchronized void start(UUID owner, World world, int baseY, MazeBuildPlan plan,
                                    Material wallMaterial, int blocksPerTick,
                                    Runnable onComplete, java.util.function.Consumer<String> onProgress) {
        if (active.containsKey(owner)) throw new IllegalStateException("Ya hay una construcción activa para este administrador.");
        if (blocksPerTick < 1 || blocksPerTick > 10000) throw new IllegalArgumentException("Límite por tick inválido.");
        BuildTask task = new BuildTask(owner, world, baseY, plan, wallMaterial, blocksPerTick, onComplete, onProgress);
        active.put(owner, task);
        task.runTaskTimer(plugin, 1L, 1L);
    }

    public synchronized void cancelAll() {
        for (BuildTask task : new ArrayList<>(active.values())) task.cancel();
        active.clear();
    }

    private final class BuildTask extends BukkitRunnable {
        private final UUID owner;
        private final World world;
        private final int baseY, budget;
        private final MazeBuildPlan plan;
        private final Material material;
        private final Runnable onComplete;
        private final java.util.function.Consumer<String> onProgress;
        private int prismIndex, localX, localZ, yOffset;
        private long placed, skipped, lastNotice;

        private BuildTask(UUID owner, World world, int baseY, MazeBuildPlan plan, Material material,
                          int budget, Runnable onComplete, java.util.function.Consumer<String> onProgress) {
            this.owner = owner; this.world = world; this.baseY = baseY; this.plan = plan;
            this.material = material; this.budget = budget; this.onComplete = onComplete; this.onProgress = onProgress;
        }

        @Override public void run() {
            int processed = 0;
            while (prismIndex < plan.walls().size() && processed < budget) {
                MazeBuildPlan.WallPrism prism = plan.walls().get(prismIndex);
                int x = prism.minX() + localX;
                int z = prism.minZ() + localZ;
                int y = baseY + 1 + yOffset;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    if (System.currentTimeMillis() - lastNotice > 5000L) {
                        lastNotice = System.currentTimeMillis();
                        onProgress.accept("Construcción pausada: carga los chunks del área. No se forzará su carga.");
                    }
                    return;
                }
                Block block = world.getBlockAt(x, y, z);
                if (block.getType() == Material.AIR) {
                    block.setType(material, false);
                    placed++;
                } else skipped++;
                processed++;
                advance(prism);
            }
            if (prismIndex >= plan.walls().size()) {
                synchronized (MazeBuildService.this) { active.remove(owner); }
                super.cancel();
                onProgress.accept("Laberinto terminado. Bloques colocados: " + placed + "; bloques existentes protegidos: " + skipped + ".");
                onComplete.run();
                return;
            }
            if (System.currentTimeMillis() - lastNotice > 5000L) {
                lastNotice = System.currentTimeMillis();
                onProgress.accept("Construcción: " + placed + " bloques colocados; " + skipped + " bloques existentes protegidos.");
            }
        }

        private void advance(MazeBuildPlan.WallPrism prism) {
            if (++yOffset >= plan.wallHeight()) {
                yOffset = 0;
                if (++localX >= prism.size()) {
                    localX = 0;
                    if (++localZ >= prism.size()) {
                        localZ = 0;
                        prismIndex++;
                    }
                }
            }
        }

        @Override public synchronized void cancel() {
            super.cancel();
            synchronized (MazeBuildService.this) { active.remove(owner); }
        }
    }
}
