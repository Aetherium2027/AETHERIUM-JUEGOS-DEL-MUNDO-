package net.aetherium.juegos.asterion.arena;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class ArenaRegistry {
    private final File file;
    private final Map<String, ArenaDefinition> arenas = new LinkedHashMap<>();

    public ArenaRegistry(JavaPlugin plugin) {
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
        load();
    }

    public synchronized ArenaDefinition create(String id) {
        String key = normalize(id);
        if (arenas.containsKey(key)) throw new IllegalArgumentException("Ya existe una arena con ese ID.");
        ArenaDefinition arena = new ArenaDefinition(key);
        arenas.put(key, arena);
        save();
        return arena;
    }

    public synchronized Optional<ArenaDefinition> find(String id) {
        return Optional.ofNullable(arenas.get(normalize(id)));
    }

    public synchronized Collection<ArenaDefinition> all() {
        return java.util.List.copyOf(arenas.values());
    }

    public synchronized boolean delete(String id) {
        boolean removed = arenas.remove(normalize(id)) != null;
        if (removed) save();
        return removed;
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (ArenaDefinition arena : arenas.values()) {
            String path = "arenas." + arena.id();
            yaml.set(path + ".world", arena.worldName());
            yaml.set(path + ".pos1.x", arena.x1());
            yaml.set(path + ".pos1.y", arena.y1());
            yaml.set(path + ".pos1.z", arena.z1());
            yaml.set(path + ".pos2.x", arena.x2());
            yaml.set(path + ".pos2.y", arena.y2());
            yaml.set(path + ".pos2.z", arena.z2());
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IllegalStateException("No se pudo crear la carpeta de datos.");
            }
            yaml.save(file);
        } catch (IOException exception) {
            throw new IllegalStateException("No se pudo guardar arenas.yml.", exception);
        }
    }

    private void load() {
        if (!file.isFile()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("arenas");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            ConfigurationSection data = section.getConfigurationSection(id);
            if (data == null) continue;
            ArenaDefinition arena = new ArenaDefinition(id);
            String world = data.getString("world");
            if (world != null) {
                // Se reconstruyen las esquinas usando setters que mantienen la coherencia del mundo.
                Integer[] a = {
                        data.contains("pos1.x") ? data.getInt("pos1.x") : null,
                        data.contains("pos1.y") ? data.getInt("pos1.y") : null,
                        data.contains("pos1.z") ? data.getInt("pos1.z") : null
                };
                Integer[] b = {
                        data.contains("pos2.x") ? data.getInt("pos2.x") : null,
                        data.contains("pos2.y") ? data.getInt("pos2.y") : null,
                        data.contains("pos2.z") ? data.getInt("pos2.z") : null
                };
                arena.load(world, a, b);
            }
            arenas.put(normalize(id), arena);
        }
    }

    private static String normalize(String id) {
        if (id == null || !id.matches("[a-zA-Z0-9_-]{2,32}")) {
            throw new IllegalArgumentException("ID inválido. Usa 2-32 caracteres: letras, números, guion o guion bajo.");
        }
        return id.toLowerCase(Locale.ROOT);
    }
}
