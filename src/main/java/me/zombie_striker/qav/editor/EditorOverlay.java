package me.zombie_striker.qav.editor;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import org.bukkit.Color;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The boxes drawn around the parts of a vehicle for who is editing it. Only loaded on 1.19.4+.
 */
final class EditorOverlay {
	private static final int SMOOTH_TICKS = 2;

	private final Player player;
	private final Map<Object, Box> boxes = new HashMap<>();
	private final Set<Object> drawn = new HashSet<>();

	EditorOverlay(@NotNull Player player) {
		this.player = player;
	}

	/**
	 * @param key    the same box is moved when it is drawn again
	 * @param center the center of the bottom, with the direction of the vehicle
	 */
	void draw(@NotNull Object key, @NotNull Location center, double length, double height, double width, @NotNull Material material, int color) {
		drawn.add(key);
		Box box = boxes.get(key);
		if (box != null && (!box.display.isValid() || !box.display.getWorld().equals(center.getWorld()))) {
			box.display.remove();
			box = null;
		}
		if (box == null) {
			box = new Box(center.getWorld().spawn(center, BlockDisplay.class, display -> {
				display.setPersistent(false);
				display.setGlowing(true);
				display.setBrightness(new Display.Brightness(15, 15));
				try {
					display.setVisibleByDefault(false);
				} catch (Error ignored) { // Everyone sees it on the old versions
				}
				try {
					display.setTeleportDuration(SMOOTH_TICKS);
				} catch (Error ignored) { // Before 1.20.2
				}
			}));
			boxes.put(key, box);
			player.showEntity(QualityArmoryVehicles.getPlugin(), box.display);
		} else if (!center.equals(box.display.getLocation())) {
			box.display.teleport(center);
		}

		if (box.length != length || box.height != height || box.width != width) {
			box.length = length;
			box.height = height;
			box.width = width;
			box.display.setInterpolationDelay(0);
			box.display.setInterpolationDuration(SMOOTH_TICKS);
			box.display.setTransformation(new Transformation(new Vector3f((float) -width / 2, 0, (float) -length / 2), new Quaternionf(),
					new Vector3f((float) width, (float) height, (float) length), new Quaternionf()));
		}
		if (box.material != material) {
			box.material = material;
			box.display.setBlock(material.createBlockData());
		}
		if (box.color != color) {
			box.color = color;
			box.display.setGlowColorOverride(Color.fromRGB(color));
		}
	}

	/**
	 * Removes the boxes not drawn since the last call.
	 */
	void flush() {
		boxes.entrySet().removeIf(entry -> {
			if (drawn.contains(entry.getKey())) return false;
			entry.getValue().display.remove();
			return true;
		});
		drawn.clear();
	}

	void remove() {
		for (Box box : boxes.values()) box.display.remove();
		boxes.clear();
	}

	private static final class Box {
		private final BlockDisplay display;
		private double length, height, width;
		private Material material;
		private int color = -1;

		private Box(BlockDisplay display) {
			this.display = display;
		}
	}
}
