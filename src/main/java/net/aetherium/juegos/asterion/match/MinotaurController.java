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
import java.util.concurrent.ThreadLocalRandom;

/**
 * IA de Asterion: patrulla, percepción de ruido/visión, persecución, investigación
 * de la última posición conocida y búsqueda al perder el rastro.
 *
 * El movimiento siempre usa el pathfinder nativo. No teletransporta entidades ni
 * solicita la carga de chunks. La Ira Final se puede activar desde el futuro
 * controlador de partida mediante setFinalRage().
 */
public final class MinotaurController {
    private static final double SIGHT_RANGE = 32.0;
    private static final double NOISE_RANGE = 48.0;
    private static final double FURY_SIGHT_RANGE = 40.0;
    private static final double FURY_NOISE_RANGE = 64.0;
    private static final long MEMORY_TICKS = 200L;
    private static final long FURY_MEMORY_TICKS = 300L;
    private static final long PATROL_REFRESH_TICKS = 100L;
    private static final long SEARCH_REFRESH_TICKS = 40L;

    private final JavaPlugin plugin;
    private final Map<String, Ravager> active = new HashMap<>();
    private final Map<String, Memory> memories = new HashMap<>();
    private final Map<String, ArenaDefinition> arenas = new HashMap<>();
    private final Map<String, Location> destinations = new HashMap<>();
    private final Map<String, AiState> states = new HashMap<>();
    private final Map<String, Long> nextPatrol = new HashMap<>();
    private boolean finalRage;
    private BukkitTask task;

    public MinotaurController(JavaPlugin plugin) {
        this.plugin = plugin;
        this.finalRage = plugin.getConfig().getBoolean("asterion.runtime.minotaur.final-rage", false);
    }

