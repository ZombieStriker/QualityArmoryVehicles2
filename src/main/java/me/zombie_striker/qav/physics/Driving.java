package me.zombie_striker.qav.physics;

import com.cryptomorin.xseries.particles.XParticle;
import com.cryptomorin.xseries.reflection.XReflection;
import com.cryptomorin.xseries.XAttribute;
import me.zombie_striker.qav.api.events.VehicleChangeSpeedEvent;
import me.zombie_striker.qav.api.events.VehicleDamageEvent;
import me.zombie_striker.qav.api.events.VehicleTurnEvent;
import me.zombie_striker.qav.hitbox.HitboxBox;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.physics.DrivingState.Key;
import me.zombie_striker.qav.upgrades.Upgrade;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.HeadPoseUtil;
import me.zombie_striker.qav.util.SeatUtil;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.Bukkit;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * Moves the vehicles: engine with automatic or manual gears, grip of the ground, drifting, slopes and walls.
 */
public final class Driving {
	/** The share of the maximum speed where each gear ends */
	private static final double[] GEARS = {0.17, 0.35, 0.55, 0.77, 1.01};
	/** How much each manual gear pulls: the first ones are stronger */
	private static final double[] TORQUE = {1.3, 1.2, 1.1, 1.05, 1};
	private static final double SHIFT_RPM = 0.82;
	private static final int NEUTRAL = 0, REVERSE = -1;
	private static final double STEP = 1.05;
	private static final double COLUMN = 0.5;
	private static final double DRIFT_START = 0.17;
	private static final double DRIFT_END = 0.08;
	private static final int SMALL_BOOST = 25;
	private static final int BIG_BOOST = 60;

	private Driving() {
	}

	/**
	 * Updates the speed and the direction of a vehicle with wheels.
	 *
	 * @param ve      the vehicle
	 * @param climbs  true if the vehicle can climb blocks
	 * @param pivots  true if the vehicle can turn while it is not moving
	 * @param hull    true if the whole length of the vehicle stops on walls
	 * @param jump    the vertical velocity used to climb blocks on the versions without a step height
	 * @return the velocity of the vehicle
	 */
	public static @NotNull Vector drive(@NotNull VehicleEntity ve, boolean climbs, boolean pivots, boolean hull, double jump) {
		DrivingState state = ve.getDriving();
		Entity seat = ve.getDriverSeat();
		Location location = seat.getLocation();
		state.ticks++;
		state.grounded = seat.isOnGround() || BlockCollisionUtil.isSolidAt(location.clone().subtract(0, 0.12, 0));

		Material ground = BlockCollisionUtil.getMaterial(location.clone().subtract(0, 0.4, 0));
		Terrain terrain = state.grounded ? Terrain.of(ground) : Terrain.ROAD;
		// Better tires are less affected by the ground
		double tires = Upgrade.TIRES.getMultiplier(ve.getProperties());
		double grip = 1 - (1 - terrain.getGrip()) / tires;
		double top = ve.getMaxSpeed();
		double max = top * (1 - (1 - terrain.getSpeed()) / tires);

		double speed = accelerate(ve, state, max, top, 0.4 + 0.6 * grip);
		if (Main.customSpeedModifier.containsKey(ground))
			speed *= Main.customSpeedModifier.getOrDefault(ground, 1.0);

		steer(ve, state, speed, top, pivots);
		speed = slide(ve, state, speed, grip);

		boolean canStep = climbs && canStep(state, seat);
		double vertical = seat.getVelocity().getY();
		vertical = state.grounded ? Math.min(vertical, 0) : Math.max(-1.5, vertical - 0.05);
		if (state.grounded && canStep) vertical = -0.08;

		Vector forward = new Vector(-Math.sin(state.travel), 0, Math.cos(state.travel));
		Profile profile = Profile.scan(ve, location, forward, speed, climbs ? STEP : 0.55, hull);
		if (profile.wall && speed != 0) {
			speed = hit(ve, state, speed, profile);
		} else if (profile.side != 0) {
			// Slide along the wall
			speed *= 0.93;
			ve.setAngle(ve.getAngleRotation() - profile.side * 0.03 * Math.signum(speed));
		}
		if (climbs && !canStep && profile.climb && Math.abs(speed) > 0.02) vertical = jump;

		double slope = state.grounded ? profile.slope : state.slope * 0.9;
		state.slope += (slope - state.slope) * 0.3;
		// The body leans outside in the turns, and back when it accelerates
		double change = speed - state.lastSpeed;
		double pitch = clamp(-change * (state.isBoosting() ? 1.6 : 1.1), 0.09);
		double roll = clamp(-state.steer * Math.min(1, Math.abs(speed) / 0.7) * 0.05 - state.slip * 0.12, 0.12);
		state.pitch += (pitch - state.pitch) * 0.25;
		state.roll += (roll - state.roll) * 0.2;
		state.lastSpeed = speed;

		ve.setSpeed(speed);
		effects(ve, state, speed, top, ground);
		state.release();

		return new Vector(-Math.sin(state.travel) * speed, vertical, Math.cos(state.travel) * speed);
	}

