package me.zombie_striker.qav.ui;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.upgrades.VehiclePaint;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * An item of any color. Without the resource pack it is the wool with the closest color.
 */
public final class ColorChip {
	private static final int ID = 1100;
	private static final int[] WOOL_COLORS = {0xE9ECEC, 0xF07613, 0xBD44B3, 0x3AAFD9, 0xF8C627, 0x70B919, 0xED8DAC, 0x3E4447,
			0x8E8E86, 0x158991, 0x792AAC, 0x35399D, 0x724728, 0x546D1B, 0xA12722, 0x141519};
	private static final XMaterial[] WOOL = {XMaterial.WHITE_WOOL, XMaterial.ORANGE_WOOL, XMaterial.MAGENTA_WOOL, XMaterial.LIGHT_BLUE_WOOL,
			XMaterial.YELLOW_WOOL, XMaterial.LIME_WOOL, XMaterial.PINK_WOOL, XMaterial.GRAY_WOOL, XMaterial.LIGHT_GRAY_WOOL, XMaterial.CYAN_WOOL,
			XMaterial.PURPLE_WOOL, XMaterial.BLUE_WOOL, XMaterial.BROWN_WOOL, XMaterial.GREEN_WOOL, XMaterial.RED_WOOL, XMaterial.BLACK_WOOL};

	private ColorChip() {
	}

	public static @NotNull ItemStack item(@NotNull Player player, int color, @NotNull String name, @NotNull String... lore) {
		if (Glyphs.isSupported(player)) {
			ItemStack item = ItemFact.a(Material.RABBIT_HIDE, ID, name, lore);
			if (VehiclePaint.setModelData(item, ID, true, "", color)) return item;
		}

		int best = 0;
		long bestDistance = Long.MAX_VALUE;
		for (int i = 0; i < WOOL_COLORS.length; i++) {
			long distance = 0;
			for (int shift = 0; shift <= 16; shift += 8) {
				int difference = (color >> shift & 0xFF) - (WOOL_COLORS[i] >> shift & 0xFF);
				distance += (long) difference * difference;
			}
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}
		ItemStack wool = WOOL[best].parseItem();
		if (wool == null) return ItemFact.a(Material.STONE, name, lore);
		ItemStack named = ItemFact.a(Material.STONE, name, lore);
		ItemMeta meta = wool.getItemMeta();
		meta.setDisplayName(named.getItemMeta().getDisplayName());
		meta.setLore(named.getItemMeta().getLore());
		wool.setItemMeta(meta);
		return wool;
	}
}
