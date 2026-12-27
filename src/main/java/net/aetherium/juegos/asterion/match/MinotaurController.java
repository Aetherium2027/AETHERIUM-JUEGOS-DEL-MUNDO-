package net.aetherium.juegos.asterion.match;

import net.aetherium.juegos.asterion.arena.ArenaDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Ravager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Controlador inicial del Minotauro. Usa pathfinding nativo del mob, percepción acotada,
 * memoria temporal y límites estrictos de arena; no teletransporta ni carga chunks.
 */
public final class MinotaurController {
    private static final double SIGHT_RANGE = 32.0;
    private static final double NOISE_RANGE = 48.0;
    private static final long MEMORY_TICKS = 200L;

    private final JavaPlugin plugin;
    private final Map<String, Ravager> active = new HashMap<>();
    private final Map<String, Memory> memories = new HashMap<>();
    private final Map<String, ArenaDefinition> arenas = new HashMap<>();
    private BukkitTask task;

    public MinotaurController(JavaPlugin plugin) { this.plugin = plugin; }

    public void start() {
        if (task != null) return;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    public boolean spawn(ArenaDefinition arena) {
        if (arena == null || !arena.isComplete()) return false;
        World world = Bukkit.getWorld(arena.worldName());
        if (world == null) return false;
        int x = (arena.minX() + arena.maxX()) / 2;
        int z = (arena.minZ() + arena.maxZ()) / 2;
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return false;
        Location spawn = new Location(world, x + 0.5, arena.minY() + 2.0, z + 0.5);
        remove(arena.id());
        Ravager minotaur = world.spawn(spawn, Ravager.class, entity -> {
            entity.setCustomName("§4§lAsterion — El Minotauro");
            entity.setCustomNameVisible(true);
            entity.setPersistent(true);
            entity.setRemoveWhenFarAway(false);
            entity.setCanPickupItems(false);
        });
        active.put(arena.id(), minotaur);
        arenas.put(arena.id(), arena);
        memories.remove(arena.id());
        return true;
    }

    public boolean remove(String arenaId) {
        memories.remove(arenaId);
        arenas.remove(arenaId);
        Ravager mob = active.remove(arenaId);
        if (mob == null) return false;
        if (mob.isValid()) mob.remove();
        return true;
    }

    public boolean isActive(String arenaId) {
        Ravager mob = active.get(arenaId);
        return mob != null && mob.isValid() && !mob.isDead();
    }

    private void tick() {
        for (Map.Entry<String, Ravager> entry : Map.copyOf(active).entrySet()) {
            String id = entry.getKey();
            Ravager mob = entry.getValue();
            ArenaDefinition arena = arenas.get(id);
            if (arena == null || !mob.isValid() || mob.isDead()) {
                active.remove(id);
                memories.remove(id);
                arenas.remove(id);
                continue;
            }
            Player visible = findTarget(mob, arena);
            if (visible != null) {
                memories.put(id, new Memory(visible.getLocation().clone(), Bukkit.getCurrentTick()));
                mob.setTarget(visible);
                continue;
            }
            Memory memory = memories.get(id);
            if (memory != null && Bukkit.getCurrentTick() - memory.tick() <= MEMORY_TICKS) {
                mob.setTarget(null);
                if (mob.getLocation().distanceSquared(memory.location()) > 9.0) {
                    mob.getPathfinder().moveTo(memory.location(), 1.05);
                } else {
                    memories.remove(id);
                }
                continue;
            }
            memories.remove(id);
            mob.setTarget(null);
            wanderLoadedArea(mob, arena);
        }
    }

    private Player findTarget(Ravager mob, ArenaDefinition arena) {
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Player player : mob.getWorld().getPlayers()) {
            if (!player.isOnline() || player.isDead() || !inside(arena, player.getLocation())) continue;
            double distance = mob.getLocation().distanceSquared(player.getLocation());
            double range = player.isSprinting() ? NOISE_RANGE : SIGHT_RANGE;
            if (distance > range * range) continue;
            boolean lineOfSight = mob.hasLineOfSight(player);
            if (!lineOfSight && !player.isSprinting()) continue;
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void wanderLoadedArea(Ravager mob, ArenaDefinition arena) {
        for (int attempt = 0; attempt < 4; attempt++) {
            int x = ThreadLocalRandom.current().nextInt(arena.minX(), arena.maxX() + 1);
            int z = ThreadLocalRandom.current().nextInt(arena.minZ(), arena.maxZ() + 1);
            if (!mob.getWorld().isChunkLoaded(x >> 4, z >> 4)) continue;
            Location destination = new Location(mob.getWorld(), x + 0.5, arena.minY() + 2.0, z + 0.5);
            mob.getPathfinder().moveTo(destination, 0.85);
            return;
        }
    }

    private boolean inside(ArenaDefinition arena, Location location) {
        return location.getWorld() != null && location.getWorld().getName().equals(arena.worldName())
                && location.getBlockX() >= arena.minX() && location.getBlockX() <= arena.maxX()
                && location.getBlockZ() >= arena.minZ() && location.getBlockZ() <= arena.maxZ()
                && location.getBlockY() >= arena.minY() && location.getBlockY() <= arena.maxY();
    }

    public void shutdown() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Ravager mob : active.values()) if (mob.isValid()) mob.remove();
        active.clear();
        memories.clear();
        arenas.clear();
    }

    private record Memory(Location location, int tick) { }
}
