package me.zombie_striker.qav;

import com.cryptomorin.xseries.XPotion;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.api.events.PlayerExitQAVehicleEvent;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.attachments.AttachmentState;
import me.zombie_striker.qav.finput.FInput;
import me.zombie_striker.qav.finput.FInputManager;
import me.zombie_striker.qav.hitbox.HitboxEntities;
import me.zombie_striker.qav.hitbox.HitboxVisualizer;
import me.zombie_striker.qav.hitch.HitchManager;
import me.zombie_striker.qav.hooks.model.Animation;
import me.zombie_striker.qav.hooks.model.ModelEngineHook;
import me.zombie_striker.qav.input.Controls;
import me.zombie_striker.qav.input.VehicleAction;
import me.zombie_striker.qav.input.VehicleInput;
import me.zombie_striker.qav.physics.Driving;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.render.ModelDisplays;
import me.zombie_striker.qav.ui.DrivingHud;
import me.zombie_striker.qav.upgrades.Upgrade;
import me.zombie_striker.qav.upgrades.VehiclePaint;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.ExposeDebug;
import me.zombie_striker.qav.util.HeadPoseUtil;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.util.SeatUtil;
import me.zombie_striker.qav.util.VehicleUtils;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.entity.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class VehicleEntity implements ConfigurationSerializable {
	private static final int SNAPSHOT_INTERVAL = 100;

	public AbstractVehicle vehicleType;
	@ExposeDebug public boolean allowsPassagers = false;
	private boolean displayOnly = false;
	private boolean trackAutomatic = false;

	@ExposeDebug private double rotation = 0;
	@ExposeDebug private Vector direction = new Vector(0, 0, 1);
	@ExposeDebug private Vector centerOffset = new Vector(0, 0, 0);
	private BoundingBox boundingBox;
	@ExposeDebug private double speed = 0;
	@ExposeDebug private UUID vehicleUUID = UUID.randomUUID();

	@ExposeDebug private UUID owner;

	private List<ArmorStand> modelParts = new ArrayList<>();
	private Entity driverseat;
	private Entity preparedSeat;
	@ExposeDebug private HashMap<Integer, Entity> passagers = new HashMap<>();
	@ExposeDebug private HashMap<Integer, Entity> attachments = new HashMap<>();
	private final Map<Integer, AttachmentState> attachmentStates = new HashMap<>();
	private Inventory inventory;
	private Inventory fuels;
	@ExposeDebug private int fuel = 0;
	@ExposeDebug private double yheight = 0;
	@ExposeDebug private List<UUID> whitelist = new ArrayList<>();
	@ExposeDebug private double health;
	@ExposeDebug private final Map<Integer, UUID> hitchedAnimals = new HashMap<>();
	private final Map<Integer, Entity> hitchedAnimalCache = new HashMap<>();
	private final Map<Integer, Integer> hitchedMissingTicks = new HashMap<>();
	// Folia: global tick in which the last region tick was queued, -1 if none is pending
	private volatile long tickScheduledAt = -1;
	private long ticksLived = 0;
	// Written by the thread owning the vehicle, read by the autosave
	private volatile Map<String, Object> snapshot = null;
	// Folia: waiting for the chunk to be loaded
	private volatile boolean loading = false;
	private VehicleProperties properties = new VehicleProperties();
	private final DrivingState driving = new DrivingState();
	/** When the held keys were received the last time */
	private final Map<VehicleInput, Long> heldKeys = new EnumMap<>(VehicleInput.class);

	public VehicleEntity(AbstractVehicle vehicleType, Location location, UUID owner) {
		this.vehicleType = vehicleType;

		boundingBox = new BoundingBox(location, vehicleType.getWidthRadius(), vehicleType.getHeight());

		this.owner = Main.onlyPublicVehicles ? null : owner;
		if (owner != null)
			this.whitelist.add(owner);

		health = vehicleType.getMaxHealth();

		Main.vehicles.add(this);
		Main.markVehiclesDirty();
	}

	/**
	 * Restores a vehicle picked up before. Must be called before {@link #spawn()}.
	 */
	public void restore(@NotNull UnlockedVehicle vehicle) {
		// The same vehicle can't be spawned twice, e.g. with an item cloned in creative
		if (Main.vehicles.stream().noneMatch(ve -> ve.vehicleUUID.equals(vehicle.getId())))
			vehicleUUID = vehicle.getId();
		Map<String, Object> data = vehicle.getData();
		if (data.get("whitelist") instanceof List) {
			for (Object entry : (List<?>) data.get("whitelist")) {
				UUID uuid = UUID.fromString(String.valueOf(entry));
				if (!whitelist.contains(uuid)) whitelist.add(uuid);
			}
		}
		loadState(data);
		// A destroyed vehicle can't be stored: older versions may have saved it without health
		health = vehicle.getHealth() > 0 ? Math.min(vehicle.getHealth(), getMaxHealth()) : getMaxHealth();
	}

	/**
	 * @param items false to leave out the trunk and the fuel tank
	 * @return the vehicle as it is kept in the garage
	 */
	public @NotNull UnlockedVehicle toUnlockedVehicle(boolean items) {
		Map<String, Object> data = saveState();
		if (items) {
			if (fuels != null) data.put("fuels", copy(fuels.getContents()));
			data.put("inventory", copy(getTrunk().getContents()));
		}
		return new UnlockedVehicle(vehicleUUID, vehicleType, health, true, data);
	}

	/**
	 * Saves what a vehicle keeps both in the world and in the garage, see {@link #loadState(Map)}. What is only needed
	 * while it is spawned goes in {@link #serialize()}. The items are added by the callers, only some of them copy them.
	 */
	private @NotNull Map<String, Object> saveState() {
		Map<String, Object> data = new HashMap<>();
		data.put("uuid", vehicleUUID.toString());
		if (vehicleType != null)
			data.put("type", vehicleType.getName());
		data.put("health", health);
		data.put("fuel", fuel);

		List<String> whitelist = new ArrayList<>();
		for (UUID uuid : getWhiteList()) {
			whitelist.add(uuid.toString());
		}
		data.put("whitelist", whitelist);
		data.put("allowsPassagers", allowsPassagers);
		Map<String, Object> properties = this.properties.serialize();
		if (!properties.isEmpty())
			data.put("properties", properties);
		return data;
	}

	/**
	 * Loads what a vehicle keeps both in the world and in the garage
	 */
	@SuppressWarnings("unchecked")
	private void loadState(@NotNull Map<String, Object> data) {
		// Read first: the size of the trunk depends on the upgrades
		properties = new VehicleProperties(data.get("properties") instanceof Map ? (Map<?, ?>) data.get("properties") : null);
		if (data.get("fuel") instanceof Number) fuel = ((Number) data.get("fuel")).intValue();
		if (data.get("fuels") instanceof List)
			setContents(getFuels(), (List<ItemStack>) data.get("fuels"));
		if (data.get("inventory") instanceof List) {
			List<ItemStack> items = (List<ItemStack>) data.get("inventory");
			// The trunk may have been bigger when it was saved
			if (items.size() > getTrunk().getSize())
				inventory = createTrunk(Math.min(54, (items.size() + 8) / 9 * 9));
			setContents(getTrunk(), items);
		}
		allowsPassagers = (boolean) data.getOrDefault("allowsPassagers", false);
	}

	private static void setContents(@NotNull Inventory inventory, @NotNull List<ItemStack> items) {
		for (int i = 0; i < Math.min(items.size(), inventory.getSize()); i++) {
			inventory.setItem(i, items.get(i));
		}
	}

	public VehicleEntity(Map<String, Object> data) {
		vehicleUUID = UUID.fromString((String) data.get("uuid"));
		vehicleType = QualityArmoryVehicles.getVehicle((String) data.get("type"));
		if(vehicleType==null)
			return;
		Location loc = (Location) data.get("loc");
		if(loc==null)
			return;
		try {
			if (!loc.isWorldLoaded()) {
				loc.getChunk().load();
			}
		} catch (Exception | Error ignored) {}

		if (data.containsKey("owner"))
			owner = Main.onlyPublicVehicles ? null : UUID.fromString((String) data.get("owner"));

		loadState(data);
		health = ((Number) data.get("health")).doubleValue();

		boundingBox = new BoundingBox(loc, vehicleType.getWidthRadius(), vehicleType.getHeight());

		List<String> whitelist = (List<String>) data.get("whitelist");
		for (String string : whitelist) {
			this.whitelist.add(UUID.fromString(string));
		}

		setAngle(((Number) data.get("angle")).doubleValue());

		if (data.containsKey("hitched")) {
			for (String entry : (List<String>) data.get("hitched")) {
				String[] split = entry.split(":", 2);
				if (split.length != 2) continue;
				try {
					hitchedAnimals.put(Integer.parseInt(split[0]), UUID.fromString(split[1]));
				} catch (IllegalArgumentException ignored) {
				}
			}
		}

		if (data.containsKey("attachments")) {
			for (String entry : (List<String>) data.get("attachments")) {
				String[] split = entry.split(":", 2);
				if (split.length != 2) continue;
				try {
					getAttachmentState(Integer.parseInt(split[0])).setYaw(Double.parseDouble(split[1]));
				} catch (NumberFormatException ignored) {
				}
			}
		}

		trackAutomatic = (boolean) data.getOrDefault("trackAutomatic", false);

		if (SchedulerUtil.isFolia()) {
			// Entities can only be accessed from the region owning them, so spawn/find them there
			loading = true;
			SchedulerUtil.scheduler().runAtLocation(loc, task -> loadOnFolia(loc, 0));
		} else {
			this.spawnOrFind(loc);
		}
	}

	/**
	 * Folia: the vehicle entities are not removed on shutdown (Folia does not allow it), so they are saved
	 * with the chunk. Wait for the chunk entities to be loaded before looking for them, to avoid duplicates.
	 * Runs on the region owning the location.
	 */
	private void loadOnFolia(Location loc, int attempt) {
		Chunk chunk = loc.getChunk();
		if (attempt == 0)
			chunk.addPluginChunkTicket(QualityArmoryVehicles.getPlugin());

		if (!chunk.isEntitiesLoaded() && attempt < 100) {
			SchedulerUtil.scheduler().runAtLocationLater(loc, () -> loadOnFolia(loc, attempt + 1), 2L);
			return;
		}

		try {
			this.spawnOrFind(loc);
			if (driverseat == null) return;

			if (trackAutomatic) {
				// Track trains are respawned by the track runtime: remove the ones left from the previous run
				deconstruct(null, "Leftover track train");
				return;
			}

			if (!Main.vehicles.contains(this))
				Main.vehicles.add(this);
		} finally {
			loading = false;
			chunk.removePluginChunkTicket(QualityArmoryVehicles.getPlugin());
		}
	}

	@Override
	public Map<String, Object> serialize() {
		Map<String, Object> data = saveState();
		if (driverseat != null)
			data.put("loc", getDriverSeat().getLocation());
		if (fuels != null)
			data.put("fuels", fuels.getContents());
		if (getTrunk() != null)
			data.put("inventory", getTrunk().getContents());
		if (owner != null)
			data.put("owner", owner.toString());
		data.put("angle", getAngleRotation());
		if (trackAutomatic)
			data.put("trackAutomatic", true);

		if (!hitchedAnimals.isEmpty()) {
			List<String> hitched = new ArrayList<>();
			for (Map.Entry<Integer, UUID> entry : hitchedAnimals.entrySet()) {
				hitched.add(entry.getKey() + ":" + entry.getValue());
			}
			data.put("hitched", hitched);
		}

		List<String> attachmentData = new ArrayList<>();
		for (Map.Entry<Integer, AttachmentState> entry : attachmentStates.entrySet()) {
			if (entry.getValue().getYaw() != 0)
				attachmentData.add(entry.getKey() + ":" + entry.getValue().getYaw());
		}
		if (!attachmentData.isEmpty())
			data.put("attachments", attachmentData);

		return data;
	}

	/**
	 * Copies the current state of the vehicle for the autosave. Must be called by the thread owning the vehicle.
	 */
	public void updateSnapshot() {
		if (vehicleType == null || driverseat == null) return;

		Map<String, Object> data = new LinkedHashMap<>(serialize());
		data.computeIfPresent("fuels", (key, items) -> copy((ItemStack[]) items));
		data.computeIfPresent("inventory", (key, items) -> copy((ItemStack[]) items));
		snapshot = data;
	}

	private static List<ItemStack> copy(ItemStack[] items) {
		List<ItemStack> copy = new ArrayList<>(items.length);
		for (ItemStack item : items) {
			copy.add(item == null ? null : item.clone());
		}
		return copy;
	}

	/**
	 * @return the last saved state of the vehicle, null if it has not been ticked yet
	 */
	public @Nullable Map<String, Object> getSnapshot() {
		return snapshot;
	}

	/**
	 * Called when the chunk of an entity used by a vehicle is loaded. The entity objects known by the vehicle are no
	 * longer valid after the chunk got unloaded, so they are replaced with the loaded ones. Entities that no vehicle
	 * is using, like the ones saved with the world before a crash, are removed.
	 */
	static void restoreEntity(@NotNull Entity entity) {
		boolean known = false;
		String name = entity.getCustomName().trim();
		for (VehicleEntity ve : Main.vehicles) {
			if (ve.adopt(entity)) return;
			if (name.endsWith(ve.vehicleUUID.toString())) known = true;
		}

		// On Folia the vehicles look for their entities after the chunk is loaded (see loadOnFolia)
		if (!known && SchedulerUtil.isFolia()) return;
		Main.DEBUG("Removed leftover vehicle entity: " + name);
		entity.remove();
	}

	private boolean adopt(@NotNull Entity entity) {
		boolean used = false;
		if (isSame(driverseat, entity)) {
			driverseat = entity;
			used = true;
		}
		for (int i = 0; i < modelParts.size(); i++) {
			if (!isSame(modelParts.get(i), entity)) continue;
			modelParts.set(i, (ArmorStand) entity);
			used = true;
		}
		used |= adopt(passagers, entity);
		used |= adopt(attachments, entity);
		return used;
	}

	private static boolean adopt(Map<Integer, Entity> entities, Entity entity) {
		for (Map.Entry<Integer, Entity> entry : entities.entrySet()) {
			if (!isSame(entry.getValue(), entity)) continue;
			entry.setValue(entity);
			return true;
		}
		return false;
	}

	private static boolean isSame(@Nullable Entity known, @NotNull Entity loaded) {
		return known != null && known.getUniqueId().equals(loaded.getUniqueId());
	}

	public void spawnOrFind(Location loc) {
		if (driverseat != null && driverseat.isValid()) {
			return;
		}

		if (loc != null) {
			for (Entity e : loc.getWorld().getNearbyEntities(loc, 10, 10, 10)) {
				if (e.getCustomName() != null && e.getCustomName().startsWith(Main.VEHICLEPREFIX)) {
					if (e.getCustomName().trim().endsWith(vehicleUUID.toString().trim())) {
						driverseat = e;
					}
				}

				if (e instanceof ArmorStand && e.getCustomName() != null && e.getCustomName().startsWith(Main.MODEL_PREFIX)) {
					if (e.getCustomName().trim().endsWith(vehicleUUID.toString().trim())) {
						modelParts.add((ArmorStand) e);
					}
				}

				findAttachment(e);
			}
		}

		if (!Main.separateModelAndDriver && driverseat != null && modelParts.size() == 0) {
			modelParts.add((ArmorStand) driverseat);
		}

		if (driverseat == null) {
			this.spawn();
		} else {
			// The entities found may have been saved before the last turn
			if (!modelParts.isEmpty()) HeadPoseUtil.setHeadPoseUsingReflection(this);
			spawnAttachments();
		}
	}

	/**
	 * Keeps the attachment if it belongs to this vehicle, removes it if its attachment no longer exists.
	 */
	private void findAttachment(Entity e) {
		String name = e.getCustomName();
		if (name == null || !name.startsWith(Main.ATTACHMENT_PREFIX)) return;

		String[] split = name.substring(Main.ATTACHMENT_PREFIX.length()).split("=", 2);
		if (split.length != 2 || !split[1].trim().equals(vehicleUUID.toString())) return;

		try {
			int index = Integer.parseInt(split[0]);
			if (index < vehicleType.getAttachments().size() && vehicleType.getAttachments().get(index).isSpawnable()
					&& !attachments.containsKey(index)) {
				attachments.put(index, e);
				return;
			}
		} catch (NumberFormatException ignored) {
		}
		e.remove();
	}

	/**
	 * @return true if an attachment is missing or no longer used (e.g. added with the API or after a reload)
	 */
	private boolean needsAttachmentSync() {
		List<Attachment> types = vehicleType.getAttachments();
		int spawned = 0;
		for (int i = 0; i < types.size(); i++) {
			if (!types.get(i).isSpawnable()) continue;
			Entity entity = attachments.get(i);
			if (entity == null) return true;
			spawned++;
		}
		return spawned != attachments.size();
	}

	/**
	 * Spawns all of the attachments again, called when their order changes.
	 */
	public void respawnAttachments() {
		// The models are found by the index of the attachment
		ModelDisplays.remove(this);
		for (Entity entity : attachments.values()) entity.remove();
		attachments.clear();
		spawnAttachments();
	}

	/**
	 * Spawns the attachments of the vehicle type that are missing
	 */
	private void spawnAttachments() {
		ArmorStand model = modelParts.isEmpty() ? null : getModelEntity();
		if (model == null) return;

		List<Attachment> types = vehicleType.getAttachments();
		// Remove the attachments no longer used, e.g. after a reload
		attachments.entrySet().removeIf(entry -> {
			if (entry.getKey() < types.size() && types.get(entry.getKey()).isSpawnable()) return false;
			entry.getValue().remove();
			return true;
		});

		for (int i = 0; i < types.size(); i++) {
			Attachment attachment = types.get(i);
			if (!attachment.isSpawnable()) continue;

			Entity existing = attachments.get(i);
			if (existing != null && existing.isValid()) continue;

			Location location = attachment.getLocation(this, i, model.getLocation());
			ArmorStand entity = (ArmorStand) location.getWorld().spawnEntity(location, EntityType.ARMOR_STAND);
			entity.setVisible(false);
			entity.setSmall(model.isSmall());
			entity.setInvulnerable(true);
			try {
				entity.setCollidable(false);
			} catch (Error ignored) {
			}
			entity.setCustomName(Main.ATTACHMENT_PREFIX + i + "=" + vehicleUUID);
			ItemStack helmet = attachment.build();
			if (helmet != null && !ModelDisplays.isShown(this))
				entity.setHelmet(helmet);
			attachment.animate(this, i, entity);
			attachments.put(i, entity);
		}
	}

	@SuppressWarnings("deprecation")
	public void spawn() {
		Location loc = boundingBox.getLocation();
		ArmorStand model = (ArmorStand) loc.getWorld().spawnEntity(loc, EntityType.ARMOR_STAND);
		modelParts.add(model);

		model.setHelmet(createModelItem());

		if (getType().getModelType() == ModelSize.BABY_ARMORSTAND_HEAD) {
			model.setSmall(true);
		}

		model.setInvulnerable(true);
		model.setVisible(false);
		model.setHeadPose(new EulerAngle(0, rotation, 0));
		if (Main.separateModelAndDriver) {
			model.setCustomName(Main.MODEL_PREFIX + vehicleUUID.toString());

			// The driver seat is the same kind of armor stand as the model, so with a zero Y offset the
			// driver sits exactly where they would when the model and the driver are not separated.
			ArmorStand driverSeat = (ArmorStand) loc.getWorld().spawnEntity(loc.clone().add(vehicleType.getDriverSeat()), EntityType.ARMOR_STAND);
			driverSeat.setSmall(model.isSmall());
			driverSeat.setVisible(false);

			driverSeat.setCustomName(Main.VEHICLEPREFIX + vehicleUUID.toString());
			driverSeat.setInvulnerable(true);
			this.driverseat = driverSeat;
		} else {
			model.setCustomName(Main.VEHICLEPREFIX + vehicleUUID.toString());
			this.driverseat = model;
		}

		// The model only turns with its head pose. Must be set before the attachments, they copy it.
		HeadPoseUtil.setHeadPoseUsingReflection(this);
		spawnAttachments();

		ModelEngineHook.createModel(this);
		vehicleType.playAnimation(this, Animation.AnimationType.SPAWN);
	}

	public void tick() {
		// The chunk is not loaded
		if (driverseat != null && !driverseat.isValid()) return;

		if (preparedSeat != driverseat && driverseat != null) {
			preparedSeat = driverseat;
			SeatUtil.setupCamera(this, driverseat);
		}
		vehicleType.tick(this);
		if (isInvalid()) return;

		if (needsAttachmentSync())
			spawnAttachments();

		if (!modelParts.isEmpty() || driverseat != null) {
			boundingBox.setLocation((modelParts.isEmpty() ? driverseat : getModelEntity()).getLocation());
		}
		properties.addDistance(Math.abs(speed));
		HitboxEntities.update(this);
		ModelDisplays.update(this);
		DrivingHud.update(this, ticksLived);
		HitboxVisualizer.tick(this, ticksLived);
		if (snapshot == null || ticksLived % SNAPSHOT_INTERVAL == 0)
			updateSnapshot();
		ticksLived++;
	}

	/**
	 * Used on Folia to avoid queueing more than one tick at a time when the owning region is lagging.
	 *
	 * @param now the current global tick
	 * @return true if a new tick can be queued
	 */
	public boolean markTickScheduled(long now) {
		long scheduledAt = tickScheduledAt;
		// Safety timeout in case a queued tick is dropped (e.g. the entity got removed)
		if (scheduledAt >= 0 && now - scheduledAt < 20) return false;
		tickScheduledAt = now;
		return true;
	}

	public void markTickDone() {
		tickScheduledAt = -1;
	}

	/**
	 * Handles the movement keys pressed by a player sitting in this vehicle.
	 */
	public void handleInput(@NotNull List<VehicleInput> inputs, @NotNull Player player) {
		Integer seat = getSeatIndex(player.getVehicle());
		if (seat == null) return;
		if (Main.races != null && Main.races.isFrozen(this)) return;

		if (seat == Attachment.DRIVER_SEAT) {
			EnumSet<VehicleAction> actions = EnumSet.noneOf(VehicleAction.class);
			for (VehicleInput input : inputs) {
				String control = Controls.get(vehicleType, input);
				VehicleAction action = VehicleAction.getByName(control);
				// The held keys are received every tick
				Long held = heldKeys.put(input, ticksLived);
				if (action != null && !action.isSingle()) actions.add(action);
				else if (held == null || ticksLived - held > 3 || held > ticksLived) use(player, control, input);
			}
			for (VehicleAction action : actions) perform(action, player);
			if (isInvalid()) return;
		}

		for (VehicleInput input : inputs) {
			handleAttachmentInput(player, seat, input);
		}
	}

	/**
	 * Uses the action of a key pressed by the driver.
	 *
	 * @param control the name of a {@link VehicleAction} or of a {@link me.zombie_striker.qav.finput.FInput}
	 * @return false if the key does nothing
	 */
	public boolean use(@NotNull Player player, @NotNull String control, @NotNull VehicleInput key) {
		VehicleAction action = VehicleAction.getByName(control);
		if (action == VehicleAction.NONE) return false;
		if (action == VehicleAction.EXIT) {
			exit(player, key);
			return true;
		}
		if (action != null) {
			perform(action, player);
			return true;
		}

		FInput input = FInputManager.getHandler(control);
		if (input == null) return false;
		Main.DEBUG("Calling " + input + " Input for " + vehicleType.getName());
		input.onInput(this);
		return true;
	}

	private void perform(VehicleAction action, Player player) {
		switch (action) {
			// The names of these methods are swapped
			case STEER_RIGHT: vehicleType.handleTurnLeft(this, player); break;
			case STEER_LEFT: vehicleType.handleTurnRight(this, player); break;
			case BRAKE: vehicleType.handleSpeedDecrease(this, player); break;
			case ACCELERATE: vehicleType.handleSpeedIncrease(this, player); break;
			case SPECIAL: vehicleType.handleSpace(this, player); break;
			case UP: vehicleType.handleVertical(this, true); break;
			case DOWN: vehicleType.handleVertical(this, false); break;
			case GEAR_UP: Driving.shift(this, 1); break;
			case GEAR_DOWN: Driving.shift(this, -1); break;
			default: break;
		}
	}

	private void exit(Player player, VehicleInput key) {
		PlayerExitQAVehicleEvent event = new PlayerExitQAVehicleEvent(this, player);
		Bukkit.getPluginManager().callEvent(event);

		if (Main.antiCheatHook && player.getVehicle() != null)
			SchedulerUtil.teleport(player, player.getVehicle().getLocation());
		// The game already leaves the vehicles with shift
		if (key != VehicleInput.SHIFT) Controls.leave(player);
		if (Main.removeVehicleOnDismount) VehicleUtils.callback(this, player, "Dismount");
	}

	/**
	 * Sends the input to the attachments controlled by the given seat.
	 *
	 * @return true if an attachment used the input
	 */
	public boolean handleAttachmentInput(@NotNull Player player, int seat, @NotNull VehicleInput input) {
		boolean used = false;
		List<Attachment> types = vehicleType.getAttachments();
		for (int i = 0; i < types.size(); i++) {
			Attachment attachment = types.get(i);
			if (attachment.getSeat() != seat || !attachments.containsKey(i)) continue;

			if (attachment.onInput(this, i, player, input))
				used = true;
		}
		return used;
	}

	/**
	 * @param seat the entity a player is riding
	 * @return {@link Attachment#DRIVER_SEAT}, the index of the passenger seat or null if it is not a seat of this vehicle
	 */
	public @Nullable Integer getSeatIndex(@Nullable Entity seat) {
		if (seat == null) return null;
		if (seat.equals(driverseat)) return Attachment.DRIVER_SEAT;
		for (Map.Entry<Integer, Entity> entry : passagers.entrySet()) {
			if (seat.equals(entry.getValue())) return entry.getKey();
		}
		return null;
	}

	/**
	 * @param index the index of the attachment in the vehicle type
	 * @return the armor stand of the attachment, null if it is not spawned
	 */
	public @Nullable Entity getAttachment(int index) {
		return attachments.get(index);
	}

	public @NotNull AttachmentState getAttachmentState(int index) {
		return attachmentStates.computeIfAbsent(index, i -> new AttachmentState());
	}

	/**
	 * @return what makes this vehicle different from the others of the same type
	 */
	public @NotNull VehicleProperties getProperties() {
		return properties;
	}

	/**
	 * @return true if the vehicle is going to be spawned when its chunk is ready (only on Folia)
	 */
	public boolean isLoading() {
		return loading;
	}

	public List<ArmorStand> getModelEntities() {
		return modelParts;
	}

	public ArmorStand getModelEntity() {
		return modelParts.get(0);
	}

	public Entity getDriverSeat() {
		return driverseat;
	}

	/**
	 * @return who is sitting on the driver seat, null if it is free
	 */
	public @Nullable Entity getDriver() {
		if (driverseat == null) return null;
		for (Entity passenger : getPassengers(driverseat)) {
			if (!ModelDisplays.isDisplay(passenger)) return passenger;
		}
		return null;
	}

	/**
	 * Makes the entity drive this vehicle. The driver seat also holds the model, so
	 * {@link Entity#setPassenger(Entity)} must not be used on it.
	 */
	@SuppressWarnings("deprecation")
	public void setDriver(@NotNull Entity entity) {
		if (driverseat == null) return;
		Entity current = getDriver();
		if (entity.equals(current)) return;
		if (current != null) current.leaveVehicle();
		try {
			driverseat.addPassenger(entity);
		} catch (Error e) { // Before 1.11
			driverseat.setPassenger(entity);
		}
	}

	/**
	 * @return everything on an entity, also the displays of the model
	 */
	@SuppressWarnings("deprecation")
	public static @NotNull List<Entity> getPassengers(@NotNull Entity seat) {
		try {
			return seat.getPassengers();
		} catch (Error e) { // Before 1.11
			return seat.getPassenger() == null ? Collections.emptyList() : Collections.singletonList(seat.getPassenger());
		}
	}

	/**
	 * @return how the vehicle is being driven
	 */
	public @NotNull DrivingState getDriving() {
		return driving;
	}

	public double getAngleRotation() {
		return rotation;
	}

	public Vector getDirection() {
		return direction;
	}

	public BoundingBox getBoundingBox() {
		return boundingBox;
	}

	public void setBoundingBox(BoundingBox boundingBox) {
		this.boundingBox = boundingBox;
	}

	public AbstractVehicle getType() {
		return vehicleType;
	}

	public void setType(AbstractVehicle vehicle) {
		this.vehicleType = vehicle;
	}

	public Collection<Entity> getPassagerSeats() {
		return passagers.values();
	}

	public Map<Integer,Entity> getAttachments() {
		return attachments;
	}

	public void setAngle(double v) {
		Main.DEBUG("Setting angle to " + v);

		this.rotation = v;
		direction = new Vector(-Math.sin(rotation), direction.getY(), Math.cos(rotation));
	}

	public double getSpeed() {
		return speed;
	}

	public void setSpeed(double speed) {
		this.speed = speed;
	}

	private Inventory createTrunk(int size) {
		return Bukkit.createInventory(null, size, MessagesConfig.MENU_TRUNK_TITLE.replace("%cartype%", String.valueOf(vehicleType.getDisplayname())));
	}

	/**
	 * @return the maximum speed in blocks every tick, with the upgrades
	 */
	public double getMaxSpeed() {
		return vehicleType.getMaxSpeed() * Upgrade.ENGINE.getMultiplier(properties);
	}

	/**
	 * @return the maximum health, with the upgrades
	 */
	public double getMaxHealth() {
		return Upgrade.getMaxHealth(vehicleType, properties);
	}

	/**
	 * @return the fuel that fits in the engine, with the upgrades
	 */
	public int getFuelCapacity() {
		return (int) (vehicleType.getFuelCapacity() * Upgrade.TANK.getMultiplier(properties));
	}

	/**
	 * @return the radians turned every tick, with the upgrades
	 */
	public double getTurnRate() {
		return vehicleType.getRotationDelta() * Upgrade.TIRES.getMultiplier(properties);
	}

	public void setUpgrade(@NotNull Upgrade upgrade, int level) {
		double health = this.health / getMaxHealth();
		properties.setLevel(upgrade, level);
		if (upgrade == Upgrade.ARMOR) {
			// Damaged vehicles are not repaired
			this.health = getMaxHealth() * health;
		} else if (upgrade == Upgrade.TRUNK && inventory != null) {
			Inventory old = inventory;
			int size = Upgrade.getTrunkSize(vehicleType, properties);
			if (size > old.getSize()) {
				for (HumanEntity viewer : new ArrayList<>(old.getViewers())) viewer.closeInventory();
				inventory = createTrunk(size);
				setContents(inventory, Arrays.asList(old.getContents()));
				old.clear();
			}
		}
		updateSnapshot();
		Main.markVehiclesDirty();
	}

	/**
	 * @return the item of the model, with the paint of this vehicle
	 */
	public ItemStack createModelItem() {
		ItemStack model = vehicleType.getModel();
		if (model == null || !properties.isPainted()) return model;
		model = model.clone();
		VehiclePaint.apply(model, vehicleType, properties);
		return model;
	}

	/**
	 * Shows the changes made to the paint and the plate.
	 */
	public void updateModel() {
		if (ModelDisplays.isShown(this)) ModelDisplays.refresh(this);
		else if (!modelParts.isEmpty()) getModelEntity().setHelmet(createModelItem());
		updateSnapshot();
		Main.markVehiclesDirty();
	}

	/**
	 * Removes the models from the armor stands, they are drawn by the displays.
	 */
	public void clearHelmets() {
		if (!modelParts.isEmpty()) getModelEntity().setHelmet(null);
		for (Entity entity : attachments.values()) {
			if (entity instanceof ArmorStand) ((ArmorStand) entity).setHelmet(null);
		}
	}

	/**
	 * Shows the models on the armor stands.
	 */
	public void restoreHelmets() {
		if (!modelParts.isEmpty() && getModelEntity().isValid()) getModelEntity().setHelmet(createModelItem());
		for (Map.Entry<Integer, Entity> entry : attachments.entrySet()) {
			if (entry.getKey() >= vehicleType.getAttachments().size() || !(entry.getValue() instanceof ArmorStand)) continue;
			ItemStack helmet = vehicleType.getAttachments().get(entry.getKey()).build();
			if (helmet != null) ((ArmorStand) entry.getValue()).setHelmet(helmet);
		}
	}

	public Inventory getTrunk() {
		if (this.inventory == null) {
			this.inventory = createTrunk(Upgrade.getTrunkSize(vehicleType, properties));
		}
		return inventory;
	}

	public boolean isInvalid() {
		if (driverseat == null) {
			return true;
		}
		return false;
	}

	public Inventory getFuels() {
		if (this.fuels == null) {
			this.fuels = Bukkit.createInventory(null, 9, ChatColor.translateAlternateColorCodes('&', MessagesConfig.MENU_FUELTANK_TITLE.replace("%cartype%", this.getType().getDisplayname())));
		}
		return this.fuels;
	}

	public int getFuel() {
		return fuel;
	}

	public void setFuel(int i) {
		this.fuel = i;
	}

	public Location getCenter() {
		return driverseat.getLocation().add(QualityArmoryVehicles.rotateRelToCar(this, getModelEntity(), centerOffset, false));
	}

	public void setDirectionYHeight(double i) {
		yheight = i;
	}

	public double getDirectionYheight() {
		return yheight;
	}

	public UUID getVehicleUUID() {
		return vehicleUUID;
	}

	public UUID getOwner() {
		return owner;
	}

	public void setOwner(UUID o) {
		this.owner = Main.onlyPublicVehicles ? null : o;
	}

	public void deconstruct(Player player, String message) {
		deconstruct(player,message,false);
	}

	public void deconstruct(Player player, String message, boolean disabling) {
		final Entity seat = driverseat;
		if (!disabling && seat != null && SchedulerUtil.isFolia() && !SchedulerUtil.isOwned(seat)) {
			// Folia: the vehicle entities must be removed by the region owning them
			SchedulerUtil.scheduler().runAtEntity(seat, task -> {
				if (seat.equals(driverseat))
					deconstruct(player, message, false);
			});
			return;
		}

		if (disabling && SchedulerUtil.isFolia()) {
			// Folia does not allow removing entities while shutting down: they are saved with the chunk
			// and found again on the next start (see loadOnFolia). The hitbox entities are not persistent.
			HitboxEntities.forget(this);
			ModelDisplays.forget(this);
			driverseat = null;
			passagers.clear();
			modelParts.clear();
			attachments.clear();
			Main.DEBUG(this.getVehicleUUID() + " unloaded: " + message);
			return;
		}

		vehicleType.onRemove(this);
		vehicleType.playAnimation(this, Animation.AnimationType.DESPAWN);
		HitchManager.releaseAll(this, disabling);
		HitboxEntities.remove(this);
		ModelDisplays.remove(this);
		if (seat != null)
			seat.remove();
		driverseat = null;
		for (ArmorStand stand : getModelEntities()) {
			stand.remove();
		}
		for (Entity entity : getPassagerSeats()) {
			entity.remove();
		}
		for (Entity entity : getAttachments().values()) {
			entity.remove();
		}

		passagers.clear();
		modelParts.clear();
		attachments.clear();
		if (!disabling) {
			Main.vehicles.remove(this);
			Main.markVehiclesDirty();
		}
		Main.DEBUG(this.getVehicleUUID() + " removed: " + message);
	}

	/**
	 * @return the UUIDs of the animals pulling this vehicle, keyed by hitch point index
	 */
	public Map<Integer, UUID> getHitchedAnimals() {
		return hitchedAnimals;
	}

	public Map<Integer, Entity> getHitchedAnimalCache() {
		return hitchedAnimalCache;
	}

	public Map<Integer, Integer> getHitchedMissingTicks() {
		return hitchedMissingTicks;
	}

	public List<UUID> getWhiteList() {
		return whitelist;
	}

	public boolean allowUserPassager(UUID uuid) {
		if (allowsPassagers || Main.onlyPublicVehicles)
			return true;
		return whitelist == null || whitelist.contains(uuid);
	}

	public boolean allowsPassagers() {
		return allowsPassagers;
	}

	public void setAllowsPassagers(boolean b) {
		this.allowsPassagers = b;
	}

	public boolean isDisplayOnly() {
		return displayOnly;
	}

	public void setDisplayOnly(boolean displayOnly) {
		this.displayOnly = displayOnly;
	}

	public boolean isTrackAutomatic() {
		return trackAutomatic;
	}

	public void setTrackAutomatic(boolean trackAutomatic) {
		this.trackAutomatic = trackAutomatic;
	}

	public double getHealth() {
		return health;
	}

	public void setHealth(double health) { this.health = health; }

	public void addToWhitelist(UUID uniqueId) {
		this.whitelist.add(uniqueId);
	}

	public void removeFromWhitelist(UUID uniqueId) {
		this.whitelist.remove(uniqueId);
	}

	public boolean allowUserDriver(UUID uniqueId) {
		return Main.onlyPublicVehicles || this.whitelist.contains(uniqueId);
	}

	public Entity getPassager(int i) {
		return passagers.get(i);
	}

	public HashMap<Integer, Entity> getPassagers() {
		return passagers;
	}

	public void updateSeats() {
		for (Map.Entry<Integer, Entity> e : new ArrayList<>(passagers.entrySet())) {
			if (e.getValue().getPassenger() == null) {
				passagers.remove(e.getKey());
				e.getValue().remove();
			}
		}
	}

	@SuppressWarnings("deprecation")
	public int getFirstSeat() {
		for (Map.Entry<Integer,Entity> entry : passagers.entrySet()) {
			if (entry.getValue().getPassenger() == null)
				return entry.getKey();
		}
		return -1;
	}

	public void addPassager(int seatID, Entity seat) {
		passagers.put(seatID, seat);
	}

	public Entity spawnSeat(Location spawn, int seatID) {
		Entity used = null;
		double size = 2;//seatID == -1 ? getType().getSeatHeight() : getType().getPassagerSizeById(seatID);
		if (this.getType().getModelType().equals(ModelSize.TURTLE) || size < 1) {
			try {
				used = spawn.getWorld().spawnEntity(spawn, EntityType.TURTLE);
				used.setInvulnerable(true);
				((Ageable) used).setBaby();
			} catch (Error | Exception e4) {
				try {
					if (!Main.swapEndermiteWithChicken) {
						used = spawn.getWorld().spawnEntity(spawn, EntityType.ENDERMITE);
					} else {
						used = spawn.getWorld().spawnEntity(spawn, EntityType.CHICKEN);
						((Chicken) used).setBaby();
					}
				} catch (Error | Exception e43) {
					used = spawn.getWorld().spawnEntity(spawn, EntityType.CHICKEN);
					((Chicken) used).setBaby();
				}
			}
			try {
				((LivingEntity) used).setCollidable(false);
				((LivingEntity) used).setSilent(true);
			} catch (Exception | Error e3) {
			}
			giveEffects(((LivingEntity) used));
		} else {
			used = spawn.getWorld().spawnEntity(spawn, EntityType.ARMOR_STAND);
			if (size < 2 || vehicleType.getSeatsSize() == ModelSize.BABY_ARMORSTAND_HEAD) {
				((ArmorStand) used).setSmall(true);
			}
			((ArmorStand) used).setVisible(false);
			((ArmorStand) used).setInvulnerable(false);
			((ArmorStand) used).setCollidable(false);
		}
		used.setCustomName(Main.VEHICLEPREFIX + vehicleUUID.toString());
		SeatUtil.setupCamera(this, used);
		return used;
	}

	@SuppressWarnings("deprecation")
	private void giveEffects(@NotNull LivingEntity entity) {
		entity.addPotionEffect(new PotionEffect(XPotion.JUMP_BOOST.getPotionEffectType(), Integer.MAX_VALUE, -10000,false,false),
				false);
		entity.addPotionEffect(new PotionEffect(XPotion.INVISIBILITY.getPotionEffectType(), Integer.MAX_VALUE, 1,false,false),
				false);
		entity.addPotionEffect(new PotionEffect(XPotion.SLOWNESS.getPotionEffectType(), Integer.MAX_VALUE, 16,false,false),
				false);
		((Mob) entity).setAware(false);
	}

	public boolean isOnGround() {
		Location movingTo4 = getCenter().clone().subtract(0, 1, 0);
        return BlockCollisionUtil.isSolidAt(movingTo4);
    }

	/**
	 * @return the ticks since the vehicle was spawned or loaded
	 */
	public long getTicksLived() {
		return ticksLived;
	}

	public boolean isSubmerged() {
		if (driverseat == null)
			return false;
		return BlockCollisionUtil.getMaterial(driverseat.getLocation().add(0, 1.6, 0)) == Material.WATER;
	}

	@Override
	public String toString() {
		return "{" +
				"vehicleType=" + vehicleType +
				", allowsPassagers=" + allowsPassagers +
				", rotation=" + rotation +
				", direction=" + direction +
				", centerOffset=" + centerOffset +
				", boundingBox=" + boundingBox +
				", speed=" + speed +
				", vehicleUUID=" + vehicleUUID +
				", owner=" + owner +
				", modelParts=" + modelParts +
				", driverseat=" + driverseat +
				", passagers=" + passagers +
				", inventory=" + inventory +
				", fuels=" + fuels +
				", fuel=" + fuel +
				", yheight=" + yheight +
				", whitelist=" + whitelist +
				", health=" + health +
				'}';
	}
}
