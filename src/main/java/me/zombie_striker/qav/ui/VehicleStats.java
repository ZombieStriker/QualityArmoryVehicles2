package me.zombie_striker.qav.ui;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.upgrades.Upgrade;
import me.zombie_striker.qav.VehicleProperties;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.ChatColor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes a vehicle in the menus.
 */
public final class VehicleStats {
	/** Blocks every tick to kilometers every hour */
	public static final double KMH = 72;
	private static final int BAR = 20;

	private VehicleStats() {
	}

	/**
	 * @return the statistics of a vehicle compared with the best one on the server
	 */
	public static @NotNull List<String> describe(@NotNull AbstractVehicle type, @NotNull VehicleProperties properties) {
		double fastest = 0.1, strongest = 1, turning = 0.01;
		for (AbstractVehicle other : Main.vehicleTypes) {
			fastest = Math.max(fastest, other.getMaxSpeed());
			if (other.getMaxHealth() < 100000) strongest = Math.max(strongest, other.getMaxHealth());
			turning = Math.max(turning, other.getRotationDelta());
		}

		double speed = type.getMaxSpeed() * Upgrade.ENGINE.getMultiplier(properties);
		double health = Upgrade.getMaxHealth(type, properties);
		double turn = type.getRotationDelta() * Upgrade.TIRES.getMultiplier(properties);

		List<String> lore = new ArrayList<>();
		lore.add(line(MessagesConfig.STAT_SPEED, speed / fastest, Math.round(speed * KMH) + " km/h"));
		lore.add(line(MessagesConfig.STAT_HEALTH, health / strongest, health >= Integer.MAX_VALUE ? "∞" : String.valueOf(Math.round(health))));
		lore.add(line(MessagesConfig.STAT_HANDLING, turn / turning, Math.round(Math.min(1, turn / turning) * 100) + "%"));
		if (Main.enableTrunks && type.getTrunkSize() > 0)
			lore.add(line(MessagesConfig.STAT_TRUNK, Upgrade.getTrunkSize(type, properties) / 54.0, String.valueOf(Upgrade.getTrunkSize(type, properties))));
		lore.add(MessagesConfig.STAT_SEATS + ChatColor.WHITE + (type.getPassagerSpots().size() + 1));
		return lore;
	}

	private static @NotNull String line(@NotNull String name, double value, @NotNull String text) {
		return name + bar(value, ChatColor.GOLD) + " " + ChatColor.WHITE + text;
	}

	/**
	 * @param value from 0 to 1
	 */
	public static @NotNull String bar(double value, @NotNull ChatColor color) {
		int filled = (int) Math.round(Math.max(0, Math.min(1, value)) * BAR);
		StringBuilder builder = new StringBuilder().append(color);
		for (int i = 0; i < BAR; i++) {
			if (i == filled) builder.append(ChatColor.DARK_GRAY);
			builder.append('|');
		}
		return builder.toString();
	}
}
