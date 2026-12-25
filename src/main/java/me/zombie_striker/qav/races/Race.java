package me.zombie_striker.qav.races;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.nms.NMSUtil;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.FireworkEffect;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.Location;
import org.bukkit.util.Vector;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * A race from when the first player joins to the results.
 */
public final class Race {
	private static final int COUNTDOWN_TICKS = 80;
	private static final int OUT_TICKS = 200;
	private static final long RESPAWN_MILLIS = 3000;
	/** The arrow to the next checkpoint, clockwise */
	private static final String ARROWS = "\u2b06\u2b08\u27a1\u2b0a\u2b07\u2b0b\u2b05\u2b09";

	private final RaceManager manager;
	private final RaceTrack track;
	private final World world;
	private final Map<UUID, Racer> racers = new ConcurrentHashMap<>();
	private final Map<UUID, BossBar> bars = new ConcurrentHashMap<>();
	/** RaceGates, not referenced by its type because it does not exist before 1.19.4 */
	private Object gates;
	private State state = State.LOBBY;
	private int ticks = 0;
	private long start, firstFinish = -1;
	private boolean contested;

	Race(@NotNull RaceManager manager, @NotNull RaceTrack track, @NotNull World world) {
		this.manager = manager;
		this.track = track;
		this.world = world;
	}

	public @NotNull RaceTrack getTrack() {
		return track;
	}

	public boolean isOpen() {
		return state == State.LOBBY && racers.size() < track.getGrid().size();
	}

	public int getPlayers() {
		return racers.size();
	}

	boolean isEnded() {
		return state == State.ENDED;
	}

	boolean contains(@NotNull UUID player) {
		Racer racer = racers.get(player);
		return racer != null && racer.isRacing();
	}

	/**
	 * @return true while the vehicle waits for the start on the grid
	 */
	boolean isFrozen(@NotNull VehicleEntity vehicle) {
		if (state != State.COUNTDOWN) return false;
		for (Racer racer : racers.values()) if (racer.vehicle == vehicle) return true;
		return false;
	}

	synchronized void join(@NotNull Player player, @NotNull VehicleEntity vehicle) {
		racers.put(player.getUniqueId(), new Racer(player, vehicle));
		BossBar bar = Bukkit.createBossBar("", BarColor.YELLOW, BarStyle.SOLID);
		bar.addPlayer(player);
		bars.put(player.getUniqueId(), bar);
		broadcast(MessagesConfig.RACE_JOINED.replace("%player%", player.getName()).replace("%players%", String.valueOf(racers.size()))
				.replace("%max%", String.valueOf(track.getGrid().size())));
		for (Racer racer : racers.values()) EffectUtil.sound(racer.player, "block.note_block.chime", 0.6f, 1.4f);
		if (track.getGrid().size() == racers.size()) ticks = Math.max(ticks, Main.raceLobbySeconds * 20 - 60);
	}

	/**
	 * Called when the player leaves the race or the server.
	 */
	synchronized void leave(@NotNull Player player) {
		Racer racer = racers.get(player.getUniqueId());
		if (racer == null) return;
		if (state == State.LOBBY) {
			racers.remove(player.getUniqueId());
			removeBar(player.getUniqueId());
			broadcast(MessagesConfig.RACE_LEFT.replace("%player%", player.getName()));
			if (racers.isEmpty()) end();
			return;
		}
		if (racer.isRacing()) retire(racer);
		removeBar(player.getUniqueId());
	}

	synchronized void tick() {
		ticks++;
		switch (state) {
			case LOBBY: tickLobby(); break;
			case COUNTDOWN: tickCountdown(); break;
			case RUNNING: tickRunning(); break;
			default: break;
		}
	}

	private void tickLobby() {
		if (racers.size() < track.getNeededPlayers()) ticks = 0;
		int total = Main.raceLobbySeconds * 20, left = (total - ticks) / 20;
		if (ticks % 10 == 0) {
			String text = (racers.size() < track.getNeededPlayers() ? MessagesConfig.RACE_BAR_WAITING : MessagesConfig.RACE_BAR_LOBBY)
					.replace("%race%", track.getName()).replace("%seconds%", String.valueOf(left)).replace("%players%", String.valueOf(racers.size()))
					.replace("%max%", String.valueOf(track.getGrid().size())).replace("%min%", String.valueOf(track.getNeededPlayers()));
			for (BossBar bar : bars.values()) setBar(bar, text, 1 - ticks / (double) total);
		}
		if (ticks >= total) prepare();
	}

