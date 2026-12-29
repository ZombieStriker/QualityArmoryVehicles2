package me.zombie_striker.qav.finput.inputs;

import com.cryptomorin.xseries.particles.XParticle;
import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.finput.FInput;
import me.zombie_striker.qav.finput.FInputManager;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.render.ProjectileModel;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.HotbarMessager;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.Map;
import java.util.UUID;

/**
 * Launches a torpedo that follows where the driver looks. It uses a TNT, or a 40mm round, of the trunk.
 */
public class FTorpedo implements FInput {
	private static final int MODEL = 50;
	private static final long COOLDOWN = 1500;
	private static final int LIFE = 120;
	private final Map<UUID, Long> launched = new ConcurrentHashMap<>();

	public FTorpedo() {
		FInputManager.add(this);
	}

	@Override
	public void onInput(VehicleEntity ve) {
		if (!(ve.getDriver() instanceof Player)) return;
		Player player = (Player) ve.getDriver();
		Location origin = ve.getDriverSeat().getLocation().add(0, 0.6, 0).add(ve.getDirection().clone().setY(0).normalize().multiply(2.6));
		onInput(ve, player, origin, player.getLocation().getDirection());
	}

	@Override
	public void onInput(@NotNull VehicleEntity ve, @NotNull Player player, @NotNull Location origin, @NotNull Vector direction) {
		if (!BlockCollisionUtil.isWater(origin)) {
			HotbarMessager.sendHotBarMessage(player, MessagesConfig.TORPEDO_WATER);
			return;
		}
		long now = System.currentTimeMillis();
		if (now - launched.getOrDefault(ve.getVehicleUUID(), 0L) < COOLDOWN) return;
		boolean free = player.getGameMode() == GameMode.CREATIVE && Main.bypassCoalInCreative;
		if (!free && !F40mmLauncher.takeAmmo(ve)) {
			HotbarMessager.sendHotBarMessage(player, MessagesConfig.TORPEDO_EMPTY);
			EffectUtil.sound(player, "minecraft:block.dispenser.fail", 0.7, 0.8);
			return;
		}
		launched.values().removeIf(time -> now - time > COOLDOWN);
		launched.put(ve.getVehicleUUID(), now);

		EffectUtil.sound(origin, "minecraft:entity.player.splash.high_speed", 1.2, 0.6);
		EffectUtil.sound(origin, "minecraft:item.trident.riptide_1", 1, 0.7);
		Location location = origin.clone();
		location.setDirection(ve.getDirection().clone().setY(0));
		SchedulerUtil.runAtMovingLocationTimer(location, new Flight(ve, player, location));
	}

	@Override
	public String getName() {
		return FInputManager.TORPEDO;
	}

	private static final class Flight implements BooleanSupplier {
		private final VehicleEntity ve;
		private final Player player;
		private final Location location;
		private final Vector direction;
		private final ProjectileModel model;
		private double speed = 0.35;
		private double fall = 0;
		private int ticks = 0;

		private Flight(VehicleEntity ve, Player player, Location location) {
			this.ve = ve;
			this.player = player;
			this.location = location;
			this.direction = location.getDirection().normalize();
			this.model = XReflection.supports(1, 21, 4) && Main.packInterface && !Main.useDamage ? new ProjectileModel(MODEL, location) : null;
		}

		@Override
		public boolean getAsBoolean() {
			if (!SchedulerUtil.isOwned(location)) return true;
			if (++ticks > LIFE) return explode();

			boolean water = BlockCollisionUtil.isWater(location);
			// Guided while the driver is in the submarine
			if (water && ticks > 4 && ve.getDriver() == player && SchedulerUtil.isOwned(player))
				direction.add(player.getLocation().getDirection().multiply(0.12)).normalize();
			speed = Math.min(1.5, speed + 0.06);
			if (!water) fall += 0.05;

			Vector step = direction.clone().multiply(speed / 4).subtract(new Vector(0, fall / 4, 0));
			for (int i = 0; i < 4; i++) {
				location.add(step);
				if (!SchedulerUtil.isOwned(location)) return true;
				if (BlockCollisionUtil.isSolidAt(location) || hitsEntity()) return explode();
			}
			location.setDirection(step);
			if (model != null) model.move(location);
			EffectUtil.particle(location, water ? XParticle.BUBBLE : XParticle.CLOUD, 6, 0.12, 0.02);
			if (ticks % 6 == 0) EffectUtil.sound(location, "minecraft:block.bubble_column.upwards_inside", 0.8, 1.6);
			return true;
		}

		private boolean hitsEntity() {
			for (Entity near : location.getWorld().getNearbyEntities(location, 0.8, 0.8, 0.8)) {
				if (near instanceof LivingEntity && !F40mmLauncher.isPartOf(ve, player, near)) return true;
			}
			return false;
		}

		private boolean explode() {
			if (model != null) model.remove();
			F40mmLauncher.explode(SchedulerUtil.isOwned(player) ? player : null, location, F40mmLauncher.Stats.resolve());
			EffectUtil.particle(location, XParticle.EXPLOSION, 6, 1, 0.1);
			EffectUtil.particle(location, XParticle.BUBBLE, 120, 1.4, 0.4);
			EffectUtil.sound(location, "minecraft:entity.generic.explode", 3, 0.6);
			return false;
		}
	}
}
