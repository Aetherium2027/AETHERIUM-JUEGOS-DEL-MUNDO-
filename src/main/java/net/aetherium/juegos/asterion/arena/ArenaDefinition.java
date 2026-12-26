package net.aetherium.juegos.asterion.arena;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;

/** Persistible definición de una arena delimitada por dos esquinas. */
public final class ArenaDefinition {
    private final String id;
    private String worldName;
    private Integer x1, y1, z1, x2, y2, z2;

    public ArenaDefinition(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public String id() { return id; }
    public String worldName() { return worldName; }
    public Integer x1() { return x1; }
    public Integer y1() { return y1; }
    public Integer z1() { return z1; }
    public Integer x2() { return x2; }
    public Integer y2() { return y2; }
    public Integer z2() { return z2; }

    public void setCorner(int corner, Location location) {
        World world = Objects.requireNonNull(location.getWorld(), "world");
        if (worldName != null && !worldName.equals(world.getName())) {
            throw new IllegalArgumentException("Las dos esquinas deben estar en el mismo mundo.");
        }
        worldName = world.getName();
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();
        if (corner == 1) { x1 = x; y1 = y; z1 = z; }
        else if (corner == 2) { x2 = x; y2 = y; z2 = z; }
        else throw new IllegalArgumentException("Esquina inválida.");
    }

    void load(String world, int[] a, int[] b) {\n        this.worldName = world;\n        this.x1 = a[0]; this.y1 = a[1]; this.z1 = a[2];\n        this.x2 = b[0]; this.y2 = b[1]; this.z2 = b[2];\n    }\n\n    public boolean isComplete() {
        return worldName != null && x1 != null && y1 != null && z1 != null
                && x2 != null && y2 != null && z2 != null;
    }

    public int minX() { requireComplete(); return Math.min(x1, x2); }
    public int maxX() { requireComplete(); return Math.max(x1, x2); }
    public int minY() { requireComplete(); return Math.min(y1, y2); }
    public int maxY() { requireComplete(); return Math.max(y1, y2); }
    public int minZ() { requireComplete(); return Math.min(z1, z2); }
    public int maxZ() { requireComplete(); return Math.max(z1, z2); }
    public long volume() {
        requireComplete();
        return (long) (maxX() - minX() + 1) * (maxY() - minY() + 1) * (maxZ() - minZ() + 1);
    }
    private void requireComplete() {
        if (!isComplete()) throw new IllegalStateException("La arena todavía no tiene las dos esquinas.");
    }
}
