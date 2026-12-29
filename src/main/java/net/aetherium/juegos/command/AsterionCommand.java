package net.aetherium.juegos.command;

import net.aetherium.juegos.AetheriumJuegosPlugin;
import net.aetherium.juegos.asterion.arena.ArenaDefinition;
import net.aetherium.juegos.asterion.arena.ArenaValidator;
import net.aetherium.juegos.asterion.maze.MazeBuildPlan;
import net.aetherium.juegos.asterion.maze.MazeGenerator;
import net.aetherium.juegos.asterion.maze.MazeValidator;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class AsterionCommand implements CommandExecutor {
    private final AetheriumJuegosPlugin plugin;
    private final ArenaValidator arenaValidator = new ArenaValidator();
    private final MazeValidator mazeValidator = new MazeValidator();

    public AsterionCommand(AetheriumJuegosPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("ayuda") || args[0].equalsIgnoreCase("help")) {
            help(sender); return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reglas" -> rules(sender);
            case "estado", "status" -> status(sender);
            case "arena" -> arena(sender, args);
            case "minotauro" -> minotaur(sender, args);
            case "atajos" -> shortcuts(sender, args);
            case "partida" -> match(sender, args);
            case "admin" -> admin(sender);
            default -> help(sender);
        }
        return true;
    }

    private void admin(CommandSender sender) {
        if (!sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para administrar Asterion."); return;
        }
        sender.sendMessage(ChatColor.GOLD + "Administración de Asterion");
        sender.sendMessage(ChatColor.YELLOW + "/asterion arena crear <id>");
        sender.sendMessage(ChatColor.YELLOW + "/asterion arena pos1 <id>  |  pos2 <id>");
        sender.sendMessage(ChatColor.YELLOW + "/asterion arena validar <id>  |  info <id>  |  lista");
        sender.sendMessage(ChatColor.YELLOW + "/asterion arena plan <id>");
        sender.sendMessage(ChatColor.YELLOW + "/asterion arena construir <id> CONFIRMAR [semilla]");
        sender.sendMessage(ChatColor.YELLOW + "/asterion arena reanudar <id>");
        sender.sendMessage(ChatColor.YELLOW + "/asterion minotauro <invocar|retirar> <arena>");
        sender.sendMessage(ChatColor.YELLOW + "/asterion atajos <iniciar|detener|estado> <arena> <semilla-de-construcción>");
        sender.sendMessage(ChatColor.YELLOW + "/asterion partida <iniciar|estado|finalizar> <arena> [semilla]");
        sender.sendMessage(ChatColor.GRAY + "La construcción coloca suelo, muros y estructuras solo en aire; nunca reemplaza bloques existentes.");
    }

    private void arena(CommandSender sender, String[] args) {
        if (!sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para administrar arenas."); return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion arena <crear|pos1|pos2|validar|info|lista|plan|construir|reanudar> [id]"); return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("lista")) {
            var arenas = plugin.getArenaRegistry().all();
            sender.sendMessage(ChatColor.GOLD + "Arenas registradas: " + arenas.size());
            if (arenas.isEmpty()) sender.sendMessage(ChatColor.GRAY + "Todavía no hay arenas.");
            for (ArenaDefinition arena : arenas) sender.sendMessage(ChatColor.YELLOW + arena.id() + ChatColor.GRAY
                    + " — " + (arena.isComplete() ? arena.worldName() : "selección incompleta"));
            return;
        }
        if (args.length < 3) { sender.sendMessage(ChatColor.RED + "Debes indicar el ID de la arena."); return; }
        String id = args[2];
        try {
            if (action.equals("crear")) {
                ArenaDefinition created = plugin.getArenaRegistry().create(id);
                sender.sendMessage(ChatColor.GREEN + "Arena '" + created.id() + "' creada. Marca pos1 y pos2."); return;
            }
            ArenaDefinition arena = plugin.getArenaRegistry().find(id).orElse(null);
            if (arena == null) { sender.sendMessage(ChatColor.RED + "No existe esa arena. Créala primero."); return; }
            if (action.equals("pos1") || action.equals("pos2")) {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Este comando debe ejecutarlo un jugador."); return;
                }
                int corner = action.equals("pos1") ? 1 : 2;
                arena.setCorner(corner, player.getLocation());
                plugin.getArenaRegistry().save();
                sender.sendMessage(ChatColor.GREEN + "Pos" + corner + " guardada: " + player.getWorld().getName()
                        + " (" + player.getLocation().getBlockX() + ", " + player.getLocation().getBlockY()
                        + ", " + player.getLocation().getBlockZ() + ")."); return;
            }
            if (action.equals("info")) { showInfo(sender, arena); return; }
            if (action.equals("validar")) { validateArena(sender, arena); return; }
            if (action.equals("plan")) { showPlan(sender, arena, parseSeed(args, 3)); return; }
            if (action.equals("reanudar")) { resumeBuild(sender, arena); return; }
            if (action.equals("construir")) {
                if (args.length < 4 || !args[3].equalsIgnoreCase("CONFIRMAR")) {
                    sender.sendMessage(ChatColor.YELLOW + "Revisa primero /asterion arena plan " + id);
                    sender.sendMessage(ChatColor.RED + "Para iniciar: /asterion arena construir " + id + " CONFIRMAR [semilla]"); return;
                }
                startBuild(sender, arena, parseSeed(args, 4)); return;
            }
            sender.sendMessage(ChatColor.RED + "Subcomando desconocido. Usa /asterion admin.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            sender.sendMessage(ChatColor.RED + exception.getMessage());
        }
    }


    private void minotaur(CommandSender sender, String[] args) {
        if (!sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para controlar al Minotauro.");
            return;
        }
        if (args.length >= 3 && args[1].equalsIgnoreCase("ira")) {
            boolean enabled;
            if (args[2].equalsIgnoreCase("activar") || args[2].equalsIgnoreCase("on")) enabled = true;
            else if (args[2].equalsIgnoreCase("desactivar") || args[2].equalsIgnoreCase("off")) enabled = false;
            else {
                sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion minotauro ira <activar|desactivar>");
                return;
            }
            plugin.getMinotaurController().setFinalRage(enabled);
            sender.sendMessage((enabled ? ChatColor.DARK_RED : ChatColor.GREEN)
                    + (enabled ? "Ira Final activada para las pruebas de IA." : "Ira Final desactivada."));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion minotauro <invocar|retirar> <arena>");
            sender.sendMessage(ChatColor.YELLOW + "O: /asterion minotauro ira <activar|desactivar>");
            return;
        }
        ArenaDefinition arena = plugin.getArenaRegistry().find(args[2]).orElse(null);
        if (arena == null || !arena.isComplete()) {
            sender.sendMessage(ChatColor.RED + "La arena no existe o no tiene límites completos.");
            return;
        }
        if (args[1].equalsIgnoreCase("invocar")) {
            if (plugin.getMinotaurController().spawn(arena)) {
                sender.sendMessage(ChatColor.GREEN + "Minotauro invocado en el centro de " + arena.id() + ".");
                sender.sendMessage(ChatColor.GRAY + "IA: patrulla, percepción, persecución, investigación y búsqueda. Sin teletransporte.");
                sender.sendMessage(ChatColor.GRAY + "Estado: " + plugin.getMinotaurController().status(arena.id()));
            } else {
                sender.sendMessage(ChatColor.RED + "No se pudo invocar: comprueba que el mundo y el chunk central estén cargados.");
            }
        } else if (args[1].equalsIgnoreCase("retirar")) {
            boolean removed = plugin.getMinotaurController().remove(arena.id());
            sender.sendMessage(removed ? ChatColor.GREEN + "Minotauro retirado."
                    : ChatColor.YELLOW + "No había un Minotauro activo en esa arena.");
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion minotauro <invocar|retirar> <arena>");
        }
    }


    private void match(CommandSender sender, String[] args) {
        if (!sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para controlar partidas.");
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion partida <iniciar|estado|finalizar> <arena> [semilla]");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("estado")) {
            sender.sendMessage(ChatColor.GOLD + "Partida: " + plugin.getMatchController().status());
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.YELLOW + "Debes indicar el ID de la arena.");
            return;
        }
        String arenaId = args[2];
        if (action.equals("finalizar")) {
            boolean finished = plugin.getMatchController().finish(arenaId);
            sender.sendMessage(finished ? ChatColor.GREEN + "Partida finalizada." : ChatColor.YELLOW + "No hay una partida activa en esa arena.");
            return;
        }
        if (!action.equals("iniciar")) {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion partida <iniciar|estado|finalizar> <arena> [semilla]");
            return;
        }
        if (args.length < 4) {
            sender.sendMessage(ChatColor.YELLOW + "Debes indicar la semilla exacta usada al construir el laberinto.");
            sender.sendMessage(ChatColor.GRAY + "Ejemplo: /asterion partida iniciar " + arenaId + " <semilla>");
            return;
        }
        ArenaDefinition arena = plugin.getArenaRegistry().find(arenaId).orElse(null);
        if (arena == null || !arena.isComplete()) {
            sender.sendMessage(ChatColor.RED + "La arena no existe o no tiene límites completos.");
            return;
        }
        try {
            long seed = Long.parseLong(args[3]);
            var result = plugin.getMatchController().start(arena, seed);
            sender.sendMessage((result.started() ? ChatColor.GREEN : ChatColor.RED) + result.message());
        } catch (NumberFormatException ex) {
            sender.sendMessage(ChatColor.RED + "La semilla debe ser un número entero de 64 bits.");
        }
    }

    private void shortcuts(CommandSender sender, String[] args) {
        if (!sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para controlar los atajos.");
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion atajos <iniciar|detener|estado> <arena> [semilla]");
            return;
        }
        String action = args[1].toLowerCase(Locale.ROOT);
        String arenaId = args[2];
        ArenaDefinition arena = plugin.getArenaRegistry().find(arenaId).orElse(null);
        if (arena == null || !arena.isComplete()) {
            sender.sendMessage(ChatColor.RED + "La arena no existe o no tiene límites completos.");
            return;
        }
        if (action.equals("iniciar")) {
            if (args.length < 4) {
                sender.sendMessage(ChatColor.YELLOW + "Debes indicar la semilla exacta usada al construir el laberinto.");
                sender.sendMessage(ChatColor.GRAY + "Ejemplo: /asterion atajos iniciar " + arenaId + " <semilla-de-construccion>");
                return;
            }
            long seed;
            try {
                seed = Long.parseLong(args[3]);
            } catch (NumberFormatException ex) {
                sender.sendMessage(ChatColor.RED + "La semilla debe ser un número entero de 64 bits.");
                return;
            }
            var result = plugin.getShortcutRotationService().start(arena, seed);
            sender.sendMessage((result.started() ? ChatColor.GREEN : ChatColor.RED) + result.message());
            if (result.started()) {
                sender.sendMessage(ChatColor.GRAY + "Abiertos: " + result.opened() + " | Candidatos: "
                        + result.candidates() + " | Semilla: " + seed);
            }
        } else if (action.equals("detener")) {
            var result = plugin.getShortcutRotationService().stop(arenaId);
            if (result == net.aetherium.juegos.asterion.match.ShortcutRotationService.StopResult.STOPPED) {
                sender.sendMessage(ChatColor.GREEN + "Atajos detenidos y puertas cerradas de forma segura.");
            } else if (result == net.aetherium.juegos.asterion.match.ShortcutRotationService.StopResult.WAITING_FOR_SAFE_CLOSE) {
                sender.sendMessage(ChatColor.YELLOW + "Cierre pendiente: hay jugadores o bloques ajenos en una puerta. El servicio seguirá intentando cerrarla.");
            } else {
                sender.sendMessage(ChatColor.YELLOW + "Los atajos no estaban activos.");
            }
        } else if (action.equals("estado")) {
            sender.sendMessage(ChatColor.GOLD + plugin.getShortcutRotationService().status(arenaId));
        } else {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion atajos <iniciar|detener|estado> <arena> [semilla]");
        }
    }

    private void validateArena(CommandSender sender, ArenaDefinition arena) {
        List<String> errors = arenaValidator.validate(arena);
        if (errors.isEmpty()) {
            sender.sendMessage(ChatColor.GREEN + "Límites de arena válidos. Volumen: " + arena.volume() + " bloques.");
        } else {
            sender.sendMessage(ChatColor.RED + "Arena no válida:");
            errors.forEach(error -> sender.sendMessage(ChatColor.GRAY + "• " + error));
        }
    }

    private Long parseSeed(String[] args, int index) {
        if (args.length <= index) return null;
        try { return Long.parseLong(args[index]); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("La semilla debe ser un número entero de 64 bits."); }
    }

    private long chooseSeed(Long requested) {
        if (requested != null) return requested;
        long configured = plugin.getConfig().getLong("asterion.generation.seed", 0L);
        return configured == 0L ? ThreadLocalRandom.current().nextLong() : configured;
    }

    private MazeBuildPlan.Materials buildMaterials() {
        return new MazeBuildPlan.Materials(
                configuredMaterial("asterion.generation.floor-material", "POLISHED_ANDESITE"),
                configuredMaterial("asterion.generation.wall-material", "STONE_BRICKS"),
                configuredMaterial("asterion.generation.gate-material", "QUARTZ_BRICKS"),
                configuredMaterial("asterion.generation.sanctuary-material", "POLISHED_BLACKSTONE_BRICKS"),
                configuredMaterial("asterion.generation.decoration-material", "CHISELED_QUARTZ_BLOCK"));
    }

    private Material configuredMaterial(String path, String fallback) {
        Material material = Material.matchMaterial(plugin.getConfig().getString(path, fallback));
        if (material == null || !material.isBlock() || material.isAir()) {
            throw new IllegalStateException("Material inválido en " + path + ".");
        }
        return material;
    }

    private void showPlan(CommandSender sender, ArenaDefinition arena, Long requestedSeed) {
        List<String> errors = arenaValidator.validate(arena);
        if (!errors.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Corrige primero los límites de la arena:");
            errors.forEach(error -> sender.sendMessage(ChatColor.GRAY + "• " + error)); return;
        }
        long seed = chooseSeed(requestedSeed);
        int cells = plugin.getConfig().getInt("asterion.generation.cells", 62);
        MazeGenerator.MazeLayout layout = plugin.getMazeGenerator().generate(cells, cells, seed);
        if (!mazeValidator.isFullyConnected(layout)) throw new IllegalStateException("El generador produjo un laberinto no conectado.");
        MazeBuildPlan plan = MazeBuildPlan.create(arena, layout, arena.minY(),
                plugin.getConfig().getInt("asterion.arena.wall-height", 30),
                plugin.getConfig().getInt("asterion.generation.tile-size", 4), buildMaterials());
        sender.sendMessage(ChatColor.GOLD + "PLAN DE ASTERION — " + arena.id());
        sender.sendMessage(ChatColor.YELLOW + "Semilla exacta: " + seed + " (úsala al construir para reproducir este plano).");
        sender.sendMessage(ChatColor.GRAY + "Prismas totales: " + plan.prisms().size() + " (prismas de muro: " + plan.wallPrismCount() + ")");
        sender.sendMessage(ChatColor.GRAY + "Bloques previstos en total (suelo, muros, estructuras y refugios): " + plan.blockCount());
        sender.sendMessage(ChatColor.GRAY + "Refugios elevados planificados: " + plan.hideoutCount() + " (andamios escalables, alturas 3/5).");
        sender.sendMessage(ChatColor.GRAY + "Altura: " + plan.wallHeight() + " | Celda: " + plan.tileSize() + "x" + plan.tileSize());
        sender.sendMessage(ChatColor.YELLOW + "No se han modificado bloques. La construcción requiere confirmación.");
    }

    private void startBuild(CommandSender sender, ArenaDefinition arena, Long requestedSeed) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Por seguridad, la construcción debe iniciarla un administrador dentro del mundo."); return;
        }
        List<String> errors = arenaValidator.validate(arena);
        if (!errors.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Arena no válida; no se inició la construcción.");
            errors.forEach(error -> sender.sendMessage(ChatColor.GRAY + "• " + error)); return;
        }
        World world = Bukkit.getWorld(arena.worldName());
        if (world == null || !world.getUID().equals(player.getWorld().getUID())) {
            sender.sendMessage(ChatColor.RED + "Debes estar dentro del mismo mundo de la arena para construir."); return;
        }
        int cells = plugin.getConfig().getInt("asterion.generation.cells", 62);
        long seed = chooseSeed(requestedSeed);
        int tile = plugin.getConfig().getInt("asterion.generation.tile-size", 4);
        int height = plugin.getConfig().getInt("asterion.arena.wall-height", 30);
        MazeGenerator.MazeLayout layout = plugin.getMazeGenerator().generate(cells, cells, seed);
        if (!mazeValidator.isFullyConnected(layout)) throw new IllegalStateException("El laberinto no superó la validación de conectividad.");
        MazeBuildPlan plan = MazeBuildPlan.create(arena, layout, arena.minY(), height, tile, buildMaterials());
        int budget = plugin.getConfig().getInt("performance.generation-blocks-per-tick", 1500);
        plugin.getMazeBuildService().start(player.getUniqueId(), arena.id(), world, arena.minY(),
                arena.minX(), arena.minZ(), seed, cells, plan, budget,
                () -> player.sendMessage(ChatColor.GREEN + "Construcción de Asterion completada."),
                message -> player.sendMessage(ChatColor.YELLOW + message));
        player.sendMessage(ChatColor.GOLD + "Construcción iniciada con semilla " + seed + ".");
        player.sendMessage(ChatColor.GRAY + "Solo se ocuparán bloques de aire. El suelo y los bloques existentes se conservarán.");
    }


    private void resumeBuild(CommandSender sender, ArenaDefinition arena) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "La reanudación debe ejecutarla un administrador dentro del mundo.");
            return;
        }
        var pending = plugin.getMazeBuildService().pending(arena.id());
        if (pending == null) {
            sender.sendMessage(ChatColor.YELLOW + "No hay una construcción interrumpida registrada para esta arena.");
            return;
        }
        if (!arena.isComplete() || !pending.worldName().equals(arena.worldName())
                || pending.baseY() != arena.minY() || pending.minX() != arena.minX()
                || pending.minZ() != arena.minZ()) {
            sender.sendMessage(ChatColor.RED + "La selección de arena cambió desde el inicio. No se reanudará para evitar construir en coordenadas incorrectas.");
            return;
        }
        World world = Bukkit.getWorld(pending.worldName());
        if (world == null || !world.getUID().equals(player.getWorld().getUID())
                || !world.getUID().equals(pending.worldUuid())) {
            sender.sendMessage(ChatColor.RED + "Debes estar en el mundo original de la construcción.");
            return;
        }
        MazeGenerator.MazeLayout layout = plugin.getMazeGenerator().generate(
                pending.cells(), pending.cells(), pending.seed());
        if (!mazeValidator.isFullyConnected(layout)) throw new IllegalStateException("El diseño guardado no supera la validación.");
        MazeBuildPlan plan = MazeBuildPlan.create(arena, layout, pending.baseY(), pending.wallHeight(), pending.tileSize(), pending.materials());
        int budget = plugin.getConfig().getInt("performance.generation-blocks-per-tick", 1500);
        plugin.getMazeBuildService().resume(player.getUniqueId(), pending, world, plan, budget,
                () -> player.sendMessage(ChatColor.GREEN + "Construcción de Asterion reanudada y completada."),
                message -> player.sendMessage(ChatColor.YELLOW + message));
        player.sendMessage(ChatColor.GOLD + "Reanudación segura iniciada desde el último checkpoint.");
        player.sendMessage(ChatColor.GRAY + "Los bloques ya colocados se respetan; los bloques que se repitan se omitirán.");
    }

    private void showInfo(CommandSender sender, ArenaDefinition arena) {
        sender.sendMessage(ChatColor.GOLD + "Arena: " + arena.id());
        sender.sendMessage(ChatColor.GRAY + "Mundo: " + (arena.worldName() == null ? "sin asignar" : arena.worldName()));
        if (arena.isComplete()) {
            sender.sendMessage(ChatColor.GRAY + "X: " + arena.minX() + " a " + arena.maxX()
                    + " | Y: " + arena.minY() + " a " + arena.maxY()
                    + " | Z: " + arena.minZ() + " a " + arena.maxZ());
            sender.sendMessage(ChatColor.GRAY + "Volumen: " + arena.volume() + " bloques.");
        } else sender.sendMessage(ChatColor.YELLOW + "Faltan una o ambas esquinas.");
    }

    private void help(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "༺ ASTERION — LABERINTO DEL MINOTAURO ༻");
        sender.sendMessage(ChatColor.WHITE + "/asterion reglas " + ChatColor.GRAY + "— cómo jugar");
        sender.sendMessage(ChatColor.WHITE + "/asterion estado " + ChatColor.GRAY + "— estado del modo");
        if (sender.hasPermission("aetherium.juegos.admin")) sender.sendMessage(ChatColor.DARK_AQUA
                + "/asterion admin " + ChatColor.GRAY + "— administración de arenas");
        sender.sendMessage(ChatColor.GRAY + "El modo todavía no admite partidas públicas.");
    }

    private void rules(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "REGLAS DE ASTERION");
        sender.sendMessage(ChatColor.YELLOW + "Objetivo: sobrevivir a la cacería y alcanzar la salida.");
        sender.sendMessage(ChatColor.GRAY + "• No rompas ni coloques bloques para atravesar los muros.");
        sender.sendMessage(ChatColor.GRAY + "• Evita al Minotauro y aprovecha refugios.");
        sender.sendMessage(ChatColor.GRAY + "• Las partidas públicas aún no están habilitadas.");
    }

    private void status(CommandSender sender) {
        boolean enabled = plugin.getConfig().getBoolean("asterion.enabled", true);
        sender.sendMessage(ChatColor.GOLD + "ASTERION");
        sender.sendMessage(ChatColor.GRAY + "Módulo: " + (enabled ? ChatColor.GREEN + "habilitado" : ChatColor.RED + "deshabilitado"));
        sender.sendMessage(ChatColor.GRAY + "Arenas registradas: " + ChatColor.YELLOW + plugin.getArenaRegistry().all().size());
        sender.sendMessage(ChatColor.GRAY + "Partidas: " + ChatColor.YELLOW + plugin.getMatchController().status());
        long active = plugin.getArenaRegistry().all().stream().filter(a -> plugin.getMinotaurController().isActive(a.id())).count();
        sender.sendMessage(ChatColor.GRAY + "Minotauros activos: " + ChatColor.YELLOW + active);
        sender.sendMessage(ChatColor.GRAY + "Generador lógico y constructor por lotes: " + ChatColor.GREEN + "integrados");
    }
}
