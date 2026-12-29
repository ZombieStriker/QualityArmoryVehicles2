package me.zombie_striker.qav.stations;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.fuel.FuelItemStack;
import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * What a station sells. Fuel is sold by the litre, repairs by the percentage of health.
 */
public enum StationType {
	FUEL(47, XMaterial.REDSTONE_BLOCK, 4) {
		@Override
		public int getNeeded(@NotNull VehicleEntity ve) {
			if (!ve.getType().enableFuel()) return 0;
			return (int) Math.ceil(Math.max(0, ve.getFuelCapacity() - ve.getFuel()) / (double) TICKS_PER_LITRE);
		}

		@Override
		public void apply(@NotNull VehicleEntity ve) {
			ve.setFuel(Math.min(ve.getFuelCapacity(), ve.getFuel() + TICKS_PER_LITRE));
		}

		@Override
		public double getLevel(@NotNull VehicleEntity ve) {
			return Math.min(1, ve.getFuel() / (double) Math.max(1, ve.getFuelCapacity()));
		}

		@Override
		public int getUnits(@NotNull ItemStack item) {
			return FuelItemStack.getFuelForItem(item) / TICKS_PER_LITRE;
		}
	},
	MECHANIC(48, XMaterial.ANVIL, 3) {
		@Override
		public int getNeeded(@NotNull VehicleEntity ve) {
			return (int) Math.ceil((1 - getLevel(ve)) * 100 - 0.001);
		}

		@Override
		public void apply(@NotNull VehicleEntity ve) {
			ve.setHealth(Math.min(ve.getMaxHealth(), ve.getHealth() + ve.getMaxHealth() / 100));
		}

		@Override
		public double getLevel(@NotNull VehicleEntity ve) {
			return Math.max(0, Math.min(1, ve.getHealth() / ve.getMaxHealth()));
		}

		@Override
		public int getUnits(@NotNull ItemStack item) {
			if (item.getType() == Material.IRON_INGOT) return 5;
			return item.getType() == Material.IRON_BLOCK ? 45 : 0;
		}
	};

	/** The fuel is stored as the ticks it lasts */
	public static final int TICKS_PER_LITRE = 400;
	private final int modelId;
	private final XMaterial block;
	private final int interval;

	StationType(int modelId, XMaterial block, int interval) {
		this.modelId = modelId;
		this.block = block;
		this.interval = interval;
	}

	/**
	 * @return the units this vehicle can still receive
	 */
	public abstract int getNeeded(@NotNull VehicleEntity ve);

	/**
	 * Gives a unit to the vehicle.
	 */
	public abstract void apply(@NotNull VehicleEntity ve);

	/**
	 * @return from 0 to 1
	 */
	public abstract double getLevel(@NotNull VehicleEntity ve);

	/**
	 * @return the units one of these items adds to the stock of a station
	 */
	public abstract int getUnits(@NotNull ItemStack item);

	/**
	 * @return the ticks needed for a unit
	 */
	public int getInterval() {
		return interval;
	}

	public int getModelId() {
		return modelId;
	}

	/**
	 * @return the upper block of the stations without a model
	 */
	public @NotNull Material getBlock() {
		Material material = block.parseMaterial();
		return material == null ? Material.STONE : material;
	}

	public @NotNull String getName() {
		return this == FUEL ? MessagesConfig.STATION_FUEL : MessagesConfig.STATION_MECHANIC;
	}

	public @NotNull String getUnit() {
		return this == FUEL ? MessagesConfig.STATION_FUEL_UNIT : MessagesConfig.STATION_MECHANIC_UNIT;
	}

	public int getDefaultPrice() {
		return this == FUEL ? Main.stationFuelPrice : Main.stationRepairPrice;
	}

	public int getCost() {
		return this == FUEL ? Main.stationFuelCost : Main.stationMechanicCost;
	}

	/**
	 * @return the item players place to open their own station
	 */
	public @NotNull ItemStack createItem() {
		String name = MessagesConfig.STATION_ITEM.replace("%station%", getName());
		ItemStack item = Station.hasModels() ? ItemFact.a(Material.RABBIT_HIDE, modelId, name, MessagesConfig.STATION_ITEM_LORE)
				: ItemFact.a(getBlock(), name, MessagesConfig.STATION_ITEM_LORE);
		try {
			ItemMeta meta = item.getItemMeta();
			meta.getPersistentDataContainer().set(key(), PersistentDataType.STRING, name());
			item.setItemMeta(meta);
		} catch (LinkageError ignored) { // Before 1.14
		}
		return item;
	}

	/**
	 * The name and the model of the items can change with the config, so they are recognized by their data.
	 *
	 * @return the station placed by an item, null if it is something else
	 */
	public static @Nullable StationType fromItem(@NotNull ItemStack item) {
		try {
			ItemMeta meta = item.getItemMeta();
			if (meta == null) return null;
			return parse(meta.getPersistentDataContainer().getOrDefault(key(), PersistentDataType.STRING, ""));
		} catch (LinkageError ignored) { // Before 1.14
			for (StationType type : values()) if (type.createItem().isSimilar(item)) return type;
			return null;
		}
	}

	private static NamespacedKey key() {
		return new NamespacedKey(QualityArmoryVehicles.getPlugin(), "station");
	}

	public static @Nullable StationType parse(@NotNull String name) {
		for (StationType type : values()) {
			if (type.name().equals(name.toUpperCase(Locale.ROOT))) return type;
		}
		return null;
	}
}
