package net.aetherium.juegos;

import net.aetherium.juegos.command.AsterionCommand;
import net.aetherium.juegos.command.JuegosCommand;
import net.aetherium.juegos.asterion.maze.MazeGenerator;\nimport net.aetherium.juegos.asterion.arena.ArenaRegistry;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class AetheriumJuegosPlugin extends JavaPlugin {
    private MazeGenerator mazeGenerator;\n    private ArenaRegistry arenaRegistry;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.mazeGenerator = new MazeGenerator();\n        this.arenaRegistry = new ArenaRegistry(this);

        registerCommand("juegos", new JuegosCommand(this));
        registerCommand("asterion", new AsterionCommand(this));

        getLogger().info("AETHERIUM Juegos del Mundo habilitado. Asterion está en desarrollo.");
    }

    private void registerCommand(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand command = Objects.requireNonNull(getCommand(name),
                "El comando '" + name + "' no está declarado en plugin.yml");
        command.setExecutor(executor);
    }

    public ArenaRegistry getArenaRegistry() {\n        return arenaRegistry;\n    }\n\n    public MazeGenerator getMazeGenerator() {
        return mazeGenerator;
    }

    @Override
    public void onDisable() {
        getLogger().info("AETHERIUM Juegos del Mundo deshabilitado.");
    }
}
