package me.zombie_striker.qav.races;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The best time of a player.
 */
public final class RaceRecord {
	private final UUID player;
	private final String name, vehicle;
	private final long millis;
	private final List<Long> splits;

	/**
	 * @param splits the time at every checkpoint
	 */
	RaceRecord(@NotNull UUID player, @NotNull String name, @NotNull String vehicle, long millis, @NotNull List<Long> splits) {
		this.player = player;
		this.name = name;
		this.vehicle = vehicle;
		this.millis = millis;
		this.splits = new ArrayList<>(splits);
	}

	static @NotNull RaceRecord load(@NotNull ConfigurationSection c) {
		return new RaceRecord(UUID.fromString(c.getName()), c.getString("name", "?"), c.getString("vehicle", "?"), c.getLong("time"), c.getLongList("splits"));
	}

	void save(@NotNull ConfigurationSection c) {
		c.set("name", name);
		c.set("vehicle", vehicle);
		c.set("time", millis);
		c.set("splits", splits);
	}

	public @NotNull UUID getPlayer() {
		return player;
	}

	public @NotNull String getName() {
		return name;
	}

	/**
	 * @return the display name of the vehicle
	 */
	public @NotNull String getVehicle() {
		return vehicle;
	}

	public long getMillis() {
		return millis;
	}

	/**
	 * @return the time at a checkpoint, -1 if it is unknown
	 */
	long getSplit(int index) {
		return index < splits.size() ? splits.get(index) : -1;
	}

	/**
	 * @return a time like 1:23.456
	 */
	public static @NotNull String format(long millis) {
		return String.format("%d:%02d.%03d", millis / 60000, millis / 1000 % 60, millis % 1000);
	}
}
