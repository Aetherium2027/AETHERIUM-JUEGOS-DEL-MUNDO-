package net.aetherium.juegos.command;

import net.aetherium.juegos.AetheriumJuegosPlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public final class AsterionCommand implements CommandExecutor {
    private final AetheriumJuegosPlugin plugin;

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
            case "admin" -> {
                if (!sender.hasPermission("aetherium.juegos.admin")) {
                    sender.sendMessage(ChatColor.RED + "No tienes permiso para administrar Asterion.");
                    return true;
                }
                sender.sendMessage(ChatColor.GOLD + "Administración de Asterion");
                sender.sendMessage(ChatColor.GRAY + "La gestión de arenas se habilitará en una siguiente etapa.");
                sender.sendMessage(ChatColor.YELLOW + "No se ha generado ni modificado ningún mundo.");
            }
            default -> help(sender);
        }
        return true;
    }

    private void help(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "༺ ASTERION — LABERINTO DEL MINOTAURO ༻");
        sender.sendMessage(ChatColor.WHITE + "/asterion reglas " + ChatColor.GRAY + "— cómo jugar");
        sender.sendMessage(ChatColor.WHITE + "/asterion estado " + ChatColor.GRAY + "— estado del modo");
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
        sender.sendMessage(ChatColor.GRAY + "Partidas: " + ChatColor.YELLOW + "no disponibles todavía");
        sender.sendMessage(ChatColor.GRAY + "Generador lógico: " + ChatColor.GREEN + "integrado en la base");
    }
}
