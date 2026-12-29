package me.zombie_striker.qav.vehicles;

import com.cryptomorin.xseries.particles.XParticle;
import com.cryptomorin.xseries.XPotion;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.physics.Driving;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.physics.DrivingState.Key;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Moves under the water: it dives where the driver looks, and the occupants breathe its oxygen.
 */
public class AbstractSubmarine extends AbstractVehicle {
	private static final double MAX_ANGLE = Math.toRadians(40);
	private static final int NIGHT_VISION_TICKS = 320;
	private double waterline = 1.5;
	private double verticalSpeed = 0.2;
	private int oxygenTicks = 180 * 20;
	private boolean lights = true;

	public AbstractSubmarine(String name, int id) {
		super(name, id);
	}

	@Override
	public void loadSettings(@NotNull ConfigurationSection c) {
		waterline = c.getDouble("submarine.waterline", waterline);
		verticalSpeed = c.getDouble("submarine.verticalSpeed", verticalSpeed);
		oxygenTicks = Math.max(1, c.getInt("submarine.oxygen", oxygenTicks / 20) * 20);
		lights = c.getBoolean("submarine.lights", lights);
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

	/**
	 * Without other keys, the ballast tanks move the submarine to where the driver looks.
	 */
	@Override
	public void handleSpace(VehicleEntity ve, Player player) {
		ve.getDriving().press(player.getLocation().getPitch() > 10 ? Key.DOWN : Key.UP);
	}

	@Override
	public void handleVertical(VehicleEntity ve, boolean up) {
		ve.getDriving().press(up ? Key.UP : Key.DOWN);
	}

	/**
	 * @return true if the cabin is under the water
	 */
	public boolean isUnderwater(@NotNull VehicleEntity ve) {
		return BlockCollisionUtil.isWater(ve.getDriverSeat().getLocation().add(0, waterline + 1.1, 0));
	}

	@Override
	public void tick(VehicleEntity ve) {
		if (ve.getHealth() <= 0 && Main.freezeOnDestroy) return;

		Location location = ve.getDriverSeat().getLocation();
		boolean deep = BlockCollisionUtil.isWater(location.clone().add(0, waterline + 0.25, 0));
		boolean floating = deep || BlockCollisionUtil.isWater(location.clone().add(0, waterline - 0.25, 0));
		boolean wet = floating || BlockCollisionUtil.isWater(location.clone().add(0, 0.2, 0));

		DrivingState state = ve.getDriving();
		Entity driver = ve.getDriver();
		double angle = driver instanceof Player ? Math.toRadians(driver.getLocation().getPitch()) : 0;
		// Looking ahead keeps the depth
		angle = Math.abs(angle) < 0.17 ? 0 : Math.max(-MAX_ANGLE, Math.min(MAX_ANGLE, angle - Math.signum(angle) * 0.17));
		if (!deep) angle = Math.max(0, angle);

		double speed = ve.getSpeed();
		if (!wet) speed *= 0.8;
		else if (!state.isPressed(Key.FORWARD) && !state.isPressed(Key.BACKWARD)) speed -= Math.signum(speed) * Math.min(Math.abs(speed), 0.006);
		ve.setSpeed(speed);

		double vertical = -Math.sin(angle) * Math.abs(speed) * Math.signum(speed == 0 ? 1 : speed);
		if (state.isPressed(Key.UP) && hasFuel(ve)) vertical += verticalSpeed;
		if (state.isPressed(Key.DOWN) && hasFuel(ve)) vertical -= verticalSpeed;
		if (!deep) vertical = Math.min(0, vertical);

		double current = ve.getDirectionYheight();
		if (floating) {
			current += (vertical - current) * 0.12;
			// It can't jump out of the water
			if (!deep) current = Math.min(0, current);
		} else {
			current = Math.max(wet ? -0.15 : -1, current - 0.05);
		}
		ve.setDirectionYHeight(current);

		double share = Math.min(1, Math.abs(speed) / Math.max(0.1, ve.getMaxSpeed()));
		Driving.swim(ve, -0.2, floating ? angle * (0.35 + 0.65 * share) * (speed < 0 ? -1 : 1) - current * 0.4 * (1 - share) : 0);

		Vector velocity = ve.getDirection().clone().setY(0).normalize().multiply(speed * Math.cos(angle));
		if (speed != 0 && isBlocked(location, velocity, speed > 0 ? 2.9 : 3.3)) {
			if (Math.abs(speed) > 0.15) {
				EffectUtil.sound(location, "minecraft:block.anvil.land", 0.5, 0.5);
				EffectUtil.sound(location, "minecraft:entity.zombie.attack_iron_door", 0.6, 0.5);
			}
			ve.setSpeed(Math.abs(speed) > 0.05 ? -speed * 0.25 : 0);
			velocity.multiply(-0.25);
		}
		velocity.setY(current);
		move(ve, velocity);
		// Called back from a protected region
		if (ve.isInvalid()) return;
		breathe(ve);
		effects(ve, location, speed, share, wet);
	}

	/**
	 * The armor stand is much smaller than the hull, so its ends are checked too.
	 */
	private static boolean isBlocked(Location location, Vector velocity, double length) {
		Vector forward = velocity.clone().setY(0);
		if (forward.lengthSquared() < 1e-8) return false;
		forward.normalize();
		Vector side = new Vector(-forward.getZ(), 0, forward.getX()).multiply(0.9);
		Location end = location.clone().add(forward.multiply(length)).add(velocity);
		for (double y = 0.6; y < 3; y += 0.9) {
			for (int i = -1; i <= 1; i++) {
				if (BlockCollisionUtil.isSolidAt(end.clone().add(side.clone().multiply(i)).add(0, y, 0))) return true;
			}
		}
		return false;
	}

	@SuppressWarnings("deprecation")
	private void breathe(VehicleEntity ve) {
		DrivingState state = ve.getDriving();
		boolean under = isUnderwater(ve);
		List<Player> crew = new ArrayList<>();
		if (ve.getDriver() instanceof Player) crew.add((Player) ve.getDriver());
		for (Entity seat : ve.getPassagerSeats()) {
			if (seat.getPassenger() instanceof Player) crew.add((Player) seat.getPassenger());
		}

		double air = state.getAir();
		if (!under) air += 1 / 100d;
		else air -= (double) crew.size() / oxygenTicks;
		state.setAir(Math.max(0, Math.min(1, air)));
		if (!under) return;

		for (Player player : crew) {
			// Without oxygen they drown as usual
			if (state.getAir() > 0) player.setRemainingAir(player.getMaximumAir());
			if (lights) light(player);
		}
		if (!crew.isEmpty() && state.getAir() < 0.15 && ve.getTicksLived() % 20 == 0)
			EffectUtil.sound(ve.getDriverSeat(), "minecraft:block.note_block.pling", 0.7, 0.8);
	}

	/**
	 * The lights of the submarine, not shown as a potion.
	 */
	private static void light(Player player) {
		PotionEffectType type = XPotion.NIGHT_VISION.getPotionEffectType();
		if (type == null) return;
		for (PotionEffect effect : player.getActivePotionEffects()) {
			// It blinks during the last ten seconds
			if (effect.getType().equals(type) && (effect.getDuration() > 220 || effect.getDuration() < 0)) return;
		}
		player.addPotionEffect(new PotionEffect(type, NIGHT_VISION_TICKS, 0, true, false), true);
	}

	private void effects(VehicleEntity ve, Location location, double speed, double share, boolean wet) {
		if (!wet) return;
		long ticks = ve.getTicksLived();
		if (Math.abs(speed) > 0.05 && ticks % 2 == 0) {
			Location stern = location.clone().add(0, 1.4, 0).subtract(ve.getDirection().clone().setY(0).normalize().multiply(4.2));
			EffectUtil.particle(stern, XParticle.BUBBLE, (int) (2 + share * 8), 0.35, 0.05);
		}
		if (ve.getDriver() == null || !hasFuel(ve)) return;
		if (ticks % 24 == 0) EffectUtil.sound(ve.getDriverSeat(), "minecraft:entity.minecart.inside.underwater", 0.12 + share * 0.3, 0.6 + share * 0.5);
		if (ticks % 110 == 0 && isUnderwater(ve)) EffectUtil.sound(ve.getDriverSeat(), "minecraft:block.note_block.bell", 0.25, 1.35);
	}
}
