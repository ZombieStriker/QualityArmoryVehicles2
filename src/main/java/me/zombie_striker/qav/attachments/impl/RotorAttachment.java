package me.zombie_striker.qav.attachments.impl;

import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.attachments.AttachmentState;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.Material;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A propeller or a fan, it spins with the speed of the vehicle.
 * The model must be centered on the neck of the armor stand and point to the side, so it can spin on itself.
 */
public class RotorAttachment extends Attachment {
	private double idleSpeed = 0.1;
	private double maxSpeed = 1.1;

	public RotorAttachment(String name, int id, @Nullable Material material, @Nullable Vector vector) {
		super(name, id, material, vector);
	}

	public static @NotNull RotorAttachment create(@NotNull String name, int id, @Nullable Material material,
												  @NotNull Vector position, @NotNull ConfigurationSection config) {
		RotorAttachment rotor = new RotorAttachment(name, id, material, position);
		rotor.idleSpeed = config.getDouble("idleSpeed", rotor.idleSpeed);
		rotor.maxSpeed = config.getDouble("maxSpeed", rotor.maxSpeed);
		return rotor;
	}

	@Override
	public void update(@NotNull VehicleEntity ve, int index) {
		AttachmentState state = ve.getAttachmentState(index);
		double share = Math.max(-1, Math.min(1, ve.getSpeed() / Math.max(0.1, ve.getMaxSpeed())));
		boolean engine = ve.getDriver() instanceof Player && ve.getType().hasFuel(ve);
		double target = share * maxSpeed;
		if (engine && Math.abs(target) < idleSpeed) target = idleSpeed;

		Object current = state.getData().get("speed");
		double speed = current instanceof Double ? (Double) current : 0;
		speed += (target - speed) * 0.1;
		if (target == 0 && Math.abs(speed) < 0.005) speed = 0;
		state.getData().put("speed", speed);
		state.setSpin((state.getSpin() + speed) % (Math.PI * 2));
	}

	@Override
	public void animate(@NotNull VehicleEntity ve, int index, @NotNull ArmorStand entity) {
		EulerAngle pose = new EulerAngle(ve.getAttachmentState(index).getSpin(), ve.getAngleRotation() + SIDE_TO_FRONT, 0);
		if (!pose.equals(entity.getHeadPose())) entity.setHeadPose(pose);
	}
}
