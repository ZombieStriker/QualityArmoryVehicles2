package me.zombie_striker.qav.stations;

import com.cryptomorin.xseries.particles.XParticle;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.ui.VehicleStats;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.HotbarMessager;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Fills or repairs a vehicle a unit at a time, every unit is paid when it is delivered.
 */
public final class StationSale {
	private final StationManager manager;
	private final Station station;
	private final Player player;
	private final VehicleEntity vehicle;
	private final int target;
	/** The price of a unit accepted by the player */
	private final int price;
	private int delivered = 0;
	private int paid = 0;
	private int ticks = 0;
	private volatile boolean cancelled = false;
	private volatile boolean stopped = false;

	private StationSale(StationManager manager, Station station, Player player, VehicleEntity vehicle, int target, int price) {
		this.manager = manager;
		this.station = station;
		this.player = player;
		this.vehicle = vehicle;
		this.target = target;
		this.price = price;
	}

	static void start(@NotNull StationManager manager, @NotNull Station station, @NotNull Player player, @NotNull VehicleEntity vehicle, int units, int price) {
		Location location = station.getLocation();
		if (location == null || units <= 0 || station.getSale() != null || !manager.exists(station)) return;

		StationSale sale = new StationSale(manager, station, player, vehicle, units, EconHandler.isVault() ? price : 0);
		station.setSale(sale);
		EffectUtil.sound(location, "minecraft:block.iron_trapdoor.open", 0.8, 1.2);
		SchedulerUtil.runAtMovingLocationTimer(location, () -> {
			boolean running = false;
			try {
				running = sale.tick(location);
			} finally {
				if (!running) {
					station.setSale(null);
					manager.returnNozzle(station);
				}
			}
			return running;
		});
	}

	void cancel() {
		cancelled = true;
	}

	/**
	 * Ends the sale before its target, the player keeps what has been delivered.
	 */
	void stop() {
		stopped = true;
	}

	@NotNull Player getPlayer() {
		return player;
	}

	private boolean tick(Location location) {
		if (cancelled) return finish(location, MessagesConfig.STATION_STOPPED);
		if (stopped) return finish(location, MessagesConfig.STATION_NOZZLE_RETURNED);
		if (!player.isOnline() || vehicle.isInvalid() || !SchedulerUtil.isOwned(vehicle.getDriverSeat())) return false;
		if (!StationManager.isInRange(location, vehicle.getDriverSeat().getLocation()) || Math.abs(vehicle.getSpeed()) > 0.05)
			return finish(location, MessagesConfig.STATION_MOVED);
		if (++ticks % station.getType().getInterval() != 0) return true;

		StationType type = station.getType();
		if (delivered >= target || type.getNeeded(vehicle) <= 0) return finish(location, MessagesConfig.STATION_DONE);

		if (EconHandler.isVault() && station.getPrice() != price) return finish(location, MessagesConfig.STATION_PRICE_CHANGED);
		if (!EconHandler.hasEnough(price, player)) return finish(location, MessagesConfig.MESSAGE_NOT_ENOUGH_MONEY);
		if (!station.sell(price)) return finish(location, MessagesConfig.STATION_EMPTY);
		if (price > 0) EconHandler.pay(price, player);
		type.apply(vehicle);
		delivered++;
		paid += price;
		manager.markDirty();

		effects(location, type);
		String text = VehicleStats.bar(type.getLevel(vehicle), type == StationType.FUEL ? ChatColor.GOLD : ChatColor.GREEN)
				+ ChatColor.WHITE + " " + delivered + type.getUnit();
		if (EconHandler.isVault()) text += ChatColor.GRAY + "  " + MessagesConfig.STATION_PRICE.replace("%price%", String.valueOf(paid));
		HotbarMessager.sendHotBarMessage(player, text);
		return true;
	}

	private void effects(Location location, StationType type) {
		Location body = vehicle.getDriverSeat().getLocation().add(0, 0.8, 0);
		if (type == StationType.FUEL) {
			EffectUtil.sound(location, "minecraft:item.bucket.fill", 0.25, 0.7 + type.getLevel(vehicle) * 0.8);
			return;
		}
		Vector side = new Vector(Math.random() - 0.5, 0, Math.random() - 0.5).normalize().multiply(1.6);
		EffectUtil.particle(body.add(side), XParticle.CRIT, 6, 0.15, 0.15);
		if (delivered % 3 == 0) EffectUtil.sound(body, "minecraft:block.anvil.place", 0.25, 1.4 + Math.random() * 0.5);
	}

	private boolean finish(Location location, String message) {
		EffectUtil.sound(location, "minecraft:block.iron_trapdoor.close", 0.8, 1.2);
		if (delivered >= target) EffectUtil.sound(player, "minecraft:entity.experience_orb.pickup", 0.6, 1.2);
		player.sendMessage(Main.prefix + message);
		if (delivered > 0) player.sendMessage(Main.prefix + MessagesConfig.STATION_RECEIPT
				.replace("%amount%", delivered + station.getType().getUnit()).replace("%price%", String.valueOf(paid)));
		manager.updateDisplay(station);
		return false;
	}
}
