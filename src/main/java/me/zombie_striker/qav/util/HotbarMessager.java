package me.zombie_striker.qav.util;

import com.cryptomorin.xseries.messages.ActionBar;
import me.zombie_striker.qav.ui.DrivingHud;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

public class HotbarMessager {

	/**
	 * Sends the hotbar message 'message' to the player 'player'
	 *
	 * @param player
	 * @param message
	 */
	public static void sendHotBarMessage(Player player, String message) {
		DrivingHud.pause(player, 2000);
		ActionBar.sendActionBar(player, ChatColor.translateAlternateColorCodes('&', message));
	}

}