package me.zombie_striker.qav.ui;

import com.cryptomorin.xseries.messages.ActionBar;
import com.cryptomorin.xseries.reflection.XReflection;
import com.viaversion.viaversion.api.Via;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.md_5.bungee.api.ChatMessageType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.Set;
import java.util.UUID;

/**
 * The characters of the resource pack used to draw the menus and the driving HUD. They are only available in the
 * 1.21.4+ resource pack: every interface must have a text version for the other players.
 */
public final class Glyphs implements Listener {
	private static final int PROTOCOL_1_21_4 = 769;
	private static final int SPACE = 0xE800;
	/** Translated by the resource pack to its first argument, the other players read the second one */
	private static final String EITHER = "qualityarmory.either";
	/** Where the players that installed the resource pack on their own are saved */
	private static final String INSTALLED = "resourcepack.installed";
	/** Players that did not load the resource pack */
	private static final Set<UUID> WITHOUT_PACK = ConcurrentHashMap.newKeySet();

	/**
	 * @return true if the player can see the characters and the icons of the resource pack
	 */
	public static boolean isSupported(@NotNull Player player) {
		return !WITHOUT_PACK.contains(player.getUniqueId()) && isVersionSupported(player);
	}

	private static boolean isVersionSupported(Player player) {
		if (!Main.packInterface || Main.useDamage) return false;
		if (!XReflection.supports(1, 21, 4)) return false;
		if (!Bukkit.getPluginManager().isPluginEnabled("ViaVersion")) return true;

		try {
			return Via.getAPI().getPlayerVersion(player.getUniqueId()) >= PROTOCOL_1_21_4;
		} catch (Exception | LinkageError e) {
			return true;
		}
	}

	/**
	 * Shows the first text to the players with the resource pack and the second one to the others. The client chooses it,
	 * because the server does not know if the resource pack has been installed by hand.
	 */
	public static void sendActionBar(@NotNull Player player, @NotNull Supplier<String> glyphs, @NotNull String text) {
		if (!isVersionSupported(player)) {
			ActionBar.sendActionBar(player, text);
			return;
		}
		TranslatableComponent component = new TranslatableComponent(EITHER,
				new TextComponent(TextComponent.fromLegacyText(glyphs.get())), new TextComponent(TextComponent.fromLegacyText(text)));
		component.setFallback("%2$s");
		player.spigot().sendMessage(ChatMessageType.ACTION_BAR, component);
	}

	/**
	 * Used by the players that installed the resource pack on their own and refuse the one of the server.
	 *
	 * @return true if the menus now use the resource pack
	 */
	public static boolean toggleInstalled(@NotNull Player player) {
		boolean installed = !isInstalled(player);
		QualityArmoryVehicles.setPlayerData(player, INSTALLED, installed ? true : null);
		if (installed) WITHOUT_PACK.remove(player.getUniqueId());
		else WITHOUT_PACK.add(player.getUniqueId());
		return installed;
	}

	private static boolean isInstalled(Player player) {
		return Boolean.TRUE.equals(QualityArmoryVehicles.getPlayerData(player, INSTALLED));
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
				if (isInstalled(e.getPlayer()) || !WITHOUT_PACK.add(e.getPlayer().getUniqueId())) break;
				if (!isVersionSupported(e.getPlayer())) break;
				TextComponent message = new TextComponent(TextComponent.fromLegacyText(Main.prefix + MessagesConfig.RESOURCEPACK_INSTALLED_ASK));
				message.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/qav getresourcepack installed"));
				e.getPlayer().spigot().sendMessage(message);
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
