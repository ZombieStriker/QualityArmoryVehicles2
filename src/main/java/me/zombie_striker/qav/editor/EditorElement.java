package me.zombie_striker.qav.editor;

import me.zombie_striker.qav.hitbox.HitboxBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A part of a vehicle that can be moved with the editor.
 */
public final class EditorElement {
	private final Kind kind;
	/** The name of the section of an attachment */
	private final String key;
	/** Forward, up, side and for the boxes length, height, width */
	private final double[] values;
	/** The old size of a seat, kept in the file */
	private int seatSize;

	private EditorElement(Kind kind, String key, double... values) {
		this.kind = kind;
		this.key = key;
		this.values = values;
		for (int i = 0; i < values.length; i++) values[i] = Math.round(values[i] * 10000) / 10000d;
	}

	static @NotNull EditorElement of(@NotNull Kind kind, @Nullable String key, @NotNull Vector position) {
		return new EditorElement(kind, key, position.getX(), position.getY(), position.getZ());
	}

	static @NotNull EditorElement seat(@NotNull Vector position, int size) {
		EditorElement element = of(Kind.SEAT, null, position);
		element.seatSize = size;
		return element;
	}

	static @NotNull EditorElement of(@NotNull HitboxBox box) {
		return new EditorElement(Kind.BOX, null, (box.getMinX() + box.getMaxX()) / 2, box.getMinY(), (box.getMinZ() + box.getMaxZ()) / 2,
				box.getLength(), box.getHeight(), box.getWidth());
	}

	/**
	 * @return the same element on the other side of the vehicle
	 */
	@NotNull EditorElement mirror(@Nullable String key) {
		EditorElement element = new EditorElement(kind, key, values.clone());
		element.seatSize = seatSize;
		// Something in the middle would be in the same place
		element.values[2] = Math.abs(values[2]) < 0.05 ? values[2] + 0.5 : -values[2];
		return element;
	}

	public @NotNull Kind getKind() {
		return kind;
	}

	@Nullable String getKey() {
		return key;
	}

	int getSeatSize() {
		return seatSize;
	}

	public double get(@NotNull Axis axis) {
		return values[axis.ordinal()];
	}

	void set(@NotNull Axis axis, double value) {
		if (axis.isSize()) value = Math.max(0.1, value);
		// The driver seat can't be under the vehicle
		if (kind == Kind.DRIVER && axis == Axis.UP) value = Math.max(0, value);
		values[axis.ordinal()] = Math.round(value * 1000) / 1000d;
	}

	void setPosition(@NotNull Vector position) {
		set(Axis.FORWARD, position.getX());
		set(Axis.UP, position.getY());
		set(Axis.SIDE, position.getZ());
	}

	@NotNull Vector getPosition() {
		return new Vector(values[0], values[1], values[2]);
	}

	@NotNull HitboxBox toBox() {
		return HitboxBox.of(values[3], values[5], values[4], values[0], values[1], values[2]);
	}

	boolean has(@NotNull Axis axis) {
		return axis.ordinal() < values.length;
	}

	public enum Kind {
		DRIVER, SEAT, BOX, ATTACHMENT
	}

	public enum Axis {
		FORWARD, UP, SIDE, LENGTH, HEIGHT, WIDTH;

		public boolean isSize() {
			return ordinal() >= LENGTH.ordinal();
		}
	}
}
