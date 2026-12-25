package me.zombie_striker.qav.races;

import com.cryptomorin.xseries.particles.XParticle;
import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.config.VehicleLoader;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.util.Vector;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.logging.Level;
import java.util.Map;
import java.util.UUID;

/**
 * The races of the server.
 */
public final class RaceManager implements Listener {
	public static final String PERM_USE = "qualityarmoryvehicles.race";
	public static final String PERM_ADMIN = "qualityarmoryvehicles.race.admin";
	private static final int SAVE_TICKS = 100;
	private static final long PREVIEW_MILLIS = 120_000;
	/** The vehicles are not brought to the grid from further than this */
	private static final double JOIN_DISTANCE = 200;

	private final Main plugin;
	private final File file;
	private final Map<String, RaceTrack> tracks = new ConcurrentSkipListMap<>(String.CASE_INSENSITIVE_ORDER);
	private final Map<RaceTrack, Race> races = new ConcurrentHashMap<>();
	private final Map<UUID, Preview> previews = new ConcurrentHashMap<>();
	private volatile boolean dirty = false;
	private int ticks = 0;

	public RaceManager(@NotNull Main plugin) {
		this.plugin = plugin;
		this.file = new File(plugin.getDataFolder(), "races.yml");
	}

	/**
	 * @return true if the models of the gates can be used
	 */
	static boolean hasGates() {
		return Main.packInterface && !Main.useDamage && XReflection.supports(1, 21, 4);
	}

	public void enable() {
		ConfigurationSection section = YamlConfiguration.loadConfiguration(file).getConfigurationSection("races");
		if (section != null) {
			for (String key : section.getKeys(false)) {
				try {
					RaceTrack track = RaceTrack.load(section.getConfigurationSection(key));
					if (track != null) tracks.put(track.getName(), track);
				} catch (RuntimeException e) {
					plugin.getLogger().warning("Invalid race " + key + ": " + e.getMessage());
				}
			}
		}
		for (int id = 53; id <= 55; id++) VehicleLoader.registerItem(Material.RABBIT_HIDE, id);

		Bukkit.getPluginManager().registerEvents(this, plugin);
		SchedulerUtil.scheduler().runTimer(this::tick, 1, 1);
	}

	public void disable() {
		for (Race race : races.values()) race.cancel();
		races.clear();
		for (Preview preview : previews.values()) preview.remove();
		previews.clear();
		if (dirty) save();
	}

	private void tick() {
		ticks++;
		for (Race race : races.values()) {
			try {
				race.tick();
			} catch (RuntimeException e) {
				plugin.getLogger().log(Level.SEVERE, "The race " + race.getTrack().getName() + " has been stopped by an error", e);
				race.cancel();
			}
			if (race.isEnded()) races.remove(race.getTrack(), race);
		}
		if (ticks % 10 == 0) {
			previews.entrySet().removeIf(entry -> {
				if (entry.getValue().update()) return false;
				entry.getValue().remove();
				return true;
			});
		}
		if (dirty && ticks % SAVE_TICKS == 0) save();
	}

	public void markDirty() {
		dirty = true;
	}

	private void save() {
		dirty = false;
		YamlConfiguration config = new YamlConfiguration();
		for (RaceTrack track : tracks.values()) track.save(config.createSection("races." + track.getName()));
		try {
			config.save(file);
		} catch (IOException e) {
			dirty = true;
			plugin.getLogger().log(Level.SEVERE, "Could not save the races", e);
		}
	}

	public @NotNull Collection<RaceTrack> getTracks() {
		return Collections.unmodifiableCollection(new ArrayList<>(tracks.values()));
	}

	public @Nullable RaceTrack getTrack(@NotNull String name) {
		return tracks.get(name);
	}

	/**
	 * @return null if the name is not valid or is already used
	 */
	public @Nullable RaceTrack create(@NotNull String name, @NotNull World world) {
		if (!name.matches("[A-Za-z0-9_-]{1,24}") || tracks.containsKey(name)) return null;
		RaceTrack track = new RaceTrack(name, world.getName());
		tracks.put(name, track);
		markDirty();
		return track;
	}

	public void delete(@NotNull RaceTrack track) {
		stop(track);
		tracks.remove(track.getName());
		markDirty();
	}

	/**
	 * Cancels the race that is using the track, for example because it is being changed.
	 */
	public void stop(@NotNull RaceTrack track) {
		Race race = races.remove(track);
		if (race != null) race.cancel();
	}

	/**
	 * Called when the route of a race changes: the old times are not valid anymore.
	 */
	public void onRouteChange(@NotNull RaceTrack track, @NotNull Player player) {
		stop(track);
		track.getRecords().clear();
		markDirty();
		preview(player, track);
	}

	public @Nullable Race getRace(@NotNull RaceTrack track) {
		return races.get(track);
	}

	public @Nullable Race getRace(@NotNull Player player) {
		for (Race race : races.values()) if (race.contains(player.getUniqueId())) return race;
		return null;
	}

	/**
	 * @return true if the vehicle can't move yet
	 */
	public boolean isFrozen(@NotNull VehicleEntity vehicle) {
		if (races.isEmpty()) return false;
		for (Race race : races.values()) if (race.isFrozen(vehicle)) return true;
		return false;
	}