	/**
	 * Brings the vehicles to the grid.
	 */
	private void prepare() {
		for (Racer racer : new ArrayList<>(racers.values())) {
			String error = manager.getProblem(track, racer.player, racer.vehicle);
			if (error == null) continue;
			racers.remove(racer.player.getUniqueId());
			removeBar(racer.player.getUniqueId());
			racer.player.sendMessage(Main.prefix + error);
			broadcast(MessagesConfig.RACE_LEFT.replace("%player%", racer.player.getName()));
		}
		if (racers.isEmpty()) {
			end();
			return;
		}
		if (racers.size() < track.getNeededPlayers()) {
			ticks = 0;
			return;
		}

		state = State.COUNTDOWN;
		ticks = 0;
		contested = racers.size() > 1;
		if (RaceManager.hasGates()) gates = new RaceGates(track, world);
		List<Racer> order = new ArrayList<>(racers.values());
		Collections.shuffle(order);
		for (int i = 0; i < order.size(); i++) {
			Racer racer = order.get(i);
			racer.place = i;
			if (track.getFee() > 0 && EconHandler.isVault()) {
				EconHandler.pay(track.getFee(), racer.player);
				racer.paid = track.getFee();
			}
			move(racer, track.getGrid().get(i));
		}
		updateGates();
	}

	private void move(Racer racer, Checkpoint checkpoint) {
		Location location = checkpoint.toLocation(world);
		SchedulerUtil.runAtEntity(racer.vehicle.getDriverSeat(), () -> {
			racer.vehicle.setSpeed(0);
			racer.vehicle.getDriverSeat().setVelocity(new Vector());
			racer.vehicle.setAngle(Math.toRadians(location.getYaw()));
			// The angle already turns the model, the seat must not be rotated too
			Location seat = location.clone();
			seat.setYaw(racer.vehicle.getDriverSeat().getLocation().getYaw());
			NMSUtil.teleport(racer.vehicle.getDriverSeat(), seat);
		});
		racer.last = location;
	}

	private void tickCountdown() {
		for (Racer racer : racers.values()) {
			if (racer.isRacing() && racer.getLocation() == null) retire(racer);
			racer.vehicle.setSpeed(0);
		}
		int left = (COUNTDOWN_TICKS - ticks) / 20;
		if (ticks % 20 == 0 && ticks < COUNTDOWN_TICKS) {
			String color = left == 1 ? ChatColor.YELLOW.toString() : left == 2 ? ChatColor.GOLD.toString() : ChatColor.RED.toString();
			for (Racer racer : racers.values()) {
				title(racer.player, color + ChatColor.BOLD + left, "", 15);
				EffectUtil.sound(racer.player, "block.note_block.pling", 1f, 0.8f);
			}
		}
		if (ticks % 10 == 0) for (BossBar bar : bars.values()) setBar(bar, MessagesConfig.RACE_BAR_READY.replace("%race%", track.getName()), 1);
		if (ticks < COUNTDOWN_TICKS) return;

		state = State.RUNNING;
		ticks = 0;
		start = System.currentTimeMillis();
		for (Racer racer : racers.values()) {
			racer.last = racer.getLocation();
			title(racer.player, MessagesConfig.RACE_GO, "", 20);
			EffectUtil.sound(racer.player, "block.note_block.pling", 1f, 1.6f);
			EffectUtil.sound(racer.player, "entity.firework_rocket.launch", 0.7f, 0.8f);
		}
	}

	private void tickRunning() {
		long now = System.currentTimeMillis() - start;
		for (Racer racer : racers.values()) if (racer.isRacing()) follow(racer, now);

		if (firstFinish >= 0 && now - firstFinish > Main.raceFinishSeconds * 1000L)
			for (Racer racer : racers.values()) if (racer.isRacing()) retire(racer);

		if (ticks % 2 == 0) updateBars(now);
		if (ticks % 10 == 0) updateGates();
		for (Racer racer : racers.values()) if (racer.isRacing()) return;
		finish();
	}

