package me.zombie_striker.qav;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.util.SchedulerUtil;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/**
 * Gives the entities of a loaded chunk back to their vehicle, and removes the ones left behind by a crash.
 */
public final class VehicleChunkListener {

	private VehicleChunkListener() {
	}

	public static void register(@NotNull Plugin plugin) {
		// Since 1.17 the entities are loaded after the chunk
		Listener listener = XReflection.supports(1, 17, 0) ? new Modern() : new Legacy();
		plugin.getServer().getPluginManager().registerEvents(listener, plugin);

		// The chunks always loaded, like the ones around the spawn, may be loaded before the plugin
		if (SchedulerUtil.isFolia()) return;
		SchedulerUtil.scheduler().runLater(() -> {
			for (World world : plugin.getServer().getWorlds()) handle(world.getEntities());
		}, 1L);
	}

	private static void handle(@NotNull List<Entity> entities) {
		for (Entity entity : entities) {
			String name = entity.getCustomName();
			if (name == null) continue;

			if (name.startsWith(Main.VEHICLEPREFIX) || name.startsWith(Main.MODEL_PREFIX)
					|| name.startsWith(Main.PASSAGER_PREFIX) || name.startsWith(Main.ATTACHMENT_PREFIX)) {
				VehicleEntity.restoreEntity(entity);
			}
		}
	}

	public static final class Modern implements Listener {
		@EventHandler
		public void onLoad(EntitiesLoadEvent e) {
			handle(e.getEntities());
		}
	}

	public static final class Legacy implements Listener {
		@EventHandler
		public void onLoad(ChunkLoadEvent e) {
			handle(Arrays.asList(e.getChunk().getEntities()));
		}
	}
}
