package me.zombie_striker.qav.races;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.util.Vector;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.List;
import java.util.UUID;

/**
 * The checkpoints, the settings and the best times of a race. The last checkpoint is the finish line of every lap.
 */
public final class RaceTrack {
	public static final double DEFAULT_WIDTH = 10;
	private static final int MAX_RECORDS = 50;

	private final String name, world;
	private final List<Checkpoint> checkpoints = new CopyOnWriteArrayList<>();
	private final List<Checkpoint> grid = new CopyOnWriteArrayList<>();
	private final List<RaceRecord> records = new CopyOnWriteArrayList<>();
	private List<String> winnerCommands = new ArrayList<>();
	private int laps = 1, minPlayers = 1, fee = 0, prize = 0;
	private String vehicle;

	RaceTrack(@NotNull String name, @NotNull String world) {
		this.name = name;
		this.world = world;
	}

	static @Nullable RaceTrack load(@NotNull ConfigurationSection c) {
		String world = c.getString("world");
		if (world == null) return null;

		RaceTrack track = new RaceTrack(c.getName(), world);
		track.setLaps(c.getInt("laps", 1));
		track.setMinPlayers(c.getInt("minPlayers", 1));
		track.setFee(c.getInt("fee"));
		track.setPrize(c.getInt("prize"));
		track.vehicle = c.getString("vehicle");
		track.winnerCommands = c.getStringList("winnerCommands");
		forEach(c, "checkpoints", section -> track.checkpoints.add(Checkpoint.load(section)));
		forEach(c, "grid", section -> track.grid.add(Checkpoint.load(section)));
		forEach(c, "records", section -> track.records.add(RaceRecord.load(section)));
		return track;
	}

	private static void forEach(ConfigurationSection c, String path, Consumer<ConfigurationSection> action) {
		ConfigurationSection list = c.getConfigurationSection(path);
		if (list == null) return;
		for (String key : list.getKeys(false)) {
			ConfigurationSection section = list.getConfigurationSection(key);
			if (section != null) action.accept(section);
		}
	}

	void save(@NotNull ConfigurationSection c) {
		c.set("world", world);
		c.set("laps", laps);
		c.set("minPlayers", minPlayers);
		c.set("fee", fee);
		c.set("prize", prize);
		c.set("vehicle", vehicle);
		c.set("winnerCommands", winnerCommands);
		int i = 0;
		for (Checkpoint checkpoint : checkpoints) checkpoint.save(c.createSection("checkpoints." + i++));
		i = 0;
		for (Checkpoint place : grid) place.save(c.createSection("grid." + i++));
		for (RaceRecord record : records) record.save(c.createSection("records." + record.getPlayer()));
	}

	public @NotNull String getName() {
		return name;
	}

	public @Nullable World getWorld() {
		return Bukkit.getWorld(world);
	}

	public @NotNull List<Checkpoint> getCheckpoints() {
		return checkpoints;
	}

	/**
	 * @return where the vehicles start
	 */
	public @NotNull List<Checkpoint> getGrid() {
		return grid;
	}

	/**
	 * @return true if there is everything needed to race. With a single checkpoint, a lap would only be crossing it again
	 */
	public boolean isReady() {
		return checkpoints.size() >= (laps > 1 ? 2 : 1) && !grid.isEmpty() && getWorld() != null;
	}

	/**
	 * @return the blocks to drive in a lap, in a straight line between the checkpoints
	 */
	public int getLength() {
		double length = 0;
		Vector last = grid.isEmpty() ? null : grid.get(0).toLocation(null).toVector();
		for (Checkpoint checkpoint : checkpoints) {
			Vector next = checkpoint.toLocation(null).toVector();
			if (last != null) length += last.distance(next);
			last = next;
		}
		return (int) Math.round(length);
	}

	public int getLaps() {
		return laps;
	}

	public void setLaps(int laps) {
		this.laps = Math.max(1, Math.min(100, laps));
	}

	public int getMinPlayers() {
		return minPlayers;
	}

	/**
	 * @return the players needed to start, never more than the starting places
	 */
	public int getNeededPlayers() {
		return Math.min(minPlayers, Math.max(1, grid.size()));
	}

	public void setMinPlayers(int minPlayers) {
		this.minPlayers = Math.max(1, minPlayers);
	}

	public int getFee() {
		return fee;
	}

	public void setFee(int fee) {
		this.fee = Math.max(0, fee);
	}

	/**
	 * @return the money added to the fees of the players, only when there is more than one
	 */
	public int getPrize() {
		return prize;
	}

	public void setPrize(int prize) {
		this.prize = Math.max(0, prize);
	}

	/**
	 * @return the name of the only vehicle allowed, null for all of them
	 */
	public @Nullable String getVehicle() {
		return vehicle;
	}

	public void setVehicle(@Nullable String vehicle) {
		this.vehicle = vehicle;
	}

	/**
	 * @return the commands run by the console for who wins against other players
	 */
	public @NotNull List<String> getWinnerCommands() {
		return winnerCommands;
	}

	/**
	 * @return the best time of every player, the fastest first
	 */
	public @NotNull List<RaceRecord> getRecords() {
		return records;
	}

	public @Nullable RaceRecord getRecord(@NotNull UUID player) {
		for (RaceRecord record : records) if (record.getPlayer().equals(player)) return record;
		return null;
	}

	/**
	 * @return true if it is better than the previous one of the player
	 */
	synchronized boolean addRecord(@NotNull RaceRecord record) {
		RaceRecord old = getRecord(record.getPlayer());
		if (old != null && old.getMillis() <= record.getMillis()) return false;

		List<RaceRecord> sorted = new ArrayList<>(records);
		sorted.remove(old);
		sorted.add(record);
		sorted.sort(Comparator.comparingLong(RaceRecord::getMillis));
		records.clear();
		records.addAll(sorted.subList(0, Math.min(MAX_RECORDS, sorted.size())));
		return true;
	}
}
