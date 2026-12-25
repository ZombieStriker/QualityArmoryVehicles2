package me.zombie_striker.qav.physics;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * How the vehicles behave on a kind of ground.
 */
public final class Terrain {
	public static final Terrain ROAD = new Terrain("ROAD", 1, 1);

	private static final Map<String, double[]> DEFAULTS = new LinkedHashMap<>();
	private static Map<String, Terrain> terrains = new LinkedHashMap<>();
	private static final Map<Material, Terrain> CACHE = new EnumMap<>(Material.class);

	static {
		// Grip, speed. The first key contained in the name of the block is used.
		DEFAULTS.put("BLUE_ICE", new double[]{0.07, 1.15});
		DEFAULTS.put("ICE", new double[]{0.12, 1});
		DEFAULTS.put("SNOW", new double[]{0.35, 0.8});
		DEFAULTS.put("SOUL_S", new double[]{0.6, 0.55});
		DEFAULTS.put("SANDSTONE", new double[]{1, 1});
		DEFAULTS.put("SAND", new double[]{0.5, 0.75});
		DEFAULTS.put("GRAVEL", new double[]{0.55, 0.88});
		DEFAULTS.put("MUD_BRICK", new double[]{1, 1});
		DEFAULTS.put("PACKED_MUD", new double[]{0.85, 0.95});
		DEFAULTS.put("MUD", new double[]{0.4, 0.6});
		DEFAULTS.put("FARMLAND", new double[]{0.6, 0.7});
		DEFAULTS.put("DIRT_PATH", new double[]{0.9, 0.97});
		DEFAULTS.put("GRASS_BLOCK", new double[]{0.75, 0.9});
		DEFAULTS.put("DIRT", new double[]{0.7, 0.88});
		DEFAULTS.put("PODZOL", new double[]{0.7, 0.88});
		DEFAULTS.put("SLIME", new double[]{0.5, 0.5});
		DEFAULTS.put("HONEY", new double[]{1, 0.4});
		for (Map.Entry<String, double[]> entry : DEFAULTS.entrySet())
			terrains.put(entry.getKey(), new Terrain(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
	}

	private final String name;
	private final double grip;
	private final double speed;

	private Terrain(String name, double grip, double speed) {
		this.name = name;
		this.grip = grip;
		this.speed = speed;
	}

	/**
	 * @return the default values, as "grip, speed"
	 */
	public static @NotNull Map<String, String> getDefaults() {
		Map<String, String> map = new LinkedHashMap<>();
		DEFAULTS.forEach((name, values) -> map.put(name, values[0] + ", " + values[1]));
		return map;
	}

	public static synchronized void load(@Nullable ConfigurationSection config) {
		if (config == null) return;
		Map<String, Terrain> loaded = new LinkedHashMap<>();
		for (String key : config.getKeys(false)) {
			String[] split = String.valueOf(config.get(key)).split(",");
			try {
				double grip = Double.parseDouble(split[0].trim());
				double speed = split.length > 1 ? Double.parseDouble(split[1].trim()) : 1;
				loaded.put(key.toUpperCase(Locale.ROOT), new Terrain(key, Math.max(0.02, Math.min(1, grip)), Math.max(0.05, speed)));
			} catch (NumberFormatException ignored) {
			}
		}
		terrains = loaded;
		CACHE.clear();
	}

	public static synchronized @NotNull Terrain of(@NotNull Material material) {
		Terrain cached = CACHE.get(material);
		if (cached != null) return cached;

		Terrain found = ROAD;
		for (Map.Entry<String, Terrain> entry : terrains.entrySet()) {
			if (!material.name().contains(entry.getKey())) continue;
			found = entry.getValue();
			break;
		}
		CACHE.put(material, found);
		return found;
	}

	public String getName() {
		return name;
	}

	/**
	 * @return from 0 to 1, how much the vehicle goes where it points
	 */
	public double getGrip() {
		return grip;
	}

	/**
	 * @return the multiplier of the maximum speed
	 */
	public double getSpeed() {
		return speed;
	}
}
