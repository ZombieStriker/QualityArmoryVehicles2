package me.zombie_striker.qav.vehicles;

import me.zombie_striker.qav.*;
import me.zombie_striker.qav.api.events.VehicleChangeSpeedEvent;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.finput.FInput;
import me.zombie_striker.qav.fuel.FuelItemStack;
import me.zombie_striker.qav.hitbox.HitboxBox;
import me.zombie_striker.qav.hitbox.VehicleHitbox;
import me.zombie_striker.qav.hooks.ProtectionHandler;
import me.zombie_striker.qav.hooks.model.Animation;
import me.zombie_striker.qav.hooks.model.ModelEngineHook;
import me.zombie_striker.qav.input.VehicleInput;
import me.zombie_striker.qav.nms.NMSUtil;
import me.zombie_striker.qav.physics.DrivingState;
import me.zombie_striker.qav.render.PlateSpot;
import me.zombie_striker.qav.util.*;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public abstract class AbstractVehicle {
	/** The files of the old versions can have any acceleration, it must be more than what a vehicle loses in a tick */
	private static final double MIN_THROTTLE = 0.016;
	protected static final double pitchIncrement = Math.PI / 60;
	protected static final double maxAngle = Math.PI / 4;

	private double rotationMultiplier = 1;
	private Map<String,FInput> inputs = new HashMap<>();
	private final Map<VehicleInput, String> controls = new EnumMap<>(VehicleInput.class);
	private double widthRadius = 5;
	private double height = 4;
	private String internalName;
	private boolean bodyFix = false;
	private double rotationDelta = 0.1;
	private double maxSpeed = 0.9;
	private double maxBackupSpeed = 0.8;
	private boolean destructable = true;
	private boolean disableMeleeDamage = true;
	private boolean disableProjectileDamage = true;
	private double jumphiehgt = 0.2;
	private Vector driverSeat;
	private HashMap<Vector, Integer> passagerOffset = new HashMap<>();
	private List<Attachment> attachments = new java.util.concurrent.CopyOnWriteArrayList<>();
	private List<Animation> animations = new ArrayList<>();

	private int id;
	private Material material;
	private ItemStack vehicleModel = null;
	private Vector center;
	private String displayname;
	private List<String> lore;
	private double acceleration = 0.065;
	private boolean turnInPlace = false;
	private ModelSize size = ModelSize.BABY_ARMORSTAND_HEAD;
	private ModelSize seatsSize = ModelSize.BABY_ARMORSTAND_HEAD;
	private boolean canJump = true;
	private double maxhealth;
	private int price;
	private boolean inShop;
	private String sound;
	private boolean playSoundsDriving;
	private float soundVolume = 1;
	private int trunksize;
	private int fuelCapacity = 24000;
	private Boolean manualGears = null;
	private boolean enableFuels = false;
	private double frontOffset = 0;
	private double backOffset = 0;
	private List<HitboxBox> configuredHitbox = null;
	private List<PlateSpot> plates = Collections.emptyList();
	private transient VehicleHitbox hitbox = null;

	public AbstractVehicle(String name, int id) {
		this.internalName = name;
		this.id = id;
	}

	public boolean handleFuel(VehicleEntity ve, Player player) {
		boolean shouldReturn = true;

		if (Main.bypassCoalInCreative) {
			@SuppressWarnings("deprecation") Entity passenger = ve.getDriver();
			if (passenger instanceof Player && ((Player) passenger).getGameMode().equals(GameMode.CREATIVE)) {
				return true;
			}
		}

		if (this.enableFuel()) {
			FuelItemStack.updateFuel(ve);
			if (ve.getFuel() <= 0) {
				shouldReturn = false;
				try {
					if (player != null)
						if (!Main.useChatForMessage) {
							try {
								HotbarMessager.sendHotBarMessage(player, MessagesConfig.MESSAGE_HOTBAR_OUTOFFUEL);
							} catch (Error | Exception ignored) {
							}
						} else {
							player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_HOTBAR_OUTOFFUEL);
						}
				} catch (Error | Exception ignored) {
				}
			} else {
				ve.setFuel(ve.getFuel() - 1);
			}
		}

		return shouldReturn;
	}

	public boolean hasFuel(VehicleEntity ve) {
		if (!enableFuel()) return true;

		if (Main.bypassCoalInCreative) {
			@SuppressWarnings("deprecation") Entity passenger = ve.getDriver();
			if (passenger instanceof Player && ((Player) passenger).getGameMode().equals(GameMode.CREATIVE)) {
				return true;
			}
		}

		return ve.getFuel() > 0;
	}

	public abstract void handleTurnLeft(VehicleEntity ve, Player player);

	public abstract void handleTurnRight(VehicleEntity ve, Player player);

	public abstract void handleSpeedIncrease(VehicleEntity ve, Player player);

	public abstract void handleSpeedDecrease(VehicleEntity ve, Player player);

	public abstract void handleSpace(VehicleEntity ve, Player player);

	public abstract void tick(VehicleEntity vehicleEntity);

	/**
	 * Reads the options used only by this type of vehicle.
	 *
	 * @param c the vehicle file
	 */
	public void loadSettings(@NotNull ConfigurationSection c) {
	}

	/**
	 * Called when a vehicle of this type is removed or unloaded.
	 */
	public void onRemove(@NotNull VehicleEntity ve) {
	}

	public ItemStack getModel() {
		if (vehicleModel == null) {
			vehicleModel = ItemFact.getItem(this);
		}
		return vehicleModel;
	}

	public void setModelItemStack(ItemStack itemstack) {
		this.vehicleModel = itemstack;
	}

	public double getHeight() {
		return height;
	}

	public void setHeight(double height) {
		this.height = height;
		this.hitbox = null;
	}

	public double getWidthRadius() {
		return widthRadius;
	}

	public void setWidthRadius(double radius) {
		this.widthRadius = radius;
		this.hitbox = null;
	}

	public boolean enableBodyFix() {
		return bodyFix;
	}

	public double getRotationDelta() {
		return rotationDelta;
	}

	public double getMaxSpeed() {
		return maxSpeed;
	}

	public void setMaxSpeed(double maxAcceleration) {
		this.maxSpeed = maxAcceleration;
	}

	public void setDeconstructable(boolean canDeconstructByEnvironment) {
		this.destructable = canDeconstructByEnvironment;
	}

	public void setStopsProjectileDamage(boolean stopProjectileDamage) {
		disableProjectileDamage = stopProjectileDamage;
	}

	public void setStopsMeleeDamage(boolean stopsMeleeDamageDamage) {
		disableMeleeDamage = stopsMeleeDamageDamage;
	}

	public Material getMaterial() {
		if (material != null) {
			return material;
		} else {
			material = Material.RABBIT_HIDE;
		}
		if (vehicleModel == null) {
			vehicleModel = QualityArmoryVehicles.getVehicleItemStack(this);
		}
		return vehicleModel.getType();
	}

	public void setMaterial(Material vehicle_texture_material) {
		this.material = vehicle_texture_material;
	}

	public int getItemData() {
		return id;
	}

	public void setJumpHeight(double jumpHeight) {
		this.jumphiehgt = jumpHeight;
	}

	public void setCenter(Vector center) {
		this.center = center;
		this.hitbox = null;
	}

	/**
	 * @return the center of the vehicle relative to the model, used with the front and back offsets. Nullable
	 */
	public @Nullable Vector getCenter() {
		return center == null ? null : center.clone();
	}

	/**
	 * @return the distance from the center to the front of the vehicle, 0 if unknown
	 */
	public double getFrontOffset() {
		return frontOffset;
	}

	public void setFrontOffset(double frontOffset) {
		this.frontOffset = frontOffset;
		this.hitbox = null;
	}

	/**
	 * @return the distance from the center to the back of the vehicle, 0 if unknown
	 */
	public double getBackOffset() {
		return backOffset;
	}

	public void setBackOffset(double backOffset) {
		this.backOffset = backOffset;
		this.hitbox = null;
	}

	/**
	 * @return the hitbox of this vehicle, configured or generated
	 */
	public @NotNull VehicleHitbox getHitbox() {
		VehicleHitbox current = hitbox;
		if (current == null) {
			current = configuredHitbox != null && !configuredHitbox.isEmpty()
					? new VehicleHitbox(configuredHitbox, false)
					: VehicleHitbox.generate(this);
			hitbox = current;
		}
		return current;
	}

	/**
	 * Sets the boxes of the hitbox. Null or empty to generate it from the seats and size of the vehicle.
	 */
	public void setHitbox(@Nullable List<HitboxBox> boxes) {
		this.configuredHitbox = boxes == null ? null : new ArrayList<>(boxes);
		this.hitbox = null;
	}

	/**
	 * @return the position of the driver seat relative to the model
	 */
	public @NotNull Vector getDriverSeatLocal() {
		if (Main.separateModelAndDriver && driverSeat != null) return driverSeat.clone();
		return new Vector();
	}

	/**
	 * @return the positions of the passenger seats relative to the model, by seat index
	 */
	public @NotNull List<Vector> getPassagerSeatsLocal() {
		Vector driver = getDriverSeatLocal();
		List<Vector> seats = new ArrayList<>();
		for (Vector spot : getPassagerSpots()) {
			seats.add(driver.clone().add(spot));
		}
		return seats;
	}

	public String getDisplayname() {
		return displayname;
	}

	public void setDisplayname(String displayname) {
		this.displayname = displayname;
	}

	public List<String> getLore() {
		return lore;
	}

	public void setLore(List<String> lore) {
		this.lore = lore;
	}

	public boolean hasLore() {
		return lore != null;
	}

	public void setMaxBackupSpeed(double maxReverseAcceleration) {
		this.maxBackupSpeed = maxReverseAcceleration;
	}

	public double getMaxBackupSpeed() {
		return maxBackupSpeed;
	}

	/**
	 * @return how fast this vehicle accelerates
	 */
	public double getAcceleration() {
		return acceleration;
	}

	public void setAccerlationSpeed(double baseAcceleration) {
		this.acceleration = baseAcceleration;
	}

	public void setModelSize(ModelSize adultArmorstandHead) {
		this.size = adultArmorstandHead;
	}

	public ModelSize getSeatsSize() {
		return seatsSize;
	}

	public void setSeatsSize(ModelSize seatsSize) {
		this.seatsSize = seatsSize;
	}

	/**
	 * @return the vertical velocity applied when this vehicle jumps onto a block
	 */
	protected double getJumpHeight(VehicleEntity vehicleEntity) {
		return jumphiehgt;
	}

	boolean canJump() {
		return canJump;
	}

	/**
	 * @return true if this vehicle can turn while it is not moving
	 */
	public boolean canTurnInPlace() {
		return turnInPlace;
	}

	public void setTurnInPlace(boolean turnInPlace) {
		this.turnInPlace = turnInPlace;
	}

	/**
	 * Saves the keys used to turn, the vehicle turns smoothly when it is moved.
	 *
	 * @param right true to turn to the right of the driver
	 */
	protected final void turn(VehicleEntity ve, boolean right) {
		ve.getDriving().press(right ? DrivingState.Key.TURN_RIGHT : DrivingState.Key.TURN_LEFT);
	}

	/**
	 * Speeds up or slows down a vehicle that does not use the physics of the cars.
	 */
	protected final void throttle(VehicleEntity ve, boolean forward, double min) {
		ve.getDriving().press(forward ? DrivingState.Key.FORWARD : DrivingState.Key.BACKWARD);
		double speed = ve.getSpeed();
		// Brakes faster than it accelerates
		double step = Math.max(MIN_THROTTLE, acceleration * (forward == speed >= 0 ? 0.4 : 0.8));
		double next = forward ? Math.min(speed + step, Math.max(speed, ve.getMaxSpeed())) : Math.max(speed - step, min);
		VehicleChangeSpeedEvent event = new VehicleChangeSpeedEvent(ve, speed, next);
		Bukkit.getPluginManager().callEvent(event);
		if (!event.isCanceled()) ve.setSpeed(next);
	}

	public void setTurnRate(double turnSpeedInRadians) {
		rotationDelta = turnSpeedInRadians;
	}

	public void setEnableFuel(boolean requiresFuel) {
		this.enableFuels = requiresFuel;
	}

	public void setCanJump(boolean canJumpOnBlocks) {
		this.canJump = canJumpOnBlocks;
	}

	public void setBodyFix(boolean enablePlayerBodyDirectionFix) {
		this.bodyFix = enablePlayerBodyDirectionFix;
	}

	public void setPrice(int cost) {
		this.price = cost;
	}

	public void setAllowInShop(boolean allowedInShop) {
		this.inShop = allowedInShop;
	}

	public void setPlayCustomSounds(boolean playDrivingSounds) {
		this.playSoundsDriving = playDrivingSounds;
	}

	/**
	 * @return the ticks this vehicle can move with a full engine
	 */
	public int getFuelCapacity() {
		return fuelCapacity;
	}

	/**
	 * @return true if the driver changes the gears. Only the vehicles with wheels have them
	 */
	public boolean hasManualGears() {
		return false;
	}

	/**
	 * @return the choice of the file of the vehicle, null to follow the config of the plugin
	 */
	public @Nullable Boolean getManualGears() {
		return manualGears;
	}

	public void setManualGears(@Nullable Boolean manualGears) {
		this.manualGears = manualGears;
	}

	public void setFuelCapacity(int fuelCapacity) {
		this.fuelCapacity = Math.max(1, fuelCapacity);
	}

	public int getTrunkSize() {
		return trunksize;
	}

	public void setTrunkSize(int trunksize) {
		this.trunksize = trunksize;
	}

	public Vector getCenterFromControlSeat() {
		return new Vector(0, 0, 0);
	}

	public Vector getDriverSeat() {
		return driverSeat;
	}

	public void setDriverSeat(Vector driverSeat) {
		this.driverSeat = driverSeat;
		this.hitbox = null;
	}

	public String getName() {
		return internalName;
	}

	public String getSound() {
		return sound;
	}

	public void setSound(String sound) {
		this.sound = sound;
	}

	public double getSoundVolume() {
		return soundVolume;
	}

	public void setSoundVolume(float soundVolume) {
		this.soundVolume = soundVolume;
	}

	public boolean canPlaySkidSounds() {
		return playSoundsDriving;
	}

	public ModelSize getModelType() {
		return size;
	}

	public void basicDirections(VehicleEntity vehicleEntity, boolean jump, boolean aquatic) {
		basicDirections(vehicleEntity, jump, aquatic, true, false);
	}

	@SuppressWarnings("deprecation")
	public void basicDirections(VehicleEntity vehicleEntity, boolean jump, boolean aquatic, boolean gravity, boolean planeFlying) {
		if (vehicleEntity.getHealth() <= 0.0 && Main.freezeOnDestroy) return;

		Location block = Main.separateModelAndDriver ? vehicleEntity.getModelEntity().getLocation().subtract(0,0.4,0): vehicleEntity.getDriverSeat().getLocation().subtract(0, 0.4, 0);
		Material material = BlockCollisionUtil.getMaterial(block);

		if (Main.customSpeedModifier.containsKey(material)) {
			vehicleEntity.setSpeed(vehicleEntity.getSpeed() * Main.customSpeedModifier.getOrDefault(material,1.0));
		}

		if (vehicleEntity.getSpeed() > 0) {
			if(planeFlying){
				if(vehicleEntity.getDirectionYheight() < -0.15) {
					double newSpeed = vehicleEntity.getSpeed() + 0.01;
					vehicleEntity.setSpeed(Math.min(newSpeed, vehicleEntity.getMaxSpeed() * 2));
				} else if(vehicleEntity.getDirectionYheight() > 0.15) {
					vehicleEntity.setSpeed(vehicleEntity.getSpeed() - 0.02);
				} else {
					vehicleEntity.setSpeed(vehicleEntity.getSpeed() - 0.005);
				}

				if (Main.modernPlaneMovements && vehicleEntity.getDriver() instanceof Player) {
					Player player = (Player) vehicleEntity.getDriver();
					Vector direction = player.getEyeLocation().getDirection();
					vehicleEntity.setDirectionYHeight(direction.getY());
					HeadPoseUtil.setHeadPoseUsingReflection(vehicleEntity);
					vehicleEntity.getModelEntity()
							.setHeadPose(new EulerAngle(direction.getY() * -1, vehicleEntity.getModelEntity().getHeadPose().getY(), 0));
				}
			}else {
				vehicleEntity.setSpeed(vehicleEntity.getSpeed() - 0.01);
			}
		}
		if (vehicleEntity.getSpeed() < 0) {
			vehicleEntity.setSpeed(vehicleEntity.getSpeed() + 0.01);
		}

		if (vehicleEntity.getSpeed() > 0.0 && vehicleEntity.getSpeed() < 0.09 && !vehicleEntity.getDriving().isPressed(DrivingState.Key.FORWARD)) {
			vehicleEntity.setSpeed(0.0);
		}

		Vector velocity = vehicleEntity.getDirection().clone();
		velocity.normalize().multiply(vehicleEntity.getSpeed());

		if (planeFlying) {
			double velDir = velocity.length();

			double gravityFactor = 0.05;
			if (vehicleEntity.getSpeed() < 0.3) {
				gravityFactor = 0.1;
			}

			velocity.setY(vehicleEntity.getDirectionYheight());
			if (velocity.length() != 0.0) velocity.normalize();
			velocity.multiply(velDir);

			if (vehicleEntity.getSpeed() < 0.1) {
				velocity.setY(velocity.getY() - gravityFactor);
			}

			double pitch = vehicleEntity.getModelEntity().getHeadPose().getX();

			if (vehicleEntity.getSpeed() <= 0.2 && !vehicleEntity.isOnGround()) {
				pitch = vehicleEntity.getModelEntity().getHeadPose().getX();
				pitch += AbstractVehicle.pitchIncrement;
				if (pitch > AbstractVehicle.maxAngle) {
					pitch = AbstractVehicle.maxAngle;
				}else  if (pitch < -AbstractVehicle.maxAngle) {
					pitch = -AbstractVehicle.maxAngle;
				}else {
					vehicleEntity.setDirectionYHeight(vehicleEntity.getDirectionYheight() - 0.1);
				}
				vehicleEntity.getModelEntity()
						.setHeadPose(new EulerAngle(pitch, vehicleEntity.getModelEntity().getHeadPose().getY(), 0));
			} else if (vehicleEntity.isOnGround()) {
				double adjustment = 0.01;

				if (Math.abs(pitch) < adjustment) {
					pitch = 0;
				} else if (pitch > 0) {
					pitch -= adjustment;
				} else if (pitch < 0) {
					pitch += adjustment;
				}

				vehicleEntity.getModelEntity()
						.setHeadPose(new EulerAngle(pitch, vehicleEntity.getModelEntity().getHeadPose().getY(), 0));

				if (vehicleEntity.getDirectionYheight() < 0) {
					vehicleEntity.setSpeed(Math.max(0, vehicleEntity.getSpeed() - 0.03));
					vehicleEntity.setDirectionYHeight(0);
				}
			}
			if (pitch > maxAngle) {
				pitch = maxAngle;
			}
			if (pitch < -maxAngle) {
				pitch = -maxAngle;
			}
			vehicleEntity.getModelEntity()
					.setHeadPose(new EulerAngle(pitch, vehicleEntity.getModelEntity().getHeadPose().getY(), 0));

		} else if (gravity) {
			//Add Gravity
			if (!BlockCollisionUtil.isSolid(material)) {
				velocity.setY(Math.max(-1,vehicleEntity.getDriverSeat().getVelocity().getY() - 0.05));
			}
		} else {
			velocity.setY(vehicleEntity.getDirectionYheight());
			if (vehicleEntity.getDirectionYheight() > 0) {
				vehicleEntity.setDirectionYHeight(vehicleEntity.getDirectionYheight() - 0.05);
			} else if (vehicleEntity.getDirectionYheight() < 0) {
				vehicleEntity.setDirectionYHeight(vehicleEntity.getDirectionYheight() + 0.05);
			}
		}

		if (aquatic) {
			Material type = BlockCollisionUtil.getMaterial(vehicleEntity.getDriverSeat().getLocation());
			if (type == Material.WATER || type == Material.SEAGRASS || type == Material.TALL_SEAGRASS || type == Material.KELP) {
				if (vehicleEntity.getDriverSeat().getLocation().getBlock().getRelative(BlockFace.UP).getType() == Material.WATER) {
					velocity.setY(0.1);
				} else {
					velocity.setY(0);
				}
			} else {
				return;
			}
		}

		//Jump
		if (canJump()) {
			Location movingTo = vehicleEntity.getCenter().clone().add(vehicleEntity.getDirection().clone().multiply(vehicleEntity.getBoundingBox().getWidth()));
			boolean goingUp = false;
			if (BlockCollisionUtil.isSolidAt(movingTo)) {
				if (!BlockCollisionUtil.isSolidAt(movingTo.clone().add(0, 1, 0))) {
					velocity.setY(getJumpHeight(vehicleEntity));
					goingUp = true;
				}
			}
			if (!goingUp) {
				Location movingTo2 = vehicleEntity.getCenter().clone().add(vehicleEntity.getDirection().clone());
				if (BlockCollisionUtil.isSolidAt(movingTo2)) {
					if (!BlockCollisionUtil.isSolidAt(movingTo2.clone().add(0, 1, 0))) {
						velocity.setY(getJumpHeight(vehicleEntity));
						goingUp = true;
					}
				}
			}
			if (!goingUp) {
				Location movingTo3 = vehicleEntity.getCenter().clone().subtract(vehicleEntity.getDirection().clone().multiply(vehicleEntity.getBoundingBox().getWidth()));
				if (BlockCollisionUtil.isSolidAt(movingTo3)) {
					if (!BlockCollisionUtil.isSolidAt(movingTo3.clone().add(0, 1, 0))) {
						velocity.setY(getJumpHeight(vehicleEntity));
						goingUp = true;
					}
				}
			}
			if (!goingUp) {
				Location movingTo4 = vehicleEntity.getCenter().clone().subtract(vehicleEntity.getDirection().clone());
				if (BlockCollisionUtil.isSolidAt(movingTo4)) {
					if (!BlockCollisionUtil.isSolidAt(movingTo4.clone().add(0, 1, 0))) {
						velocity.setY(getJumpHeight(vehicleEntity));
					}
				}
			}
		}

		move(vehicleEntity, velocity);
	}

	/**
	 * Applies the velocity to every part of the vehicle.
	 */
	protected final void move(VehicleEntity vehicleEntity, Vector velocity) {
		try {
			if (vehicleEntity.getDriverSeat().getLocation().getY() >= vehicleEntity.getDriverSeat().getLocation().getWorld().getMaxHeight()) {
				Main.DEBUG("Y limit: " + vehicleEntity.getDriverSeat().getLocation().getWorld().getMaxHeight() + " y: " + vehicleEntity.getDriverSeat().getLocation().getY());
				velocity.setY(velocity.getY()-1);
			}
		} catch (Error | Exception ignored) {}

		if (vehicleEntity.getDriverSeat().getLocation().getY() >= Main.maxYheightForVehicles) {
			Main.DEBUG("Y limit: " + Main.maxYheightForVehicles + " y: " + vehicleEntity.getDriverSeat().getLocation().getY());
			velocity.setY(velocity.getY()-1);
		}

		if (Main.enableCrossVehicleCollision) {
			for (VehicleEntity vehicle : Main.vehicles) {
				if (vehicle.equals(vehicleEntity)) continue;

				if (QualityArmoryVehicles.isWithinVehicle(vehicleEntity.getDriverSeat().getLocation(), vehicle)) {
					Main.DEBUG("Collision with vehicle: " + vehicle.getType().getName());
					velocity.multiply(-1);
				}
			}
		}

		applyModifiers(vehicleEntity, velocity);
		vehicleEntity.getDriverSeat().setVelocity(velocity);
		handleOtherStands(vehicleEntity,velocity);

		playAnimation(vehicleEntity, Animation.AnimationType.RUN);

		Entity passenger = vehicleEntity.getDriver();
		if (passenger instanceof Player) {
			Player player = (Player) passenger;
			// Handle protection
			if (!ProtectionHandler.canMove(player,vehicleEntity.getDriverSeat().getLocation())) {
				UUID owner = vehicleEntity.getOwner();
				VehicleUtils.callback(vehicleEntity, owner == null ? null : Bukkit.getPlayer(owner), "Not allowed");
			}

		}
	}

	public void applyModifiers(VehicleEntity entity, Vector vector) {
		// TODO: Apply backup speed
	}

	public void handleOtherStands(VehicleEntity ve, Vector velocity) {
		// Where the model is moved to, the attachments are placed relative to it
		Location modelTarget = ve.getDriverSeat().getLocation();
		if (!ve.getDriverSeat().equals(ve.getModelEntity())) {
			Location to = this.getDriverSeat() != null
					? ve.getDriverSeat().getLocation()
					.subtract(QualityArmoryVehicles.rotateRelToCar(ve, ve.getModelEntity(),
							this.getDriverSeat(), false))
					: ve.getDriverSeat().getLocation();
			modelTarget = to;
			if (checkDistance(ve.getModelEntity(),to,false)) {
				HeadPoseUtil.setHeadPoseUsingReflection(ve);
			}
			Vector velo = velocity.clone();
			Vector distanceC = to.clone().subtract(ve.getModelEntity().getLocation()).toVector();
			velo.add(distanceC);
			ve.getModelEntity().setVelocity(velo);
		}

		for (Entity e : ve.getPassagerSeats()) {
			Location offset = ve.getDriverSeat().getLocation().clone()
					.add(QualityArmoryVehicles.rotateRelToCar(ve, ve.getDriverSeat(),
							getPassagerSpots().get(
									Integer.parseInt(e.getCustomName().split(Main.PASSAGER_PREFIX)[1])),
							false));

			offset.add(ve.getDriverSeat().getVelocity());
			offset.subtract(0, 0.6, 0);

			Vector newVelo = velocity.clone();
			checkDistance(e, offset, true);

			Vector distance = offset.toVector().clone().subtract(e.getLocation().toVector());
			newVelo.add(distance);
			e.setVelocity(newVelo);
		}

		for (Map.Entry<Integer,Entity> entry : ve.getAttachments().entrySet()) {
			if (entry.getKey() >= attachments.size()) continue;
			Attachment attachment = attachments.get(entry.getKey());
			Entity stand = entry.getValue();
			if (!stand.isValid() || !attachment.isSpawnable()) continue;

			attachment.update(ve, entry.getKey());

			// Moved like the model: same velocity plus the distance from where it should be
			Location target = attachment.getLocation(ve, entry.getKey(), modelTarget);
			checkDistance(stand, target, false);
			Vector velo = velocity.clone().add(target.toVector().subtract(stand.getLocation().toVector()));
			stand.setVelocity(velo);

			if (stand instanceof ArmorStand)
				attachment.animate(ve, entry.getKey(), (ArmorStand) stand);
		}
	}

	@SuppressWarnings("deprecation")
	private boolean checkDistance(Entity entity, Location offset, boolean passengers) {
		double offDis = offset.distance(entity.getLocation());
		if (offDis > 1) {
			final Entity rider = entity.getPassenger();

			if (passengers && rider == null) {
				entity.remove();
				return false;
			}

			NMSUtil.teleport(entity,offset);

			Main.DEBUG("Moved other stand. Previous rider: " + rider + " - new rider: " + entity.getPassenger());
			return true;
		}

		return false;
	}

	public boolean isAllowedInShop() {
		return inShop;
	}

	public int getCost() {
		return price;
	}

	public boolean enableFuel() {
		return enableFuels;
	}

	public double getMaxHealth() {
		return maxhealth;
	}

	public void setMaxHealth(double v) {
		this.maxhealth = v;
	}

	public List<Vector> getPassagerSpots() {
		return new ArrayList<>(passagerOffset.keySet());
	}

	/**
	 * @return the passenger seats with their old size, in the order of the file
	 */
	public Map<Vector, Integer> getPassagerSizes() {
		return new LinkedHashMap<>(passagerOffset);
	}

	public void setPassagerSpots(HashMap<Vector, Integer> sizes) {
		this.passagerOffset = sizes;
		this.hitbox = null;
	}

	public void setAttachments(List<Attachment> attachments) {
		this.attachments = new java.util.concurrent.CopyOnWriteArrayList<>(attachments);
	}

	/**
	 * Adds an attachment to this vehicle type, it is spawned on the vehicles already spawned on their next tick.
	 *
	 * @return the index of the attachment, used by {@link VehicleEntity#getAttachmentState(int)}
	 */
	public int addAttachment(@NotNull Attachment attachment) {
		attachments.add(attachment);
		return attachments.size() - 1;
	}

	public List<Animation> getAnimations() {
		return animations;
	}

	public void playAnimation(VehicleEntity entity, Animation.AnimationType event, String... args) {
		animations.stream()
				.filter(animation -> animation.getType().equals(event) && Arrays.equals(animation.getArgs(), args))
				.forEach(animation -> ModelEngineHook.playAnimation(entity, animation.getId()));
	}

	public @Nullable FInput getInput(FInput.@NotNull ClickType type) {
		return inputs.get(type.toString());
	}

	public Map<String,FInput> getInputs() {
		return inputs;
	}

	/**
	 * @return the keys changed by the file of the vehicle, with the names of the actions or of the inputs
	 */
	public @NotNull Map<VehicleInput, String> getControls() {
		return controls;
	}

	/**
	 * Moves the vehicle up or down, for the players that have a key for it.
	 */
	public void handleVertical(VehicleEntity ve, boolean up) {
	}

	public double getRotationMultiplier() {
		return rotationMultiplier;
	}

	public void setRotationMultiplier(double rotationMultiplier) {
		this.rotationMultiplier = rotationMultiplier;
	}

	/**
	 * @return where the license plates are on the model
	 */
	public @NotNull List<PlateSpot> getPlates() {
		return Collections.unmodifiableList(plates);
	}

	public void setPlates(@NotNull List<PlateSpot> plates) {
		this.plates = new ArrayList<>(plates);
	}

	public List<Attachment> getAttachments() {
		return attachments;
	}

	/**
	 * @param seat {@link Attachment#DRIVER_SEAT} or the index of a passenger seat
	 * @return true if an attachment is controlled from the given seat
	 */
	public boolean hasAttachmentControlledBy(int seat) {
		for (Attachment attachment : attachments) {
			if (attachment.getSeat() == seat) return true;
		}
		return false;
	}

	@Override
	public String toString() {
		return "{" +
				"className='" + this.getClass().getName() + '\'' +
				"rotationMultiplier=" + rotationMultiplier +
				", inputs=" + inputs +
				", widthRadius=" + widthRadius +
				", height=" + height +
				", hitbox=" + getHitbox() +
				", internalName='" + internalName + '\'' +
				", bodyFix=" + bodyFix +
				", rotationDelta=" + rotationDelta +
				", maxSpeed=" + maxSpeed +
				", maxBackupSpeed=" + maxBackupSpeed +
				", destructable=" + destructable +
				", disableMeleeDamage=" + disableMeleeDamage +
				", disableProjectileDamage=" + disableProjectileDamage +
				", jumphiehgt=" + jumphiehgt +
				", driverSeat=" + driverSeat +
				", passagerOffset=" + passagerOffset +
				", animations=" + animations +
				", id=" + id +
				", material=" + material +
				", vehicleModel=" + vehicleModel +
				", center=" + center +
				", displayname='" + displayname + '\'' +
				", lore=" + lore +
				", acceleration=" + acceleration +
				", size=" + size +
				", seatsSize=" + seatsSize +
				", canJump=" + canJump +
				", maxhealth=" + maxhealth +
				", price=" + price +
				", inShop=" + inShop +
				", sound='" + sound + '\'' +
				", playSoundsDriving=" + playSoundsDriving +
				", soundVolume=" + soundVolume +
				", trunksize=" + trunksize +
				", enableFuels=" + enableFuels +
				'}';
	}
}