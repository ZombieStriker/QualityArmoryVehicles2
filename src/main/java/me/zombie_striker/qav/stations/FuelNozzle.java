package me.zombie_striker.qav.stations;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.hitbox.HitboxBox;
import me.zombie_striker.qav.hitbox.VehicleFrame;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The nozzle of a fuel pump while it is out of its holder: in the hand of a player, then attached to a vehicle.
 */
final class FuelNozzle {
	/** The hose is drawn again after these ticks */
	static final int DRAW_TICKS = 2;
	private static final int SEGMENTS = 14;
	/** A nozzle that isn't used goes back to the pump, or it would block it */
	private static final int IDLE_TICKS = 20 * 60;
	/** The vehicles are in range by their center, the players walk around them */
	private static final double PLAYER_RANGE = 4;
	/** From the end of the hose to the vehicle, the rest of the nozzle is inside */
	private static final double NOZZLE_LENGTH = 0.35;
	private static final double PORT_HEIGHT = 0.9;

	private final StationManager manager;
	private final Station station;
	private final Player player;
	private final Location location;
	private final Location anchor;
	private volatile Attached attached;
	private volatile boolean returned = false;
	private volatile int idle = 0;
	private int ticks = 0;
	private HoseDisplay hose;

	FuelNozzle(@NotNull StationManager manager, @NotNull Station station, @NotNull Player player, @NotNull Location location) {
		this.manager = manager;
		this.station = station;
		this.player = player;
		this.location = location;
		this.anchor = findAnchor(location);
	}

	void start() {
		EffectUtil.sound(location, "minecraft:item.armor.equip_chain", 0.8, 0.9);
		SchedulerUtil.runAtMovingLocationTimer(location, this::tick);
	}

	/**
	 * @return where the hose comes out of the pump: a side that isn't against a wall
	 */
	private static Location findAnchor(Location location) {
		Location center = location.clone().add(0.5, 1.2, 0.5);
		center.setPitch(0);
		Vector front = center.getDirection();
		center.setYaw(0);
		Vector side = new Vector(-front.getZ(), 0, front.getX());
		for (Vector direction : new Vector[]{side, side.clone().multiply(-1), front, front.clone().multiply(-1)}) {
			Location anchor = center.clone().add(direction.multiply(0.52));
			if (!anchor.getBlock().getType().isOccluding()) return anchor;
		}
		return center.add(0, 0.85, 0);
	}

	@NotNull Player getPlayer() {
		return player;
	}

	@Nullable VehicleEntity getVehicle() {
		Attached attached = this.attached;
		return attached == null ? null : attached.vehicle;
	}

	/**
	 * @param clicked where the player clicked, in the local space of the vehicle
	 */
	void attach(@NotNull VehicleEntity vehicle, @Nullable Vector clicked) {
		attached = Attached.at(vehicle, clicked);
		idle = 0;
		EffectUtil.sound(player.getLocation(), "minecraft:block.iron_trapdoor.close", 0.7, 1.6);
	}

	/**
	 * Puts the nozzle back in the pump. Called by the manager.
	 */
	void remove() {
		if (returned) return;
		returned = true;
		EffectUtil.sound(location, "minecraft:item.armor.equip_chain", 0.8, 0.7);
		SchedulerUtil.runAtLocation(location, () -> {
			if (hose != null) hose.remove();
			hose = null;
		});
	}

	private boolean tick() {
		if (returned) return false;
		String problem = station.getSale() == null ? getProblem() : null; // The sale has its own checks
		if (problem != null) {
			manager.returnNozzle(station);
			if (player.isOnline()) player.sendMessage(Main.prefix + problem);
			return false;
		}
		if (ticks++ % DRAW_TICKS == 0) draw();
		return true;
	}

	/**
	 * @return why the nozzle has to go back to the pump, null if it doesn't
	 */
	private @Nullable String getProblem() {
		if (!player.isOnline() || player.isDead() || !SchedulerUtil.isOwned(player)) return MessagesConfig.STATION_NOZZLE_RETURNED;
		double range = Main.stationRange + PLAYER_RANGE;
		Location hand = player.getLocation();
		if (hand.getWorld() != location.getWorld() || hand.distanceSquared(location) > range * range || ++idle > IDLE_TICKS)
			return MessagesConfig.STATION_NOZZLE_RETURNED;

		VehicleEntity vehicle = getVehicle();
		if (vehicle == null) return player.getVehicle() == null ? null : MessagesConfig.STATION_NOZZLE_RETURNED;
		return isParked(location, vehicle) ? null : MessagesConfig.STATION_MOVED;
	}

	/**
	 * @return true if a vehicle is still, close to the station
	 */
	static boolean isParked(@NotNull Location station, @NotNull VehicleEntity vehicle) {
		return !vehicle.isInvalid() && SchedulerUtil.isOwned(vehicle.getDriverSeat())
				&& StationManager.isInRange(station, vehicle.getDriverSeat().getLocation()) && Math.abs(vehicle.getSpeed()) <= 0.05;
	}

