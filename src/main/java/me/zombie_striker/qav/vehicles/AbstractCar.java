package me.zombie_striker.qav.vehicles;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.api.events.VehicleChangeSpeedEvent;
import me.zombie_striker.qav.api.events.VehicleTurnEvent;
import me.zombie_striker.qav.physics.Driving;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.util.HeadPoseUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.UUID;

public class AbstractCar extends AbstractVehicle {


	private HashMap<UUID, Long> lastSoundBreak = new HashMap<>();
	private HashMap<UUID, Long> lastSoundDrive = new HashMap<>();

	public AbstractCar(String name, int id) {
		super(name, id);
	}

	@Override
	public void handleTurnLeft(VehicleEntity ve, Player player) {
		if (usesPhysics()) {
			turn(ve, true);
			return;
		}
		VehicleTurnEvent e = new VehicleTurnEvent(ve,ve.getAngleRotation(), ve.getAngleRotation() + ve.getTurnRate());
		Bukkit.getPluginManager().callEvent(e);
		if(e.isCanceled())
			return;
		ve.setAngle((ve.getAngleRotation() + ve.getTurnRate()) * this.getRotationMultiplier());
		HeadPoseUtil.setHeadPoseUsingReflection(ve);
	}

	@Override
	public void handleTurnRight(VehicleEntity ve, Player player) {
		if (usesPhysics()) {
			turn(ve, false);
			return;
		}
		VehicleTurnEvent e = new VehicleTurnEvent(ve,ve.getAngleRotation(), ve.getAngleRotation() - ve.getTurnRate());
		Bukkit.getPluginManager().callEvent(e);
		if(e.isCanceled())
			return;
		ve.setAngle((ve.getAngleRotation() - ve.getTurnRate()) * this.getRotationMultiplier());
		HeadPoseUtil.setHeadPoseUsingReflection(ve);
	}

	@Override
	public void handleSpeedIncrease(VehicleEntity ve, Player player) {
		if (usesPhysics()) {
			if (handleFuel(ve, player)) ve.getDriving().press(DrivingState.Key.FORWARD);
			return;
		}
		VehicleChangeSpeedEvent e = new VehicleChangeSpeedEvent(ve,ve.getSpeed(), Math.min(ve.getSpeed() + 0.1, ve.getMaxSpeed()));
		Bukkit.getPluginManager().callEvent(e);
		if(e.isCanceled())
			return;
		if (!this.handleFuel(ve,player)) {
			return;
		}
		ve.setSpeed(Math.min(ve.getSpeed() + 0.1, ve.getMaxSpeed()));
			if (!lastSoundDrive.containsKey(player.getUniqueId())
					|| System.currentTimeMillis() - lastSoundDrive.get(player.getUniqueId()) > 900) {
				lastSoundDrive.put(player.getUniqueId(), System.currentTimeMillis());
				ve.getDriverSeat().getLocation().getWorld().playSound(ve.getDriverSeat().getLocation(), getSound(), (float) getSoundVolume(), 1);
			}
	}

	@Override
	public void handleSpeedDecrease(VehicleEntity ve, Player player) {
		if (usesPhysics()) {
			if (ve.getSpeed() > 0 || hasManualGears() || handleFuel(ve, player)) ve.getDriving().press(DrivingState.Key.BACKWARD);
			return;
		}
		VehicleChangeSpeedEvent e = new VehicleChangeSpeedEvent(ve,ve.getSpeed(), Math.max(ve.getSpeed() - 0.1, -ve.getMaxSpeed()));
		Bukkit.getPluginManager().callEvent(e);
		if(e.isCanceled())
			return;
		if (!this.handleFuel(ve,player)) {
			return;
		}
		ve.setSpeed(Math.max(ve.getSpeed() - 0.1, -ve.getType().getMaxBackupSpeed()));

	}

	@Override
	public void handleSpace(VehicleEntity ve, Player player) {
		if (usesPhysics()) {
			ve.getDriving().press(DrivingState.Key.HANDBRAKE);
			return;
		}
		if(ve.getSpeed()>0) {
			ve.setSpeed(Math.max(ve.getSpeed() - 0.1, -ve.getType().getMaxBackupSpeed()));
		}else{
			ve.setSpeed(Math.max(ve.getSpeed() + 0.1, -ve.getMaxSpeed()));
		}

		if (canPlaySkidSounds()) {
			if (ve.getSpeed() > 0.2 || ve.getSpeed() <-0.2) {
				if (!lastSoundBreak.containsKey(player.getUniqueId())
						|| System.currentTimeMillis() - lastSoundBreak.get(player.getUniqueId()) > 2000) {
					lastSoundBreak.put(player.getUniqueId(), System.currentTimeMillis());
					try {
						player.getWorld().playSound(player.getLocation(),
								me.zombie_striker.qg.guns.utils.WeaponSounds.CARSKID.getSoundName(), (float) ve.getType().getSoundVolume(), (float) 1.3);
					} catch (Error | Exception e4) {
						player.getWorld().playSound(player.getLocation(), "carskid", 0.7f,
								(float) (2.3));
					}
				}
			}
		}
	}

	@Override
	public void tick(VehicleEntity vehicleEntity) {
		if (vehicleEntity.getDriverSeat() == null) return;

		if (!usesPhysics()) {
			basicDirections(vehicleEntity, canJump(), false);
		} else if (vehicleEntity.getHealth() > 0 || !Main.freezeOnDestroy) {
			move(vehicleEntity, Driving.drive(vehicleEntity, canJump(), canTurnInPlace(), Main.wallCollisions && hasHull(), getJumpHeight(vehicleEntity)));
		}
		if(Main.destroyOnWater && vehicleEntity.isSubmerged()){
			vehicleEntity.deconstruct(null,"UnderWater");
		}
	}

	/**
	 * @return false if the vehicle has no gears to change
	 */
	protected boolean hasGearbox() {
		return true;
	}

	public final boolean canHaveManualGears() {
		return hasGearbox() && usesPhysics();
	}

	@Override
	public boolean hasManualGears() {
		return canHaveManualGears() && (getManualGears() == null ? Main.manualGears : getManualGears());
	}

	/**
	 * @return false to move like before 2.7: at full speed in a second, without gears, grip and drifting
	 */
	protected boolean usesPhysics() {
		return Main.enableDrivingPhysics;
	}

	/**
	 * @return true if the whole length of the vehicle stops on the walls, not only its center
	 */
	protected boolean hasHull() {
		return true;
	}
}
