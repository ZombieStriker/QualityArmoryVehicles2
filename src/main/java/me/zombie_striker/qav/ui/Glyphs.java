package me.zombie_striker.qav.ui;

import com.cryptomorin.xseries.reflection.XReflection;
import com.viaversion.viaversion.api.Via;
import me.zombie_striker.qav.Main;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.util.UUID;

/**
 * The characters of the resource pack used to draw the menus and the driving HUD. They are only available in the
 * 1.21.4+ resource pack: every interface must have a text version for the other players.
 */
public final class Glyphs implements Listener {
	private static final int PROTOCOL_1_21_4 = 769;
	private static final int SPACE = 0xE800;
	/** Players that did not load the resource pack */
	private static final Set<UUID> WITHOUT_PACK = ConcurrentHashMap.newKeySet();

	/**
	 * @return true if the player can see the characters and the icons of the resource pack
	 */
	public static boolean isSupported(@NotNull Player player) {
		if (!Main.packInterface || Main.useDamage || WITHOUT_PACK.contains(player.getUniqueId())) return false;
		if (!XReflection.supports(1, 21, 4)) return false;
		if (!Bukkit.getPluginManager().isPluginEnabled("ViaVersion")) return true;

		try {
			return Via.getAPI().getPlayerVersion(player.getUniqueId()) >= PROTOCOL_1_21_4;
		} catch (Exception | LinkageError e) {
			return true;
		}
	}

	/**
	 * @return the characters that move the next ones by some pixels
	 */
	public static @NotNull String space(int pixels) {
		StringBuilder builder = new StringBuilder();
		int first = pixels > 0 ? SPACE + 9 : SPACE;
		int left = Math.min(511, Math.abs(pixels));
		for (int i = 0; i < 9; i++) {
			if ((left >> i & 1) == 1) builder.append((char) (first + i));
		}
		return builder.toString();
	}

	/**
	 * @return the title of a menu with its background
	 */
	public static @NotNull String title(@NotNull Background background, @NotNull String title) {
		// The title starts 8 pixels after the border of the menu, the background is 176 pixels large
		return ChatColor.WHITE + space(-8) + background.character + space(-169) + title;
	}

	@EventHandler
	public void onStatus(PlayerResourcePackStatusEvent e) {
		switch (e.getStatus().name()) {
			case "DECLINED":
			case "FAILED_DOWNLOAD":
			case "FAILED_RELOAD":
			case "INVALID_URL":
			case "DISCARDED":
				WITHOUT_PACK.add(e.getPlayer().getUniqueId());
				break;
			case "SUCCESSFULLY_LOADED":
				WITHOUT_PACK.remove(e.getPlayer().getUniqueId());
				break;
			default:
				break;
		}
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		WITHOUT_PACK.remove(e.getPlayer().getUniqueId());
	}

	public enum Background {
		LIST(0xE812),
		LIST_SMALL(0xE813),
		OVERVIEW(0xE814),
		TUNING(0xE815),
		PAINT(0xE816),
		SMALL(0xE817);

		private final char character;

		Background(int character) {
			this.character = (char) character;
		}
	}
}