	private void draw() {
		if (!location.getWorld().isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return;

		Vector facing;
		Vector end;
		double floor = location.getY();
		Attached attached = this.attached;
		if (attached != null) {
			if (attached.vehicle.isInvalid() || !SchedulerUtil.isOwned(attached.vehicle.getDriverSeat())) return;
			VehicleFrame frame = VehicleFrame.of(attached.vehicle);
			if (frame == null || frame.getWorld() != location.getWorld()) return;
			Vector port = frame.toWorld(attached.port);
			facing = frame.toWorld(attached.port.clone().add(attached.inward)).subtract(port).normalize();
			end = port.subtract(facing.clone().multiply(NOZZLE_LENGTH));
			floor = Math.min(floor, frame.getOrigin().getY());
		} else {
			Location hand = player.getLocation();
			floor = Math.min(floor, hand.getY());
			hand.setPitch(0);
			facing = hand.getDirection();
			end = hand.toVector().add(new Vector(-facing.getZ(), 0, facing.getX()).multiply(0.35))
					.add(facing.clone().multiply(0.3)).add(new Vector(0, player.isSneaking() ? 0.65 : 0.85, 0));
		}

		List<Vector> points = curve(anchor.toVector(), end, floor + 0.05);
		if (XReflection.supports(1, 19, 4)) {
			if (hose == null) hose = new HoseDisplay();
			hose.update(anchor, points, facing, station.getSale() == null ? -1 : ticks / DRAW_TICKS % SEGMENTS);
		} else if (ticks % (DRAW_TICKS * 2) == 1) {
			for (Vector point : points) EffectUtil.blockParticles(point.toLocation(location.getWorld()), Material.COAL_BLOCK, 1, 0);
		}
	}

	/**
	 * The hose hangs between the two points, less when it is stretched, and lies on the floor.
	 */
	static @NotNull List<Vector> curve(@NotNull Vector from, @NotNull Vector to, double floor) {
		Vector path = to.clone().subtract(from);
		double sag = Math.max(0.25, 1.3 - path.length() * 0.09);
		List<Vector> points = new ArrayList<>(SEGMENTS + 1);
		for (int i = 0; i <= SEGMENTS; i++) {
			double t = i / (double) SEGMENTS;
			Vector point = from.clone().add(path.clone().multiply(t));
			// The ends are never moved
			if (i > 0 && i < SEGMENTS) point.setY(Math.max(Math.min(floor, point.getY()), point.getY() - sag * 4 * t * (1 - t)));
			points.add(point);
		}
		return points;
	}

	/** A vehicle and the point of its side where the nozzle is, in its local space */
	static final class Attached {
		private final VehicleEntity vehicle;
		final Vector port;
		final Vector inward;

		private Attached(VehicleEntity vehicle, Vector port, Vector inward) {
			this.vehicle = vehicle;
			this.port = port;
			this.inward = inward;
		}

		private static Attached at(VehicleEntity vehicle, @Nullable Vector clicked) {
			List<HitboxBox> boxes = vehicle.getType().getHitbox().getBoxes();
			HitboxBox box = boxes.isEmpty() ? new HitboxBox(-0.5, 0, -0.5, 0.5, 1, 0.5) : boxes.get(0);
			if (clicked == null) // The side, close to the back
				return at(vehicle, box, new Vector(box.getMinX() + box.getLength() * 0.25, box.getMaxY(), box.getMaxZ()));
			for (HitboxBox other : boxes) {
				if (distanceSquared(other, clicked) < distanceSquared(box, clicked)) box = other;
			}
			return at(vehicle, box, clicked);
		}

		private static double distanceSquared(HitboxBox box, Vector point) {
			return clamp(point, box).distanceSquared(point);
		}

		private static Vector clamp(Vector point, HitboxBox box) {
			return new Vector(Math.max(box.getMinX(), Math.min(box.getMaxX(), point.getX())),
					Math.max(box.getMinY(), Math.min(box.getMaxY(), point.getY())),
					Math.max(box.getMinZ(), Math.min(box.getMaxZ(), point.getZ())));
		}

		/**
		 * Moves the point to the closest side: players also click the roof and the hood.
		 */
		static Attached at(@Nullable VehicleEntity vehicle, HitboxBox box, Vector clicked) {
			Vector port = clamp(clicked, box);
			port.setY(Math.min(port.getY(), box.getMinY() + Math.min(PORT_HEIGHT, box.getHeight() * 0.6)));

			double back = port.getX() - box.getMinX(), front = box.getMaxX() - port.getX();
			double left = port.getZ() - box.getMinZ(), right = box.getMaxZ() - port.getZ();
			double closest = Math.min(Math.min(back, front), Math.min(left, right));
			Vector inward;
			if (closest == left) {
				port.setZ(box.getMinZ());
				inward = new Vector(0, 0, 1);
			} else if (closest == right) {
				port.setZ(box.getMaxZ());
				inward = new Vector(0, 0, -1);
			} else if (closest == back) {
				port.setX(box.getMinX());
				inward = new Vector(1, 0, 0);
			} else {
				port.setX(box.getMaxX());
				inward = new Vector(-1, 0, 0);
			}
			return new Attached(vehicle, port, inward);
		}
	}
}
