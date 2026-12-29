package me.zombie_striker.qav.stations;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.config.VehicleLoader;
import me.zombie_striker.qav.hooks.ProtectionHandler;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.menu.StationMenu;
import me.zombie_striker.qav.menu.StationOwnerMenu;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.GameMode;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.logging.Level;
import java.util.Map;
import java.util.UUID;

/**
 * The fuel pumps and the mechanics placed on the server.
 */
public final class StationManager implements Listener {
	public static final String PERM_USE = "qualityarmoryvehicles.station.use";
	public static final String PERM_BUY = "qualityarmoryvehicles.station.buy";
	public static final String PERM_ADMIN = "qualityarmoryvehicles.station.admin";
	private static final long UPDATE_TICKS = 40;
	/** A single click on a vehicle can fire several events */
	private static final long CLICK_COOLDOWN_NANOS = 250_000_000L;

	private final Main plugin;
	private final File file;
	private final Map<String, Station> stations = new ConcurrentHashMap<>();
	/** StationDisplay, not referenced by its type because it does not exist before 1.19.4 */
	private final Map<Station, Object> displays = new ConcurrentHashMap<>();
	/** The nozzles that are not in their pump */
	private final Map<Station, FuelNozzle> nozzles = new ConcurrentHashMap<>();
	private final Map<UUID, Long> lastClicks = new ConcurrentHashMap<>();
	private volatile boolean dirty = false;

	public StationManager(@NotNull Main plugin) {
		this.plugin = plugin;
		this.file = new File(plugin.getDataFolder(), "stations.yml");
	}

	public void enable() {
		ConfigurationSection section = YamlConfiguration.loadConfiguration(file).getConfigurationSection("stations");
		if (section != null) {
			for (String key : section.getKeys(false)) {
				try {
					Station station = Station.load(section.getConfigurationSection(key));
					if (station != null) stations.put(station.getKey(), station);
				} catch (RuntimeException e) {
					plugin.getLogger().warning("Invalid station " + key + ": " + e.getMessage());
				}
			}
		}
		for (StationType type : StationType.values()) VehicleLoader.registerItem(Material.RABBIT_HIDE, type.getModelId());

		Bukkit.getPluginManager().registerEvents(this, plugin);
		SchedulerUtil.scheduler().runTimer(() -> {
			stations.values().forEach(this::updateDisplay);
			if (dirty) save();
		}, UPDATE_TICKS, UPDATE_TICKS);
	}

	public void disable() {
		if (dirty) save();
		if (SchedulerUtil.isFolia()) return; // The displays are not saved
		new ArrayList<>(nozzles.keySet()).forEach(this::returnNozzle);
		for (Object display : displays.values()) ((StationDisplay) display).remove();
		displays.clear();
	}

	void markDirty() {
		dirty = true;
	}

	private void save() {
		dirty = false;
		YamlConfiguration config = new YamlConfiguration();
		int i = 0;
		for (Station station : stations.values()) station.save(config.createSection("stations." + i++));
		try {
			config.save(file);
		} catch (IOException e) {
			dirty = true;
			plugin.getLogger().log(Level.SEVERE, "Could not save the stations", e);
		}
	}

	public @NotNull Collection<Station> getStations() {
		return Collections.unmodifiableCollection(stations.values());
	}

	/**
	 * @return the station that owns the block
	 */
	public @Nullable Station getStation(@NotNull Block block) {
		if (stations.isEmpty()) return null;
		String world = block.getWorld().getName();
		Station station = stations.get(Station.key(world, block.getX(), block.getY(), block.getZ()));
		return station != null ? station : stations.get(Station.key(world, block.getX(), block.getY() - 1, block.getZ()));
	}

	/**
	 * Places a station in front of a player, see {@link #hasSpace(Block)}.
	 *
	 * @param block the lower block
	 * @param owner null for the stations of the server
	 */
	public @NotNull Station create(@NotNull Block block, @NotNull Player player, @NotNull StationType type, @Nullable Player owner) {
		Block upper = block.getRelative(0, 1, 0);
		int yaw = Math.round(player.getLocation().getYaw() / 90f) * 90 + 180;
		Station station = new Station(block, yaw, type, owner);
		stations.put(station.getKey(), station);
		station.placeBlocks();
		BlockCollisionUtil.invalidate(block.getLocation());
		BlockCollisionUtil.invalidate(upper.getLocation());
		EffectUtil.sound(block.getLocation(), "minecraft:block.anvil.place", 0.6, 1.2);
		updateDisplay(station);
		markDirty();
		return station;
	}

