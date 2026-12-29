package net.aetherium.juegos;

import net.aetherium.juegos.asterion.arena.ArenaRegistry;
import net.aetherium.juegos.asterion.maze.MazeBuildService;
import net.aetherium.juegos.asterion.maze.MazeGenerator;
import net.aetherium.juegos.asterion.match.MatchController;
import net.aetherium.juegos.asterion.match.MinotaurController;
import net.aetherium.juegos.asterion.match.ShortcutRotationService;
import net.aetherium.juegos.command.AsterionCommand;
import net.aetherium.juegos.command.JuegosCommand;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class AetheriumJuegosPlugin extends JavaPlugin {
    private MazeGenerator mazeGenerator;
    private ArenaRegistry arenaRegistry;
    private MazeBuildService mazeBuildService;
    private MinotaurController minotaurController;
    private ShortcutRotationService shortcutRotationService;
    private MatchController matchController;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.mazeGenerator = new MazeGenerator();
        this.arenaRegistry = new ArenaRegistry(this);
        this.mazeBuildService = new MazeBuildService(this);
        this.minotaurController = new MinotaurController(this);
        this.minotaurController.start();
        this.shortcutRotationService = new ShortcutRotationService(this);
        this.matchController = new MatchController(this, minotaurController, shortcutRotationService);

        registerCommand("juegos", new JuegosCommand(this));
        registerCommand("asterion", new AsterionCommand(this));
        getLogger().info("AETHERIUM Juegos del Mundo habilitado. Asterion continúa en desarrollo.");
    }

    private void registerCommand(String name, org.bukkit.command.CommandExecutor executor) {
        PluginCommand command = Objects.requireNonNull(getCommand(name),
                "El comando '" + name + "' no está declarado en plugin.yml");
        command.setExecutor(executor);
    }

    public ArenaRegistry getArenaRegistry() { return arenaRegistry; }
    public MazeGenerator getMazeGenerator() { return mazeGenerator; }
    public MazeBuildService getMazeBuildService() { return mazeBuildService; }
    public MinotaurController getMinotaurController() { return minotaurController; }
    public ShortcutRotationService getShortcutRotationService() { return shortcutRotationService; }
    public MatchController getMatchController() { return matchController; }

    @Override
    public void onDisable() {
        if (matchController != null) matchController.shutdown();
        if (shortcutRotationService != null) shortcutRotationService.shutdown();
        if (minotaurController != null) minotaurController.shutdown();
        if (mazeBuildService != null) mazeBuildService.cancelAll();
        getLogger().warning("AETHERIUM Juegos del Mundo deshabilitado. Las construcciones activas guardaron su diario; tras reiniciar usa /asterion arena reanudar <id>.");
    }
}
