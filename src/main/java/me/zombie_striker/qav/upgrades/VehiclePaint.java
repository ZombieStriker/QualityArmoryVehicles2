package me.zombie_striker.qav.upgrades;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.VehicleProperties;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.*;

/**
 * Colors the model of a vehicle. The models of the 1.21.4+ resource pack read the colors from the item.
 */
public final class VehiclePaint {
	/** The models of the resource pack with a paintable version */
	private static final Set<Integer> MODELS = new HashSet<>();
	private static final Method GET_COMPONENT;
	private static final Method SET_COMPONENT;
	private static final Method SET_FLOATS;
	private static final Method SET_FLAGS;
	private static final Method SET_STRINGS;
	private static final Method SET_COLORS;

	static {
		for (int id = 1; id <= 37; id++) MODELS.add(id);
		// Drill, tractor, submarine and hovercraft
		addModels(41, 43, 49, 51);

		Method get = null, set = null, floats = null, flags = null, strings = null, colors = null;
		if (XReflection.supports(1, 21, 4)) {
			try {
				Class<?> component = Class.forName("org.bukkit.inventory.meta.components.CustomModelDataComponent");
				get = ItemMeta.class.getMethod("getCustomModelDataComponent");
				set = ItemMeta.class.getMethod("setCustomModelDataComponent", component);
				floats = component.getMethod("setFloats", List.class);
				flags = component.getMethod("setFlags", List.class);
				strings = component.getMethod("setStrings", List.class);
				colors = component.getMethod("setColors", List.class);
			} catch (ReflectiveOperationException | LinkageError ignored) { // Not available on this version
				set = null;
			}
		}
		GET_COMPONENT = get;
		SET_COMPONENT = set;
		SET_FLOATS = floats;
		SET_FLAGS = flags;
		SET_STRINGS = strings;
		SET_COLORS = colors;
	}

	private VehiclePaint() {
	}

	/**
	 * Makes the models with these ids paintable. Their item definitions must read the colors of the custom model data.
	 */
	public static void addModels(int... ids) {
		for (int id : ids) MODELS.add(id);
	}

	/**
	 * @return true if this vehicle can be painted on this server
	 */
	public static boolean isPaintable(@NotNull AbstractVehicle type) {
		return SET_COMPONENT != null && type.getMaterial() == Material.RABBIT_HIDE && MODELS.contains(type.getItemData());
	}

	/**
	 * Colors the item of a vehicle, if it is painted.
	 */
	public static void apply(@NotNull ItemStack item, @NotNull AbstractVehicle type, @NotNull VehicleProperties properties) {
		if (!properties.isPainted() || !isPaintable(type)) return;
		setModelData(item, type.getItemData(), true, properties.getLivery().getKey(), properties.getColor(), properties.getAccent());
	}

	/**
	 * @return false if this server does not support the colors in the model data
	 */
	public static boolean setModelData(@NotNull ItemStack item, int id, boolean flag, @NotNull String string, int... colors) {
		if (SET_COMPONENT == null) return false;
		try {
			ItemMeta meta = item.getItemMeta();
			Object component = GET_COMPONENT.invoke(meta);
			SET_FLOATS.invoke(component, Collections.singletonList((float) id));
			SET_FLAGS.invoke(component, Collections.singletonList(flag));
			SET_STRINGS.invoke(component, Collections.singletonList(string));
			List<Color> list = new ArrayList<>();
			for (int color : colors) list.add(Color.fromRGB(color & 0xFFFFFF));
			SET_COLORS.invoke(component, list);
			SET_COMPONENT.invoke(meta, component);
			item.setItemMeta(meta);
			return true;
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}
}
