package me.zombie_striker.qav.render;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.Color;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The displays of a vehicle. They ride the driver seat, so the client moves them together with the driver.
 */
final class DisplayModel {
	private static final int MODEL = -1;
	private static final int PLATES = 1000;
	private static final float PLATE_DEPTH = 0.03f;
	/** The client blends the last changes, so it is always a bit longer than a tick */
	private static final int INTERPOLATION = 2;
	/** The armor stands keep their model until the client has received the displays */
	private static final int SWAP_TICKS = 3;
	/** Vehicles never drive this far in a tick, they have been teleported */
	private static final double JUMP = 16;

	private final Map<Integer, Part> parts = new HashMap<>();
	private Entity seat;
	private Location last;
	private int respawn = 0;
	private double mount = Double.NaN;
	private int ticks = 0;
	private boolean shown = false;
	private boolean refresh = false;
	/** True if the plates are drawn with the models of the resource pack */
	private boolean plateModels = false;

	static boolean isDisplay(@NotNull Entity entity) {
		return entity instanceof Display;
	}

	boolean isShown() {
		return shown;
	}

	void refresh() {
		refresh = true;
	}

	void remove() {
		for (Part part : parts.values()) part.display.remove();
		parts.clear();
	}

	void update(@NotNull VehicleEntity ve) {
		Entity seat = ve.getDriverSeat();
		if (seat == null || !seat.isValid() || ve.getModelEntities().isEmpty()) return;
		if (seat != this.seat) {
			// Loaded again with its chunk
			remove();
			for (Entity old : new ArrayList<>(seat.getPassengers())) {
				if (ModelDisplays.isDisplay(old)) old.remove();
			}
			this.seat = seat;
			this.ticks = 0;
			this.mount = Double.NaN;
			this.shown = false;
			this.last = null;
		}
		respawnAfterJump();

		boolean small = ((ArmorStand) ve.getModelEntity()).isSmall();
		float scale = small ? 0.46875f : 0.625f;
		float neck = small ? 0.704f : 1.4385f;
		float item = small ? 0.1875f : 0.25f;

		Location modelLocation = ve.getModelEntity().getLocation();
		Vector origin = new Vector();
		if (seat != ve.getModelEntity() && ve.getType().getDriverSeat() != null)
			origin = QualityArmoryVehicles.rotateRelToCar(ve, ve.getModelEntity(), ve.getType().getDriverSeat(), true);

		DrivingState state = ve.getDriving();
		float heading = (float) ve.getAngleRotation();
		Quaternionf tilt = new Quaternionf().rotateY(-heading)
				.rotateX((float) (state.getSlope() + state.getPitch())).rotateZ((float) state.getRoll()).rotateY(heading);

		Part model = parts.get(MODEL);
		if (model == null || !model.display.isValid()) model = spawnItem(MODEL, ve.createModelItem());
		else if (refresh) ((ItemDisplay) model.display).setItemStack(ve.createModelItem());
		if (model == null) return;

		// Where the seat holds the displays, known after they have been moved the first time. The entities of the chunks that
		// are too far from the players don't tick, and the displays stay where they were spawned until someone comes closer
		if (ticks > 1 && Double.isNaN(mount) && seat.equals(model.display.getVehicle()) && model.hasTicked())
			mount = model.display.getLocation().getY() - seat.getLocation().getY();
		double mounted = Double.isNaN(mount) ? small ? 0.9875 : 1.975 : mount;
		Vector3f base = new Vector3f((float) origin.getX(), (float) (origin.getY() - mounted), (float) origin.getZ());

		EulerAngle head = ve.getModelEntity().getHeadPose();
		Quaternionf pose = pose(new EulerAngle(head.getX(), ve.getAngleRotation(), head.getZ()), modelLocation.getYaw());
		model.move(base, new Vector3f(), pose, tilt, neck, item, scale);

		List<Attachment> attachments = ve.getType().getAttachments();
		for (Map.Entry<Integer, Entity> entry : ve.getAttachments().entrySet()) {
			int index = entry.getKey();
			if (index >= attachments.size() || !(entry.getValue() instanceof ArmorStand)) continue;
			ArmorStand stand = (ArmorStand) entry.getValue();
			Attachment attachment = attachments.get(index);
			Part part = parts.get(index);
			if (part == null || !part.display.isValid()) {
				ItemStack attached = attachment.build();
				if (attached == null) continue;
				part = spawnItem(index, attached);
			}
			Vector offset = attachment.getLocation(ve, index, modelLocation).toVector().subtract(modelLocation.toVector());
			part.move(base, offset.toVector3f(), pose(stand.getHeadPose(), stand.getLocation().getYaw()), tilt, neck, item, scale);
		}
		parts.entrySet().removeIf(entry -> {
			int index = entry.getKey();
			if (index < 0 || index >= PLATES || ve.getAttachments().containsKey(index)) return false;
			entry.getValue().display.remove();
			return true;
		});

		updatePlates(ve, base, pose(new EulerAngle(0, ve.getAngleRotation(), 0), 0), tilt);

		for (Part part : parts.values()) {
			if (!seat.equals(part.display.getVehicle())) seat.addPassenger(part.display);
		}

		if (++ticks > SWAP_TICKS && !shown) {
			shown = true;
			ve.clearHelmets();
		}
		refresh = false;
	}

