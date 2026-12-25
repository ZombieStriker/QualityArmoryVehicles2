package me.zombie_striker.qav.finput;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.input.VehicleInput;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

import java.util.HashMap;

public class FInputManager implements Listener {
	public static String TORPEDO = "TORPEDO";
	public static String TRACTOR_TOOL = "TRACTOR_TOOL";
	public static String CAR_HONK = "HONK";
	public static String POLICE_SIREN = ("SIREN");
	public static String MININUKE_BOMBER = ("MININUKE_BOMBER");
	public static String TNTBOMBER = ("TNT_BOMBER");
	public static String LAUNCHER_40mm = ("40MM_LAUNCHER");
	public static String LAUNCHER_556 = ("BULLETS_556");

	public static void init(Main plugin) {
		Bukkit.getPluginManager().registerEvents(new FInputManager(),plugin);
	}

	public static HashMap<String, FInput> handlers = new HashMap<>();

	public static void add(FInput c) {
		handlers.put(c.getName().toUpperCase(), c);
	}

	public static FInput getHandler(String name) {
		return handlers.get(name.toUpperCase());
	}

	@EventHandler
	public void onF(PlayerSwapHandItemsEvent event) {
		if (handle(event.getPlayer(), VehicleInput.F, FInput.ClickType.F))
			event.setCancelled(true);
	}

	@EventHandler
	public void onClick(PlayerInteractEvent event) {
		// The stations can be used while driving
		if (Main.stations != null && event.getClickedBlock() != null && Main.stations.getStation(event.getClickedBlock()) != null) return;

		boolean handled = false;
		if (event.getAction().equals(Action.LEFT_CLICK_AIR) || event.getAction().equals(Action.LEFT_CLICK_BLOCK)) {
			handled = handle(event.getPlayer(), VehicleInput.LMB, FInput.ClickType.LEFT);
		} else if (event.getAction().equals(Action.RIGHT_CLICK_AIR) || event.getAction().equals(Action.RIGHT_CLICK_BLOCK)) {
			handled = handle(event.getPlayer(), VehicleInput.RMB, FInput.ClickType.RIGHT);
		}

		if (handled)
			event.setCancelled(true);
	}

	/**
	 * A gunner sits behind the driver: the click hits the driver or the vehicle itself instead of the air, so it would damage them and never fire.
	 */
	@EventHandler(priority = EventPriority.LOWEST)
	public void onHit(EntityDamageByEntityEvent event) {
		if (!(event.getDamager() instanceof Player) || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
		Player player = (Player) event.getDamager();
		if (!QualityArmoryVehicles.isVehicle(player.getVehicle())) return;

		VehicleEntity vehicle = QualityArmoryVehicles.getVehicleEntityByEntity(player.getVehicle());
		if (vehicle == null) return;
		Entity hit = event.getEntity();
		if (QualityArmoryVehicles.getVehicleEntityByEntity(hit) != vehicle
				&& (hit.getVehicle() == null || QualityArmoryVehicles.getVehicleEntityByEntity(hit.getVehicle()) != vehicle)) return;

		if (handle(player, VehicleInput.LMB, FInput.ClickType.LEFT))
			event.setCancelled(true);
	}

	/**
	 * Sends a click to the attachments controlled by the seat of the player, then to the vehicle if the player is the driver.
	 *
	 * @return true if the click was used
	 */
	private boolean handle(Player player, VehicleInput vehicleInput, FInput.ClickType clickType) {
		if (player.getVehicle() == null || !QualityArmoryVehicles.isVehicle(player.getVehicle())) return false;

		VehicleEntity vehicle = QualityArmoryVehicles.getVehicleEntityByEntity(player.getVehicle());
		if (vehicle == null) return false;

		Integer seat = vehicle.getSeatIndex(player.getVehicle());
		if (seat == null) return false;

		if (vehicle.handleAttachmentInput(player, seat, vehicleInput)) return true;
		if (seat != Attachment.DRIVER_SEAT) return false;

		FInput input = vehicle.getType().getInput(clickType);
		if (input == null) return false;

		Main.DEBUG("Calling " + input + " Input for " + vehicle.getType().getName());
		input.onInput(vehicle);
		return true;
	}
}
