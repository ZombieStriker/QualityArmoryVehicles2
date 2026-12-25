package me.zombie_striker.qav;

import me.zombie_striker.qav.upgrades.Livery;
import me.zombie_striker.qav.upgrades.Upgrade;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What makes a vehicle different from the others of the same type. It follows the vehicle in the garage and in its item.
 */
public class VehicleProperties {
	private static final int WHITE = 0xF0F0F0;

	private double distance = 0;
	private final Map<Upgrade, Integer> upgrades = new EnumMap<>(Upgrade.class);
	private boolean painted = false;
	private int color = WHITE;
	private int accent = WHITE;
	private Livery livery = Livery.NONE;
	private String plate = null;

	public VehicleProperties() {
	}

	public VehicleProperties(@Nullable Map<?, ?> data) {
		if (data == null) return;
		if (data.get("distance") instanceof Number) distance = ((Number) data.get("distance")).doubleValue();
		if (data.get("plate") instanceof String) plate = (String) data.get("plate");
		if (data.get("upgrades") instanceof Map) {
			for (Upgrade upgrade : Upgrade.values()) {
				Object level = ((Map<?, ?>) data.get("upgrades")).get(upgrade.getKey());
				if (level instanceof Number) setLevel(upgrade, ((Number) level).intValue());
			}
		}
		if (data.get("paint") instanceof Map) {
			Map<?, ?> paint = (Map<?, ?>) data.get("paint");
			setPaint(paint.get("color") instanceof Number ? ((Number) paint.get("color")).intValue() : WHITE,
					paint.get("accent") instanceof Number ? ((Number) paint.get("accent")).intValue() : WHITE,
					Livery.byName(String.valueOf(paint.get("livery"))));
		}
	}

	public @NotNull VehicleProperties copy() {
		return new VehicleProperties(serialize());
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

	/**
	 * @return the level of an upgrade, 0 if it was not bought
	 */
	public int getLevel(@NotNull Upgrade upgrade) {
		return upgrades.getOrDefault(upgrade, 0);
	}

	public void setLevel(@NotNull Upgrade upgrade, int level) {
		if (level <= 0) upgrades.remove(upgrade);
		else upgrades.put(upgrade, level);
	}

	public boolean isPainted() {
		return painted;
	}

	/**
	 * @return the RGB color of the bodywork
	 */
	public int getColor() {
		return color;
	}

	/**
	 * @return the RGB color of the livery
	 */
	public int getAccent() {
		return accent;
	}

	public @NotNull Livery getLivery() {
		return livery;
	}

	public void setPaint(int color, int accent, @NotNull Livery livery) {
		this.painted = true;
		this.color = color;
		this.accent = accent;
		this.livery = livery;
	}

	/**
	 * Restores the original look of the vehicle.
	 */
	public void removePaint() {
		painted = false;
		color = accent = WHITE;
		livery = Livery.NONE;
	}

	public @Nullable String getPlate() {
		return plate;
	}

	public void setPlate(@Nullable String plate) {
		this.plate = plate == null || plate.isEmpty() ? null : plate;
	}

	public @NotNull Map<String, Object> serialize() {
		Map<String, Object> data = new LinkedHashMap<>();
		if (distance > 0) data.put("distance", Math.round(distance * 10) / 10.0);
		if (plate != null) data.put("plate", plate);
		if (!upgrades.isEmpty()) {
			Map<String, Object> levels = new LinkedHashMap<>();
			upgrades.forEach((upgrade, level) -> levels.put(upgrade.getKey(), level));
			data.put("upgrades", levels);
		}
		if (painted) {
			Map<String, Object> paint = new LinkedHashMap<>();
			paint.put("color", color);
			paint.put("accent", accent);
			paint.put("livery", livery.name());
			data.put("paint", paint);
		}
		return data;
	}
}
