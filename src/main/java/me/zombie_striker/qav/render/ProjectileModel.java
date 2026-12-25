package me.zombie_striker.qav.render;

import me.zombie_striker.qav.ItemFact;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A model of the resource pack that moves smoothly on its own. Only loaded on the versions with the display entities.
 */
public final class ProjectileModel {
	private final ItemDisplay display;

	/**
	 * @param id the custom model data, the front of the model must be north
	 */
	public ProjectileModel(int id, @NotNull Location location) {
		display = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
			entity.setPersistent(false);
			entity.addScoreboardTag(ModelDisplays.TAG);
			entity.setItemStack(ItemFact.a(Material.RABBIT_HIDE, id, " "));
			entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
			entity.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.6f), new Quaternionf()));
			entity.setTeleportDuration(2);
		});
	}

	public void move(@NotNull Location location) {
		display.teleport(location);
	}

	public void remove() {
		display.remove();
	}
}
