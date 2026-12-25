package me.zombie_striker.qav.vehicles;

import me.zombie_striker.qav.physics.Driving;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class AbstractHelicopter extends AbstractVehicle {
	private double descentSpeed = -0.1;

	public AbstractHelicopter(String name, int id) {
		super(name,id);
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
		if (!this.handleFuel(ve,player)) {
			return;
		}
		throttle(ve, true, 0);
	}

	@Override
	public void handleSpeedDecrease(VehicleEntity ve, Player player) {
		if (!this.handleFuel(ve,player)) {
			return;
		}
		throttle(ve, false, -getMaxBackupSpeed());

	}

	@Override
	public void handleSpace(VehicleEntity ve, Player player) {
		if(player.getLocation().getPitch() > 0) {
			ve.setDirectionYHeight(-1);
		}else{
			ve.setDirectionYHeight(1);
		}
	}

	@Override
	public void handleVertical(VehicleEntity ve, boolean up) {
		ve.setDirectionYHeight(up ? 1 : -1);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void tick(VehicleEntity vehicleEntity) {
		Driving.fly(vehicleEntity, 0.3, 0.22);
		if (vehicleEntity.getDriver() == null || !hasFuel(vehicleEntity)) {
			vehicleEntity.setDirectionYHeight(-1);
		}

		basicDirections(vehicleEntity,false,false,false,false);
	}

	@Override
	public void applyModifiers(VehicleEntity entity, Vector vector) {
		super.applyModifiers(entity,vector);

		// TODO: descentSpeed
	}

	public double getDescentSpeed() {
		return descentSpeed;
	}

	public void setDescentSpeed(double descentSpeed) {
		this.descentSpeed = descentSpeed;
	}
}
