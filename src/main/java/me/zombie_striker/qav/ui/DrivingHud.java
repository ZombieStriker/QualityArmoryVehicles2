package me.zombie_striker.qav.ui;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractCar;
import me.zombie_striker.qav.vehicles.AbstractSubmarine;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.GameMode;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The speedometer, the fuel and the health shown to the driver.
 */
public final class DrivingHud {
	private static final int DIAL = 0xE818, DIAL_FRAMES = 41, DIAL_WIDTH = 72, DIAL_X = 110;
	private static final int CENTER = DIAL_X + DIAL_WIDTH / 2;
	private static final int DIGIT = 0xE842, GEAR = 0xE850, KMH = 0xE85E;
	private static final int BAR_FRAMES = 25, BAR_WIDTH = 71, BAR_X = -200;
	private static final int[] FUEL = {0xE85F, 0xE87A, 0xE895};
	private static final int[] HEALTH = {0xE8B0, 0xE8CB, 0xE8E6};
	private static final int[] AIR = {0xE901, 0xE91C, 0xE937};
	private static final int LIGHTS = 0xE952;
	private static final int NEUTRAL = 10, REVERSE = 11, DRIVE = 12, PARKED = 13;
	private static final int DRIFT_LIGHT = 0, BRAKE_LIGHT = 1, ENGINE_LIGHT = 2, FUEL_LIGHT = 3, BOOST_LIGHT = 4;
	private static final int PERIOD = 2;

	/** Until when another message is shown */
	private static final Map<UUID, Long> PAUSED = new ConcurrentHashMap<>();

	private DrivingHud() {
	}

	/**
	 * Hides the HUD to let the player read a message on the action bar.
	 */
	public static void pause(@NotNull Player player, long millis) {
		PAUSED.put(player.getUniqueId(), System.currentTimeMillis() + millis);
	}

	public static void forget(@NotNull UUID player) {
		PAUSED.remove(player);
	}

	public static void update(@NotNull VehicleEntity ve, long ticks) {
		if (!Main.sendActionBarOnMove || ticks % PERIOD != 0) return;
		Entity driver = ve.getDriver();
		if (!(driver instanceof Player)) return;

		Player player = (Player) driver;
		Long paused = PAUSED.get(player.getUniqueId());
		if (paused != null) {
			if (paused > System.currentTimeMillis()) return;
			PAUSED.remove(player.getUniqueId());
		}
		Glyphs.sendActionBar(player, () -> draw(ve, player, ticks), write(ve, player));
	}

	/**
	 * @return the speed shown to the players
	 */
	public static int getSpeed(@NotNull VehicleEntity ve) {
		return (int) Math.round(Math.abs(ve.getSpeed()) * VehicleStats.KMH);
	}

	/**
	 * @return the fuel left from 0 to 1, -1 if the vehicle does not use it
	 */
	private static double getFuel(VehicleEntity ve, Player player) {
		if (!ve.getType().enableFuel() || Main.disableAllFuelChecks) return -1;
		if (Main.bypassCoalInCreative && player.getGameMode() == GameMode.CREATIVE) return -1;
		return Math.max(0, Math.min(1, ve.getFuel() / (double) Math.max(1, ve.getFuelCapacity())));
	}

	private static double getHealth(VehicleEntity ve) {
		return Math.max(0, Math.min(1, ve.getHealth() / Math.max(1, ve.getMaxHealth())));
	}

	private static String draw(VehicleEntity ve, Player player, long ticks) {
		DrivingState state = ve.getDriving();
		int speed = getSpeed(ve);
		GlyphLine line = new GlyphLine();

		double share = Math.min(1, Math.abs(ve.getSpeed()) / Math.max(0.05, ve.getMaxSpeed() * 1.1));
		line.at(DIAL_X, DIAL + (int) Math.round(share * (DIAL_FRAMES - 1)), DIAL_WIDTH);
		String digits = String.valueOf(Math.min(999, speed));
		int x = CENTER - (digits.length() * 12 - 2) / 2;
		for (char digit : digits.toCharArray()) {
			line.at(x, DIGIT + digit - '0', 11);
			x += 12;
		}
		line.at(CENTER - 10, KMH, 21);
		line.at(CENTER - 3, GEAR + getGear(ve, speed), 6);

		int row = 0;
		double fuel = getFuel(ve, player);
		if (fuel >= 0) line.at(BAR_X, FUEL[row++] + frame(fuel), BAR_WIDTH);
		double health = getHealth(ve);
		line.at(BAR_X, HEALTH[row++] + frame(health), BAR_WIDTH);
		if (ve.getType() instanceof AbstractSubmarine) line.at(BAR_X, AIR[row] + frame(state.getAir()), BAR_WIDTH);

		boolean blink = ticks / 8 % 2 == 0;
		List<Integer> lights = new ArrayList<>();
		if (state.isDrifting()) lights.add(DRIFT_LIGHT);
		if (state.isBoosting()) lights.add(BOOST_LIGHT);
		if (state.isBraking()) lights.add(BRAKE_LIGHT);
		if (health < 0.3 && blink) lights.add(ENGINE_LIGHT);
		if (fuel >= 0 && fuel < 0.15 && blink) lights.add(FUEL_LIGHT);
		for (int i = 0; i < lights.size(); i++)
			line.at(CENTER - lights.size() * 7 + i * 14 + 1, LIGHTS + lights.get(i), 12);
		return ChatColor.WHITE + line.build();
	}

	private static int getGear(VehicleEntity ve, int speed) {
		if (ve.getSpeed() < -0.01) return REVERSE;
		if (speed == 0) return ve.getDriving().isBraking() ? PARKED : NEUTRAL;
		return ve.getType() instanceof AbstractCar ? ve.getDriving().getGear() : DRIVE;
	}

	private static int frame(double value) {
		int frame = (int) Math.round(value * (BAR_FRAMES - 1));
		return value > 0 ? Math.max(1, frame) : 0;
	}

	private static String write(VehicleEntity ve, Player player) {
		double fuel = getFuel(ve, player);
		String air = ve.getType() instanceof AbstractSubmarine
				? MessagesConfig.HUD_AIR.replace("%air%", Math.round(ve.getDriving().getAir() * 100) + "%") : "";
		return ChatColor.translateAlternateColorCodes('&', MessagesConfig.MESSAGE_ACTIOBAR_MOVE
				.replace("%type%", ve.getType().getDisplayname())
				.replace("%fuel%", fuel < 0 ? "\u221e" : Math.round(fuel * 100) + "%")
				.replace("%health%", Math.round(getHealth(ve) * 100) + "%")
				.replace("%speed%", String.valueOf(getSpeed(ve))) + air);
	}
}
