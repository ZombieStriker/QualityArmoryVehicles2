package me.zombie_striker.qav.attachments.impl;

import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.attachments.AttachmentState;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractTractor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The implement of a tractor, it is lifted when it is not used.
 */
public class ImplementAttachment extends Attachment {
	private double lift = 0.45;

	public ImplementAttachment(String name, int id, @Nullable Material material, @Nullable Vector vector) {
		super(name, id, material, vector);
	}

	public static @NotNull ImplementAttachment create(@NotNull String name, int id, @Nullable Material material,
													  @NotNull Vector position, @NotNull ConfigurationSection config) {
		ImplementAttachment implement = new ImplementAttachment(name, id, material, position);
		implement.lift = config.getDouble("lift", implement.lift);
		return implement;
	}

	@Override
	public void update(@NotNull VehicleEntity ve, int index) {
		AttachmentState state = ve.getAttachmentState(index);
		boolean raised = AbstractTractor.getMode(ve) == AbstractTractor.Mode.RAISED || ve.getDriver() == null;
		// Lifted from 0 to 1, saved as the spin of the attachment
		state.setSpin(state.getSpin() + ((raised ? 1 : 0) - state.getSpin()) * 0.15);
	}

	@Override
	public @NotNull Location getLocation(@NotNull VehicleEntity ve, int index, @NotNull Location modelLocation) {
		return super.getLocation(ve, index, modelLocation).add(0, ve.getAttachmentState(index).getSpin() * lift, 0);
	}

	@Override
	public void animate(@NotNull VehicleEntity ve, int index, @NotNull ArmorStand entity) {
		EulerAngle pose = new EulerAngle(0, ve.getAngleRotation(), 0);
		if (!pose.equals(entity.getHeadPose())) entity.setHeadPose(pose);
	}
}
