package net.aetherium.juegos.asterion.maze;

import net.aetherium.juegos.asterion.arena.ArenaDefinition;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Plan determinista de terreno, muros y estructuras de Asterion. No modifica el mundo. */
public final class MazeBuildPlan {
    private final List<BlockPrism> prisms;
    private final int wallHeight;
    private final int tileSize;
    private final long blockCount;
    private final int wallPrismCount;
    private final Materials materials;
    private final int hideoutCount;

    private MazeBuildPlan(List<BlockPrism> prisms, int wallHeight, int tileSize,
                          long blockCount, int wallPrismCount, Materials materials, int hideoutCount) {
        this.prisms = List.copyOf(prisms);
        this.wallHeight = wallHeight;
        this.tileSize = tileSize;
        this.blockCount = blockCount;
        this.wallPrismCount = wallPrismCount;
        this.materials = materials;
        this.hideoutCount = hideoutCount;
    }

    public static MazeBuildPlan create(ArenaDefinition arena, MazeGenerator.MazeLayout layout,
                                       int baseY, int wallHeight, int tileSize, Materials materials) {
        if (!arena.isComplete()) throw new IllegalArgumentException("La arena no tiene dos esquinas.");
        if (wallHeight < 3 || wallHeight > 64) throw new IllegalArgumentException("Altura de muro fuera de rango (3-64).");
        if (tileSize < 1 || tileSize > 8) throw new IllegalArgumentException("Tamaño de celda fuera de rango (1-8).");
        if (materials == null) throw new IllegalArgumentException("Faltan los materiales del plano.");
        for (Material material : new Material[]{materials.floor(), materials.wall(), materials.gate(),
                materials.sanctuary(), materials.decoration()}) {
            if (material == null || !material.isBlock() || material.isAir()) {
                throw new IllegalArgumentException("Todos los materiales deben ser bloques válidos y no aire.");
            }
        }

        int requiredWidth = layout.width() * tileSize;
        int requiredDepth = layout.depth() * tileSize;
        int arenaWidth = arena.maxX() - arena.minX() + 1;
        int arenaDepth = arena.maxZ() - arena.minZ() + 1;
        if (arenaWidth != requiredWidth || arenaDepth != requiredDepth) {
            throw new IllegalArgumentException("La base debe medir exactamente " + requiredWidth + "x" + requiredDepth
                    + " bloques para este laberinto.");
        }
        if (arena.minY() != baseY || arena.maxY() - baseY < wallHeight + 1) {
            throw new IllegalArgumentException("La selección necesita el suelo de referencia en Y=" + baseY
                    + " y al menos " + wallHeight + " bloques de muro sobre el piso generado en Y=" + (baseY + 1) + ".");
        }

        List<BlockPrism> prisms = new ArrayList<>();
        long blocks = 0;
        blocks += add(prisms, arena.minX(), baseY + 1, arena.minZ(), requiredWidth, 1,
                requiredDepth, materials.floor(), "suelo");

        int wallCount = 0;
        for (int gz = 0; gz < layout.depth(); gz++) {
            for (int gx = 0; gx < layout.width(); gx++) {
                if (!layout.isWall(gx, gz)) continue;
                int minX = arena.minX() + gx * tileSize;
                int minZ = arena.minZ() + gz * tileSize;
                blocks += add(prisms, minX, baseY + 2, minZ, tileSize, wallHeight,
                        tileSize, materials.wall(), "muro");
                wallCount++;
            }
        }

        blocks += addGate(prisms, arena.minX() + tileSize, baseY, arena.minZ(),
                tileSize, materials.gate(), "entrada");
        blocks += addGate(prisms, arena.minX() + (layout.width() - 2) * tileSize, baseY,
                arena.minZ() + (layout.depth() - 1) * tileSize, tileSize, materials.gate(), "salida");

        int centerX = arena.minX() + (layout.width() / 2) * tileSize;
        int centerZ = arena.minZ() + (layout.depth() / 2) * tileSize;
        blocks += add(prisms, centerX - 2, baseY + 2, centerZ - 2, 5, 1, 5,
                materials.sanctuary(), "altar");
        blocks += add(prisms, centerX - 1, baseY + 3, centerZ - 1, 3, 4, 3,
                materials.decoration(), "obelisco");
        int sanctuaryRadius = 18;
        int[][] corners = {
                {centerX - sanctuaryRadius + 3, centerZ - sanctuaryRadius + 3},
                {centerX + sanctuaryRadius - 4, centerZ - sanctuaryRadius + 3},
                {centerX - sanctuaryRadius + 3, centerZ + sanctuaryRadius - 4},
                {centerX + sanctuaryRadius - 4, centerZ + sanctuaryRadius - 4}
        };
        for (int[] corner : corners) {
            blocks += add(prisms, corner[0], baseY + 2, corner[1], 2, 5, 2,
                    materials.decoration(), "monolito");
            blocks += add(prisms, corner[0], baseY + 7, corner[1], 2, 1, 2,
                    materials.gate(), "corona");
        }

        // Agrupa los prismas por chunk y recorre filas en serpentina para que el administrador
        // pueda mantener cargada la zona activa sin cargar toda la arena a la vez.
        prisms.sort(Comparator
                .comparingInt((BlockPrism p) -> Math.floorDiv(p.minX(), 16))
                .thenComparingInt(p -> {
                    int chunkX = Math.floorDiv(p.minX(), 16);
                    int chunkZ = Math.floorDiv(p.minZ(), 16);
                    return Math.floorMod(chunkX, 2) == 0 ? chunkZ : -chunkZ;
                })
                .thenComparingInt(BlockPrism::minY)
                .thenComparingInt(BlockPrism::minZ)
                .thenComparingInt(BlockPrism::minX)
                .thenComparing(BlockPrism::label));

        int hideoutCount = 0;
        if (tileSize >= 3) {
            List<BlockPrism> hideoutPrisms = new ArrayList<>();
            List<MazeRuntimeFeatures.HideoutSpot> hideouts = MazeRuntimeFeatures.planHideouts(
                    layout, 12, layout.seed() ^ 0x4153544552494F4EL);
            for (MazeRuntimeFeatures.HideoutSpot spot : hideouts) {
                int x = arena.minX() + spot.x() * tileSize;
                int z = arena.minZ() + spot.z() * tileSize;
                int platformY = baseY + 1 + spot.elevation();
                int hideoutCenterX = x + tileSize / 2;
                int hideoutCenterZ = z + tileSize / 2;
                long towerBlocks = add(hideoutPrisms, hideoutCenterX, baseY + 2, hideoutCenterZ,
                        1, spot.elevation() - 1, 1, Material.SCAFFOLDING, "refugio-torre");
                long platformBlocks = add(hideoutPrisms, x + (tileSize - 3) / 2, platformY,
                        z + (tileSize - 3) / 2, 3, 1, 3, Material.SCAFFOLDING, "refugio-plataforma");
                blocks += towerBlocks + platformBlocks;
                hideoutCount++;
            }
            // Primero se levantan todas las torres de soporte y después las plataformas.
            // Así ningún fragmento de plataforma se coloca antes de su andamio vertical,
            // incluso cuando una estructura cruza el límite entre dos chunks.
            hideoutPrisms.sort(Comparator
                    .comparingInt(BlockPrism::minY)
                    .thenComparingInt((BlockPrism p) -> Math.floorDiv(p.minX(), 16))
                    .thenComparingInt(p -> {
                        int chunkX = Math.floorDiv(p.minX(), 16);
                        int chunkZ = Math.floorDiv(p.minZ(), 16);
                        return Math.floorMod(chunkX, 2) == 0 ? chunkZ : -chunkZ;
                    })
                    .thenComparingInt(BlockPrism::minZ)
                    .thenComparingInt(BlockPrism::minX)
                    .thenComparing(BlockPrism::label));
            prisms.addAll(hideoutPrisms);
        }

        return new MazeBuildPlan(prisms, wallHeight, tileSize, blocks, wallCount, materials, hideoutCount);
    }

