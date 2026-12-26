package net.aetherium.juegos.command;

import net.aetherium.juegos.AetheriumJuegosPlugin;
import net.aetherium.juegos.asterion.arena.ArenaDefinition;
import net.aetherium.juegos.asterion.arena.ArenaValidator;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

public final class AsterionCommand implements CommandExecutor {
    private final AetheriumJuegosPlugin plugin;
    private final ArenaValidator arenaValidator = new ArenaValidator();

    public AsterionCommand(AetheriumJuegosPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("ayuda") || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reglas" -> rules(sender);
            case "estado", "status" -> status(sender);
            case "arena" -> arena(sender, args);
            case "admin" -> {
                if (!sender.hasPermission("aetherium.juegos.admin")) {
                    sender.sendMessage(ChatColor.RED + "No tienes permiso para administrar Asterion.");
                    return true;
                }
                sender.sendMessage(ChatColor.GOLD + "Administración de Asterion");
                sender.sendMessage(ChatColor.YELLOW + "/asterion arena crear <id>");
                sender.sendMessage(ChatColor.YELLOW + "/asterion arena pos1 <id>  y  /asterion arena pos2 <id>");
                sender.sendMessage(ChatColor.YELLOW + "/asterion arena validar <id>  |  info <id>  |  lista");
                sender.sendMessage(ChatColor.GRAY + "Estas operaciones solo guardan y validan límites; no modifican bloques.");
            }
            default -> help(sender);
        }
        return true;
    }

    private void arena(CommandSender sender, String[] args) {
        if (!sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.RED + "No tienes permiso para administrar arenas.");
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(ChatColor.YELLOW + "Uso: /asterion arena <crear|pos1|pos2|validar|info|lista> [id]");
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("lista")) {
            var arenas = plugin.getArenaRegistry().all();
            sender.sendMessage(ChatColor.GOLD + "Arenas registradas: " + arenas.size());
            if (arenas.isEmpty()) sender.sendMessage(ChatColor.GRAY + "Todavía no hay arenas.");
            for (ArenaDefinition arena : arenas) {
                sender.sendMessage(ChatColor.YELLOW + arena.id() + ChatColor.GRAY + " — "
                        + (arena.isComplete() ? arena.worldName() : "selección incompleta"));
            }
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Debes indicar el ID de la arena.");
            return;
        }

        String id = args[2];
        try {
            if (action.equals("crear")) {
                ArenaDefinition created = plugin.getArenaRegistry().create(id);
                sender.sendMessage(ChatColor.GREEN + "Arena '" + created.id() + "' creada. Marca pos1 y pos2.");
                return;
            }

            ArenaDefinition arena = plugin.getArenaRegistry().find(id).orElse(null);
            if (arena == null) {
                sender.sendMessage(ChatColor.RED + "No existe esa arena. Créala primero.");
                return;
            }
            if (action.equals("pos1") || action.equals("pos2")) {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Este comando debe ejecutarlo un jugador dentro del mundo de la arena.");
                    return;
                }
                int corner = action.equals("pos1") ? 1 : 2;
                arena.setCorner(corner, player.getLocation());
                plugin.getArenaRegistry().save();
                sender.sendMessage(ChatColor.GREEN + "Pos" + corner + " guardada para '" + arena.id()
                        + "' en " + player.getWorld().getName() + " (" + player.getLocation().getBlockX()
                        + ", " + player.getLocation().getBlockY() + ", " + player.getLocation().getBlockZ() + ").");
                return;
            }
            if (action.equals("validar")) {
                List<String> errors = arenaValidator.validate(arena);
                if (errors.isEmpty()) {
                    sender.sendMessage(ChatColor.GREEN + "Arena válida. Volumen: " + arena.volume() + " bloques.");
                    sender.sendMessage(ChatColor.GRAY + "No se ha colocado ni cambiado ningún bloque.");
                } else {
                    sender.sendMessage(ChatColor.RED + "La arena no es válida:");
                    errors.forEach(error -> sender.sendMessage(ChatColor.GRAY + "• " + error));
                }
                return;
            }
            if (action.equals("info")) {
                sender.sendMessage(ChatColor.GOLD + "Arena: " + arena.id());
                sender.sendMessage(ChatColor.GRAY + "Mundo: " + (arena.worldName() == null ? "sin asignar" : arena.worldName()));
                if (arena.isComplete()) {
                    sender.sendMessage(ChatColor.GRAY + "X: " + arena.minX() + " a " + arena.maxX()
                            + " | Y: " + arena.minY() + " a " + arena.maxY()
                            + " | Z: " + arena.minZ() + " a " + arena.maxZ());
                    sender.sendMessage(ChatColor.GRAY + "Volumen: " + arena.volume() + " bloques.");
                } else sender.sendMessage(ChatColor.YELLOW + "Faltan una o ambas esquinas.");
                return;
            }
            sender.sendMessage(ChatColor.RED + "Subcomando desconocido. Usa /asterion admin.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            sender.sendMessage(ChatColor.RED + exception.getMessage());
        }
    }

    private void help(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "༺ ASTERION — LABERINTO DEL MINOTAURO ༻");
        sender.sendMessage(ChatColor.WHITE + "/asterion reglas " + ChatColor.GRAY + "— cómo jugar");
        sender.sendMessage(ChatColor.WHITE + "/asterion estado " + ChatColor.GRAY + "— estado del modo");
        if (sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.DARK_AQUA + "/asterion admin " + ChatColor.GRAY + "— administración de arenas");
        }
        sender.sendMessage(ChatColor.GRAY + "El modo todavía no admite partidas públicas.");
    }

    private void rules(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "REGLAS DE ASTERION");
        sender.sendMessage(ChatColor.YELLOW + "Objetivo: sobrevivir a la cacería y alcanzar la salida.");
        sender.sendMessage(ChatColor.GRAY + "• Durante la preparación, escucha las instrucciones y organiza tu ruta.");
        sender.sendMessage(ChatColor.GRAY + "• No rompas ni coloques bloques para atravesar los muros.");
        sender.sendMessage(ChatColor.GRAY + "• Evita al Minotauro, aprovecha refugios y observa los cambios del laberinto.");
        sender.sendMessage(ChatColor.GRAY + "• La Ira Final intensifica la fase de cacería.");
        sender.sendMessage(ChatColor.GRAY + "• Desconexiones, muertes y reinicios tendrán recuperación de sesión.");
        sender.sendMessage(ChatColor.DARK_GRAY + "Las reglas completas se publican en la documentación del proyecto.");
    }

    private void status(CommandSender sender) {
        boolean enabled = plugin.getConfig().getBoolean("asterion.enabled", true);
        sender.sendMessage(ChatColor.GOLD + "ASTERION");
        sender.sendMessage(ChatColor.GRAY + "Módulo: " + (enabled ? ChatColor.GREEN + "habilitado" : ChatColor.RED + "deshabilitado"));
        sender.sendMessage(ChatColor.GRAY + "Arenas registradas: " + ChatColor.YELLOW + plugin.getArenaRegistry().all().size());
        sender.sendMessage(ChatColor.GRAY + "Partidas: " + ChatColor.YELLOW + "no disponibles todavía");
        sender.sendMessage(ChatColor.GRAY + "Generador lógico: " + ChatColor.GREEN + "integrado en la base");
    }
}
