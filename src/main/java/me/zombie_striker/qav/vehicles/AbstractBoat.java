package me.zombie_striker.qav.vehicles;

import me.zombie_striker.qav.physics.Driving;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.entity.Player;

public class AbstractBoat extends AbstractVehicle {
	public AbstractBoat(String name, int id) {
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

	}

	@Override
	public void tick(VehicleEntity vehicleEntity) {
		Driving.fly(vehicleEntity, -0.12, -0.07);
		basicDirections(vehicleEntity,false,true);

	}
}