    private static long addGate(List<BlockPrism> prisms, int x, int baseY, int z,
                                int tile, Material material, String label) {
        long blocks = 0;
        int postHeight = 5;
        blocks += add(prisms, x, baseY + 2, z + 1, 1, postHeight, 1, material, label + "-pilar");
        blocks += add(prisms, x + tile - 1, baseY + 2, z + 1, 1, postHeight, 1, material, label + "-pilar");
        blocks += add(prisms, x, baseY + postHeight + 2, z + 1, tile, 1, 1, material, label + "-dintel");
        return blocks;
    }

    private static long add(List<BlockPrism> prisms, int x, int y, int z,
                            int sizeX, int sizeY, int sizeZ, Material material, String label) {
        int endX = x + sizeX;
        int endZ = z + sizeZ;
        for (int sliceX = x; sliceX < endX; ) {
            int nextChunkX = (Math.floorDiv(sliceX, 16) + 1) * 16;
            int sliceSizeX = Math.min(endX, nextChunkX) - sliceX;
            for (int sliceZ = z; sliceZ < endZ; ) {
                int nextChunkZ = (Math.floorDiv(sliceZ, 16) + 1) * 16;
                int sliceSizeZ = Math.min(endZ, nextChunkZ) - sliceZ;
                prisms.add(new BlockPrism(sliceX, y, sliceZ, sliceSizeX, sizeY,
                        sliceSizeZ, material, label));
                sliceZ += sliceSizeZ;
            }
            sliceX += sliceSizeX;
        }
        return (long) sizeX * sizeY * sizeZ;
    }

    public List<BlockPrism> prisms() { return prisms; }
    public int wallHeight() { return wallHeight; }
    public int tileSize() { return tileSize; }
    public long blockCount() { return blockCount; }
    public int wallPrismCount() { return wallPrismCount; }
    public Materials materials() { return materials; }
    public int hideoutCount() { return hideoutCount; }

    public record BlockPrism(int minX, int minY, int minZ, int sizeX, int sizeY,
                             int sizeZ, Material material, String label) { }

    public record Materials(Material floor, Material wall, Material gate,
                            Material sanctuary, Material decoration) { }
}