	/**
	 * @return why the player can't race, null if they can
	 */
	@Nullable String getProblem(@NotNull RaceTrack track, @NotNull Player player, @Nullable VehicleEntity vehicle) {
		if (!track.isReady()) return MessagesConfig.RACE_NOT_READY;
		if (vehicle == null || vehicle.isInvalid() || !player.equals(vehicle.getDriver())) return MessagesConfig.RACE_NEED_VEHICLE;
		if (track.getVehicle() != null && !track.getVehicle().equalsIgnoreCase(vehicle.getType().getName())) {
			AbstractVehicle type = QualityArmoryVehicles.getVehicle(track.getVehicle());
			return MessagesConfig.RACE_WRONG_VEHICLE.replace("%vehicle%", type == null ? track.getVehicle() : type.getDisplayname());
		}
		Location location = vehicle.getDriverSeat().getLocation();
		if (!location.getWorld().equals(track.getWorld()) || track.getGrid().get(0).distance(location) > JOIN_DISTANCE) return MessagesConfig.RACE_TOO_FAR;
		if (!EconHandler.hasEnough(track.getFee(), player)) return MessagesConfig.RACE_NO_MONEY.replace("%amount%", String.valueOf(track.getFee()));
		return null;
	}

	/**
	 * Adds the player to the next race with the vehicle they are driving, and tells them if they can't.
	 */
	public boolean join(@NotNull Player player, @NotNull RaceTrack track) {
		VehicleEntity vehicle = player.getVehicle() == null ? null : QualityArmoryVehicles.getVehicleEntityByEntity(player.getVehicle());
		Race race = races.get(track);
		String problem = getRace(player) != null ? MessagesConfig.RACE_ALREADY : getProblem(track, player, vehicle);
		if (problem == null && race != null && !race.isOpen()) problem = MessagesConfig.RACE_FULL;
		if (problem != null) {
			player.sendMessage(Main.prefix + problem);
			return false;
		}
		if (race == null) {
			race = new Race(this, track, track.getWorld());
			races.put(track, race);
			if (Main.raceAnnounce && track.getGrid().size() > 1) announce(player, track);
		}
		race.join(player, vehicle);
		return true;
	}

	private static void announce(Player player, RaceTrack track) {
		String message = Main.prefix + MessagesConfig.RACE_ANNOUNCE.replace("%player%", player.getName()).replace("%race%", track.getName());
		for (Player other : Bukkit.getOnlinePlayers()) if (!other.equals(player) && other.hasPermission(PERM_USE)) other.sendMessage(message);
	}

	/**
	 * @return false if the player is not in a race
	 */
	public boolean leave(@NotNull Player player) {
		Race race = getRace(player);
		if (race == null) return false;
		race.leave(player);
		return true;
	}

	public boolean respawn(@NotNull Player player) {
		Race race = getRace(player);
		if (race == null) return false;
		race.respawn(player);
		return true;
	}

	/**
	 * Shows all of the gates and the places of the grid for some time.
	 */
	public void preview(@NotNull Player player, @NotNull RaceTrack track) {
		Preview old = previews.remove(player.getUniqueId());
		if (old != null) old.remove();
		World world = track.getWorld();
		if (world != null) previews.put(player.getUniqueId(), new Preview(player, track, world));
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		leave(e.getPlayer());
		Preview preview = previews.remove(e.getPlayer().getUniqueId());
		if (preview != null) preview.remove();
	}

	/**
	 * Draws a gate for the players without the models.
	 */
	static void drawGate(@NotNull Player player, @NotNull Checkpoint checkpoint, @NotNull World world) {
		Vector direction = checkpoint.getDirection();
		Vector side = new Vector(-direction.getZ(), 0, direction.getX());
		Location center = checkpoint.toLocation(world);
		double half = checkpoint.getWidth() / 2;
		for (double y = 0; y <= 6; y += 0.5) {
			dot(player, center.clone().add(side.clone().multiply(half)).add(0, y, 0));
			dot(player, center.clone().add(side.clone().multiply(-half)).add(0, y, 0));
		}
		for (double x = -half; x <= half; x += 0.5) dot(player, center.clone().add(side.clone().multiply(x)).add(0, 6, 0));
	}

	private static void dot(Player player, Location location) {
		Particle particle = XParticle.HAPPY_VILLAGER.get();
		if (particle != null) player.spawnParticle(particle, location, 1, 0, 0, 0, 0);
	}

	private static final class Preview {
		private final Player player;
		private final RaceTrack track;
		private final World world;
		private final Object gates;
		private final long until = System.currentTimeMillis() + PREVIEW_MILLIS;

		private Preview(Player player, RaceTrack track, World world) {
			this.player = player;
			this.track = track;
			this.world = world;
			this.gates = hasGates() ? new RaceGates(track, world) : null;
		}

		private boolean update() {
			if (System.currentTimeMillis() > until || !player.isOnline() || !player.getWorld().equals(world)) return false;
			for (int i = 0; i < track.getCheckpoints().size(); i++) {
				if (gates != null) ((RaceGates) gates).show(i, Collections.singletonList(player));
				else drawGate(player, track.getCheckpoints().get(i), world);
			}
			for (Checkpoint place : track.getGrid()) {
				Vector forward = place.getDirection();
				Vector side = new Vector(-forward.getZ(), 0, forward.getX());
				for (double i = -2; i <= 2; i += 0.5) {
					dot(player, place.toLocation(world).add(forward.clone().multiply(i)).add(side).add(0, 0.2, 0));
					dot(player, place.toLocation(world).add(forward.clone().multiply(i)).subtract(side).add(0, 0.2, 0));
				}
			}
			return true;
		}

		private void remove() {
			if (gates != null) ((RaceGates) gates).remove();
		}
	}
}
