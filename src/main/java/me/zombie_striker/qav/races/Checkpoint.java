package me.zombie_striker.qav.races;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

/**
 * A gate of a race, or a place of the starting grid.
 */
public final class Checkpoint {
	private static final double BELOW = 4;

	private final double x, y, z, width;
	private final float yaw;

	/**
	 * @param yaw   the direction the gate must be crossed in
	 * @param width the blocks between the posts
	 */
	public Checkpoint(double x, double y, double z, float yaw, double width) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.width = width;
	}

	static @NotNull Checkpoint load(@NotNull ConfigurationSection c) {
		return new Checkpoint(c.getDouble("x"), c.getDouble("y"), c.getDouble("z"), (float) c.getDouble("yaw"), c.getDouble("width", 10));
	}

	void save(@NotNull ConfigurationSection c) {
		c.set("x", x);
		c.set("y", y);
		c.set("z", z);
		c.set("yaw", yaw);
		if (width > 0) c.set("width", width);
	}

	public @NotNull Location toLocation(@NotNull World world) {
		return new Location(world, x, y, z, yaw, 0);
	}

	public double getWidth() {
		return width;
	}

	/**
	 * @return the direction the gate must be crossed in
	 */
	public @NotNull Vector getDirection() {
		double radians = Math.toRadians(yaw);
		return new Vector(-Math.sin(radians), 0, Math.cos(radians));
	}

	/**
	 * @return how much of the movement was done before crossing the gate, from 0 to 1, or -1 if it was not crossed
	 */
	double cross(@NotNull Location from, @NotNull Location to) {
		double before = ahead(from), after = ahead(to);
		if (before >= 0 || after < 0) return -1;
		double part = before / (before - after);

		double cx = from.getX() + (to.getX() - from.getX()) * part - x;
		double cy = from.getY() + (to.getY() - from.getY()) * part - y;
		double cz = from.getZ() + (to.getZ() - from.getZ()) * part - z;
		Vector direction = getDirection();
		double side = cx * -direction.getZ() + cz * direction.getX();
		if (Math.abs(side) > width / 2 + 0.5 || cy < -BELOW || cy > Math.max(8, width)) return -1;
		return part;
	}

	private double ahead(Location location) {
		Vector direction = getDirection();
		return (location.getX() - x) * direction.getX() + (location.getZ() - z) * direction.getZ();
	}

	double distance(@NotNull Location location) {
		double dx = location.getX() - x, dy = location.getY() - y, dz = location.getZ() - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}
}
