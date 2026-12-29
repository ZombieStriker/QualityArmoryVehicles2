package me.zombie_striker.qav.util;

import com.cryptomorin.xseries.reflection.XReflection;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.HashMap;
import java.util.concurrent.TimeUnit;

public class BlockCollisionUtil {
    private static final ExpiringMap<Location, Material> CACHE;
    private static final HashMap<Material, Double> customBlockHeights = new HashMap<>();

    static {
        CACHE = ExpiringMap.builder()
                .expiration(1, TimeUnit.SECONDS)
                .expirationPolicy(ExpirationPolicy.CREATED)
                .build();

        for (Material m : Material.values()) {
            if (m.name().endsWith("_WALL"))
                customBlockHeights.put(m, 1.5);
            if (m.name().endsWith("_FENCE_GATE") || m.name().endsWith("_FENCE"))
                customBlockHeights.put(m, 1.5);
            if (m.name().endsWith("_BED"))
                customBlockHeights.put(m, 0.5);
            if (m.name().endsWith("_SLAB") || m.name().endsWith("_FENCE"))
                customBlockHeights.put(m, 0.5);
            if (m.name().endsWith("DAYLIGHT_DETECTOR"))
                customBlockHeights.put(m, 0.4);
            if (m.name().endsWith("CARPET"))
                customBlockHeights.put(m, 0.1);
            if (m.name().endsWith("TRAPDOOR"))
                customBlockHeights.put(m, 0.2);
            if (m.name().equals("FARMLAND") || m.name().equals("SOIL") || m.name().equals("DIRT_PATH") || m.name().equals("GRASS_PATH"))
                customBlockHeights.put(m, 0.9375);
            if (m.name().equals("SOUL_SAND") || m.name().equals("MUD"))
                customBlockHeights.put(m, 0.875);
            if (m.name().endsWith("RAIL"))
                customBlockHeights.put(m, 0.0);
        }
    }

    @SuppressWarnings("deprecation")
    public static double getHeight(Block b) {
        Material type = getMaterial(b.getLocation());
        if (type == null) return 0;
        if (type.name().contains("SLAB") || type.name().contains("STEP")) {
            boolean modernCheck = XReflection.supports(1, 13, 0);

            if (modernCheck) {
                try {
                    if (b.getBlockData().getAsString().toLowerCase().contains("type=double")) {
                        return 1;
                    }

                    return 0.5;
                } catch (Exception | Error ignored) {}
            }

            if (b.getData() == 0)
                return 0.5;
            if (b.getData() == 1)
                return 1;
        }

        if (customBlockHeights.containsKey(type))
            return customBlockHeights.get(type);

        return type.isSolid() ? 1 : 0;
    }

    public static boolean isSolidAt(Location loc) {
        Block b = loc.getBlock();
        if (b.getLocation().getY() + getHeight(b) > loc.getY())
            return true;
        Block temp = b.getRelative(0, -1, 0);
        return temp.getLocation().getY() + getHeight(temp) > loc.getY();
    }


    public static Material getMaterial(Location location) {
        Location key = getKey(location);
        Material cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        Material material = location.getBlock().getType();
        CACHE.put(key, material);
        return material;
    }

    /**
     * Forgets the block at the location. Must be called when the plugin changes a block.
     */
    public static void invalidate(Location location) {
        CACHE.remove(getKey(location));
    }

    private static Location getKey(Location location) {
        return new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    /**
     * @return true if the block is water, or a plant that only grows in it
     */
    public static boolean isWater(Location location) {
        Material material = getMaterial(location);
        if (material == null) return false;
        switch (material.name()) {
            case "WATER":
            case "STATIONARY_WATER":
            case "BUBBLE_COLUMN":
            case "KELP":
            case "KELP_PLANT":
            case "SEAGRASS":
            case "TALL_SEAGRASS":
                return true;
            default:
                return false;
        }
    }

    public static boolean isSolid(Location loc) {
        return isSolid(getMaterial(loc));
    }

    public static boolean isSolid(Material material) {
        return material.isSolid();
    }
}