	private void follow(Racer racer, long now) {
		Location location = racer.getLocation();
		if (location == null || !world.equals(location.getWorld()) || !racer.player.isOnline()) {
			retire(racer);
			return;
		}
		if (racer.isDriving()) {
			racer.ticksOut = 0;
		} else {
			if (racer.ticksOut % 20 == 0) title(racer.player, "", MessagesConfig.RACE_OUT.replace("%seconds%", String.valueOf((OUT_TICKS - racer.ticksOut) / 20)), 25);
			if (++racer.ticksOut > OUT_TICKS) retire(racer);
			racer.last = location;
			return;
		}

		Location last = racer.last;
		racer.last = location;
		if (last == null) return;
		double part = track.getCheckpoints().get(racer.getNext(track)).cross(last, location);
		if (part < 0) return;

		// The time between two ticks is also counted
		long time = Math.max(0, now - Math.round((1 - part) * 50));
		RaceRecord best = track.getRecords().isEmpty() ? null : track.getRecords().get(0);
		long split = best == null ? -1 : best.getSplit(racer.splits.size());
		int lap = racer.getLap(track);
		racer.splits.add(time);
		String delta = split < 0 ? ChatColor.WHITE + RaceRecord.format(time)
				: (time <= split ? ChatColor.GREEN + "-" : ChatColor.RED + "+") + String.format(Locale.ROOT, "%.3f", Math.abs(time - split) / 1000d);

		boolean lapDone = racer.getNext(track) == 0;
		if (lapDone) {
			racer.bestLap = Math.min(racer.bestLap, time - racer.lapStart);
			racer.lapStart = time;
		}
		if (lapDone && lap == track.getLaps()) {
			finish(racer, time);
			return;
		}
		String title = !lapDone ? "" : lap + 1 == track.getLaps() ? MessagesConfig.RACE_LAST_LAP
				: MessagesConfig.RACE_LAP.replace("%lap%", String.valueOf(lap + 1)).replace("%laps%", String.valueOf(track.getLaps()));
		title(racer.player, title, delta, 25);
		EffectUtil.sound(racer.player, "entity.experience_orb.pickup", 0.8f, lapDone ? 0.8f : 1.2f);
		updateGates();
	}

	private void finish(Racer racer, long time) {
		racer.finish = time;
		int position = getOrder().indexOf(racer) + 1;
		if (firstFinish < 0) firstFinish = time;
		RaceRecord best = track.getRecords().isEmpty() ? null : track.getRecords().get(0);
		boolean improved = track.addRecord(new RaceRecord(racer.player.getUniqueId(), racer.player.getName(),
				racer.vehicle.getType().getDisplayname(), time, racer.splits));
		if (improved) manager.markDirty();
		boolean record = improved && (best == null || time < best.getMillis());

		title(racer.player, MessagesConfig.RACE_FINISH.replace("%position%", ordinal(position)),
				ChatColor.WHITE + RaceRecord.format(time) + (record ? " " + MessagesConfig.RACE_RECORD : improved ? " " + MessagesConfig.RACE_PERSONAL_RECORD : ""), 70);
		EffectUtil.sound(racer.player, "ui.toast.challenge_complete", 0.8f, 1f);
		broadcast(MessagesConfig.RACE_FINISHED.replace("%player%", racer.player.getName()).replace("%position%", ordinal(position))
				.replace("%time%", RaceRecord.format(time)));
		if (position == 1) celebrate();
		removeBar(racer.player.getUniqueId());
		updateGates();
	}

