package me.zombie_striker.qav.upgrades;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.VehicleProperties;
import me.zombie_striker.qav.vehicles.*;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The parts of a vehicle that can be improved. The prices are a percentage of the price of the vehicle.
 */
public enum Upgrade {
	/** Speed and acceleration */
	ENGINE(MenuIcon.ENGINE, 0.1, 20, 35, 60),
	/** Maximum health */
	ARMOR(MenuIcon.ARMOR, 0.25, 15, 30, 50),
	/** Fuel capacity */
	TANK(MenuIcon.TANK, 0.35, 8, 15, 25),
	/** Steering and grip on bad terrains */
	TIRES(MenuIcon.TIRES, 0.12, 10, 20, 30),
	/** Rows added to the trunk */
	TRUNK(MenuIcon.TRUNK, 1, 10, 20, 35);

	public static final int MAX_LEVEL = 3;
	private static final int MAX_TRUNK = 54;

	private final MenuIcon icon;
	private final double defaultBonus;
	private final List<Integer> defaultPrices;
	private boolean enabled = true;
	private double bonus;
	private List<Integer> prices;

	Upgrade(MenuIcon icon, double bonus, Integer... prices) {
		this.icon = icon;
		this.defaultBonus = this.bonus = bonus;
		this.defaultPrices = this.prices = Arrays.asList(prices);
	}

	/**
	 * Reads the "upgrades" section of the config
	 */
	public static void loadAll() {
		for (Upgrade upgrade : values()) {
			String path = "upgrades." + upgrade.getKey() + ".";
			upgrade.enabled = (boolean) Main.a(path + "enabled", true);
			upgrade.bonus = ((Number) Main.a(path + "bonusPerLevel", upgrade.defaultBonus)).doubleValue();

			List<Integer> prices = new ArrayList<>();
			for (Object price : (List<?>) Main.a(path + "pricePercentages", upgrade.defaultPrices)) {
				if (price instanceof Number) prices.add(((Number) price).intValue());
			}
			upgrade.prices = prices.isEmpty() ? upgrade.defaultPrices : prices;
		}
	}

	public @NotNull String getKey() {
		return name().toLowerCase();
	}

	public @NotNull MenuIcon getIcon() {
		return icon;
	}

	/**
	 * @return the value added by every level: a fraction, or the rows of the trunk
	 */
	public double getBonus() {
		return bonus;
	}

	/**
	 * @return true if this upgrade does something on this type of vehicle
	 */
	public boolean isAvailable(@NotNull AbstractVehicle type) {
		if (!enabled) return false;
		switch (this) {
			case ENGINE:
				return !(type instanceof AbstractCarriage);
			case ARMOR:
				return type.getMaxHealth() < Integer.MAX_VALUE;
			case TANK:
				return type.enableFuel();
			case TIRES:
				return type instanceof AbstractCar && !(type instanceof AbstractDrill);
			case TRUNK:
				return Main.enableTrunks && type.getTrunkSize() > 0 && type.getTrunkSize() < MAX_TRUNK;
			default:
				return true;
		}
	}

	/**
	 * @return the last level that can be bought
	 */
	public int getMaxLevel(@NotNull AbstractVehicle type) {
		if (this == TRUNK && bonus > 0)
			return (int) Math.min(prices.size(), Math.ceil((MAX_TRUNK - type.getTrunkSize()) / (9 * bonus)));
		return Math.min(MAX_LEVEL, prices.size());
	}

	/**
	 * @param level the level to buy, starting from 1
	 */
	public int getPrice(@NotNull AbstractVehicle type, int level) {
		int percentage = prices.get(Math.max(0, Math.min(prices.size(), level) - 1));
		return (int) Math.max(1, (long) type.getCost() * percentage / 100);
	}

	/**
	 * @return the value to multiply the statistic of the vehicle by
	 */
	public double getMultiplier(@NotNull VehicleProperties properties) {
		return 1 + bonus * properties.getLevel(this);
	}

	/**
	 * @return the slots of the trunk with its upgrades
	 */
	public static int getTrunkSize(@NotNull AbstractVehicle type, @NotNull VehicleProperties properties) {
		if (type.getTrunkSize() <= 0) return type.getTrunkSize();
		int added = (int) (TRUNK.bonus * properties.getLevel(TRUNK)) * 9;
		return Math.max(type.getTrunkSize(), Math.min(MAX_TRUNK, type.getTrunkSize() + added));
	}

	public static double getMaxHealth(@NotNull AbstractVehicle type, @NotNull VehicleProperties properties) {
		if (type.getMaxHealth() >= Integer.MAX_VALUE) return type.getMaxHealth();
		return Math.round(type.getMaxHealth() * ARMOR.getMultiplier(properties));
	}
}
