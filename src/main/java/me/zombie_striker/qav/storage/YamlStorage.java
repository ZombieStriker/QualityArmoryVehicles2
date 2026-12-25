package me.zombie_striker.qav.storage;

import me.zombie_striker.qav.UnlockedVehicle;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Saves the spawned vehicles in vehicledata.yml and the garages in the files of the players.
 */
class YamlStorage implements VehicleStorage {
	private final File spawned;
	private final File players;

	YamlStorage(@NotNull File spawned, @NotNull File players) {
		this.spawned = spawned;
		this.players = players;
	}

	@Override
	public void open() {
	}

	@Override
	public void close() {
	}

	@Override
	public @NotNull List<VehicleEntity> loadSpawned() {
		List<VehicleEntity> vehicles = new ArrayList<>();
		if (!spawned.exists()) return vehicles;

		for (Object entry : YamlConfiguration.loadConfiguration(spawned).getList("data", new ArrayList<>())) {
			if (entry instanceof VehicleEntity) vehicles.add((VehicleEntity) entry);
		}
		return vehicles;
	}

	@Override
	public void saveSpawned(@NotNull Map<String, Map<String, Object>> vehicles) throws IOException {
		List<Map<String, Object>> list = new ArrayList<>();
		for (Map<String, Object> vehicle : vehicles.values()) {
			Map<String, Object> data = new LinkedHashMap<>();
			data.put(ConfigurationSerialization.SERIALIZED_TYPE_KEY, ConfigurationSerialization.getAlias(VehicleEntity.class));
			data.putAll(vehicle);
			list.add(data);
		}

		YamlConfiguration yaml = new YamlConfiguration();
		yaml.set("data", list);
		save(yaml, spawned);
	}

	@Override
	public void saveSpawned(@NotNull String id, @NotNull Map<String, Object> vehicle) {
		// The whole file is written a moment later
	}

	@Override
	public @NotNull List<UnlockedVehicle> loadGarage(@NotNull UUID owner) {
		File file = getFile(owner);
		List<UnlockedVehicle> vehicles = new ArrayList<>();
		if (!file.exists()) return vehicles;

		for (Object entry : YamlConfiguration.loadConfiguration(file).getList("unlockedVehicles", new ArrayList<>())) {
			if (entry instanceof UnlockedVehicle) vehicles.add((UnlockedVehicle) entry);
		}
		return vehicles;
	}

	@Override
	public void saveGarage(@NotNull UUID owner, @NotNull List<UnlockedVehicle> vehicles) throws IOException {
		File file = getFile(owner);
		YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
		yaml.set("unlockedVehicles", vehicles);
		save(yaml, file);
	}

	@Override
	public @NotNull Set<UUID> getGarageOwners() {
		Set<UUID> owners = new HashSet<>();
		File[] files = players.listFiles((dir, name) -> name.endsWith(".yml"));
		if (files == null) return owners;

		for (File file : files) {
			try {
				owners.add(UUID.fromString(file.getName().substring(0, file.getName().length() - 4)));
			} catch (IllegalArgumentException ignored) { // Not a player file
			}
		}
		return owners;
	}

	private @NotNull File getFile(@NotNull UUID owner) {
		return new File(players, owner + ".yml");
	}

	/**
	 * Replaces the file only once it is fully written, so it is never left half written by a crash.
	 */
	private static void save(@NotNull YamlConfiguration yaml, @NotNull File file) throws IOException {
		Path target = file.toPath();
		Path temp = target.resolveSibling(file.getName() + ".tmp");
		Files.write(temp, yaml.saveToString().getBytes(StandardCharsets.UTF_8));
		try {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