	/**
	 * The riders are moved a tick after a teleported vehicle, so the players that start seeing it in the meantime
	 * may leave the displays where they were. New displays are sent together with their vehicle.
	 */
	private void respawnAfterJump() {
		Location now = seat.getLocation();
		if (last != null && (!now.getWorld().equals(last.getWorld()) || now.distanceSquared(last) > JUMP * JUMP)) respawn = SWAP_TICKS + 1;
		last = now;
		if (respawn > 0 && --respawn == 0) remove();
	}

	private void updatePlates(@NotNull VehicleEntity ve, Vector3f base, Quaternionf rotation, Quaternionf tilt) {
		String text = Main.enablePlates ? ve.getProperties().getPlate() : null;
		List<PlateSpot> spots = text == null || text.isEmpty() ? Collections.emptyList() : ve.getType().getPlates();
		boolean models = Main.packInterface && !Main.useDamage && XReflection.supports(1, 21, 4);
		if (models != plateModels) {
			// The config was reloaded: the same keys are used by another type of display
			plateModels = models;
			removeFrom(PLATES);
		}
		int key = PLATES;
		for (PlateSpot spot : spots) {
			Quaternionf facing = new Quaternionf(tilt).mul(rotation);
			Vector3f position = facing.transform(modelAxes(spot.getPosition())).add(base);
			facing.rotateY((float) Math.toRadians(spot.getRotation()));
			if (!models) {
				showFlatPlate(key++, spot, text, position, facing);
				continue;
			}

			Part plate = parts.get(key);
			if (plate == null || !plate.display.isValid()) {
				plate = spawnItem(key, ItemFact.a(Material.RABBIT_HIDE, PlateText.MODEL, " "));
				((ItemDisplay) plate.display).setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
			}
			key++;
			// A bit larger than the plate of the model, that must stay behind it
			float width = (float) spot.getWidth() * 1.06f, height = (float) spot.getHeight() * 1.1f;
			plate.apply(new Vector3f(position), new Quaternionf(facing), new Vector3f(width, height, PLATE_DEPTH));

			String content = PlateText.write(text);
			Part letters = text(key++, content, 0);
			float scale = Math.min(width / PlateText.PLATE_WIDTH, height / PlateText.PLATE_HEIGHT);
			Vector3f offset = new Vector3f(PlateText.OFFSET_X * width / PlateText.PLATE_WIDTH, PlateText.OFFSET_Y * scale, PLATE_DEPTH / 2 + 0.004f);
			letters.apply(position.add(facing.transform(offset)), facing, new Vector3f(scale * 40));
		}
		removeFrom(key);
	}

	/**
	 * The front of the models is +Z and their right is -X.
	 */
	private static Vector3f modelAxes(Vector position) {
		return new Vector3f((float) -position.getZ(), (float) position.getY(), (float) position.getX());
	}

	private void removeFrom(int first) {
		parts.entrySet().removeIf(entry -> {
			if (entry.getKey() < first) return false;
			entry.getValue().display.remove();
			return true;
		});
	}

