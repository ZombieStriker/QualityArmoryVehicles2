package me.zombie_striker.qav.config;

import me.zombie_striker.qav.customitemmanager.MaterialStorage;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.ModelSize;
import me.zombie_striker.qav.VehicleTypes;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.attachments.AttachmentFactory;
import me.zombie_striker.qav.attachments.AttachmentRegistry;
import me.zombie_striker.qav.attachments.PendingAttachment;
import me.zombie_striker.qav.exceptions.InvalidVehicleException;
import me.zombie_striker.qav.finput.FInput;
import me.zombie_striker.qav.finput.FInputManager;
import me.zombie_striker.qav.hitbox.HitboxBox;
import me.zombie_striker.qav.hooks.model.Animation;
import me.zombie_striker.qav.input.Controls;
import me.zombie_striker.qav.input.VehicleAction;
import me.zombie_striker.qav.input.VehicleInput;
import me.zombie_striker.qav.qamini.QAMini;
import me.zombie_striker.qav.render.PlateSpot;
import me.zombie_striker.qav.vehicles.*;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class VehicleLoader {

	public static void loadVehicleFiles() {
		int count = 0;
		for (File f : Objects.requireNonNull(Main.carData.listFiles())) {
			try {
				if(loadVehicleFile(f))count++;
			} catch (Error | Exception e4) {
				QualityArmoryVehicles.getPlugin().getLogger().warning("Could not load file " + f.getName());
				e4.printStackTrace();
			}
		}
		if(!Main.verboseLogging){
			QualityArmoryVehicles.getPlugin().getLogger().info("Loaded "+count+" Vehicle types");
		}
	}

	/**
	 * Reads the {@code hitbox} option: a single box or a list of boxes with the keys length, width, height and the optional x, y, z.
	 *
	 * @return the boxes, or null to generate the hitbox
	 */
	private static List<HitboxBox> loadHitbox(FileConfiguration c, String name) {
		if (!c.contains("hitbox")) return null;

		List<Object> raw = new ArrayList<>();
		if (c.isList("hitbox")) {
			raw.addAll(c.getList("hitbox", new ArrayList<>()));
		} else if (c.isConfigurationSection("hitbox")) {
			raw.add(c.getConfigurationSection("hitbox"));
		}

		List<HitboxBox> boxes = new ArrayList<>();
		for (Object entry : raw) {
			HitboxBox box = HitboxBox.fromConfig(entry);
			if (box == null) {
				QualityArmoryVehicles.getPlugin().getLogger().warning("Invalid hitbox box in vehicle \"" + name
						+ "\": length, width and height must be greater than 0");
				continue;
			}
			boxes.add(box);
		}
		return boxes.isEmpty() ? null : boxes;
	}

	private static List<PlateSpot> loadPlates(FileConfiguration c, String name) {
		List<PlateSpot> plates = new ArrayList<>();
		for (Map<?, ?> entry : c.getMapList("plates")) {
			PlateSpot plate = PlateSpot.fromConfig(entry);
			if (plate != null) plates.add(plate);
			else QualityArmoryVehicles.getPlugin().getLogger().warning("Invalid plate in vehicle \"" + name + "\": width and height must be greater than 0");
		}
		return plates;
	}

	public static boolean loadVehicleFile(File f) {
		if (QualityArmoryVehicles.getPlugin().getConfig().getBoolean("unsafe.useTurtles", false)) {
			new VehicleYML(f)
					.setModelSize(ModelSize.TURTLE)
					.save();
		}

		FileConfiguration c = YamlConfiguration.loadConfiguration(f);
		String name = c.getString("name");
		if (Main.verboseLogging)
			QualityArmoryVehicles.getPlugin().getLogger().info("Loading vehicle \"" + name + "\"");
		int id = c.getInt("id");
		VehicleTypes v = VehicleTypes.getTypeByName(c.getString("vehicle_type"));
		AbstractVehicle vehicle;
		switch (v) {
			case BOAT:
				vehicle = new AbstractBoat(name,id);
				break;
			case CAR:
				vehicle = new AbstractCar(name,id);
				break;
			case HELI:
				vehicle = new AbstractHelicopter(name,id);
				break;
			case PLANE:
				vehicle = new AbstractPlane(name,id);
				break;
			case TRAIN:
				vehicle = new AbstractTrain(name,id);
				break;
			case DRILL:
				vehicle = new AbstractDrill(name,id);
				break;
			case TRACTOR:
				vehicle = new AbstractTractor(name,id);
				break;
			case SUBMARINE:
				vehicle = new AbstractSubmarine(name,id);
				break;
			case HOVERCRAFT:
				vehicle = new AbstractHovercraft(name,id);
				break;
			case CARRIAGE:
				vehicle = new AbstractCarriage(name,id);
				break;
			default:
				throw new InvalidVehicleException("Vehicle type does not exist.");
		}
		if (c.contains("canDeconstructByEnvironment")) {
			vehicle.setDeconstructable(c.getBoolean("canDeconstructByEnvironment"));
		}

		if (c.contains("sound")) {
			vehicle.setSound(c.getString("sound"));
		}

		if (vehicle instanceof AbstractHelicopter && c.contains("descentSpeed"))
			((AbstractHelicopter) vehicle).setDescentSpeed(c.getDouble("descentSpeed"));
		if (c.contains("allowedInShop"))
			vehicle.setAllowInShop(c.getBoolean("allowedInShop"));
		if (c.contains("playDrivingSounds"))
			vehicle.setPlayCustomSounds(c.getBoolean("playDrivingSounds"));
		if (c.contains("cost"))
			vehicle.setPrice(c.getInt("cost"));
		if (c.contains("jumpHeight"))
			vehicle.setJumpHeight(c.getDouble("jumpHeight"));
		if (c.contains("maxHealth")) {
			double health = c.getDouble("maxHealth");
			vehicle.setMaxHealth(health == -1 ? Integer.MAX_VALUE : health);
		}
		if (c.contains("manualGears"))
			vehicle.setManualGears(c.getBoolean("manualGears"));
		if (c.contains("fuelCapacity"))
			vehicle.setFuelCapacity(c.getInt("fuelCapacity"));
		if (c.contains("soundVolume"))
			vehicle.setSoundVolume(Float.parseFloat("" + c.getDouble("soundVolume")));
		if (c.contains("heightOffset"))
			vehicle.setHeight(c.getDouble("heightOffset"));
		if (c.contains("widthOffset"))
			vehicle.setWidthRadius(c.getDouble("widthOffset"));
		if (c.contains("vehicle_texture_material"))
			vehicle.setMaterial(Material.matchMaterial(c.getString("vehicle_texture_material", "DIAMOND_AXE")));
		if (c.contains("trunksize"))
			vehicle.setTrunkSize(c.getInt("trunksize"));
		if (c.contains("enablePlayerBodyDirectionFix"))
			vehicle.setBodyFix(c.getBoolean("enablePlayerBodyDirectionFix"));
		if (c.contains("ItemLore")) {
			List<String> lore = new ArrayList<>();
			for (String k : c.getStringList("ItemLore")) {
				lore.add(ChatColor.translateAlternateColorCodes('&', k));
			}
			vehicle.setLore(lore);
		}
		if (c.contains("canJumpOnBlocks"))
			vehicle.setCanJump(c.getBoolean("canJumpOnBlocks"));
		if (c.contains("RequiresFuel"))
			vehicle.setEnableFuel(c.getBoolean("RequiresFuel"));
		if (c.contains("TurnSpeedInRadians"))
			vehicle.setTurnRate(c.getDouble("TurnSpeedInRadians"));

		if(c.contains("model.ModelSize")){
			vehicle.setModelSize(ModelSize.valueOf(c.getString("model.ModelSize")));
		}else if (c.contains("increaseSize"))
			vehicle.setModelSize(ModelSize.ADULT_ARMORSTAND_HEAD);
		if(c.contains("model.SeatsSize")) vehicle.setSeatsSize(ModelSize.valueOf(c.getString("model.SeatsSize")));
		else vehicle.setSeatsSize(vehicle.getModelType());
		// Vehicles with tracks or without wheels
		String lower = vehicle.getName().toLowerCase(Locale.ROOT);
		vehicle.setTurnInPlace(c.getBoolean("turnInPlace", vehicle instanceof AbstractDrill || lower.contains("tank")
				|| lower.contains("tractor") || lower.contains("excavator") || lower.contains("speeder") || lower.contains("bumpercar")));
		if (c.contains("baseAcceleration"))
			vehicle.setAccerlationSpeed(c.getDouble("baseAcceleration"));
		if (c.contains("maxAcceleration"))
			vehicle.setMaxSpeed(c.getDouble("maxAcceleration"));
		if (c.contains("maxReverseAcceleration"))
			vehicle.setMaxBackupSpeed(c.getDouble("maxReverseAcceleration"));
		if (c.contains("displayname"))
			vehicle.setDisplayname(c.getString("displayname"));
		if (c.contains("RequiresFuel"))
			vehicle.setEnableFuel(c.getBoolean("RequiresFuel"));
		if (c.contains("passagers")) {
			@SuppressWarnings("unchecked")
			List<Vector> list = (List<Vector>) c.getList("passagers", new ArrayList<>());

			// Keep the config order so seat indexes match the order of the passagers list
			HashMap<Vector,Integer> sizes = new LinkedHashMap<>();
			for(Vector v3 : list){
				// Legacy format: the whole part of y (0-2) is the old seat size and does not move the seat,
				// the rest is the vertical offset (e.g. 1 -> 0, 1.5 -> +0.5, 3 -> +1, -0.5 -> -0.5)
				int size = (int) Math.max(0, Math.min(2, Math.floor(v3.getY())));
				double offset = v3.getY()-size;
				Vector v2 = v3.clone();
				v2.setY(offset);
				sizes.put(v2,(int)size);
			}

			vehicle.setPassagerSpots(sizes);
		}
		vehicle.setAttachments(loadAttachments(c, name));
		if (c.contains("driverseat.Offset")) {
			Vector driverSeat = c.getVector("driverseat.Offset");
			// With separateModelAndDriver the model follows the driver seat, and the seat cannot go below the
			// ground, so a negative Y would lift the whole vehicle off the ground.
			if (driverSeat != null && driverSeat.getY() < 0) {
				if (Main.separateModelAndDriver) {
					QualityArmoryVehicles.getPlugin().getLogger().warning("Vehicle \"" + name + "\" has a negative driverseat.Offset Y ("
							+ driverSeat.getY() + "). This is not supported with separateModelAndDriver and would make the vehicle float: using 0 instead.");
				}
				driverSeat = driverSeat.clone().setY(0);
			}
			vehicle.setDriverSeat(driverSeat);
		}
		if (c.contains("stopProjectileDamage"))
			vehicle.setStopsProjectileDamage(c.getBoolean("stopProjectileDamage"));
		if (c.contains("stopMeleeDamage"))
			vehicle.setStopsMeleeDamage(c.getBoolean("stopMeleeDamage"));
		if (c.contains("center"))
			vehicle.setCenter(c.getVector("center"));
		if (c.contains("front_vector_offset"))
			vehicle.setFrontOffset(c.getDouble("front_vector_offset"));
		if (c.contains("back_vector_offset"))
			vehicle.setBackOffset(c.getDouble("back_vector_offset"));
		vehicle.setHitbox(loadHitbox(c, name));
		vehicle.setPlates(loadPlates(c, name));
		if (c.contains("rotationMultiplier"))
			vehicle.setRotationMultiplier(c.getDouble("rotationMultiplier"));
		if (c.contains("model.Animations")) {
			c.getStringList("model.Animations").forEach(animation -> {
				String[] split = animation.split(":");
				if (split.length >= 2) {
					Animation.AnimationType type = Animation.AnimationType.getType(split[0]);
					if (type != null) {
						vehicle.getAnimations().add(new Animation(type, split[1], split.length > 2 ? split[2] : null));
					} else {
						QualityArmoryVehicles.getPlugin().getLogger().warning("Invalid animation: " + split[0] + " for vehicle: " + vehicle.getName());
					}
				}
			});
		}
		if (vehicle instanceof AbstractCarriage) {
			((AbstractCarriage) vehicle).loadHitchSettings(c);
		}
		vehicle.loadSettings(c);
		registerControls(vehicle, c);
		registerInput(vehicle, FInput.ClickType.RIGHT, c);
		registerInput(vehicle, FInput.ClickType.F, c);
		registerInput(vehicle, FInput.ClickType.LEFT, c);

		Main.vehicleTypes.add(vehicle);
		try {
			me.zombie_striker.qg.api.QualityArmory.registerNewUsedExpansionItem(vehicle.getMaterial(),
					vehicle.getItemData());
		} catch (Error | Exception e) {
			QAMini.registeredItems.add(MaterialStorage.getMS(vehicle.getMaterial(), vehicle.getItemData(), 0));
		}
		return true;
	}

	/**
	 * Reads the {@code attachments} section, or converts the legacy {@code complexadditions} section when it is missing.
	 */
	private static @NotNull List<Attachment> loadAttachments(@NotNull ConfigurationSection c, String vehicleName) {
		List<Attachment> attachments = new ArrayList<>();

		convertLegacyAttachments(c, vehicleName);
		ConfigurationSection section = c.getConfigurationSection("attachments");
		if (section != null) {
			for (String key : section.getKeys(false)) {
				ConfigurationSection c2 = section.getConfigurationSection(key);
				if (c2 == null) continue;

				String type = c2.getString("type", "");
				if (AttachmentRegistry.get(type) == null) {
					// Registered later by another plugin, see AttachmentRegistry#register
					attachments.add(new PendingAttachment(type, c2));
					continue;
				}

				try {
					Attachment attachment = loadAttachment(c2);
					attachments.add(attachment);
					registerItem(attachment.getMaterial(), attachment.getId());
				} catch (Exception e) {
					QualityArmoryVehicles.getPlugin().getLogger().warning("Invalid attachment \"" + key + "\" for vehicle \"" + vehicleName + "\": " + e.getMessage());
				}
			}
		}
		return attachments;
	}

	/**
	 * Writes the {@code attachments} section from the legacy {@code complexadditions} section, if it is missing. The file is not changed.
	 */
	public static void convertLegacyAttachments(@NotNull ConfigurationSection c, String vehicleName) {
		ConfigurationSection legacy = c.getConfigurationSection("complexadditions");
		if (legacy == null || c.isConfigurationSection("attachments")) return;
		for (String key : legacy.getKeys(false)) {
			String legacyName = legacy.getString(key + ".name", "");
			if (legacyName.equalsIgnoreCase("t50tankcannon")) {
				ConfigurationSection cannon = c.createSection("attachments." + key);
				VehicleYML.t50Cannon().forEach(cannon::set);
				cannon.set("position", legacy.getVector(key + ".offset", new Vector()));
			} else {
				QualityArmoryVehicles.getPlugin().getLogger().warning("Unknown complex addition \"" + legacyName + "\" for vehicle \""
						+ vehicleName + "\": use the attachments section instead.");
			}
		}
	}

	/**
	 * Creates an attachment from its section with the registered {@link AttachmentRegistry} type.
	 *
	 * @throws IllegalArgumentException if an option is not valid or the type is not registered
	 */
	public static @NotNull Attachment loadAttachment(@NotNull ConfigurationSection c) {
		String typeName = c.getString("type");
		AttachmentFactory factory = AttachmentRegistry.get(typeName);
		if (factory == null)
			throw new IllegalArgumentException("unknown type " + typeName);

		String name = c.getString("name", c.getName());
		int id = c.getInt("id");
		Material material = null;
		if (c.contains("material")) {
			material = Material.matchMaterial(c.getString("material", ""));
			if (material == null)
				throw new IllegalArgumentException("unknown material " + c.getString("material"));
		}
		Vector position = c.getVector("position", new Vector());

		Attachment attachment = factory.create(name, id, material, position, c);

		String seat = c.getString("seat");
		if (seat == null) return attachment;
		if (seat.equalsIgnoreCase("none")) {
			attachment.setSeat(Attachment.NO_SEAT);
		} else if (seat.equalsIgnoreCase("driver")) {
			attachment.setSeat(Attachment.DRIVER_SEAT);
		} else {
			try {
				attachment.setSeat(Integer.parseInt(seat));
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("invalid seat " + seat + " (use driver, none or the passenger seat index)");
			}
		}
		return attachment;
	}

	/**
	 * Registers the model item so QualityArmory does not use it
	 */
	public static void registerItem(@Nullable Material material, int id) {
		if (material == null) return;
		try {
			me.zombie_striker.qg.api.QualityArmory.registerNewUsedExpansionItem(material, id);
		} catch (Error | Exception e) {
			QAMini.registeredItems.add(MaterialStorage.getMS(material, id, 0));
		}
	}

	/**
	 * The keys of the file can be changed with any action or input.
	 */
	private static void registerControls(AbstractVehicle vehicle, @NotNull ConfigurationSection config) {
		ConfigurationSection keys = config.getConfigurationSection("InputManager.keys");
		if (keys == null) return;
		for (String key : keys.getKeys(false)) {
			VehicleInput input = VehicleInput.getByName(key);
			String action = keys.getString(key, "none");
			// Other plugins can add their inputs later
			if (input == null || !Controls.isValid(action))
				QualityArmoryVehicles.getPlugin().getLogger().warning("Unknown key \"" + key + ": " + action + "\" for vehicle \"" + vehicle.getName() + "\"");
			if (input != null) vehicle.getControls().put(input, action);
		}
	}

	private static void registerInput(AbstractVehicle vehicle, FInput.@NotNull ClickType type, @NotNull ConfigurationSection config) {
		if (!config.contains("InputManager.keys."+type.getId())) return;

		String input = config.getString("InputManager.keys."+type.getId(), "none");

		if (VehicleAction.getByName(input) == null) {
			vehicle.getInputs().put(type.toString(), FInputManager.getHandler(input));
		}
	}
}
