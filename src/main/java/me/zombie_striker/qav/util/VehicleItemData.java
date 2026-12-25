package me.zombie_striker.qav.util;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.UnlockedVehicle;
import me.zombie_striker.qav.upgrades.Upgrade;
import me.zombie_striker.qav.upgrades.VehiclePaint;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Keeps the state of a vehicle in its item, so it is not repaired or replaced when it is picked up and placed again.
 * Items can only store it since 1.14, on older versions this class does nothing.
 */
public final class VehicleItemData {

	private VehicleItemData() {
	}

	public static @NotNull ItemStack write(@NotNull ItemStack item, @NotNull UnlockedVehicle vehicle) {
		try {
			YamlConfiguration yaml = new YamlConfiguration();
			for (Map.Entry<String, Object> entry : vehicle.serialize().entrySet()) {
				// The items are given to the player
				if (entry.getKey().equals("fuels") || entry.getKey().equals("inventory")) continue;
				yaml.set(entry.getKey(), entry.getValue());
			}

			ItemMeta meta = item.getItemMeta();
			if (meta == null) return item;
			List<String> lore = meta.hasLore() && meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
			lore.add("");
			if (vehicle.getVehicleType() != null) {
				lore.add(ChatColor.GRAY + "Health: " + ChatColor.RED + Math.round(vehicle.getHealth()) + ChatColor.GRAY + "/"
						+ ChatColor.RED + Math.round(Upgrade.getMaxHealth(vehicle.getVehicleType(), vehicle.getProperties())));
			}
			if (vehicle.getProperties().getPlate() != null)
				lore.add(ChatColor.GRAY + "Plate: " + ChatColor.WHITE + vehicle.getProperties().getPlate());
			if (vehicle.getFuel() > 0)
				lore.add(ChatColor.GRAY + "Fuel: " + ChatColor.GOLD + vehicle.getFuel());
			meta.setLore(lore);
			meta.getPersistentDataContainer().set(key(), PersistentDataType.STRING, yaml.saveToString());
			item.setItemMeta(meta);
			if (vehicle.getVehicleType() != null)
				VehiclePaint.apply(item, vehicle.getVehicleType(), vehicle.getProperties());
		} catch (Exception | LinkageError ignored) {
		}
		return item;
	}

	/**
	 * @return the vehicle stored in the item, null if the item is a new vehicle
	 */
	public static @Nullable UnlockedVehicle read(@Nullable ItemStack item) {
		if (item == null) return null;
		try {
			ItemMeta meta = item.getItemMeta();
			if (meta == null) return null;
			String data = meta.getPersistentDataContainer().get(key(), PersistentDataType.STRING);
			if (data == null) return null;

			YamlConfiguration yaml = new YamlConfiguration();
			yaml.loadFromString(data);
			return new UnlockedVehicle(YamlUtil.toMap(yaml));
		} catch (InvalidConfigurationException | RuntimeException | LinkageError ignored) {
			return null;
		}
	}

	private static @NotNull NamespacedKey key() {
		return new NamespacedKey(QualityArmoryVehicles.getPlugin(), "vehicle");
	}
}