	/**
	 * Turns smoothly the vehicles that don't use {@link #drive}, and leans them in the turns.
	 */
	public static void fly(@NotNull VehicleEntity ve, double bank, double nose) {
		DrivingState state = ve.getDriving();
		state.ticks++;
		steer(ve, state, ve.getSpeed(), ve.getMaxSpeed(), true);
		state.travel = ve.getAngleRotation();
		double share = Math.min(1, Math.abs(ve.getSpeed()) / Math.max(0.1, ve.getMaxSpeed()));
		state.roll += (state.steer * bank * (0.3 + 0.7 * share) - state.roll) * 0.12;
		state.pitch += (nose * share * Math.signum(ve.getSpeed()) - state.pitch) * 0.1;
		state.lastSpeed = ve.getSpeed();
		state.release();
	}

	/**
	 * Turns a submarine, its nose follows where it is going.
	 *
	 * @param pitch positive when the nose goes down
	 */
	public static void swim(@NotNull VehicleEntity ve, double bank, double pitch) {
		DrivingState state = ve.getDriving();
		double before = state.pitch;
		fly(ve, bank, 0);
		state.pitch = before + (pitch - before) * 0.1;
	}

	/**
	 * Turns a hovercraft, that keeps moving where it was going for a while.
	 *
	 * @param grip how fast it follows its nose, from 0 to 1
	 * @return the horizontal velocity
	 */
	public static @NotNull Vector glide(@NotNull VehicleEntity ve, double grip, double bank) {
		DrivingState state = ve.getDriving();
		double travel = state.travel;
		double speed = ve.getSpeed();
		double acceleration = speed - state.lastSpeed;
		fly(ve, -bank, 0);
		double heading = state.travel;
		if (Double.isNaN(travel) || Math.abs(speed) < 0.04) travel = heading;
		state.travel = wrap(travel + wrap(heading - travel) * grip);
		state.slip = clamp(wrap(heading - state.travel), 1.4);
		state.travel = wrap(heading - state.slip);
		state.pitch += (clamp(-acceleration * 4, 0.12) - state.pitch) * 0.15;
		// The direction of the vehicle, turned back by the slip
		Vector forward = ve.getDirection().clone().setY(0).normalize();
		double cos = Math.cos(-state.slip), sin = Math.sin(-state.slip);
		return new Vector(forward.getX() * cos - forward.getZ() * sin, 0, forward.getX() * sin + forward.getZ() * cos).multiply(speed);
	}

