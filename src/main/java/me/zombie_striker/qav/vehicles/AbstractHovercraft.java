package me.zombie_striker.qav.vehicles;

import com.cryptomorin.xseries.particles.XParticle;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.physics.Driving;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.physics.DrivingState.Key;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Glides on a cushion of air over the ground and the water. It has no grip: it keeps sliding when it turns.
 */
public class AbstractHovercraft extends AbstractVehicle {
	/** The highest step it can climb */
	private static final double STEP = 1.1;
	private double height = 0.2;
	private double grip = 0.055;

	public AbstractHovercraft(String name, int id) {
		super(name, id);
	}

	@Override
	public void loadSettings(@NotNull ConfigurationSection c) {
		height = c.getDouble("hovercraft.height", height);
		grip = c.getDouble("hovercraft.grip", grip);
	}

	@Override
	public void handleTurnLeft(VehicleEntity ve, Player player) {
		turn(ve, true);
	}

	@Override
	public void handleTurnRight(VehicleEntity ve, Player player) {
		turn(ve, false);
	}

	@Override
	public void handleSpeedIncrease(VehicleEntity ve, Player player) {
		if (handleFuel(ve, player)) throttle(ve, true, 0);
	}

	@Override
	public void handleSpeedDecrease(VehicleEntity ve, Player player) {
		if (handleFuel(ve, player)) throttle(ve, false, -getMaxBackupSpeed());
	}

	@Override
	public void handleSpace(VehicleEntity ve, Player player) {
		ve.getDriving().press(Key.HANDBRAKE);
	}

	@Override
	public void tick(VehicleEntity ve) {
		if (ve.getHealth() <= 0 && Main.freezeOnDestroy) return;

		DrivingState state = ve.getDriving();
		Location location = ve.getDriverSeat().getLocation();
		boolean engine = ve.getDriver() instanceof Player && hasFuel(ve);
		boolean brake = state.isPressed(Key.HANDBRAKE);
		double drag = brake ? 0.03 : state.isPressed(Key.FORWARD) || state.isPressed(Key.BACKWARD) ? 0 : 0.004;
		double speed = ve.getSpeed();
		speed -= Math.signum(speed) * Math.min(Math.abs(speed), drag);
		ve.setSpeed(speed);

		// Where it slides to follows slowly where it points
		Vector drift = Driving.glide(ve, brake ? grip * 2 : grip, 0.16);

		Vector ahead = drift.lengthSquared() < 1e-6 ? new Vector() : drift.clone().normalize().multiply(2.2 + drift.length());
		double ground = surface(location, STEP);
		double front = ahead.lengthSquared() == 0 ? ground : surface(location.clone().add(ahead), STEP + 0.3);
		if (front > location.getY() + STEP) {
			// A wall
			if (Math.abs(speed) > 0.25) EffectUtil.sound(location, "minecraft:entity.zombie.attack_iron_door", 0.5, 0.7);
			ve.setSpeed(-speed * 0.3);
			drift.multiply(-0.3);
			front = ground;
		}

		double target = Math.max(ground, front) + (engine ? height : 0);
		double current = ve.getDirectionYheight();
		if (location.getY() - target > 0.9) current = Math.max(-1, current - 0.05);
		else current += (Math.max(-0.35, Math.min(0.42, (target - location.getY()) * 0.4)) - current) * 0.5;
		ve.setDirectionYHeight(current);

		drift.setY(current);
		move(ve, drift);
		// Called back from a protected region
		if (ve.isInvalid()) return;
		effects(ve, location, engine, Math.min(1, Math.abs(speed) / Math.max(0.1, ve.getMaxSpeed())));
	}

	/**
	 * @return the height of the ground or of the water, or something higher than the step in front of a wall
	 */
	private static double surface(Location location, double step) {
		double y = location.getY();
		if (BlockCollisionUtil.isSolidAt(location.clone().add(0, step, 0))) return y + step + 1;
		for (double offset = step; offset > -3; offset -= 0.125) {
			Location point = location.clone().add(0, offset, 0);
			if (BlockCollisionUtil.isSolidAt(point)) return y + offset + 0.0625;
			if (BlockCollisionUtil.isWater(point)) {
				if (BlockCollisionUtil.isWater(point.clone().add(0, 1, 0))) return y + step;
				return Math.floor(point.getY()) + 0.89;
			}
		}
		return y - 3;
	}

	private void effects(VehicleEntity ve, Location location, boolean engine, double share) {
		if (!engine) return;
		long ticks = ve.getTicksLived();
		if (ticks % 2 == 0) {
			Location under = location.clone().add(0, -0.35, 0);
			boolean water = BlockCollisionUtil.isWater(under);
			double angle = ticks * 0.9;
			Location edge = location.clone().add(Math.cos(angle) * 1.9, 0.1, Math.sin(angle) * 1.9);
			if (water) EffectUtil.particle(edge, XParticle.SPLASH, 6 + (int) (share * 14), 0.5, 0.1);
			else {
				Material material = BlockCollisionUtil.getMaterial(under);
				if (material != null && material.isSolid()) EffectUtil.blockParticles(edge, material, 2 + (int) (share * 4), 0.4);
			}
		}
		if (ticks % 12 == 0) EffectUtil.sound(ve.getDriverSeat(), "minecraft:entity.phantom.flap", 0.25 + share * 0.35, 0.5 + share * 0.5);
		if (ticks % 30 == 0) EffectUtil.sound(ve.getDriverSeat(), "minecraft:item.elytra.flying", 0.03 + share * 0.08, 1.3 + share * 0.5);
	}
}
