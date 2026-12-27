package me.zombie_striker.qav.attachments.impl;

import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.attachments.AttachmentState;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractDrill;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.Material;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The bit of a drill: it speeds up when the driver starts drilling and slows down when they stop.
 * The model must be centered on the neck of the armor stand and point to the side, so it can spin on itself.
 */
public class DrillBitAttachment extends Attachment {
	private double idleSpeed = 0.06;
	private double maxSpeed = 0.75;

	public DrillBitAttachment(String name, int id, @Nullable Material material, @Nullable Vector vector) {
		super(name, id, material, vector);
	}

	public static @NotNull DrillBitAttachment create(@NotNull String name, int id, @Nullable Material material,
													 @NotNull Vector position, @NotNull ConfigurationSection config) {
		DrillBitAttachment bit = new DrillBitAttachment(name, id, material, position);
		bit.idleSpeed = config.getDouble("idleSpeed", bit.idleSpeed);
		bit.maxSpeed = config.getDouble("maxSpeed", bit.maxSpeed);
		return bit;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void update(@NotNull VehicleEntity ve, int index) {
		AttachmentState state = ve.getAttachmentState(index);

		double target = 0;
		if (AbstractDrill.isDrilling(ve)) target = maxSpeed;
		else if (ve.getDriverSeat().getPassenger() instanceof Player && ve.getType().hasFuel(ve)) target = idleSpeed;

		Object current = state.getData().get("speed");
		double speed = current instanceof Double ? (Double) current : 0;
		speed += (target - speed) * (target > speed ? 0.12 : 0.05);
		if (target == 0 && speed < 0.005) speed = 0;

		state.getData().put("speed", speed);
		state.setSpin((state.getSpin() + speed) % (Math.PI * 2));
	}

	@Override
	public void animate(@NotNull VehicleEntity ve, int index, @NotNull ArmorStand entity) {
		EulerAngle pose = new EulerAngle(ve.getAttachmentState(index).getSpin(), ve.getAngleRotation() + SIDE_TO_FRONT, 0);
		if (!pose.equals(entity.getHeadPose()))
			entity.setHeadPose(pose);
	}
}