	private static double accelerate(VehicleEntity ve, DrivingState state, double max, double top, double traction) {
		double speed = ve.getSpeed();
		double before = speed;
		boolean forward = state.isPressed(Key.FORWARD);
		boolean backward = state.isPressed(Key.BACKWARD);
		boolean handbrake = state.isPressed(Key.HANDBRAKE);
		double power = ve.getType().getAcceleration() * 0.5 * traction;
		state.braking = false;

		if (state.boostTicks > 0) {
			state.boostTicks--;
			max *= 1.3;
			power *= 2.2;
		}

		boolean manual = ve.getType().hasManualGears();
		if (!state.grounded) {
			// No wheel touches the ground
			speed *= 0.998;
		} else if (manual) {
			speed = accelerateManual(ve, state, speed, max, top, power, traction);
		} else if (forward && !(backward && speed > 0)) {
			if (speed < -0.01) {
				state.braking = true;
				speed = Math.min(0, speed + 0.055 * traction);
			} else if (speed < max) {
				double share = speed / Math.max(0.01, max);
				double pull = 1 - 0.8 * Math.pow(Math.max(0, share), 1.6);
				if (state.shiftTicks > 0) pull *= 0.35;
				speed = Math.min(max, speed + power * pull);
			}
		} else if (backward) {
			if (speed > 0.01) {
				state.braking = true;
				speed = Math.max(0, speed - 0.055 * traction);
			} else {
				speed = Math.max(-ve.getType().getMaxBackupSpeed(), speed - power * 0.8);
			}
		} else {
			speed = approach(speed, 0, 0.005 + 0.012 * Math.abs(speed));
		}
		if (handbrake && state.grounded) speed = approach(speed, 0, Math.abs(state.steer) > 0.3 ? 0.009 : 0.035);
		// On slower ground, or after a boost
		if (speed > max) speed = Math.max(max, speed - 0.03);
		if (!forward && !backward && Math.abs(speed) < 0.012) speed = 0;

		if (state.shiftTicks > 0) state.shiftTicks--;
		double share = Math.abs(speed) / Math.max(0.01, top);
		if (manual) updateManual(ve, state, speed, share);
		else updateAutomatic(state, speed, share);

		if (speed != before && (forward || backward)) {
			VehicleChangeSpeedEvent event = new VehicleChangeSpeedEvent(ve, before, speed);
			Bukkit.getPluginManager().callEvent(event);
			if (event.isCanceled()) return before;
		}
		return speed;
	}

	/**
	 * The driver chooses the gear: each one has its own maximum speed, and pulls less when the vehicle is too slow for it.
	 */
	private static double accelerateManual(VehicleEntity ve, DrivingState state, double speed, double max, double top, double power, double traction) {
		int gear = state.gear;
		boolean gas = state.isPressed(Key.FORWARD);
		if (state.isPressed(Key.BACKWARD)) {
			state.braking = Math.abs(speed) > 0.01;
			return approach(speed, 0, 0.055 * traction);
		}
		if (gear != NEUTRAL && gas && speed * gear < -0.01) {
			// Still moving in the other direction
			state.braking = true;
			return approach(speed, 0, 0.055 * traction);
		}
		if (gear == REVERSE) {
			double limit = ve.getType().getMaxBackupSpeed();
			if (gas) return speed > -limit ? Math.max(-limit, speed - power * 0.8) : approach(speed, -limit, 0.02);
		} else if (gear > NEUTRAL) {
			double limit = Math.min(max, GEARS[gear - 1] * top * (state.isBoosting() ? 1.3 : 1));
			// The engine slows down a vehicle that is too fast for the gear
			if (speed > limit) return Math.max(limit, speed - 0.022);
			if (gas) {
				double pull = (1 - 0.8 * Math.pow(Math.max(0, speed / Math.max(0.01, max)), 1.6)) * TORQUE[gear - 1] * getEffort(gear, speed / Math.max(0.01, top));
				if (state.shiftTicks > 0) pull *= 0.35;
				return Math.min(limit, speed + power * pull);
			}
		}
		return approach(speed, 0, (0.005 + 0.012 * Math.abs(speed)) * (gear == NEUTRAL ? 0.6 : 1));
	}

	/**
	 * @return from 0.15 when the vehicle is too slow for the gear to 1
	 */
	private static double getEffort(int gear, double share) {
		if (gear <= 1) return 1;
		double start = GEARS[gear - 2] * 0.75;
		return Math.max(0.15, Math.min(1, share / start));
	}

	private static void updateManual(VehicleEntity ve, DrivingState state, double speed, double share) {
		double rpm = 0;
		if (state.gear == NEUTRAL) rpm = state.isPressed(Key.FORWARD) ? 0.95 : 0;
		else if (state.gear == REVERSE) rpm = Math.abs(speed) / Math.max(0.01, ve.getType().getMaxBackupSpeed());
		else rpm = share / GEARS[state.gear - 1];
		state.rpm += (0.12 + 0.88 * clamp(rpm, 1) - state.rpm) * 0.4;

		state.advice = 0;
		if (state.gear > NEUTRAL && state.gear < GEARS.length && state.rpm > SHIFT_RPM) state.advice = 1;
		else if (state.gear > 1 && speed >= 0 && getEffort(state.gear, share) < 0.6) state.advice = -1;
	}

