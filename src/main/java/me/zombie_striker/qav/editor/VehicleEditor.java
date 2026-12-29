package me.zombie_striker.qav.editor;

import me.zombie_striker.qav.input.Controls;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.menu.EditorMenu;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.ui.ChatPrompt;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.Map;
import java.util.UUID;

/**
 * Edits the vehicles in the game: the wheel of the mouse moves the selected part, [F] changes the direction and a left
 * click opens the menu.
 */
public final class VehicleEditor implements Listener {
	public static final String PERM = "qualityarmoryvehicles.editor";
	private static final long PERIOD = 2;

	private final Main plugin;
	private final Map<UUID, EditorSession> sessions = new ConcurrentHashMap<>();

	public VehicleEditor(@NotNull Main plugin) {
		this.plugin = plugin;
	}

	public void enable() {
		Bukkit.getPluginManager().registerEvents(this, plugin);
		SchedulerUtil.scheduler().runTimer(() -> {
			for (EditorSession session : sessions.values()) {
				if (!session.isValid()) {
					close(session, true);
					continue;
				}
				SchedulerUtil.runAtEntity(session.getPlayer(), () -> {
					if (sessions.containsValue(session)) session.tick();
				});
			}
		}, PERIOD, PERIOD);
	}

	/**
	 * Saves and closes every session.
	 */
	public void closeAll() {
		for (EditorSession session : sessions.values()) close(session, true);
	}

	public @Nullable EditorSession getSession(@NotNull Player player) {
		return sessions.get(player.getUniqueId());
	}

	/**
	 * Starts editing the type of a vehicle.
	 */
	public void open(@NotNull Player player, @NotNull VehicleEntity vehicle) {
		for (EditorSession session : sessions.values()) {
			if (session.getType() == vehicle.getType()) {
				player.sendMessage(Main.prefix + MessagesConfig.EDITOR_BUSY.replace("%player%", session.getPlayer().getName()));
				return;
			}
		}
		File file = findFile(vehicle.getType().getName());
		if (file == null) {
			player.sendMessage(Main.prefix + MessagesConfig.EDITOR_NO_FILE);
			return;
		}
		if (player.getVehicle() != null) player.leaveVehicle();
		sessions.put(player.getUniqueId(), new EditorSession(player, vehicle, file));
		player.sendMessage((Main.prefix + MessagesConfig.EDITOR_HELP).split("\n"));
	}

	private static @Nullable File findFile(String name) {
		File[] files = Main.carData.listFiles((folder, file) -> file.endsWith(".yml"));
		if (files == null) return null;
		for (File file : files) if (name.equals(YamlConfiguration.loadConfiguration(file).getString("name"))) return file;
		return null;
	}

	/**
	 * @param save false to go back to how the vehicle was
	 */
	public void close(@NotNull EditorSession session, boolean save) {
		if (!sessions.remove(session.getPlayer().getUniqueId(), session)) return;
		session.close();
		if (!save) {
			session.discard();
			session.getPlayer().sendMessage(Main.prefix + MessagesConfig.EDITOR_DISCARDED);
			return;
		}
		try {
			session.save();
			session.getPlayer().sendMessage(Main.prefix + MessagesConfig.EDITOR_SAVED);
		} catch (IOException e) {
			plugin.getLogger().log(Level.SEVERE, "Could not save the vehicle " + session.getType().getName(), e);
			session.getPlayer().sendMessage(Main.prefix + MessagesConfig.EDITOR_ERROR);
		}
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onScroll(PlayerItemHeldEvent e) {
		EditorSession session = getSession(e.getPlayer());
		if (session == null) return;
		// The slot is left free to change: moving it back at every step would make the hand and the hotbar shake, and lose
		// the steps that the client has already done.
		int steps = Controls.getWheelSteps(e);
		if (steps != 0) session.nudge(steps, e.getPlayer().isSneaking());
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onSwap(PlayerSwapHandItemsEvent e) {
		EditorSession session = getSession(e.getPlayer());
		if (session == null) return;
		e.setCancelled(true);
		session.nextAxis();
	}

	@EventHandler
	public void onSwing(PlayerAnimationEvent e) {
		EditorSession session = getSession(e.getPlayer());
		// The arm is also swung when an item is dropped from a menu
		if (session == null || ChatPrompt.isWaiting(e.getPlayer()) || e.getPlayer().getOpenInventory().getTopInventory().getType() == InventoryType.CHEST) return;
		EffectUtil.sound(e.getPlayer(), "ui.button.click", 0.4f, 1.2f);
		new EditorMenu(e.getPlayer(), session).open();
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onBreak(BlockBreakEvent e) {
		if (getSession(e.getPlayer()) != null) e.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onHit(EntityDamageByEntityEvent e) {
		Entity damager = e.getDamager();
		if (damager instanceof Player && getSession((Player) damager) != null) e.setCancelled(true);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		EditorSession session = getSession(e.getPlayer());
		if (session != null) close(session, true);
	}
}
