package me.zombie_striker.qav.config;

import me.zombie_striker.qav.finput.FInputManager;
import me.zombie_striker.qav.ModelSize;
import me.zombie_striker.qav.VehicleTypes;
import org.bukkit.Material;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The default vehicles that need more options than the ones in the item managers.
 */
public final class DefaultVehicles {

	private DefaultVehicles() {
	}

	public static void register() {
		registerTractor();
		registerSubmarine();
		registerHovercraft();
		VehicleYML.registerVehicle(VehicleTypes.DRILL, "drill", 41).setDisplayname("Tunnel Drill").setMaterial(Material.RABBIT_HIDE)
				.setCenter(new Vector(0, 0, 0)).setFrontVectorOffset(2.5).setBackVectorOffset(3.7)
				.setPassagerLocations()
				.setModelSize(ModelSize.ADULT_ARMORSTAND_HEAD)
				.setStopMeleeDamage(true).setStaticTurning(false).setRequireFuel(true).setTrunkSize(54)
				.setWidth(1.6).setHeight(4.2).setMaxHealth(600).setCost(25000)
				.setMaxForwardSpeed(0.28).setMaxBackupSpeed(0.2).setTurnSpeed(Math.PI / 100)
				.setKeyInputManagerLMB(FInputManager.CAR_HONK)
				.set("hitbox", Collections.singletonList(box(6.2, 3.2, 4, -0.6)))
				.set("drill.power", 1.2).set("drill.radius", 1.5).set("drill.height", 4).set("drill.front", 2.5).set("drill.length", 3.0)
				.set("drill.fuelPerBlock", 2).set("drill.tool", "DIAMOND_PICKAXE")
				.setAttachment("bit", drillBit())
				.setLore("&7Hold [W] to bore a tunnel", "&7Look up or down to dig a ramp", "&7The blocks go to the trunk")
				.save();
	}

	private static void registerTractor() {
		VehicleYML.registerVehicle(VehicleTypes.TRACTOR, "tractor", 43).setDisplayname("Tractor").setMaterial(Material.RABBIT_HIDE)
				.setCenter(new Vector(0, 0, 0)).setFrontVectorOffset(3.6).setBackVectorOffset(1.6)
				.setPassagerLocations()
				.setModelSize(ModelSize.ADULT_ARMORSTAND_HEAD)
				.setStopMeleeDamage(true).setStaticTurning(false).setRequireFuel(true).setTrunkSize(54)
				.setWidth(1.4).setHeight(4).setMaxHealth(250).setCost(12000)
				.setMaxForwardSpeed(0.4).setMaxBackupSpeed(0.2).setTurnSpeed(Math.PI / 80)
				.setKeyInputManagerLMB(FInputManager.CAR_HONK)
				.set("InputManager.keys.F", FInputManager.TRACTOR_TOOL)
				.set("hitbox", Collections.singletonList(box(5, 2.8, 4, 1)))
				.set("tractor.width", 5).set("tractor.reach", 2.5).set("tractor.requireSeeds", true)
				.setAttachment("rear_right", wheel(44, -0.16, 1.09, 1.0, 0))
				.setAttachment("rear_left", wheel(44, -0.16, -1.09, 1.0, 0))
				.setAttachment("front_right", wheel(45, 2.66, 0.86, 0.594, 30))
				.setAttachment("front_left", wheel(45, 2.66, -0.86, 0.594, 30))
				.setAttachment("implement", part("implement", "Implement", 46, new Vector(-2.35, 0, 0)))
				.setLore("&7Press [F] to plow, farm or lift the implement", "&7It plants the seeds in the trunk", "&7and harvests the ripe crops")
				.save();
	}

