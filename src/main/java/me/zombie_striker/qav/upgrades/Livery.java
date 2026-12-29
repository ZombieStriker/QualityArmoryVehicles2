package me.zombie_striker.qav.upgrades;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The drawings of the resource pack for the bodywork, colored with the second color of the vehicle.
 */
public enum Livery {
	NONE,
	STRIPES,
	CAMO,
	CARBON,
	FLAMES,
	CHECKER,
	TWOTONE,
	SPLASH;

	public @NotNull String getKey() {
		return this == NONE ? "" : name().toLowerCase();
	}

	public static @NotNull Livery byName(@Nullable String name) {
		for (Livery livery : values()) {
			if (livery.name().equalsIgnoreCase(name)) return livery;
		}
		return NONE;
	}
}