	/**
	 * @return true if a station fits in a block and the one above it
	 */
	public static boolean hasSpace(@NotNull Block block) {
		return isReplaceable(block) && isReplaceable(block.getRelative(0, 1, 0));
	}

	/**
	 * Places both of the blocks with the permissions of the player.
	 */
	private static boolean placeBlocks(Player player, Block block, StationType type) {
		BlockState replaced = block.getState();
		Material lower = Station.getMaterial(type, false), upper = Station.getMaterial(type, true);
		// Not the item of the station: QualityArmory doesn't let the players place the custom ones
		if (!ProtectionHandler.place(player, block, lower, new ItemStack(lower))) return false;
		if (ProtectionHandler.place(player, block.getRelative(0, 1, 0), upper, new ItemStack(upper))) return true;
		replaced.update(true, false);
		BlockCollisionUtil.invalidate(block.getLocation());
		return false;
	}

	private static boolean isReplaceable(Block block) {
		return !block.getType().isSolid() && !block.isLiquid();
	}

	/**
	 * Removes a station, its owner receives the earnings.
	 */
	public void remove(@NotNull Station station) {
		if (!stations.remove(station.getKey(), station)) return;

		if (station.getSale() != null) station.getSale().cancel();
		returnNozzle(station);
		int earnings = station.withdraw();
		if (earnings > 0 && EconHandler.isVault() && station.getOwner() != null)
			EconHandler.econ.depositPlayer(Bukkit.getOfflinePlayer(station.getOwner()), earnings);
		StationDisplay display = (StationDisplay) displays.remove(station);
		if (display != null) display.remove();
		station.removeBlocks();
		Location location = station.getLocation();
		if (location != null) {
			BlockCollisionUtil.invalidate(location);
			BlockCollisionUtil.invalidate(location.clone().add(0, 1, 0));
			EffectUtil.sound(location, "minecraft:block.metal.break", 1, 0.8);
		}
		markDirty();
	}

