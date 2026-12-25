package me.zombie_striker.qav.storage;

import me.zombie_striker.qav.UnlockedVehicle;
import me.zombie_striker.qav.VehicleEntity;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Where the vehicles are saved. Every method is called by the thread of the {@link VehicleRepository}, one at a time,
 * except {@link #loadSpawned()} that is called while the server is starting.
 */
interface VehicleStorage {

	void open() throws Exception;

	void close() throws Exception;

	/**
	 * Loads and spawns the vehicles of this server. Vehicles that can't be loaded now, because their world or type
	 * is missing, are kept in the storage.
	 */
	@NotNull List<VehicleEntity> loadSpawned() throws Exception;

	/**
	 * Replaces the spawned vehicles of this server.
	 *
	 * @param vehicles the states of the vehicles, by the ID of the vehicle
	 */
	void saveSpawned(@NotNull Map<String, Map<String, Object>> vehicles) throws Exception;

	/**
	 * Saves a vehicle that has just been spawned from the garage.
	 */
	void saveSpawned(@NotNull String id, @NotNull Map<String, Object> vehicle) throws Exception;

	@NotNull List<UnlockedVehicle> loadGarage(@NotNull UUID owner) throws Exception;

	/**
	 * Replaces the vehicles in the garage of a player.
	 */
	void saveGarage(@NotNull UUID owner, @NotNull List<UnlockedVehicle> vehicles) throws Exception;

	/**
	 * @return the players with at least a vehicle in the garage
	 */
	@NotNull Set<UUID> getGarageOwners() throws Exception;
}
