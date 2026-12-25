package me.zombie_striker.qav.render;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.hooks.model.ModelEngineHook;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.Map;
import java.util.UUID;

/**
 * Draws the vehicles with display entities on 1.19.4+: the client interpolates them, so they turn and lean smoothly.
 * The armor stands are still there to move the vehicle, without a model.
 * <p>
 * Everything that uses the {@code Display} classes is in {@link DisplayModel}, which is only loaded when supported.
 */
public final class ModelDisplays {
	/** Scoreboard tag of the displays */
	public static final String TAG = "qav_display";

	private static final Map<UUID, DisplayModel> MODELS = new ConcurrentHashMap<>();
	private static boolean supported = false;

	private ModelDisplays() {
	}

	public static void init() {
		try {
			supported = XReflection.supports(1, 19, 4) && Class.forName("org.bukkit.entity.ItemDisplay") != null;
		} catch (Throwable ignored) {
			supported = false;
		}
	}

	private static boolean isEnabled() {
		return supported && Main.smoothModels && !ModelEngineHook.isInitialized();
	}

	public static void update(@NotNull VehicleEntity ve) {
		if (!supported) return;
		if (!isEnabled()) {
			remove(ve);
			return;
		}
		try {
			MODELS.computeIfAbsent(ve.getVehicleUUID(), id -> new DisplayModel()).update(ve);
		} catch (Exception | LinkageError e) {
			// The armor stands can still show the vehicles
			QualityArmoryVehicles.getPlugin().getLogger().log(Level.WARNING, "The smooth models can't be used on this server, the vehicles are shown on the armor stands", e);
			supported = false;
			remove(ve);
			ve.restoreHelmets();
			for (VehicleEntity other : Main.vehicles) {
				Entity seat = other.getDriverSeat();
				if (seat != null) SchedulerUtil.runAtEntity(seat, () -> remove(other));
			}
		}
	}

	/**
	 * Shows the changes to the item of the model.
	 */
	public static void refresh(@NotNull VehicleEntity ve) {
		DisplayModel model = MODELS.get(ve.getVehicleUUID());
		if (model != null) model.refresh();
	}

	/**
	 * @return true if the models are not on the armor stands
	 */
	public static boolean isShown(@NotNull VehicleEntity ve) {
		DisplayModel model = MODELS.get(ve.getVehicleUUID());
		return model != null && model.isShown();
	}

	public static void remove(@NotNull VehicleEntity ve) {
		DisplayModel model = MODELS.remove(ve.getVehicleUUID());
		if (model == null) return;
		model.remove();
		if (model.isShown()) ve.restoreHelmets();
	}

	/**
	 * Forgets a vehicle without touching its entities, they are not saved.
	 */
	public static void forget(@NotNull VehicleEntity ve) {
		MODELS.remove(ve.getVehicleUUID());
	}

	public static boolean isDisplay(@Nullable Entity entity) {
		if (!supported || entity == null) return false;
		return DisplayModel.isDisplay(entity) && entity.getScoreboardTags().contains(TAG);
	}
}
