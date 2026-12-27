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
