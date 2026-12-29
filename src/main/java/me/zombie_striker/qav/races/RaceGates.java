package me.zombie_striker.qav.races;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.util.SchedulerUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The gates of a race, every player only sees the next ones. Only loaded on 1.19.4+ with the resource pack.
 */
final class RaceGates {
	static final int POST = 53, BANNER = 54, FINISH = 55;
	private static final float POST_SCALE = 2;

	private final List<Checkpoint> checkpoints;
	private final World world;
	private final Map<Integer, Gate> gates = new HashMap<>();
	private boolean removed;

	RaceGates(@NotNull RaceTrack track, @NotNull World world) {
		this.checkpoints = new ArrayList<>(track.getCheckpoints());
		this.world = world;
	}

	/**
	 * Shows a gate only to the given players.
	 */
	void show(int index, @NotNull Collection<Player> players) {
		if (index < 0 || index >= checkpoints.size()) return;
		Location location = checkpoints.get(index).toLocation(world);
		SchedulerUtil.runAtLocation(location, () -> update(index, location, players));
	}

	private synchronized void update(int index, Location location, Collection<Player> players) {
		if (removed) return;
		Gate gate = gates.computeIfAbsent(index, i -> new Gate());
		// The entities are removed when their chunk is unloaded
		if (!gate.isValid()) {
			gate.remove();
			if (players.isEmpty() || !world.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return;
			gate.spawn(location, checkpoints.get(index), index == checkpoints.size() - 1);
		}
		Set<UUID> viewers = new HashSet<>();
		for (Player player : players) {
			viewers.add(player.getUniqueId());
			if (gate.viewers.add(player.getUniqueId())) gate.setVisible(player, true);
		}
		gate.viewers.removeIf(id -> {
			if (viewers.contains(id)) return false;
			Player player = Bukkit.getPlayer(id);
			if (player != null) gate.setVisible(player, false);
			return true;
		});
	}

	synchronized void remove() {
		removed = true;
		for (Gate gate : gates.values()) gate.remove();
		gates.clear();
	}

	private static final class Gate {
		private final List<Entity> entities = new ArrayList<>();
		private final Set<UUID> viewers = new HashSet<>();

		private boolean isValid() {
			if (entities.isEmpty()) return false;
			for (Entity entity : entities) if (!entity.isValid()) return false;
			return true;
		}

		private void spawn(Location location, Checkpoint checkpoint, boolean finish) {
			Vector side = checkpoint.getDirection().setY(0);
			side = new Vector(-side.getZ(), 0, side.getX()).multiply(checkpoint.getWidth() / 2);
			for (int i = -1; i <= 1; i += 2)
				add(location.clone().add(side.clone().multiply(i)).add(0, 1.5 * POST_SCALE, 0), POST, new Vector3f(POST_SCALE));
			float width = (float) (checkpoint.getWidth() / 3);
			add(location.clone().add(0, 5.1, 0), finish ? FINISH : BANNER, new Vector3f(width, 2.4f, POST_SCALE));
		}

		private void add(Location location, int model, Vector3f scale) {
			entities.add(location.getWorld().spawn(location, ItemDisplay.class, display -> {
				display.setPersistent(false);
				display.setItemStack(ItemFact.a(Material.RABBIT_HIDE, model, " "));
				display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
				display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), scale, new Quaternionf()));
				display.setBrightness(new Display.Brightness(15, 15));
				display.setViewRange(3);
				try {
					display.setVisibleByDefault(false);
				} catch (Error ignored) { // Everyone sees it on the old versions
				}
			}));
		}

		private void setVisible(Player player, boolean visible) {
			List<Entity> targets = new ArrayList<>(entities);
			SchedulerUtil.runAtEntity(player, () -> {
				for (Entity entity : targets) {
					try {
						if (visible) player.showEntity(QualityArmoryVehicles.getPlugin(), entity);
						else player.hideEntity(QualityArmoryVehicles.getPlugin(), entity);
					} catch (IllegalStateException | Error e) {
						Main.DEBUG("Could not change the visibility of a gate: " + e);
					}
				}
			});
		}

		private void remove() {
			for (Entity entity : entities) {
				if (SchedulerUtil.isOwned(entity)) entity.remove();
				else SchedulerUtil.runAtEntity(entity, entity::remove);
			}
			entities.clear();
			viewers.clear();
		}
	}
}