    public void start() {
        if (task != null) return;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    /** Activa el perfil de Ira Final sin cambiar el estado de las partidas. */
    public void setFinalRage(boolean enabled) {
        this.finalRage = enabled;
        plugin.getConfig().set("asterion.runtime.minotaur.final-rage", enabled);
        plugin.saveConfig();
    }

    public boolean isFinalRage() {
        return finalRage;
    }

    public String status(String arenaId) {
        if (!isActive(arenaId)) return "inactivo";
        AiState state = states.getOrDefault(arenaId, AiState.PATROL);
        return (finalRage ? "IRA FINAL · " : "") + state.label;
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
        states.put(arena.id(), AiState.PATROL);
        nextPatrol.put(arena.id(), 0L);
        memories.remove(arena.id());
        destinations.remove(arena.id());
        return true;
    }

    public boolean remove(String arenaId) {
        memories.remove(arenaId);
        arenas.remove(arenaId);
        destinations.remove(arenaId);
        states.remove(arenaId);
        nextPatrol.remove(arenaId);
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
        long now = Bukkit.getCurrentTick();
        for (Map.Entry<String, Ravager> entry : Map.copyOf(active).entrySet()) {
            String id = entry.getKey();
            Ravager mob = entry.getValue();
            ArenaDefinition arena = arenas.get(id);
            if (arena == null || !mob.isValid() || mob.isDead()) {
                cleanup(id);
                continue;
            }

            Player target = findTarget(mob, arena);
            if (target != null) {
                memories.put(id, new Memory(target.getLocation().clone(), now));
                states.put(id, finalRage ? AiState.FURY : AiState.CHASE);
                destinations.remove(id);
                mob.setTarget(target);
                continue;
            }

            mob.setTarget(null);
            Memory memory = memories.get(id);
            long memoryLimit = finalRage ? FURY_MEMORY_TICKS : MEMORY_TICKS;
            if (memory != null && now - memory.tick() <= memoryLimit) {
                investigate(id, mob, arena, memory, now);
                continue;
            }

            if (memory != null) {
                memories.remove(id);
                destinations.remove(id);
                states.put(id, AiState.LOST_TRAIL);
                nextPatrol.put(id, now + SEARCH_REFRESH_TICKS);
            }
            patrol(id, mob, arena, now);
        }
    }

    private Player findTarget(Ravager mob, ArenaDefinition arena) {
        Player best = null;
        double bestDistance = Double.MAX_VALUE;
        double sight = finalRage ? FURY_SIGHT_RANGE : SIGHT_RANGE;
        double noise = finalRage ? FURY_NOISE_RANGE : NOISE_RANGE;
        for (Player player : mob.getWorld().getPlayers()) {
            if (!player.isOnline() || player.isDead() || !inside(arena, player.getLocation())) continue;
            double distance = mob.getLocation().distanceSquared(player.getLocation());
            double range = player.isSprinting() ? noise : sight;
            if (distance > range * range) continue;
            if (!mob.hasLineOfSight(player) && !player.isSprinting()) continue;
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void investigate(String id, Ravager mob, ArenaDefinition arena, Memory memory, long now) {
        states.put(id, finalRage ? AiState.FURY : AiState.INVESTIGATE);
        Location lastKnown = memory.location();
        if (!inside(arena, lastKnown)) {
            memories.remove(id);
            states.put(id, AiState.LOST_TRAIL);
            return;
        }
        if (mob.getLocation().distanceSquared(lastKnown) <= 6.25) {
            states.put(id, AiState.LOST_TRAIL);
            if (now >= nextPatrol.getOrDefault(id, 0L)) {
                Location searchPoint = randomLoadedPoint(mob.getWorld(), arena, lastKnown, 8);
                if (searchPoint != null) {
                    moveTo(id, mob, searchPoint, finalRage ? 1.15 : 0.95);
                    nextPatrol.put(id, now + SEARCH_REFRESH_TICKS);
                }
            }
            return;
        }
        moveTo(id, mob, lastKnown, finalRage ? 1.25 : 1.05);
    }

    private void patrol(String id, Ravager mob, ArenaDefinition arena, long now) {
        if (now < nextPatrol.getOrDefault(id, 0L)) return;
        Location point = randomLoadedPoint(mob.getWorld(), arena, null, 0);
        if (point == null) return;
        states.put(id, finalRage ? AiState.FURY : AiState.PATROL);
        moveTo(id, mob, point, finalRage ? 1.0 : 0.8);
        nextPatrol.put(id, now + PATROL_REFRESH_TICKS);
    }

    private Location randomLoadedPoint(World world, ArenaDefinition arena, Location center, int radius) {
        for (int attempt = 0; attempt < 8; attempt++) {
            int x = center == null
                    ? ThreadLocalRandom.current().nextInt(arena.minX(), arena.maxX() + 1)
                    : clamp(center.getBlockX() + ThreadLocalRandom.current().nextInt(-radius, radius + 1), arena.minX(), arena.maxX());
            int z = center == null
                    ? ThreadLocalRandom.current().nextInt(arena.minZ(), arena.maxZ() + 1)
                    : clamp(center.getBlockZ() + ThreadLocalRandom.current().nextInt(-radius, radius + 1), arena.minZ(), arena.maxZ());
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            Location point = new Location(world, x + 0.5, arena.minY() + 2.0, z + 0.5);
            if (inside(arena, point)) return point;
        }
        return null;
    }

    private void moveTo(String id, Ravager mob, Location destination, double speed) {
        Location previous = destinations.get(id);
        if (previous != null && previous.getWorld() != null
                && previous.getWorld().equals(destination.getWorld())
                && previous.distanceSquared(destination) < 4.0
                && mob.getLocation().distanceSquared(destination) > 4.0) return;
        destinations.put(id, destination.clone());
        mob.getPathfinder().moveTo(destination, speed);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private boolean inside(ArenaDefinition arena, Location location) {
        return location.getWorld() != null && location.getWorld().getName().equals(arena.worldName())
                && location.getBlockX() >= arena.minX() && location.getBlockX() <= arena.maxX()
                && location.getBlockZ() >= arena.minZ() && location.getBlockZ() <= arena.maxZ()
                && location.getBlockY() >= arena.minY() && location.getBlockY() <= arena.maxY();
    }

    private void cleanup(String id) {
        active.remove(id);
        memories.remove(id);
        arenas.remove(id);
        destinations.remove(id);
        states.remove(id);
        nextPatrol.remove(id);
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
        destinations.clear();
        states.clear();
        nextPatrol.clear();
    }

    private enum AiState {
        PATROL("PATRULLA"),
        INVESTIGATE("INVESTIGANDO"),
        CHASE("PERSECUCIÓN"),
        LOST_TRAIL("RASTRO PERDIDO"),
        FURY("IRA FINAL");

        private final String label;
        AiState(String label) { this.label = label; }
    }

    private record Memory(Location location, int tick) { }
}