	/**
	 * Fireworks over the finish line, high enough to not hurt anyone.
	 */
	private void celebrate() {
		Checkpoint finish = track.getCheckpoints().get(track.getCheckpoints().size() - 1);
		Vector direction = finish.getDirection();
		for (int side = -1; side <= 1; side += 2) {
			Location location = finish.toLocation(world).add(-direction.getZ() * side * finish.getWidth() / 2, 14, direction.getX() * side * finish.getWidth() / 2);
			SchedulerUtil.runAtLocation(location, () -> {
				if (!world.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) return;
				Firework firework = world.spawn(location, Firework.class);
				FireworkMeta meta = firework.getFireworkMeta();
				meta.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(Color.fromRGB(255, 176, 32), Color.fromRGB(64, 214, 196))
						.withFade(Color.WHITE).flicker(true).trail(true).build());
				firework.setFireworkMeta(meta);
				firework.detonate();
			});
		}
	}

	private void retire(Racer racer) {
		racer.retired = true;
		broadcast(MessagesConfig.RACE_RETIRED.replace("%player%", racer.player.getName()));
		removeBar(racer.player.getUniqueId());
	}

	/**
	 * Brings a stuck vehicle to the last checkpoint.
	 */
	synchronized void respawn(@NotNull Player player) {
		Racer racer = racers.get(player.getUniqueId());
		if (state != State.RUNNING || racer == null || !racer.isRacing() || racer.getLocation() == null) return;
		long now = System.currentTimeMillis();
		if (now - racer.respawn < RESPAWN_MILLIS) return;
		racer.respawn = now;
		List<Checkpoint> checkpoints = track.getCheckpoints();
		move(racer, racer.splits.isEmpty() ? track.getGrid().get(racer.place) : checkpoints.get((racer.splits.size() - 1) % checkpoints.size()));
		EffectUtil.sound(player, "entity.enderman.teleport", 0.6f, 1.2f);
	}

	/**
	 * @return the racers from the first to the last
	 */
	private List<Racer> getOrder() {
		List<Racer> order = new ArrayList<>(racers.values());
		Map<Racer, Double> distances = new HashMap<>();
		for (Racer racer : order) distances.put(racer, racer.last == null ? Double.MAX_VALUE : track.getCheckpoints().get(racer.getNext(track)).distance(racer.last));
		order.sort(Comparator.<Racer>comparingInt(r -> r.finish >= 0 ? 0 : r.retired ? 2 : 1)
				.thenComparingLong(r -> r.finish)
				.thenComparingInt(r -> -r.splits.size())
				.thenComparingDouble(distances::get));
		return order;
	}

	private void updateBars(long now) {
		List<Racer> order = getOrder();
		for (int i = 0; i < order.size(); i++) {
			Racer racer = order.get(i);
			BossBar bar = bars.get(racer.player.getUniqueId());
			if (bar == null || racer.last == null || !racer.isRacing()) continue;

			Checkpoint next = track.getCheckpoints().get(racer.getNext(track));
			String text = MessagesConfig.RACE_BAR.replace("%lap%", String.valueOf(racer.getLap(track))).replace("%laps%", String.valueOf(track.getLaps()))
					.replace("%position%", ordinal(i + 1)).replace("%racers%", String.valueOf(order.size()))
					.replace("%time%", RaceRecord.format(now).replaceAll("\\d\\d$", ""))
					.replace("%arrow%", String.valueOf(getArrow(racer, next))).replace("%distance%", String.valueOf(Math.round(next.distance(racer.last))));
			setBar(bar, text, racer.splits.size() / (double) (track.getCheckpoints().size() * track.getLaps()));
		}
	}

	private char getArrow(Racer racer, Checkpoint next) {
		Location to = next.toLocation(world);
		double angle = Math.atan2(-(to.getX() - racer.last.getX()), to.getZ() - racer.last.getZ()) - racer.vehicle.getAngleRotation();
		return ARROWS.charAt((int) Math.floorMod(Math.round(angle / (Math.PI / 4)), 8L));
	}

	private void updateGates() {
		int size = track.getCheckpoints().size();
		Map<Integer, List<Player>> viewers = new HashMap<>();
		for (Racer racer : racers.values()) {
			if (!racer.isRacing()) continue;
			int next = racer.getNext(track);
			viewers.computeIfAbsent(next, i -> new ArrayList<>()).add(racer.player);
			// The one after, to know where to go
			if (size > 1 && racer.splits.size() + 1 < size * track.getLaps())
				viewers.computeIfAbsent((next + 1) % size, i -> new ArrayList<>()).add(racer.player);
			if (gates == null) RaceManager.drawGate(racer.player, track.getCheckpoints().get(next), world);
		}
		if (gates == null) return;
		for (int i = 0; i < size; i++) ((RaceGates) gates).show(i, viewers.getOrDefault(i, Collections.emptyList()));
	}

	private void finish() {
		List<Racer> finished = new ArrayList<>();
		for (Racer racer : getOrder()) if (racer.finish >= 0) finished.add(racer);
		if (finished.isEmpty() || !contested) refund();
		else pay(finished);

		StringBuilder results = new StringBuilder(MessagesConfig.RACE_RESULTS.replace("%race%", track.getName()));
		int position = 1;
		for (Racer racer : getOrder()) {
			results.append('\n').append(MessagesConfig.RACE_RESULT.replace("%position%", racer.finish < 0 ? "-" : ordinal(position++))
					.replace("%player%", racer.player.getName()).replace("%vehicle%", racer.vehicle.getType().getDisplayname())
					.replace("%time%", racer.finish < 0 ? MessagesConfig.RACE_DNF : RaceRecord.format(racer.finish))
					.replace("%lap%", racer.bestLap == Long.MAX_VALUE || track.getLaps() == 1 ? "" : "(" + RaceRecord.format(racer.bestLap) + ")"));
		}
		for (Racer racer : racers.values()) racer.player.sendMessage(results.toString().split("\n"));
		end();
	}

	private void pay(List<Racer> finished) {
		int total = track.getPrize();
		for (Racer racer : racers.values()) total += racer.paid;
		int places = Math.min(finished.size(), Main.raceShares.size());
		double shares = 0;
		for (int i = 0; i < places; i++) shares += Main.raceShares.get(i);
		for (int i = 0; i < places && shares > 0 && EconHandler.isVault(); i++) {
			int amount = (int) Math.floor(total * Main.raceShares.get(i) / shares);
			if (amount <= 0) continue;
			EconHandler.deposit(amount, finished.get(i).player);
			finished.get(i).player.sendMessage(Main.prefix + MessagesConfig.RACE_PRIZE.replace("%amount%", String.valueOf(amount)));
		}
		String winner = finished.get(0).player.getName();
		SchedulerUtil.scheduler().runNextTick(task -> {
			for (String command : track.getWinnerCommands())
				Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", winner).replace("%race%", track.getName()));
		});
	}

	private void refund() {
		for (Racer racer : racers.values()) {
			if (racer.paid > 0) EconHandler.deposit(racer.paid, racer.player);
			racer.paid = 0;
		}
	}

	/**
	 * Called when the server stops or the race is deleted: the players get their money back.
	 */
	synchronized void cancel() {
		if (state == State.ENDED) return;
		refund();
		broadcast(MessagesConfig.RACE_CANCELLED);
		end();
	}

	private void end() {
		state = State.ENDED;
		for (UUID id : new ArrayList<>(bars.keySet())) removeBar(id);
		if (gates != null) ((RaceGates) gates).remove();
	}

	private void removeBar(UUID player) {
		BossBar bar = bars.remove(player);
		if (bar != null) bar.removeAll();
	}

	private static void setBar(@Nullable BossBar bar, String text, double progress) {
		if (bar == null) return;
		bar.setTitle(text);
		bar.setProgress(Math.max(0, Math.min(1, progress)));
	}

	private void broadcast(String message) {
		Collection<Racer> all = racers.values();
		for (Racer racer : all) racer.player.sendMessage(Main.prefix + message);
	}

	@SuppressWarnings("deprecation")
	private static void title(Player player, String title, String subtitle, int stay) {
		try {
			player.sendTitle(title, subtitle, 0, stay, 5);
		} catch (Error e) { // Before 1.11
			player.sendTitle(title, subtitle);
		}
	}

	private static String ordinal(int position) {
		return MessagesConfig.RACE_POSITION.replace("%position%", String.valueOf(position));
	}

	private enum State {
		LOBBY, COUNTDOWN, RUNNING, ENDED
	}
}
