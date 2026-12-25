package me.zombie_striker.qav.util;

import com.cryptomorin.xseries.reflection.XReflection;
import com.cryptomorin.xseries.XAttribute;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Options of the entities used as seats.
 */
public final class SeatUtil {
	private static final double DEFAULT_CAMERA = 4;
	private static final double MAX_CAMERA = 14;

	private SeatUtil() {
	}

	/**
	 * Moves the third person camera away from the big vehicles (1.21.6+), so the players do not see them from the inside.
	 */
	public static void setupCamera(@NotNull VehicleEntity ve, @NotNull Entity seat) {
		if (!XReflection.supports(1, 21, 6) || !(seat instanceof LivingEntity)) return;
		double distance = Math.min(MAX_CAMERA, Math.max(DEFAULT_CAMERA, ve.getType().getHitbox().getRadius() * 1.5 + 2));
		setAttribute((LivingEntity) seat, XAttribute.CAMERA_DISTANCE, distance);
	}

	/**
	 * @return false if the attribute is not supported by the version or the entity
	 */
	public static boolean setAttribute(@NotNull LivingEntity entity, @NotNull XAttribute type, double value) {
		try {
			Attribute attribute = type.get();
			AttributeInstance instance = attribute == null ? null : entity.getAttribute(attribute);
			if (instance == null) return false;
			if (instance.getBaseValue() != value) instance.setBaseValue(value);
			return true;
		} catch (Exception | Error e) {
			return false;
		}
	}
}
