package net.aetherium.juegos.command;

import net.aetherium.juegos.AetheriumJuegosPlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public final class JuegosCommand implements CommandExecutor {
    private final AetheriumJuegosPlugin plugin;

    public JuegosCommand(AetheriumJuegosPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        sender.sendMessage(ChatColor.GOLD + "༺ AETHERIUM — JUEGOS DEL MUNDO ༻");
        sender.sendMessage(ChatColor.GRAY + "Minijuegos disponibles: " + ChatColor.YELLOW + "Asterion (en desarrollo)");
        sender.sendMessage(ChatColor.WHITE + "/asterion ayuda " + ChatColor.GRAY + "— instrucciones del laberinto");
        sender.sendMessage(ChatColor.WHITE + "/asterion reglas " + ChatColor.GRAY + "— reglas de la partida");
        sender.sendMessage(ChatColor.WHITE + "/asterion estado " + ChatColor.GRAY + "— estado del modo");
        if (sender.hasPermission("aetherium.juegos.admin")) {
            sender.sendMessage(ChatColor.DARK_AQUA + "Administración: /asterion admin");
        }
        return true;
    }
}
