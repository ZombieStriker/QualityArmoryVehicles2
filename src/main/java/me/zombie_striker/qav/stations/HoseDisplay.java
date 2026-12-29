package me.zombie_striker.qav.stations;

import org.bukkit.entity.BlockDisplay;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * The hose and the nozzle of a fuel pump. Only loaded on 1.19.4+.
 * <p>
 * The displays never move from the pump, only their transformations change: the client interpolates them, and Folia has nothing to teleport.
 */
final class HoseDisplay {
	private static final float THICKNESS = 0.07f;
	/** How much the hose swells where the fuel is flowing */
	private static final float PULSE = 1.6f;
	private static final float BODY_LENGTH = 0.24f;
	private static final float SPOUT_LENGTH = 0.2f;

	private Piece[] pieces = new Piece[0];

	/**
	 * @param origin the pump, where the displays are spawned
	 * @param points the hose, from the pump to the nozzle
	 * @param facing where the nozzle points to
	 * @param pulse  the segment the fuel is flowing through, -1 if there is none
	 */
	void update(@NotNull Location origin, @NotNull List<Vector> points, @NotNull Vector facing, int pulse) {
		int segments = points.size() - 1;
		if (pieces.length != segments + 2 || !isValid()) {
			remove();
			pieces = new Piece[segments + 2];
			for (int i = 0; i < segments; i++) pieces[i] = new Piece(origin, Material.BLACK_CONCRETE);
			pieces[segments] = new Piece(origin, Material.RED_CONCRETE);
			pieces[segments + 1] = new Piece(origin, Material.LIGHT_GRAY_CONCRETE);
		}

		Vector base = origin.toVector();
		for (int i = 0; i < segments; i++) {
			Vector from = points.get(i).clone().subtract(base);
			Vector direction = points.get(i + 1).clone().subtract(points.get(i));
			float thickness = i == pulse ? THICKNESS * PULSE : THICKNESS;
			// A bit longer than needed, to close the gaps of the curve
			pieces[i].move(from, direction, thickness, thickness, (float) direction.length() + THICKNESS / 2);
		}
		Vector grip = points.get(segments).clone().subtract(base);
		pieces[segments].move(grip, facing, 0.12f, 0.16f, BODY_LENGTH);
		pieces[segments + 1].move(grip.clone().add(facing.clone().multiply(BODY_LENGTH)), facing, 0.05f, 0.05f, SPOUT_LENGTH);
	}

	private boolean isValid() {
		for (Piece piece : pieces) if (!piece.display.isValid()) return false;
		return true;
	}

	void remove() {
		for (Piece piece : pieces) if (piece != null) piece.display.remove();
		pieces = new Piece[0];
	}

	/** A box that starts from a point and follows a direction */
	private static final class Piece {
		private final BlockDisplay display;
		private Vector3f lastTranslation;
		private Vector3f lastScale;
		private Quaternionf lastRotation;

		private Piece(Location origin, Material material) {
			display = origin.getWorld().spawn(origin, BlockDisplay.class, e -> {
				e.setPersistent(false);
				e.addScoreboardTag(StationDisplay.TAG);
				e.setBlock(material.createBlockData());
				e.setInterpolationDuration(FuelNozzle.DRAW_TICKS + 1);
				// Nothing to see until the first transformation
				e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
			});
		}

		private void move(Vector from, Vector direction, float width, float height, float length) {
			double horizontal = Math.sqrt(direction.getX() * direction.getX() + direction.getZ() * direction.getZ());
			Quaternionf rotation = new Quaternionf().rotateY((float) Math.atan2(direction.getX(), direction.getZ()))
					.rotateX((float) -Math.atan2(direction.getY(), horizontal));
			// The origin of the blocks is a corner
			Vector3f translation = rotation.transform(new Vector3f(-width / 2, -height / 2, 0))
					.add((float) from.getX(), (float) from.getY(), (float) from.getZ());
			Vector3f scale = new Vector3f(width, height, length);

			if (lastRotation != null) {
				float dot = lastRotation.x * rotation.x + lastRotation.y * rotation.y + lastRotation.z * rotation.z + lastRotation.w * rotation.w;
				if (lastTranslation.distanceSquared(translation) < 1e-6f && lastScale.distanceSquared(scale) < 1e-6f && 1 - Math.abs(dot) < 1e-6f) return;
				// The same rotation has two forms: use the closest one or it would spin the other way around
				if (dot < 0) rotation.set(-rotation.x, -rotation.y, -rotation.z, -rotation.w);
			}
			lastTranslation = translation;
			lastScale = scale;
			lastRotation = rotation;
			display.setInterpolationDelay(0);
			display.setTransformation(new Transformation(new Vector3f(translation), new Quaternionf(rotation), new Vector3f(scale), new Quaternionf()));
		}
	}
}
