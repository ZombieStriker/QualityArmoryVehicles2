package me.zombie_striker.qav;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What makes a vehicle different from the others of the same type. It follows the vehicle in the garage and in its item.
 */
public class VehicleProperties {
	private double distance = 0;

	public VehicleProperties() {
	}

	public VehicleProperties(@Nullable Map<?, ?> data) {
		if (data == null) return;
		if (data.get("distance") instanceof Number) distance = ((Number) data.get("distance")).doubleValue();
	}

	/**
	 * @return the blocks travelled by the vehicle
	 */
	public double getDistance() {
		return distance;
	}

	public void addDistance(double blocks) {
		distance += blocks;
	}

	public @NotNull Map<String, Object> serialize() {
		Map<String, Object> data = new LinkedHashMap<>();
		if (distance > 0) data.put("distance", Math.round(distance * 10) / 10.0);
		return data;
	}
}
