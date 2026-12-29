package me.zombie_striker.qav.vehicles;

import com.cryptomorin.xseries.particles.XParticle;
import static me.zombie_striker.qav.api.QualityArmoryVehicles.giveOrDrop;
import me.zombie_striker.qav.hooks.ProtectionHandler;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.HotbarMessager;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.GameMode;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Works the fields with the implement on its back: it plows, plants the seeds of the trunk and harvests any crop.
 */
public class AbstractTractor extends AbstractCar {
	/** Crop, seed and ground */
	private static final Map<Material, Crop> CROPS = new HashMap<>();
	private static final Map<Material, Crop> SEEDS = new HashMap<>();
	private static final Map<UUID, Mode> MODES = new ConcurrentHashMap<>();
	/** The blocks that could not be changed, e.g. protected. Checked again after a while. */
	private static final Map<UUID, Set<Block>> SKIPPED = new ConcurrentHashMap<>();
	private static final int SKIP_TICKS = 60;

	static {
		crop("WHEAT", "WHEAT_SEEDS", "FARMLAND");
		crop("CARROTS", "CARROT", "FARMLAND");
		crop("POTATOES", "POTATO", "FARMLAND");
		crop("BEETROOTS", "BEETROOT_SEEDS", "FARMLAND");
		crop("TORCHFLOWER_CROP", "TORCHFLOWER_SEEDS", "FARMLAND");
		crop("NETHER_WART", "NETHER_WART", "SOUL_SAND");
	}

	private int width = 5;
	private double reach = 2.5;
	private boolean requireSeeds = true;

	public AbstractTractor(String name, int id) {
		super(name, id);
	}

	private static void crop(String block, String seed, String ground) {
		Material blockType = Material.getMaterial(block);
		Material seedType = Material.getMaterial(seed);
		Material groundType = Material.getMaterial(ground);
		if (blockType == null || seedType == null || groundType == null) return;
		Crop crop = new Crop(blockType, seedType, groundType);
		CROPS.put(blockType, crop);
		SEEDS.put(seedType, crop);
	}

	@Override
	protected boolean hasGearbox() {
		return false;
	}

	@Override
	public void loadSettings(@NotNull ConfigurationSection c) {
		width = Math.max(1, c.getInt("tractor.width", width));
		reach = c.getDouble("tractor.reach", reach);
		requireSeeds = c.getBoolean("tractor.requireSeeds", requireSeeds);
	}

	public static @NotNull Mode getMode(@NotNull VehicleEntity ve) {
		return MODES.getOrDefault(ve.getVehicleUUID(), Mode.FARM);
	}

	/**
	 * Changes what the implement does.
	 */
	public static void nextMode(@NotNull VehicleEntity ve) {
		Mode mode = Mode.values()[(getMode(ve).ordinal() + 1) % Mode.values().length];
		MODES.put(ve.getVehicleUUID(), mode);
		EffectUtil.sound(ve.getDriverSeat(), "minecraft:block.piston." + (mode == Mode.RAISED ? "contract" : "extend"), 0.6, 0.8);
		if (ve.getDriver() instanceof Player) {
			String name = mode == Mode.FARM ? MessagesConfig.TRACTOR_FARM : mode == Mode.PLOW ? MessagesConfig.TRACTOR_PLOW : MessagesConfig.TRACTOR_RAISED;
			HotbarMessager.sendHotBarMessage((Player) ve.getDriver(), MessagesConfig.TRACTOR_MODE.replace("%mode%", name));
		}
	}

	@Override
	public void onRemove(@NotNull VehicleEntity ve) {
		MODES.remove(ve.getVehicleUUID());
		SKIPPED.remove(ve.getVehicleUUID());
	}

	@Override
	public void tick(VehicleEntity ve) {
		super.tick(ve);
		if (ve.isInvalid() || ve.getModelEntities().isEmpty()) return;
		if (ve.getDriverSeat().getTicksLived() % SKIP_TICKS == 0) SKIPPED.remove(ve.getVehicleUUID());

		Mode mode = getMode(ve);
		Entity driver = ve.getDriver();
		if (mode == Mode.RAISED || !(driver instanceof Player) || Math.abs(ve.getSpeed()) < 0.02) return;

		Location seat = ve.getDriverSeat().getLocation();
		Vector forward = ve.getDirection().clone().setY(0).normalize();
		Vector side = new Vector(-forward.getZ(), 0, forward.getX());
		Location center = seat.clone().subtract(forward.multiply(reach));
		int worked = 0;
		for (int i = 0; i < width; i++) {
			Location point = center.clone().add(side.clone().multiply(i - (width - 1) / 2.0)).add(0, 0.3, 0);
			Block block = point.getBlock();
			if (work(ve, (Player) driver, mode, block)) worked++;
		}
		if (worked > 0) {
			EffectUtil.sound(center, "minecraft:item." + (mode == Mode.PLOW ? "hoe.till" : "crop.plant"), 0.6, 0.9);
			EffectUtil.particle(center.add(0, 0.2, 0), XParticle.CLOUD, 2, width / 4.0, 0.1, width / 4.0, 0.01);
		}
	}

	private boolean work(VehicleEntity ve, Player driver, Mode mode, Block block) {
		Set<Block> skipped = SKIPPED.get(ve.getVehicleUUID());
		if (skipped != null && skipped.contains(block)) return false;
		Block ground = block.getRelative(0, -1, 0);
		if (mode == Mode.PLOW) return plow(ve, driver, block, ground);

		Material type = block.getType();
		try {
			if (type == Material.MELON || type == Material.PUMPKIN) return harvest(ve, driver, block, null);
		} catch (Error ignored) { // Before 1.13
		}
		Crop crop = CROPS.get(type);
		if (crop != null) return isRipe(block) && harvest(ve, driver, block, crop);
		return isAir(type) && plant(ve, driver, block, ground);
	}

