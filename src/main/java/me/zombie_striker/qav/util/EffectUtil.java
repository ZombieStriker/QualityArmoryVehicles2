package me.zombie_striker.qav.util;

import com.cryptomorin.xseries.particles.XParticle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.jetbrains.annotations.NotNull;

/**
 * Particles and sounds that are skipped on the versions that don't support them.
 */
public final class EffectUtil {

	private static boolean entitySounds = true;

	private EffectUtil() {
	}

	public static void particle(@NotNull Location location, @NotNull XParticle type, int count, double spread, double speed) {
		particle(location, type, count, spread, spread, spread, speed);
	}

	public static void particle(@NotNull Location location, @NotNull XParticle type, int count, double x, double y, double z, double speed) {
		Particle particle = type.get();
		if (particle == null || location.getWorld() == null) return;
		try {
			location.getWorld().spawnParticle(particle, location, count, x, y, z, speed);
		} catch (Exception | Error ignored) { // Needs data on this version
		}
	}

	/**
	 * Fragments of a block.
	 */
	public static void blockParticles(@NotNull Location location, @NotNull Material material, int count, double spread) {
		if (location.getWorld() == null) return;
		try {
			location.getWorld().spawnParticle(XParticle.BLOCK.get(), location, count, spread, spread, spread, 0.05, material.createBlockData());
		} catch (Exception | Error e) { // Before 1.13
			try {
				location.getWorld().spawnParticle(XParticle.ITEM.get(), location, count, spread, spread, spread, 0.05, new ItemStack(material));
			} catch (Exception | Error ignored) {
			}
		}
	}

	/**
	 * Plays a sound by its key, so it also works with the sounds of the resource pack.
	 */
	public static void sound(@NotNull Location location, @NotNull String key, double volume, double pitch) {
		if (location.getWorld() == null) return;
		try {
			location.getWorld().playSound(location, key, (float) volume, (float) pitch);
		} catch (Exception | Error ignored) {
		}
	}

	/**
	 * Plays a sound that follows the entity on the versions that support it.
	 */
	public static void sound(@NotNull Entity entity, @NotNull String key, double volume, double pitch) {
		if (entitySounds) {
			try {
				entity.getWorld().playSound(entity, key, (float) volume, (float) pitch);
				return;
			} catch (Exception | Error e) { // Before 1.19.3
				entitySounds = false;
			}
		}
		sound(entity.getLocation(), key, volume, pitch);
	}

	public static void sound(@NotNull Player player, @NotNull String key, double volume, double pitch) {
		try {
			player.playSound(player.getLocation(), key, (float) volume, (float) pitch);
		} catch (Exception | Error ignored) {
		}
	}
}
