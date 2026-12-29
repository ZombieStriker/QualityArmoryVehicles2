package me.zombie_striker.qav.stations;

import me.zombie_striker.qav.ItemFact;
import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.Location;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * The model and the sign of a station. Only loaded on 1.19.4+.
 */
final class StationDisplay {
	private static final String TAG = "qav_station";
	private ItemDisplay model;
	private TextDisplay text;

	void update(@NotNull Station station, @NotNull Location location, @NotNull String sign) {
		if (Station.hasModels() && (model == null || !model.isValid())) {
			clean(location);
			model = location.getWorld().spawn(center(location, 0.5), ItemDisplay.class, display -> {
				setup(display);
				display.setItemStack(ItemFact.a(Material.RABBIT_HIDE, station.getType().getModelId(), " "));
				display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
			});
		}
		if (text == null || !text.isValid()) {
			text = location.getWorld().spawn(center(location, 2.15), TextDisplay.class, display -> {
				setup(display);
				display.setBillboard(Display.Billboard.VERTICAL);
				display.setBackgroundColor(Color.fromARGB(120, 12, 13, 17));
				display.setViewRange(0.3f);
			});
		}
		if (!sign.equals(text.getText())) text.setText(sign);
	}

	private static void setup(Display display) {
		display.addScoreboardTag(TAG);
		display.setPersistent(false);
	}

	private static Location center(Location location, double y) {
		Location center = location.clone().add(0.5, y, 0.5);
		center.setYaw(location.getYaw());
		center.setPitch(0);
		return center;
	}

	/**
	 * Removes the displays left by a crash or a reload.
	 */
	private static void clean(Location location) {
		for (Entity entity : location.getWorld().getNearbyEntities(center(location, 1), 0.4, 1.6, 0.4)) {
			if (entity.getScoreboardTags().contains(TAG)) entity.remove();
		}
	}

	void remove() {
		if (model != null) model.remove();
		if (text != null) text.remove();
		model = null;
		text = null;
	}
}
