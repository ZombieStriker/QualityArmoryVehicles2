package me.zombie_striker.qav.render;

import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where a license plate is on the model of a vehicle. It uses the same axes of the hitbox: +X points to the front of the
 * vehicle, +Y up and +Z to the right.
 */
public final class PlateSpot {
	private final Vector position;
	private final double width;
	private final double height;
	private final double rotation;

	/**
	 * @param position the center of the plate
	 * @param rotation in degrees: 0 for the front of the vehicle, 180 for the back
	 */
	public PlateSpot(@NotNull Vector position, double width, double height, double rotation) {
		this.position = position.clone();
		this.width = width;
		this.height = height;
		this.rotation = rotation;
	}

	/**
	 * @return the plate, or null if the size is missing or invalid
	 */
	public static @Nullable PlateSpot fromConfig(@NotNull Map<?, ?> map) {
		double width = number(map.get("width")), height = number(map.get("height"));
		if (!(width > 0) || !(height > 0)) return null;
		return new PlateSpot(new Vector(number(map.get("x")), number(map.get("y")), number(map.get("z"))), width, height, number(map.get("rotation")));
	}

	public @NotNull Map<String, Object> toConfig() {
		Map<String, Object> values = new LinkedHashMap<>();
		values.put("x", position.getX());
		values.put("y", position.getY());
		values.put("z", position.getZ());
		values.put("width", width);
		values.put("height", height);
		values.put("rotation", rotation);
		return values;
	}

	private static double number(Object value) {
		return value instanceof Number ? ((Number) value).doubleValue() : 0;
	}

	public @NotNull Vector getPosition() {
		return position.clone();
	}

	public double getWidth() {
		return width;
	}

	public double getHeight() {
		return height;
	}

	public double getRotation() {
		return rotation;
	}
}
