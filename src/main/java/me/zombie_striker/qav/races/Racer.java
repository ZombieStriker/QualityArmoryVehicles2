package me.zombie_striker.qav.races;

import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A player that takes part in a race.
 */
final class Racer {
	final Player player;
	final VehicleEntity vehicle;
	/** The time at every checkpoint */
	final List<Long> splits = new ArrayList<>();
	/** Where the vehicle was the last tick */
	Location last;
	int place, paid;
	/** -1 until the end */
	long finish = -1;
	long lapStart, bestLap = Long.MAX_VALUE, respawn;
	int ticksOut;
	boolean retired;

	Racer(@NotNull Player player, @NotNull VehicleEntity vehicle) {
		this.player = player;
		this.vehicle = vehicle;
	}

	boolean isRacing() {
		return finish < 0 && !retired;
	}

	int getNext(@NotNull RaceTrack track) {
		return splits.size() % track.getCheckpoints().size();
	}

	int getLap(@NotNull RaceTrack track) {
		return Math.min(track.getLaps(), splits.size() / track.getCheckpoints().size() + 1);
	}

	/**
	 * @return where the vehicle is, null if it does not exist anymore
	 */
	@Nullable Location getLocation() {
		return vehicle.isInvalid() || vehicle.getDriverSeat() == null ? null : vehicle.getDriverSeat().getLocation();
	}

	boolean isDriving() {
		return player.equals(vehicle.getDriver());
	}
}