	private static boolean isAir(Material type) {
		return type.name().endsWith("AIR");
	}

	@SuppressWarnings("deprecation")
	private static boolean isRipe(Block block) {
		try {
			BlockData data = block.getBlockData();
			return data instanceof Ageable && ((Ageable) data).getAge() >= ((Ageable) data).getMaximumAge();
		} catch (Error e) { // Before 1.13
			return block.getData() >= 7;
		}
	}

	/**
	 * Doesn't ask again for a protected block at every tick, the other plugins may send a message every time.
	 */
	private static boolean skip(VehicleEntity ve, Block block) {
		SKIPPED.computeIfAbsent(ve.getVehicleUUID(), key -> new HashSet<>()).add(block);
		return false;
	}

	private boolean plow(VehicleEntity ve, Player driver, Block block, Block ground) {
		String name = ground.getType().name();
		if (!name.equals("DIRT") && !name.equals("GRASS_BLOCK") && !name.equals("GRASS") && !name.equals("DIRT_PATH")) return false;
		if (block.getType().isSolid() || block.isLiquid()) return false;
		Material farmland = Material.getMaterial("FARMLAND");
		if (farmland == null) farmland = Material.getMaterial("SOIL");
		if (farmland == null) return false;
		if (!ProtectionHandler.canRemove(driver, ground.getLocation()) || !ProtectionHandler.canPlace(driver, ground.getLocation())) return skip(ve, block);
		// Grass and flowers
		if (!isAir(block.getType())) {
			if (breakBlock(driver, block) == null) return skip(ve, block);
			block.setType(Material.AIR);
		}
		Material plowed = ground.getType();
		if (!ProtectionHandler.place(driver, ground, farmland, new ItemStack(Material.DIRT))) return skip(ve, block);
		EffectUtil.blockParticles(block.getLocation().add(0.5, 0.1, 0.5), plowed, 6, 0.3);
		BlockCollisionUtil.invalidate(ground.getLocation());
		return true;
	}

	/**
	 * Lets the protection and logging plugins know about the block.
	 *
	 * @return null if the block can't be broken
	 */
	private static @Nullable BlockBreakEvent breakBlock(Player driver, Block block) {
		if (!ProtectionHandler.canRemove(driver, block.getLocation())) return null;
		BlockBreakEvent event = new BlockBreakEvent(block, driver);
		event.setExpToDrop(0);
		Bukkit.getPluginManager().callEvent(event);
		return event.isCancelled() ? null : event;
	}

	/**
	 * @return false if another plugin gives its own drops
	 */
	private static boolean hasDrops(BlockBreakEvent event) {
		try {
			return event.isDropItems();
		} catch (Error ignored) { // Before 1.12
			return true;
		}
	}

	private boolean harvest(VehicleEntity ve, Player driver, Block block, @Nullable Crop crop) {
		BlockBreakEvent event = breakBlock(driver, block);
		if (event == null) return skip(ve, block);

		List<ItemStack> drops = hasDrops(event) ? new ArrayList<>(block.getDrops()) : new ArrayList<>();
		EffectUtil.blockParticles(block.getLocation().add(0.5, 0.5, 0.5), block.getType(), 8, 0.3);
		block.setType(Material.AIR);
		BlockCollisionUtil.invalidate(block.getLocation());
		// The crop is planted again with one of its own seeds
		boolean replant = crop != null && !requireSeeds;
		for (ItemStack drop : drops) {
			if (crop != null && !replant && drop.getType() == crop.seed) {
				drop.setAmount(drop.getAmount() - 1);
				replant = true;
			}
			if (drop.getAmount() > 0) giveOrDrop(ve.getTrunk(), block.getLocation().add(0.5, 0.5, 0.5), drop);
		}
		if (crop != null && (replant || take(ve.getTrunk(), crop.seed))) block.setType(crop.block);
		return true;
	}

	private boolean plant(VehicleEntity ve, Player driver, Block block, Block ground) {
		for (ItemStack item : ve.getTrunk().getContents()) {
			Crop crop = item == null ? null : SEEDS.get(item.getType());
			if (crop == null || crop.ground != ground.getType()) continue;
			if (!ProtectionHandler.place(driver, block, crop.block, new ItemStack(crop.seed))) return skip(ve, block);
			boolean free = !requireSeeds || (driver.getGameMode() == GameMode.CREATIVE && Main.bypassCoalInCreative);
			if (!free) take(ve.getTrunk(), crop.seed);
			return true;
		}
		return false;
	}

	private static boolean take(Inventory inventory, Material type) {
		int slot = inventory.first(type);
		if (slot < 0) return false;
		ItemStack item = inventory.getItem(slot);
		if (item.getAmount() > 1) {
			item.setAmount(item.getAmount() - 1);
			inventory.setItem(slot, item);
		} else {
			inventory.setItem(slot, null);
		}
		return true;
	}

	public enum Mode {
		/** Harvests and plants */
		FARM,
		PLOW,
		RAISED
	}

	private static final class Crop {
		private final Material block;
		private final Material seed;
		private final Material ground;

		private Crop(Material block, Material seed, Material ground) {
			this.block = block;
			this.seed = seed;
			this.ground = ground;
		}
	}
}