	/**
	 * Changes the manual gear.
	 *
	 * @param steps positive for the next gears, negative for the previous ones
	 */
	public static void shift(@NotNull VehicleEntity ve, int steps) {
		if (!ve.getType().hasManualGears() || ve.getDriverSeat() == null) return;
		DrivingState state = ve.getDriving();
		int gear = state.gear;
		for (int i = 0; i < Math.abs(steps); i++) {
			int next = gear + Integer.signum(steps);
			if (next < REVERSE || next > GEARS.length) break;
			// The gears of the other direction don't fit while it is moving
			if (next == REVERSE && ve.getSpeed() > 0.05 || next == 1 && gear == NEUTRAL && ve.getSpeed() < -0.05) {
				EffectUtil.sound(ve.getDriverSeat(), "minecraft:block.grindstone.use", 0.35, 1.7);
				break;
			}
			gear = next;
		}
		if (gear == state.gear) return;
		// With the right timing almost no speed is lost
		state.shiftTicks = gear > state.gear && state.rpm > SHIFT_RPM ? 1 : 4;
		state.gear = gear;
		EffectUtil.sound(ve.getDriverSeat(), "minecraft:block.iron_trapdoor.close", 0.3, gear == NEUTRAL ? 1.9 : 1.5);
	}

	private static void updateAutomatic(DrivingState state, double speed, double share) {
		// It could have been manual before
		int gear = Math.max(1, state.gear);
		if (gear < GEARS.length && share > GEARS[gear - 1]) {
			gear++;
			state.shiftTicks = 3;
		} else if (gear > 1 && share < GEARS[gear - 2] - 0.05) {
			gear--;
		}
		state.gear = speed < 0 ? 1 : gear;
		double low = state.gear == 1 ? 0 : GEARS[state.gear - 2] * 0.6;
		double rpm = 0.12 + 0.88 * clamp((share - low) / (GEARS[state.gear - 1] - low), 1);
		state.rpm += (Math.max(0, rpm) - state.rpm) * 0.4;
	}

	private static void steer(VehicleEntity ve, DrivingState state, double speed, double top, boolean pivots) {
		double target = (state.isPressed(Key.TURN_RIGHT) ? 1 : 0) - (state.isPressed(Key.TURN_LEFT) ? 1 : 0);
		state.steer += (target - state.steer) * (target == 0 ? 0.35 : 0.25);
		if (Math.abs(state.steer) < 0.01) state.steer = 0;
		if (state.steer == 0) return;

		double moving = Math.abs(speed);
		double factor = 1 - 0.3 * Math.min(1, moving / Math.max(0.1, top));
		if (!pivots) factor *= Math.min(1, moving / 0.22);
		else if (moving < 0.1) factor *= 0.7;
		if (speed < 0 && !pivots) factor = -factor;
		if (state.isPressed(Key.HANDBRAKE) && moving > 0.3) factor *= 1.45;
		if (factor == 0) return;

		double angle = ve.getAngleRotation();
		double turned = angle + state.steer * factor * ve.getTurnRate() * ve.getType().getRotationMultiplier();
		VehicleTurnEvent event = new VehicleTurnEvent(ve, angle, turned);
		Bukkit.getPluginManager().callEvent(event);
		if (event.isCanceled()) return;
		ve.setAngle(wrap(turned));
		HeadPoseUtil.setHeadPoseUsingReflection(ve);
	}

	/**
	 * Moves the direction of the vehicle to where it points: how fast depends on the grip.
	 */
	private static double slide(VehicleEntity ve, DrivingState state, double speed, double grip) {
		double heading = ve.getAngleRotation();
		if (Double.isNaN(state.travel) || Math.abs(speed) < 0.06 || !Main.enableDrifting) state.travel = heading;

		if (state.grounded) {
			double follow = 0.6 * grip;
			if (state.isPressed(Key.HANDBRAKE) && Math.abs(speed) > 0.3) follow = Math.min(follow, 0.11);
			else if (state.driftTicks > 0) follow = Math.min(follow, state.isPressed(Key.FORWARD) ? 0.15 : 0.22);
			state.travel = wrap(state.travel + wrap(heading - state.travel) * follow);
		}
		state.slip = clamp(wrap(heading - state.travel), 0.95);
		state.travel = wrap(heading - state.slip);

		double limit = state.driftTicks > 0 ? DRIFT_END : DRIFT_START;
		if (state.grounded && speed > 0.33 && Math.abs(state.slip) > limit) {
			state.driftTicks++;
		} else if (state.driftTicks > 0 && state.grounded) {
			if (Main.enableDriftBoost && state.driftTicks > SMALL_BOOST && speed > 0.33 && state.isPressed(Key.FORWARD)) {
				boolean big = state.driftTicks > BIG_BOOST;
				state.boost(big ? 32 : 16);
				EffectUtil.sound(ve.getDriverSeat(), "minecraft:entity.firework_rocket.launch", 0.8, big ? 0.7 : 1);
			}
			state.driftTicks = 0;
		}
		return speed * (1 - 0.012 * Math.abs(state.slip));
	}

