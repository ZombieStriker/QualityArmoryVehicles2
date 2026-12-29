package me.zombie_striker.qav.ui;

import com.cryptomorin.xseries.messages.ActionBar;
import com.cryptomorin.xseries.reflection.XReflection;
import com.viaversion.viaversion.api.Via;
import me.zombie_striker.qav.Main;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.md_5.bungee.api.ChatMessageType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * The characters of the resource pack used to draw the menus and the driving HUD. They are only available in the
 * 1.21.4+ resource pack: every interface must have a text version for the other players.
 */
public final class Glyphs {
	private static final int PROTOCOL_1_21_4 = 769;
	private static final int SPACE = 0xE800;
	/** Translated by the resource pack to its first argument, the other players read the second one */
	private static final String EITHER = "qualityarmory.either";

	/**
	 * The server owner chooses it in the config: the resource pack can also be installed by hand or sent by another plugin.
	 *
	 * @return true if the player sees the interface of the resource pack
	 */
	public static boolean isSupported(@NotNull Player player) {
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
		if (!isSupported(player)) {
			ActionBar.sendActionBar(player, text);
			return;
		}
		TranslatableComponent component = new TranslatableComponent(EITHER,
				new TextComponent(TextComponent.fromLegacyText(glyphs.get())), new TextComponent(TextComponent.fromLegacyText(text)));
		component.setFallback("%2$s");
		player.spigot().sendMessage(ChatMessageType.ACTION_BAR, component);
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

	public enum Background {
		LIST(0xE812),
		LIST_SMALL(0xE813),
		OVERVIEW(0xE814),
		TUNING(0xE815),
		PAINT(0xE816),
		SMALL(0xE817),
		STATION(0xE957),
		RACE(0xE959),
		RACE_ADMIN(0xE95A),
		EDITOR(0xE95B);

		private final char character;

		Background(int character) {
			this.character = (char) character;
		}
	}
}