	private static void registerSubmarine() {
		VehicleYML.registerVehicle(VehicleTypes.SUBMARINE, "submarine", 49).setDisplayname("Submarine").setMaterial(Material.RABBIT_HIDE)
				.setCenter(new Vector(0, 0, 0)).setFrontVectorOffset(3.4).setBackVectorOffset(3.2)
				.setPassagerLocations()
				.setModelSize(ModelSize.ADULT_ARMORSTAND_HEAD)
				.setStopMeleeDamage(true).setStaticTurning(false).setRequireFuel(true).setTrunkSize(54)
				.setWidth(1.4).setHeight(3.8).setMaxHealth(400).setCost(20000)
				.setMaxForwardSpeed(0.45).setMaxBackupSpeed(0.2).setTurnSpeed(Math.PI / 90)
				.setKeyInputManagerLMB(FInputManager.TORPEDO)
				.set("InputManager.keys.F", FInputManager.CAR_HONK)
				.set("hitbox", Collections.singletonList(box(6.4, 2.8, 3.8, 0)))
				.set("submarine.waterline", 1.5).set("submarine.verticalSpeed", 0.2).set("submarine.oxygen", 180).set("submarine.lights", true)
				.setAttachment("propeller", rotor(-3.4, 1.34, 0))
				.setLore("&7It dives where you look, [Space] uses the ballast tanks", "&7[Left Click] launches a torpedo with the TNT in the trunk")
				.save();
	}

	private static void registerHovercraft() {
		VehicleYML.registerVehicle(VehicleTypes.HOVERCRAFT, "hovercraft", 51).setDisplayname("Hovercraft").setMaterial(Material.RABBIT_HIDE)
				.setCenter(new Vector(0, 0, 0)).setFrontVectorOffset(3.6).setBackVectorOffset(2.8)
				.setPassagerLocations(new Vector(-0.9, 0, 0.9), new Vector(-0.9, 0, -0.9))
				.setModelSize(ModelSize.ADULT_ARMORSTAND_HEAD)
				.setStopMeleeDamage(true).setStaticTurning(false).setRequireFuel(true).setTrunkSize(27)
				.setWidth(1.6).setHeight(2.8).setMaxHealth(200).setCost(15000)
				.setMaxForwardSpeed(0.8).setMaxBackupSpeed(0.25).setTurnSpeed(Math.PI / 55)
				.setKeyInputManagerLMB(FInputManager.CAR_HONK)
				.set("hitbox", Collections.singletonList(box(6.2, 3.4, 2.6, 0.2)))
				.set("hovercraft.height", 0.2).set("hovercraft.grip", 0.055)
				.setAttachment("fan_right", rotor(-2.06, 2.25, 0.875))
				.setAttachment("fan_left", rotor(-2.06, 2.25, -0.875))
				.setLore("&7It glides over the ground and the water", "&7Press [Space] to brake")
				.save();
	}

	/**
	 * A propeller centered on the neck of an adult armor stand.
	 */
	private static Map<String, Object> rotor(double x, double y, double z) {
		return part("rotor", "Propeller", 52, new Vector(x, y - 1.4385, z));
	}

	/**
	 * A wheel centered on the head of an adult armor stand.
	 */
	private static Map<String, Object> wheel(int id, double x, double z, double radius, double steerAngle) {
		Map<String, Object> values = part("wheel", "Wheel", id, new Vector(x, radius - 1.6885, z));
		values.put("radius", radius);
		if (steerAngle != 0) values.put("steerAngle", steerAngle);
		return values;
	}

	private static Map<String, Object> part(String type, String name, int id, Vector position) {
		Map<String, Object> values = new LinkedHashMap<>();
		values.put("type", type);
		values.put("name", name);
		values.put("material", Material.RABBIT_HIDE.name());
		values.put("id", id);
		values.put("position", position);
		return values;
	}

	private static Map<String, Object> drillBit() {
		Map<String, Object> values = new LinkedHashMap<>();
		values.put("type", "drill");
		values.put("name", "Drill Bit");
		values.put("material", Material.RABBIT_HIDE.name());
		values.put("id", 42);
		values.put("position", new Vector(4.55, 0.07, 0));
		return values;
	}

	private static Map<String, Object> box(double length, double width, double height, double x) {
		Map<String, Object> values = new LinkedHashMap<>();
		values.put("length", length);
		values.put("width", width);
		values.put("height", height);
		values.put("x", x);
		return values;
	}
}