	private static double hit(VehicleEntity ve, DrivingState state, double speed, Profile profile) {
		double impact = Math.abs(speed);
		if (impact < 0.3) return 0;
		state.impactTicks = 10;
		state.driftTicks = 0;
		state.boostTicks = 0;
		state.pitch = 0.12 * Math.signum(speed);

		if (profile.hit != null) {
			EffectUtil.blockParticles(profile.hit, BlockCollisionUtil.getMaterial(profile.hit), (int) (30 * impact) + 5, 0.4);
			EffectUtil.sound(profile.hit, "minecraft:entity.zombie.attack_iron_door", Math.min(1, impact), 0.6);
			EffectUtil.sound(profile.hit, "minecraft:block.glass.break", impact * 0.6, 0.7);
		}
		if (Main.collisionDamage > 0 && Main.enableVehicleDamage) {
			VehicleDamageEvent event = new VehicleDamageEvent(ve, (impact - 0.25) * Main.collisionDamage);
			Bukkit.getPluginManager().callEvent(event);
			// A crash never destroys the vehicle on its own
			if (!event.isCanceled()) ve.setHealth(Math.min(ve.getHealth(), Math.max(1, ve.getHealth() - event.getDamage())));
		}
		return -speed * 0.25;
	}

	private static void effects(VehicleEntity ve, DrivingState state, double speed, double top, Material ground) {
		Entity seat = ve.getDriverSeat();
		AbstractVehicle type = ve.getType();
		if (state.impactTicks > 0) state.impactTicks--;

		boolean fast = Math.abs(speed) > 0.33;
		if (state.grounded && fast && (state.driftTicks > 2 || state.isPressed(Key.HANDBRAKE))) {
			Vector back = ve.getDirection().clone().setY(0).normalize().multiply(-1.3);
			Vector side = new Vector(-back.getZ(), 0, back.getX()).normalize().multiply(0.75);
			for (int i = -1; i <= 1; i += 2) {
				Location wheel = seat.getLocation().add(back).add(side.clone().multiply(i)).add(0, 0.15, 0);
				EffectUtil.particle(wheel, XParticle.CLOUD, 1, 0.08, 0.01);
				if (state.ticks % 2 == 0) EffectUtil.blockParticles(wheel, ground, 3, 0.1);
				if (Main.enableDriftBoost && state.driftTicks > SMALL_BOOST)
					EffectUtil.particle(wheel, state.driftTicks > BIG_BOOST ? XParticle.SOUL_FIRE_FLAME : XParticle.FLAME, 2, 0.06, 0.03);
			}
			if (type.canPlaySkidSounds() && state.ticks % 16 == 0)
				EffectUtil.sound(seat, "carskid", 0.45 * type.getSoundVolume(), 1.2 + Math.abs(state.slip) * 0.4);
		} else if (state.grounded && fast && state.ticks % 3 == 0 && Terrain.of(ground).getGrip() < 0.95) {
			// Dust raised by the wheels
			EffectUtil.blockParticles(seat.getLocation().subtract(ve.getDirection().clone().multiply(1.4)).add(0, 0.1, 0), ground, 4, 0.35);
		}
		if (state.isBoosting()) {
			Location exhaust = seat.getLocation().subtract(ve.getDirection().clone().multiply(2)).add(0, 0.35, 0);
			EffectUtil.particle(exhaust, XParticle.FLAME, 4, 0.12, 0.04);
		}

		if (ve.getDriver() == null || type.getSound() == null || type.getSound().equalsIgnoreCase("null") || !type.hasFuel(ve)) return;
		boolean idle = Math.abs(speed) < 0.02 && !state.isPressed(Key.FORWARD);
		if (state.ticks % (idle ? 20 : 11) != 0) return;
		double pitch = idle ? 0.55 : 0.6 + state.rpm * 0.75 + (state.isBoosting() ? 0.15 : 0);
		EffectUtil.sound(seat, type.getSound(), type.getSoundVolume() * (idle ? 0.25 : 0.45 + 0.4 * state.rpm), pitch);
	}

