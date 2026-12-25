package me.zombie_striker.qav.storage;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.UnlockedVehicle;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

/**
 * Keeps the garages of the online players in memory and saves everything on its own thread, so the server never waits
 * for the disk or the database. The spawned vehicles are saved while the server is running: every vehicle takes a
 * snapshot of itself on the thread owning it (see {@link VehicleEntity#getSnapshot()}).
 */
public final class VehicleRepository implements Listener {
	private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "QualityArmoryVehicles Storage");
		thread.setDaemon(true);
		return thread;
	});
	private final Map<UUID, List<UnlockedVehicle>> garages = new ConcurrentHashMap<>();
	private final List<VehicleEntity> loading = new CopyOnWriteArrayList<>();
	private VehicleStorage storage;
	private @Nullable File importedFile;
	private volatile boolean loaded = false;
	private volatile boolean dirty = false;
	private long lastSave = System.currentTimeMillis();

	/**
	 * Opens the storage chosen in the config. The files are used if the server has no driver for the database.
	 *
	 * @throws Exception if the database can't be used
	 */
	public void open(@NotNull File folder, @NotNull File spawnedFile, @NotNull File players) throws Exception {
		String type = String.valueOf(Main.a("storage.type", "SQLITE")).toUpperCase(Locale.ROOT);
		String server = String.valueOf(Main.a("storage.serverName", "default"));
		Main.a("storage.mysql.host", "localhost");
		Main.a("storage.mysql.port", 3306);
		Main.a("storage.mysql.database", "minecraft");
		Main.a("storage.mysql.username", "root");
		Main.a("storage.mysql.password", "");
		Main.a("storage.mysql.useSSL", false);
		Main.a("storage.mysql.tablePrefix", "qav_");

		VehicleStorage files = new YamlStorage(spawnedFile, players);
		storage = files;
		if (type.equals("YAML")) return;

		try {
			ConfigurationSection mysql = QualityArmoryVehicles.getPlugin().getConfig().getConfigurationSection("storage.mysql");
			VehicleStorage sql = type.equals("MYSQL") && mysql != null
					? SqlStorage.mysql(mysql, server, files)
					: SqlStorage.sqlite(new File(folder, "vehicles.db"), files);
			sql.open();
			storage = sql;
			if (spawnedFile.exists()) importedFile = spawnedFile;
		} catch (ClassNotFoundException | LinkageError e) {
			QualityArmoryVehicles.getPlugin().getLogger().warning("This server does not include a driver for the " + type
					+ " storage, the vehicles will be saved in the YAML files");
		}
	}

	/**
	 * Loads and spawns the vehicles saved in the world.
	 */
	public @NotNull List<VehicleEntity> loadSpawned() {
		try {
			List<VehicleEntity> vehicles = new ArrayList<>(storage.loadSpawned());
			if (importedFile != null) {
				// Saved by an older version, or while the database was not working
				vehicles.addAll(new YamlStorage(importedFile, importedFile.getParentFile()).loadSpawned());
				dirty = true;
			}
			loading.addAll(vehicles);
			loaded = true;
			return vehicles;
		} catch (Exception e) {
			// Never save after a failed load: it would remove the vehicles that were not loaded
			QualityArmoryVehicles.getPlugin().getLogger().log(Level.SEVERE, "Could not load the spawned vehicles, they will not be saved", e);
			return new ArrayList<>();
		}
	}

	/**
	 * Starts the autosave.
	 *
	 * @param intervalSeconds the time between two saves. Vehicles spawned and removed are always saved within a few seconds.
	 */
	public void start(int intervalSeconds) {
		SchedulerUtil.scheduler().runTimerAsync(() -> {
			long now = System.currentTimeMillis();
			if (!dirty && (intervalSeconds <= 0 || now - lastSave < intervalSeconds * 1000L)) return;
			dirty = false;
			lastSave = now;
			execute(this::saveSpawned);
		}, 40L, 40L);
	}

	private void saveSpawned() throws Exception {
		if (!loaded) return;
		loading.removeIf(ve -> !ve.isLoading());
		if (!loading.isEmpty()) {
			// The vehicles not spawned yet would be removed
			dirty = true;
			return;
		}

		Map<String, Map<String, Object>> snapshots = new LinkedHashMap<>();
		for (VehicleEntity ve : Main.vehicles) {
			if (ve.isDisplayOnly() || ve.isTrackAutomatic()) continue;
			Map<String, Object> snapshot = ve.getSnapshot();
			if (snapshot == null) {
				// Not ticked yet: try again on the next run instead of losing it
				if (!ve.isInvalid()) dirty = true;
				continue;
			}
			snapshots.put(ve.getVehicleUUID().toString(), snapshot);
		}
		storage.saveSpawned(snapshots);

		if (importedFile != null) {
			File done = new File(importedFile.getParentFile(), importedFile.getName() + ".imported");
			if (done.delete() | importedFile.renameTo(done)) importedFile = null;
		}
	}

	/**
	 * Saves the spawned vehicles as soon as possible, used when a vehicle is spawned or removed.
	 */
	public void markDirty() {
		dirty = true;
	}

	/**
	 * Saves the current state of the vehicles, waits for everything to be written and closes the storage.
	 */
	public void close() {
		for (VehicleEntity ve : Main.vehicles) {
			if (ve != null) ve.updateSnapshot();
		}
		execute(this::saveSpawned);
		execute(() -> storage.close());
		executor.shutdown();
		try {
			if (!executor.awaitTermination(30, TimeUnit.SECONDS))
				QualityArmoryVehicles.getPlugin().getLogger().severe("The storage is not responding, some vehicles may not be saved");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * @return a copy of the vehicles in the garage. Waits for the storage if the player is not online.
	 */
	public @NotNull List<UnlockedVehicle> getGarage(@NotNull UUID owner) {
		List<UnlockedVehicle> garage = garages.get(owner);
		if (garage == null) garage = load(owner);
		unloadIfOffline(owner);
		return new ArrayList<>(garage);
	}

	/**
	 * Changes the vehicles in the garage of a player.
	 *
	 * @param change receives a copy of the vehicles and returns the new ones
	 */
	public void updateGarage(@NotNull UUID owner, @NotNull UnaryOperator<List<UnlockedVehicle>> change) {
		List<UnlockedVehicle> updated;
		do {
			if (!garages.containsKey(owner)) load(owner);
			// Null if it was unloaded in the meantime: it must be loaded again instead of starting from an empty one
			updated = garages.computeIfPresent(owner, (key, current) -> {
				List<UnlockedVehicle> list = Collections.unmodifiableList(new ArrayList<>(change.apply(new ArrayList<>(current))));

				// The vehicles are copied: they can change before they are saved. Queued here to keep the order of the changes.
				List<UnlockedVehicle> copy = new ArrayList<>();
				for (UnlockedVehicle vehicle : list) copy.add(vehicle.copy());
				execute(() -> storage.saveGarage(owner, copy));
				return list;
			});
		} while (updated == null);
		unloadIfOffline(owner);
	}

	/**
	 * Another server can change the garage of a player that is not here. Queued to run after the changes are saved.
	 */
	private void unloadIfOffline(@NotNull UUID owner) {
		if (Bukkit.getPlayer(owner) != null) return;
		execute(() -> {
			if (Bukkit.getPlayer(owner) == null) garages.remove(owner);
		});
	}

	/**
	 * Saves a vehicle taken from the garage right away, before it is removed from the garage.
	 */
	public void saveNow(@NotNull VehicleEntity ve) {
		ve.updateSnapshot();
		Map<String, Object> snapshot = ve.getSnapshot();
		if (snapshot == null || !loaded) return;
		execute(() -> storage.saveSpawned(ve.getVehicleUUID().toString(), snapshot));
		markDirty();
	}

	/**
	 * @return the players with at least a vehicle in the garage. Waits for the storage, use it on another thread.
	 */
	public @NotNull Set<UUID> getGarageOwners() {
		Set<UUID> owners = new HashSet<>(garages.keySet());
		owners.addAll(call(() -> storage.getGarageOwners(), Collections.emptySet()));
		return owners;
	}

	private @NotNull List<UnlockedVehicle> load(@NotNull UUID owner) {
		List<UnlockedVehicle> garage = call(() -> storage.loadGarage(owner), null);
		if (garage == null) throw new IllegalStateException("The garage of " + owner + " could not be loaded");
		List<UnlockedVehicle> previous = garages.putIfAbsent(owner, Collections.unmodifiableList(garage));
		return previous == null ? garage : previous;
	}

	private void execute(@NotNull StorageTask task) {
		try {
			executor.execute(() -> {
				try {
					task.run();
				} catch (Exception e) {
					QualityArmoryVehicles.getPlugin().getLogger().log(Level.SEVERE, "Failed to save the vehicles", e);
				}
			});
		} catch (RejectedExecutionException ignored) { // Closed
		}
	}

	private <T> T call(@NotNull Callable<T> task, T fallback) {
		try {
			return executor.submit(task).get(15, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (ExecutionException | TimeoutException | RejectedExecutionException e) {
			QualityArmoryVehicles.getPlugin().getLogger().log(Level.SEVERE, "Failed to load the vehicles", e);
		}
		return fallback;
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onPreLogin(AsyncPlayerPreLoginEvent e) {
		if (e.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
		// Another server may have changed it
		if (Bukkit.getPlayer(e.getUniqueId()) == null) garages.remove(e.getUniqueId());
		try {
			load(e.getUniqueId());
		} catch (IllegalStateException ignored) { // Already logged, tried again when it is needed
		}
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onQuit(PlayerQuitEvent e) {
		UUID player = e.getPlayer().getUniqueId();
		execute(() -> {
			if (Bukkit.getPlayer(player) == null) garages.remove(player);
		});
	}

	@FunctionalInterface
	private interface StorageTask {
		void run() throws Exception;
	}
}