	public void updateDisplay(@NotNull Station station) {
		Location location = station.getLocation();
		if (location == null) return;
		SchedulerUtil.runAtLocation(location, () -> {
			if (!location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return;
			if (stations.get(station.getKey()) != station) return;
			station.placeBlocks();
			if (!XReflection.supports(1, 19, 4)) return;
			((StationDisplay) displays.computeIfAbsent(station, s -> new StationDisplay())).update(station, location, createSign(station));
		});
	}

	private static String createSign(Station station) {
		String sign = ChatColor.GOLD + "" + ChatColor.BOLD + station.getType().getName();
		if (EconHandler.isVault())
			sign += "\n" + ChatColor.WHITE + MessagesConfig.STATION_PRICE.replace("%price%", String.valueOf(station.getPrice())) + " / " + station.getType().getUnit().trim();
		if (station.getOwner() != null) {
			sign += "\n" + ChatColor.GRAY + station.getOwnerName();
			if (station.getStock() <= 0) sign += "\n" + ChatColor.RED + MessagesConfig.STATION_EMPTY.trim();
		}
		return sign;
	}

	/**
	 * Starts filling or repairing a vehicle.
	 *
	 * @param price the price of a unit accepted by the player
	 */
	public void sell(@NotNull Station station, @NotNull Player player, @NotNull VehicleEntity vehicle, int units, int price) {
		StationSale.start(this, station, player, vehicle, units, price);
	}

	public boolean isBusy(@NotNull Station station) {
		return station.getSale() != null;
	}

	public boolean exists(@NotNull Station station) {
		return stations.get(station.getKey()) == station;
	}

	public void setPrice(@NotNull Station station, int price) {
		station.setPrice(price);
		updateDisplay(station);
		markDirty();
	}

	public void addStock(@NotNull Station station, int units) {
		station.addStock(units);
		updateDisplay(station);
		markDirty();
	}

	public int getEarnings(@NotNull Station station) {
		return station.getEarnings();
	}

	/**
	 * Empties the earnings of a station.
	 */
	public int withdraw(@NotNull Station station) {
		int amount = station.withdraw();
		markDirty();
		return amount;
	}

	static boolean isInRange(@NotNull Location station, @NotNull Location vehicle) {
		return vehicle.getWorld() == station.getWorld() && vehicle.distanceSquared(station) <= Main.stationRange * Main.stationRange;
	}

	/**
	 * @return the vehicles that can use a station, the one of the player first
	 */
	public @NotNull List<VehicleEntity> getVehicles(@NotNull Station station, @NotNull Player player) {
		List<VehicleEntity> list = new ArrayList<>();
		Location location = station.getLocation();
		if (location == null) return list;
		if (needsNozzle(station)) {
			FuelNozzle nozzle = nozzles.get(station);
			if (nozzle != null && nozzle.getPlayer().equals(player) && nozzle.getVehicle() != null && FuelNozzle.isParked(location, nozzle.getVehicle()))
				list.add(nozzle.getVehicle());
			return list;
		}
		for (VehicleEntity ve : new ArrayList<>(Main.vehicles)) {
			if (ve == null || ve.isInvalid() || !SchedulerUtil.isOwned(ve.getDriverSeat())) continue;
			if (isInRange(location, ve.getDriverSeat().getLocation())) list.add(ve);
		}
		list.sort(Comparator.<VehicleEntity>comparingInt(ve -> player.equals(ve.getDriver()) ? 0 : player.getUniqueId().equals(ve.getOwner()) ? 1 : 2)
				.thenComparingDouble(ve -> ve.getDriverSeat().getLocation().distanceSquared(location)));
		return list;
	}

	/**
	 * @return true if a station only works with the vehicle its nozzle is attached to
	 */
	public static boolean needsNozzle(@NotNull Station station) {
		return Main.stationFuelNozzle && station.getType() == StationType.FUEL;
	}

	/**
	 * @return true if the player can start filling a vehicle
	 */
	public boolean isConnected(@NotNull Station station, @NotNull Player player, @NotNull VehicleEntity vehicle) {
		return !needsNozzle(station) || getVehicles(station, player).contains(vehicle);
	}

	/**
	 * Takes the nozzle of a pump, or puts it back.
	 */
	private void usePump(Player player, Station station) {
		StationSale sale = station.getSale();
		FuelNozzle nozzle = nozzles.get(station);
		if (sale != null ? !sale.getPlayer().equals(player) : nozzle != null && !nozzle.getPlayer().equals(player)) {
			player.sendMessage(Main.prefix + MessagesConfig.STATION_BUSY);
			return;
		}
		if (sale != null) {
			sale.stop();
			return;
		}
		if (nozzle != null) {
			returnNozzle(station);
			return;
		}

		if (station.getStock() <= 0) {
			if (station.canManage(player)) new StationOwnerMenu(player, this, station).open();
			else player.sendMessage(Main.prefix + MessagesConfig.STATION_EMPTY);
			return;
		}
		if (player.getVehicle() != null) {
			player.sendMessage(Main.prefix + MessagesConfig.STATION_NOZZLE_EXIT);
			return;
		}
		Location location = station.getLocation();
		if (location == null) return;
		Station other = getHeld(player);
		if (other != null) returnNozzle(other);
		nozzle = new FuelNozzle(this, station, player, location);
		if (nozzles.putIfAbsent(station, nozzle) != null) return;
		nozzle.start();
		player.sendMessage(Main.prefix + MessagesConfig.STATION_NOZZLE_TAKEN);
	}

	void returnNozzle(@NotNull Station station) {
		FuelNozzle nozzle = nozzles.remove(station);
		if (nozzle != null) nozzle.remove();
	}

	/**
	 * @return the pump of the nozzle used by a player that is not filling a vehicle yet
	 */
	private @Nullable Station getHeld(Player player) {
		for (Map.Entry<Station, FuelNozzle> entry : nozzles.entrySet()) {
			if (entry.getValue().getPlayer().equals(player) && entry.getKey().getSale() == null) return entry.getKey();
		}
		return null;
	}

	/**
	 * Attaches the nozzle held by a player to the vehicle they clicked.
	 *
	 * @param clicked the clicked point in the local space of the vehicle, null if unknown
	 * @return true if the click has been used
	 */
	public boolean handleVehicleClick(@NotNull Player player, @NotNull VehicleEntity vehicle, @Nullable Vector clicked) {
		if (nozzles.isEmpty()) return false;
		Station station = getHeld(player);
		if (station == null) return false;
		FuelNozzle nozzle = nozzles.get(station);
		Location location = station.getLocation();
		if (nozzle == null || location == null) return false;

		long now = System.nanoTime();
		Long last = lastClicks.put(player.getUniqueId(), now);
		if (last != null && now - last < CLICK_COOLDOWN_NANOS) return true;

		if (vehicle != nozzle.getVehicle()) {
			String problem = !vehicle.getType().enableFuel() ? MessagesConfig.STATION_NO_TANK
					: !FuelNozzle.isParked(location, vehicle) ? MessagesConfig.STATION_TOO_FAR
					: station.getType().getNeeded(vehicle) <= 0 ? MessagesConfig.STATION_TANK_FULL : null;
			if (problem != null) {
				player.sendMessage(Main.prefix + problem);
				return true;
			}
			nozzle.attach(vehicle, clicked);
		}
		new StationMenu(player, this, station).open();
		return true;
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		lastClicks.remove(e.getPlayer().getUniqueId());
	}

	@EventHandler(priority = EventPriority.LOW)
	public void onInteract(PlayerInteractEvent e) {
		if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;

		Player player = e.getPlayer();
		Station station = getStation(e.getClickedBlock());
		if (station != null) {
			e.setCancelled(true);
			if (e.getHand() != EquipmentSlot.HAND) return;
			if (!player.hasPermission(PERM_USE)) {
				player.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_NO_PERM);
				return;
			}
			if (player.isSneaking() && station.canManage(player)) new StationOwnerMenu(player, this, station).open();
			else if (needsNozzle(station)) usePump(player, station);
			else new StationMenu(player, this, station).open();
			return;
		}

		ItemStack item = e.getItem();
		StationType type = item == null || e.getHand() != EquipmentSlot.HAND ? null : StationType.fromItem(item);
		if (type == null) return;
		e.setCancelled(true);
		Block block = e.getClickedBlock().getRelative(e.getBlockFace());
		if (!hasSpace(block)) {
			player.sendMessage(Main.prefix + MessagesConfig.STATION_NO_SPACE);
			return;
		}
		if (!placeBlocks(player, block, type)) {
			player.sendMessage(Main.prefix + MessagesConfig.STATION_PROTECTED);
			return;
		}
		create(block, player, type, player);
		if (player.getGameMode() != GameMode.CREATIVE) item.setAmount(item.getAmount() - 1);
		player.sendMessage(Main.prefix + MessagesConfig.STATION_PLACED);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onBreak(BlockBreakEvent e) {
		if (getStation(e.getBlock()) == null) return;
		// Removed from its menu
		e.setCancelled(true);
		e.getPlayer().sendMessage(Main.prefix + MessagesConfig.STATION_PROTECTED);
	}

	@EventHandler(ignoreCancelled = true)
	public void onExplode(EntityExplodeEvent e) {
		e.blockList().removeIf(block -> getStation(block) != null);
	}

	@EventHandler(ignoreCancelled = true)
	public void onExplode(BlockExplodeEvent e) {
		e.blockList().removeIf(block -> getStation(block) != null);
	}

	@EventHandler(ignoreCancelled = true)
	public void onPiston(BlockPistonExtendEvent e) {
		if (e.getBlocks().stream().anyMatch(block -> getStation(block) != null)) e.setCancelled(true);
	}

	@EventHandler(ignoreCancelled = true)
	public void onPiston(BlockPistonRetractEvent e) {
		if (e.getBlocks().stream().anyMatch(block -> getStation(block) != null)) e.setCancelled(true);
	}
}