	/**
	 * Lets the armor stand climb the blocks smoothly instead of jumping. Only supported on 1.21+
	 */
	private static boolean canStep(DrivingState state, Entity seat) {
		if (state.stepEntity == seat) return state.canStep;
		state.stepEntity = seat;
		state.canStep = XReflection.supports(1, 21, 0) && seat instanceof ArmorStand
				&& SeatUtil.setAttribute((ArmorStand) seat, XAttribute.STEP_HEIGHT, STEP);
		return state.canStep;
	}

	private static double approach(double value, double target, double step) {
		return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
	}

	private static double clamp(double value, double limit) {
		return Math.max(-limit, Math.min(limit, value));
	}

	private static double wrap(double angle) {
		return Math.atan2(Math.sin(angle), Math.cos(angle));
	}

	/**
	 * The ground in front and behind the vehicle
	 */
	private static final class Profile {
		private boolean wall;
		private boolean climb;
		private int side;
		private double slope;
		private Location hit;

		private static Profile scan(VehicleEntity ve, Location location, Vector forward, double speed, double step, boolean hull) {
			Profile profile = new Profile();
			HitboxBox box = null;
			for (HitboxBox b : ve.getType().getHitbox().getBoxes()) box = box == null ? b : box.union(b);
			double front = box == null ? 1.5 : Math.max(0.8, Math.min(4, box.getMaxX() - 0.4));
			double back = box == null ? 1.5 : Math.max(0.8, Math.min(4, -box.getMinX() - 0.4));
			double width = box == null ? 0.6 : Math.min(1, box.getWidth() * 0.35);

			Vector heading = ve.getDirection().clone().setY(0).normalize();
			double[] ahead = profile.column(location, heading, front, STEP);
			double[] behind = profile.column(location, heading.clone().multiply(-1), back, STEP);
			profile.slope = -Math.atan2(clamp(ahead[1] - behind[1], 3), Math.max(1.5, ahead[0] + behind[0]));

			if (speed == 0) return profile;
			double length = (hull ? speed > 0 ? front : back : 0.5) + Math.abs(speed);
			Vector direction = forward.clone().multiply(Math.signum(speed));
			double[] center = profile.column(location, direction, length, step);
			profile.wall = center[2] > 0;
			Location near = location.clone().add(direction.clone().multiply(0.45 + Math.abs(speed)));
			profile.climb = BlockCollisionUtil.isSolidAt(near.clone().add(0, 0.05, 0));
			if (profile.wall) {
				profile.hit = location.clone().add(direction.clone().multiply(center[0])).add(0, center[1] + 1.2, 0);
			} else if (hull) {
				Vector right = new Vector(-direction.getZ(), 0, direction.getX()).multiply(width);
				boolean r = profile.column(location.clone().add(right), direction, length, step)[2] > 0;
				boolean l = profile.column(location.clone().subtract(right), direction, length, step)[2] > 0;
				if (r && l) {
					profile.wall = true;
					profile.hit = location.clone().add(direction.clone().multiply(length)).add(0, 1.2, 0);
				} else if (r || l) {
					profile.side = r ? 1 : -1;
				}
			}
			return profile;
		}

		/**
		 * Follows the ground in a direction.
		 *
		 * @return the distance, the height of the ground compared to the start, and 1 if it stopped on a wall
		 */
		private double[] column(Location start, Vector direction, double length, double step) {
			double height = 0;
			double distance = 0;
			while (distance < length) {
				distance = Math.min(length, distance + COLUMN);
				Location point = start.clone().add(direction.clone().multiply(distance)).add(0, height, 0);
				if (BlockCollisionUtil.isSolidAt(point.clone().add(0, step, 0))) return new double[]{distance - COLUMN, height, 1};
				if (BlockCollisionUtil.isSolidAt(point.clone().add(0, 0.55, 0))) height += 1;
				else if (BlockCollisionUtil.isSolidAt(point.clone().add(0, 0.05, 0))) height += 0.5;
				else if (!BlockCollisionUtil.isSolidAt(point.clone().add(0, -0.45, 0))) height -= 1;
			}
			return new double[]{distance, height, 0};
		}
	}
}
