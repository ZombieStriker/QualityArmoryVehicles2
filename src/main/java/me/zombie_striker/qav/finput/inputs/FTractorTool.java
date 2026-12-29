package me.zombie_striker.qav.finput.inputs;

import me.zombie_striker.qav.finput.FInput;
import me.zombie_striker.qav.finput.FInputManager;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractTractor;

/**
 * Changes what the implement of a tractor does.
 */
public class FTractorTool implements FInput {

	public FTractorTool() {
		FInputManager.add(this);
	}

	@Override
	public void onInput(VehicleEntity ve) {
		if (ve.getType() instanceof AbstractTractor) AbstractTractor.nextMode(ve);
	}

	@Override
	public String getName() {
		return FInputManager.TRACTOR_TOOL;
	}
}
