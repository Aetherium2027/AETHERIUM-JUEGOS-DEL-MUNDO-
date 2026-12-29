package net.aetherium.juegos.asterion.match;

import net.aetherium.juegos.asterion.arena.ArenaDefinition;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Orquesta el reloj de una partida de Asterion.
 *
 * Esta primera iteración controla las fases y sus servicios, pero no administra
 * todavía cola, teletransporte, eliminaciones ni persistencia de participantes.
 */
public final class MatchController {
    private final JavaPlugin plugin;
    private final MinotaurController minotaur;
    private final ShortcutRotationService shortcuts;

    private MatchState state = MatchState.DISABLED;
    private ArenaDefinition arena;
    private long seed;
    private int secondsRemaining;
    private BukkitTask task;

    public MatchController(JavaPlugin plugin, MinotaurController minotaur,
                           ShortcutRotationService shortcuts) {
        this.plugin = plugin;
        this.minotaur = minotaur;
        this.shortcuts = shortcuts;
    }

    public StartResult start(ArenaDefinition definition, long mazeSeed) {
        if (definition == null || !definition.isComplete()) {
            return new StartResult(false, "La arena no tiene límites completos.");
        }
        if (state != MatchState.DISABLED) {
            return new StartResult(false, "Ya hay una partida activa en " + arena.id() + ".");
        }
        World world = Bukkit.getWorld(definition.worldName());
        if (world == null) return new StartResult(false, "El mundo de la arena no está cargado.");

        int preparation = Math.max(1, plugin.getConfig().getInt("asterion.arena.preparation-seconds", 420));
        int hunt = Math.max(2, plugin.getConfig().getInt("asterion.arena.hunt-seconds", 3600));
        int finalRage = Math.max(1, plugin.getConfig().getInt("asterion.arena.final-rage-seconds", 300));
        if (finalRage >= hunt) {
            return new StartResult(false, "final-rage-seconds debe ser menor que hunt-seconds.");
        }

        this.arena = definition;
        this.seed = mazeSeed;
        this.state = MatchState.PREPARATION;
        this.secondsRemaining = preparation;
        minotaur.setFinalRage(false);
        announce(ChatColor.GOLD + "༺ ASTERION ༻ " + ChatColor.YELLOW
                + "La preparación comienza. La cacería iniciará en " + preparation + " segundos.");
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        plugin.getLogger().info("Partida Asterion iniciada en fase PREPARATION para arena " + arena.id()
                + " con semilla " + seed + ".");
        return new StartResult(true, "Preparación iniciada para " + arena.id() + ".");
    }

    private void tick() {
        if (state == MatchState.DISABLED || state == MatchState.ETERNAL_HUNT) return;
        if (--secondsRemaining > 0) return;

        switch (state) {
            case PREPARATION -> beginHunt();
            case HUNT -> beginFinalRage();
            case FINAL_RAGE -> {
                boolean eternal = plugin.getConfig().getBoolean("asterion.arena.eternal-hunt", true);
                if (eternal) beginEternalHunt();
                else finish("El tiempo de cacería terminó.");
            }
            default -> finish("La partida terminó.");
        }
    }

    private void beginHunt() {
        state = MatchState.HUNT;
        int totalHunt = Math.max(2, plugin.getConfig().getInt("asterion.arena.hunt-seconds", 3600));
        int finalSeconds = Math.max(1, plugin.getConfig().getInt("asterion.arena.final-rage-seconds", 300));
        secondsRemaining = Math.max(1, totalHunt - finalSeconds);

        boolean spawned = minotaur.spawn(arena);
        if (!spawned) {
            plugin.getLogger().warning("No se pudo invocar al Minotauro para la partida " + arena.id()
                    + ". Comprueba que el chunk central esté cargado.");
        }

        ShortcutRotationService.StartResult result = shortcuts.start(arena, seed);
        if (!result.started()) {
            plugin.getLogger().warning("Atajos de Asterion no iniciados en " + arena.id() + ": " + result.message());
        }
        announce(ChatColor.DARK_RED + "¡COMIENZA LA CACERÍA! "
                + ChatColor.YELLOW + "El Minotauro ha despertado. Tiempo hasta Ira Final: "
                + secondsRemaining + " segundos.");
    }

    private void beginFinalRage() {
        state = MatchState.FINAL_RAGE;
        secondsRemaining = Math.max(1,
                plugin.getConfig().getInt("asterion.arena.final-rage-seconds", 300));
        minotaur.setFinalRage(true);
        shortcuts.setFinalRage(arena.id(), true);
        announce(ChatColor.DARK_RED + "" + ChatColor.BOLD + "¡IRA FINAL! "
                + ChatColor.RED + "El Minotauro intensifica la cacería y los atajos rotan cada 30 segundos.");
    }

    private void beginEternalHunt() {
        state = MatchState.ETERNAL_HUNT;
        secondsRemaining = 0;
        if (task != null) {
            task.cancel();
            task = null;
        }
        announce(ChatColor.DARK_RED + "" + ChatColor.BOLD + "¡CACERÍA ETERNA! "
                + ChatColor.YELLOW + "Nadie ha escapado a tiempo. La partida seguirá hasta el cierre administrativo.");
    }

    public boolean finish(String arenaId) {
        if (state == MatchState.DISABLED || arena == null
                || !arena.id().equalsIgnoreCase(arenaId)) return false;
        state = MatchState.FINISHING;
        if (task != null) {
            task.cancel();
            task = null;
        }
        shortcuts.stop(arena.id());
        minotaur.remove(arena.id());
        minotaur.setFinalRage(false);
        announce(ChatColor.GOLD + "La partida de Asterion ha sido finalizada por administración.");
        plugin.getLogger().info("Partida Asterion finalizada para arena " + arena.id() + ".");
        arena = null;
        seed = 0L;
        secondsRemaining = 0;
        state = MatchState.DISABLED;
        return true;
    }

    public String status() {
        if (state == MatchState.DISABLED || arena == null) return "Sin partidas activas.";
        if (state == MatchState.ETERNAL_HUNT) return arena.id() + " — CACERÍA ETERNA.";
        return arena.id() + " — " + state.name() + " — quedan " + secondsRemaining + " segundos.";
    }

    public MatchState state() {
        return state;
    }

    public void shutdown() {
        if (state != MatchState.DISABLED && arena != null) finish(arena.id());
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void announce(String message) {
        if (arena == null) return;
        World world = Bukkit.getWorld(arena.worldName());
        if (world == null) return;
        for (Player player : world.getPlayers()) {
            Location location = player.getLocation();
            if (location.getBlockX() >= arena.minX() && location.getBlockX() <= arena.maxX()
                    && location.getBlockY() >= arena.minY() && location.getBlockY() <= arena.maxY()
                    && location.getBlockZ() >= arena.minZ() && location.getBlockZ() <= arena.maxZ()) {
                player.sendMessage(message);
            }
        }
    }

    public record StartResult(boolean started, String message) { }
}
