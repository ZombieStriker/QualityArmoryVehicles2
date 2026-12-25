package me.zombie_striker.qav.ui;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qav.ItemFact;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The icons of the menus, in the order of the resource pack.
 */
public enum MenuIcon {
	ENGINE(XMaterial.FURNACE),
	ARMOR(XMaterial.IRON_CHESTPLATE),
	TANK(XMaterial.COAL),
	TIRES(XMaterial.BLACK_WOOL),
	TRUNK(XMaterial.CHEST),
	PAINT(XMaterial.RED_DYE),
	PLATE(XMaterial.NAME_TAG),
	HEALTH(XMaterial.IRON_BLOCK),
	WHITELIST_ADD(XMaterial.PLAYER_HEAD),
	WHITELIST_REMOVE(XMaterial.BARRIER),
	PUBLIC(XMaterial.OAK_SIGN),
	PRIVATE(XMaterial.OAK_SIGN),
	SEATS(XMaterial.COBBLESTONE_STAIRS),
	PICKUP(XMaterial.HOPPER),
	OWNER(XMaterial.GOLDEN_HELMET),
	NEXT(XMaterial.ARROW),
	PREVIOUS(XMaterial.ARROW),
	BACK(XMaterial.OAK_DOOR),
	TUNING(XMaterial.ANVIL),
	MONEY(XMaterial.GOLD_INGOT),
	GARAGE(XMaterial.MINECART),
	SHOP(XMaterial.EMERALD),
	CHECK(XMaterial.LIME_DYE),
	CROSS(XMaterial.RED_DYE),
	FLAG(XMaterial.WHITE_BANNER),
	EDIT(XMaterial.STICK),
	PUMP(XMaterial.LAVA_BUCKET);

	private static final int FIRST_ID = 1001;
	private final XMaterial fallback;

	MenuIcon(@NotNull XMaterial fallback) {
		this.fallback = fallback;
	}

	public @NotNull ItemStack item(@NotNull Player player, @NotNull String name, @NotNull String... lore) {
		if (Glyphs.isSupported(player))
			return ItemFact.a(Material.RABBIT_HIDE, FIRST_ID + ordinal(), name, lore);

		Material material = fallback.parseMaterial();
		return ItemFact.a(material == null ? Material.STONE : material, name, lore);
	}

	public @NotNull ItemStack item(@NotNull Player player, @NotNull String name, @NotNull List<String> lore) {
		return item(player, name, lore.toArray(new String[0]));
	}
}
