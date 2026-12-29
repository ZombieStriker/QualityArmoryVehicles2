package me.zombie_striker.qav.ui;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.util.SchedulerUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Asks a player to write something in the chat.
 */
public final class ChatPrompt implements Listener {
	private static final Map<UUID, Consumer<String>> WAITING = new ConcurrentHashMap<>();

	/**
	 * @param answer called on the thread of the player, not called if they write "cancel"
	 */
	public static void ask(@NotNull Player player, @NotNull String question, @NotNull Consumer<String> answer) {
		player.closeInventory();
		player.sendMessage(Main.prefix + question);
		player.sendMessage(Main.prefix + MessagesConfig.PROMPT_CANCEL);
		WAITING.put(player.getUniqueId(), answer);
	}

	/**
	 * @return true if the player has to answer
	 */
	public static boolean isWaiting(@NotNull Player player) {
		return WAITING.containsKey(player.getUniqueId());
	}

	@EventHandler(priority = EventPriority.LOWEST)
	public void onChat(AsyncPlayerChatEvent e) {
		Consumer<String> answer = WAITING.remove(e.getPlayer().getUniqueId());
		if (answer == null) return;

		e.setCancelled(true);
		String message = e.getMessage().trim();
		if (message.equalsIgnoreCase("cancel")) return;
		SchedulerUtil.runAtEntity(e.getPlayer(), () -> answer.accept(message));
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		WAITING.remove(e.getPlayer().getUniqueId());
	}
}
