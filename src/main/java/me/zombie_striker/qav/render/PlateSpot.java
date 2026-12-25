package me.zombie_striker.qav.render;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the license plate is on the models of the resource pack (plates.yml), in blocks from the armor stand.
 */
final class PlateSpot {
	private static Map<String, List<PlateSpot>> spots;

	final Vector3f position;
	final double width;
	final double height;
	final double yaw;

	private PlateSpot(Vector3f position, double width, double height, double yaw) {
		this.position = position;
		this.width = width;
		this.height = height;
		this.yaw = yaw;
	}

	static @NotNull List<PlateSpot> get(@NotNull AbstractVehicle type) {
		if (spots == null) spots = load();
		return spots.getOrDefault(String.valueOf(type.getItemData()), Collections.emptyList());
	}

	private static Map<String, List<PlateSpot>> load() {
		Map<String, List<PlateSpot>> map = new HashMap<>();
		InputStream resource = QualityArmoryVehicles.getPlugin().getResource("plates.yml");
		if (resource == null) return map;
		try (InputStreamReader reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
			YamlConfiguration config = YamlConfiguration.loadConfiguration(reader);
			for (String id : config.getKeys(false)) {
				List<PlateSpot> list = new ArrayList<>();
				for (String line : config.getStringList(id)) {
					String[] v = line.split(" ");
					list.add(new PlateSpot(new Vector3f(Float.parseFloat(v[0]), Float.parseFloat(v[1]), Float.parseFloat(v[2])),
							Double.parseDouble(v[3]), Double.parseDouble(v[4]), Double.parseDouble(v[5])));
				}
				map.put(id, list);
			}
		} catch (IOException | RuntimeException ignored) {
		}
		return map;
	}
}
