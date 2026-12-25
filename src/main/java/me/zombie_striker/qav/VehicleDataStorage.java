package me.zombie_striker.qav;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.util.SchedulerUtil;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.Map;

/**
 * Saves the spawned vehicles while the server is running, so a crash does not lose them.
 * <p>
 * Every vehicle takes a snapshot of itself on the thread owning it (see {@link VehicleEntity#getSnapshot()}),
 * the snapshots are then written by an async task. The file is replaced only once it is fully written.
 */
public final class VehicleDataStorage {
	private final File file;
	private volatile boolean dirty = false;
	private volatile boolean closed = false;
	private long lastSave = System.currentTimeMillis();

	public VehicleDataStorage(@NotNull File file) {
		this.file = file;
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

			List<Map<String, Object>> snapshots = new ArrayList<>();
			for (VehicleEntity ve : Main.vehicles) {
				// Not ticked yet: try again on the next run instead of losing it
				if (ve.isDisplayOnly() || ve.isTrackAutomatic()) continue;
				if (ve.getSnapshot() == null) {
					dirty = true;
					continue;
				}
				snapshots.add(ve.getSnapshot());
			}
			write(snapshots, false);
		}, 40L, 40L);
	}

	/**
	 * Saves the vehicles as soon as possible, used when a vehicle is spawned or removed.
	 */
	public void markDirty() {
		dirty = true;
	}

	/**
	 * Saves the current state of the vehicles and stops the autosave.
	 */
	public void close() {
		List<Map<String, Object>> snapshots = new ArrayList<>();
		for (VehicleEntity ve : Main.vehicles) {
			if (ve == null) continue;
			ve.updateSnapshot();
			if (ve.getSnapshot() != null) snapshots.add(ve.getSnapshot());
		}
		write(snapshots, true);
	}

	private synchronized void write(@NotNull List<Map<String, Object>> snapshots, boolean close) {
		if (closed) return;
		closed = close;

		YamlConfiguration yaml = new YamlConfiguration();
		yaml.set("data", snapshots);
		Path target = file.toPath();
		Path temp = target.resolveSibling(file.getName() + ".tmp");
		try {
			Files.write(temp, yaml.saveToString().getBytes(StandardCharsets.UTF_8));
			try {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException | RuntimeException e) {
			QualityArmoryVehicles.getPlugin().getLogger().log(Level.SEVERE, "Failed to save the vehicles", e);
		}
	}
}