	/**
	 * The plate without the resource pack: only a text with its background.
	 */
	private void showFlatPlate(int key, PlateSpot spot, String text, Vector3f position, Quaternionf facing) {
		// The background covers the whole plate: a character is 6 pixels wide, a space 4, and a line is 10 high.
		// A pixel is 1/40 of a block
		double needed = spot.getWidth() / spot.getHeight() * 10;
		StringBuilder line = new StringBuilder("\u00a70").append(text);
		int pixels = text.length() * 6 + 1;
		for (; pixels < needed; pixels += 8) line.insert(2, '\u00a0').append('\u00a0');
		float size = (float) Math.min(spot.getHeight() * 4.2, spot.getWidth() * 42 / pixels);
		Part part = text(key, line.toString(), 255);
		position.add(facing.transform(new Vector3f(0, -size * 0.125f, 0.012f)));
		part.apply(position, facing, new Vector3f(size));
	}

	private Part text(int key, String content, int background) {
		Part part = parts.get(key);
		if (part == null || !part.display.isValid()) {
			part = new Part(seat.getWorld().spawn(at(), TextDisplay.class, e -> {
				prepare(e);
				e.setBackgroundColor(Color.fromARGB(background, 226, 228, 232));
				e.setShadowed(false);
				e.setLineWidth(1000);
				e.setText(content);
			}));
			parts.put(key, part);
		} else if (refresh) {
			((TextDisplay) part.display).setText(content);
		}
		return part;
	}

	private Location at() {
		Location location = seat.getLocation();
		location.setYaw(0);
		location.setPitch(0);
		return location;
	}

	private static void prepare(Display display) {
		display.setPersistent(false);
		display.addScoreboardTag(ModelDisplays.TAG);
		display.setViewRange(2);
		display.setInterpolationDuration(INTERPOLATION);
	}

	private @Nullable Part spawnItem(int key, @Nullable ItemStack item) {
		if (item == null) return null;
		Part part = new Part(seat.getWorld().spawn(at(), ItemDisplay.class, e -> {
			prepare(e);
			e.setItemStack(item);
			e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.HEAD);
			// Nothing to see until the first transformation
			e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(), new Quaternionf()));
		}));
		parts.put(key, part);
		return part;
	}

	/**
	 * @return the rotation of an item on the head of an armor stand
	 */
	private static Quaternionf pose(@NotNull EulerAngle pose, float yaw) {
		return new Quaternionf().rotateY((float) -Math.toRadians(yaw))
				.rotateZ((float) -pose.getZ()).rotateY((float) -pose.getY()).rotateX((float) pose.getX());
	}

	private static final class Part {
		private final Display display;
		private Vector3f lastTranslation;
		private Quaternionf lastRotation;
		private final int spawnTicks;

		private Part(Display display) {
			this.display = display;
			this.spawnTicks = display.getTicksLived();
		}

		private boolean hasTicked() {
			return display.getTicksLived() > spawnTicks + 1;
		}

		private void move(Vector3f base, Vector3f offset, Quaternionf pose, Quaternionf tilt, float neck, float item, float scale) {
			Vector3f center = pose.transform(new Vector3f(0, item, 0)).add(offset).add(0, neck, 0);
			apply(tilt.transform(center).add(base), new Quaternionf(tilt).mul(pose), new Vector3f(scale));
		}

		/**
		 * Quaternionf#dot has a different signature in some versions of JOML
		 */
		private static float dot(Quaternionf a, Quaternionf b) {
			return a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w;
		}

		private void apply(Vector3f translation, Quaternionf rotation, Vector3f scale) {
			if (lastTranslation != null) {
				boolean still = lastTranslation.distanceSquared(translation) < 1e-6f && 1 - Math.abs(dot(lastRotation, rotation)) < 1e-7f;
				if (still) return;
				// The same rotation has two forms: use the closest one or it would spin the other way around
				if (dot(lastRotation, rotation) < 0) rotation.set(-rotation.x, -rotation.y, -rotation.z, -rotation.w);
			}
			lastTranslation = new Vector3f(translation);
			lastRotation = new Quaternionf(rotation);
			display.setInterpolationDelay(0);
			display.setTransformation(new Transformation(translation, rotation, scale, new Quaternionf()));
		}
	}
}
