package net.aetherium.juegos.asterion.arena;

import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

public final class ArenaValidator {
    public static final long MAX_VOLUME = 10_000_000L;

    public List<String> validate(ArenaDefinition arena) {
        List<String> errors = new ArrayList<>();
        if (!arena.isComplete()) {
            errors.add("Faltan las dos esquinas: marca pos1 y pos2.");
            return errors;
        }
        World world = Bukkit.getWorld(arena.worldName());
        if (world == null) errors.add("El mundo '" + arena.worldName() + "' no está cargado o no existe.");
        int width = arena.maxX() - arena.minX() + 1;
        int depth = arena.maxZ() - arena.minZ() + 1;
        int height = arena.maxY() - arena.minY() + 1;
        if (width < 15 || depth < 15) errors.add("La base debe medir al menos 15x15 bloques.");
        if (height < 8) errors.add("La altura seleccionada debe ser de al menos 8 bloques.");
        if (height > 128) errors.add("La altura no puede superar 128 bloques.");
        if (arena.volume() > MAX_VOLUME) errors.add("El volumen supera el límite seguro de " + MAX_VOLUME + " bloques.");
        if (world != null) {
            if (arena.minY() < world.getMinHeight() || arena.maxY() >= world.getMaxHeight()) {
                errors.add("La selección sale de los límites verticales del mundo.");
            }
        }
        return errors;
    }
}
