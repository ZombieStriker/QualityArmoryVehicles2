package me.zombie_striker.qav.editor;

import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.jetbrains.annotations.NotNull;

import java.util.function.ObjDoubleConsumer;
import java.util.function.ToDoubleFunction;

/**
 * The numbers of the vehicle files that can be changed with the editor.
 */
public enum EditorStat {
	SPEED("maxAcceleration", 0.01, 10, false, AbstractVehicle::getMaxSpeed, AbstractVehicle::setMaxSpeed),
	REVERSE("maxReverseAcceleration", 0, 10, false, AbstractVehicle::getMaxBackupSpeed, AbstractVehicle::setMaxBackupSpeed),
	ACCELERATION("baseAcceleration", 0.0001, 5, false, AbstractVehicle::getAcceleration, AbstractVehicle::setAccerlationSpeed),
	TURN("TurnSpeedInRadians", 0, 3, false, AbstractVehicle::getRotationDelta, AbstractVehicle::setTurnRate),
	HEALTH("maxHealth", 1, 1000000, false, AbstractVehicle::getMaxHealth, AbstractVehicle::setMaxHealth),
	FUEL("fuelCapacity", 1, 1000000, true, AbstractVehicle::getFuelCapacity, (type, value) -> type.setFuelCapacity((int) value)),
	TRUNK("trunksize", 0, 54, true, AbstractVehicle::getTrunkSize, (type, value) -> type.setTrunkSize((int) value)),
	COST("cost", 0, 1000000000, true, AbstractVehicle::getCost, (type, value) -> type.setPrice((int) value));

	private final String path;
	private final double min, max;
	private final boolean integer;
	private final ToDoubleFunction<AbstractVehicle> getter;
	private final ObjDoubleConsumer<AbstractVehicle> setter;

	EditorStat(String path, double min, double max, boolean integer, ToDoubleFunction<AbstractVehicle> getter, ObjDoubleConsumer<AbstractVehicle> setter) {
		this.path = path;
		this.min = min;
		this.max = max;
		this.integer = integer;
		this.getter = getter;
		this.setter = setter;
	}

	/**
	 * @return the option of the vehicle file
	 */
	public @NotNull String getPath() {
		return path;
	}

	public double get(@NotNull AbstractVehicle type) {
		return getter.applyAsDouble(type);
	}

	void set(@NotNull AbstractVehicle type, double value) {
		setter.accept(type, value);
	}

	@NotNull Object toConfig(double value) {
		if (integer) return (int) value;
		return value;
	}

	public boolean isValid(double value) {
		if (!(value >= min && value <= max) || integer && value != Math.rint(value)) return false;
		return this != TRUNK || value % 9 == 0;
	}

	public @NotNull String format(double value) {
		return integer ? String.valueOf((long) value) : String.valueOf(Math.round(value * 10000) / 10000d);
	}
}
