package me.zombie_striker.qav.vehicles;

import com.cryptomorin.xseries.particles.XParticle;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.hooks.ProtectionHandler;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.util.EffectUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.GameMode;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Bores a tunnel in front of the vehicle while a player drives it forward. Harder blocks take longer to break.
 * The driver looks up or down to drill a ramp.
 */
public class AbstractDrill extends AbstractCar {
    private static final List<String> UNBREAKABLE = Arrays.asList("BEDROCK", "BARRIER", "COMMAND", "ENDER_PORTAL",
            "ENDER_PORTAL_FRAME", "PORTAL", "END_GATEWAY", "STRUCTURE_BLOCK");
    private static final Map<UUID, Work> WORK = new ConcurrentHashMap<>();
    /** How long the drill keeps working after the driver releases the key: the input comes with every tick */
    private static final long INPUT_HOLD = 200;

    private ItemStack tool = new ItemStack(Material.DIAMOND_PICKAXE);
    private double power = 1.2;
    private double front = 2;
    private double length = 1.5;
    private double radius = 1.5;
    private int height = 3;
    private int fuelPerBlock = 2;

    public AbstractDrill(String name, int id) {
        super(name, id);
    }

    @Override
    protected boolean hasGearbox() {
        return false;
    }

    @Override
    public void loadSettings(@NotNull ConfigurationSection c) {
        power = Math.max(0.01, c.getDouble("drill.power", power));
        front = c.getDouble("drill.front", front);
        length = Math.max(0, c.getDouble("drill.length", length));
        radius = Math.max(0.5, c.getDouble("drill.radius", radius));
        height = Math.max(1, c.getInt("drill.height", (int) Math.round(radius * 2)));
        fuelPerBlock = Math.max(0, c.getInt("drill.fuelPerBlock", fuelPerBlock));
        Material material = Material.matchMaterial(c.getString("drill.tool", "DIAMOND_PICKAXE"));
        if (material != null) tool = new ItemStack(material);
    }

    /**
     * @return true while the driver is pushing the drill forward
     */
    public static boolean isDrilling(@NotNull VehicleEntity ve) {
        Work work = WORK.get(ve.getVehicleUUID());
        return work != null && System.currentTimeMillis() - work.lastInput < INPUT_HOLD;
    }

    /**
     * @return true if the drill broke or damaged a block in the last ticks
     */
    public static boolean isMining(@NotNull VehicleEntity ve) {
        Work work = WORK.get(ve.getVehicleUUID());
        return work != null && work.target != null;
    }

    /**
     * The hull goes where the bit has already been
     */
    @Override
    protected boolean hasHull() {
        return false;
    }

    @Override
    public void onRemove(@NotNull VehicleEntity ve) {
        Work work = WORK.remove(ve.getVehicleUUID());
        if (work != null) work.stop();
    }

    @Override
    public void handleSpeedIncrease(VehicleEntity ve, Player player) {
        super.handleSpeedIncrease(ve, player);
        if (hasFuel(ve))
            WORK.computeIfAbsent(ve.getVehicleUUID(), key -> new Work()).lastInput = System.currentTimeMillis();
    }

    @Override
    public void tick(VehicleEntity ve) {
        // Runs before the vehicle moves: it can't go through the blocks that are still there
        mine(ve);
        super.tick(ve);
    }

    private void mine(@NotNull VehicleEntity ve) {
        Work work = WORK.get(ve.getVehicleUUID());
        if (work == null) return;

        // The drill only works while a player is driving it, with the permissions of that player
        Entity passenger = ve.getDriver();
        if (!(passenger instanceof Player) || !isDrilling(ve) || !hasFuel(ve)) {
            work.stop();
            return;
        }

        Player driver = (Player) passenger;
        if (++work.ticks % 60 == 0) work.skipped.clear();
        work.power = Math.min(power, work.power + power / 15);

        double budget = work.power;
        while (budget > 0) {
            Block target = findTarget(ve, driver, work);
            if (target == null) {
                work.stop();
                work.power = Math.max(work.power, power / 2);
                return;
            }

            if (!target.equals(work.target)) work.start(target, driver);

            // Vanilla ores and stones are between 1.5 and 3, dirt is 0.5
            double needed = Math.max(0.15, getHardness(target.getType()));
            work.progress += budget;
            budget = work.progress - needed;

            if (budget < 0) {
                work.showProgress(work.progress / needed);
                break;
            }

            Material type = target.getType();
            work.stop();
            if (!breakBlock(ve, driver, target)) {
                work.skipped.add(target);
            } else {
                Location center = target.getLocation().add(0.5, 0.5, 0.5);
                EffectUtil.blockParticles(center, type, 14, 0.35);
                if (work.ticks % 2 == 0) EffectUtil.particle(center, XParticle.CAMPFIRE_COSY_SMOKE, 1, 0.4, 0.01);
                consumeFuel(ve, driver);
                if (!hasFuel(ve)) return;
            }
        }

        if (work.target != null) {
            // Do not run into the blocks that are being drilled
            ve.setSpeed(Math.min(ve.getSpeed(), 0.02));
            Location center = work.target.getLocation().add(0.5, 0.5, 0.5);
            EffectUtil.blockParticles(center.clone().subtract(ve.getDirection().clone().multiply(0.6)), work.target.getType(), 4, 0.3);
            if (work.ticks % 4 == 0) {
                EffectUtil.sound(center, "minecraft:block.grindstone.use", 0.5, 0.55);
                EffectUtil.sound(center, "minecraft:block.stone.hit", 0.8, 0.6);
            }
        }
    }

    /**
     * @return the next block touched by the cone of the bit, the closest one to the vehicle first
     */
    private @Nullable Block findTarget(@NotNull VehicleEntity ve, @NotNull Player driver, @NotNull Work work) {
        Location origin = ve.getDriverSeat().getLocation();
        Vector forward = ve.getDirection().clone().setY(0).normalize();
        double reach = front + length;

        float pitch = driver.getLocation().getPitch();
        int tilt = pitch > 45 ? -1 : pitch < -30 ? 1 : 0;
        int floor = (int) Math.floor(origin.getY() + 0.3) + tilt;

        Block best = null;
        double bestDistance = Double.MAX_VALUE;
        int size = (int) Math.ceil(reach + radius);
        Block base = origin.getBlock();
        for (int x = -size; x <= size; x++) {
            for (int z = -size; z <= size; z++) {
                double dx = base.getX() + x + 0.5 - origin.getX();
                double dz = base.getZ() + z + 0.5 - origin.getZ();
                double distance = dx * forward.getX() + dz * forward.getZ();
                if (distance < 0 || distance > reach + 0.5) continue;

                // Full size up to the hull, then it gets smaller like the bit
                double cone = distance <= front + 1 ? radius : radius * (1 - (distance - front - 1) / Math.max(0.5, length));
                double side = Math.abs(dx * -forward.getZ() + dz * forward.getX());
                if (side > Math.max(0.5, cone) + 0.05) continue;

                for (int row = 0; row < height; row++) {
                    // The rows above the bit are cut by the hull, to leave space for the cab
                    double offset = Math.abs(row + 0.5 - radius);
                    if (distance > front + 1 && offset > Math.max(0.5, cone)) continue;

                    double score = distance * 4 + side + offset;
                    if (score >= bestDistance) continue;

                    Block block = base.getWorld().getBlockAt(base.getX() + x, floor + row, base.getZ() + z);
                    if (work.skipped.contains(block) || !canDrill(block)) continue;
                    best = block;
                    bestDistance = score;
                }
            }
        }
        return best;
    }

    /**
     * @return false if the block can't be mined, or would lose its contents
     */
    private boolean canDrill(@NotNull Block block) {
        Material type = block.getType();
        if (type == Material.AIR || block.isEmpty() || block.isLiquid()) return false;
        if (Main.drillBlacklist.contains(type.name())) return false;

        double hardness = getHardness(type);
        return hardness >= 0 && hardness <= Main.drillMaxHardness && !(block.getState() instanceof InventoryHolder);
    }

    private static double getHardness(@NotNull Material type) {
        try {
            return type.getHardness();
        } catch (Error ignored) { // Before 1.13
            return UNBREAKABLE.contains(type.name()) ? -1 : type.isSolid() ? 1.5 : 0;
        }
    }

    private boolean breakBlock(@NotNull VehicleEntity ve, @NotNull Player driver, @NotNull Block block) {
        if (!ProtectionHandler.canRemove(driver, block.getLocation())) return false;

        // Lets every protection plugin decide, and the logging plugins know about the block
        BlockBreakEvent event = new BlockBreakEvent(block, driver);
        event.setExpToDrop(0);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        boolean drops = driver.getGameMode() != GameMode.CREATIVE;
        try {
            drops &= event.isDropItems();
        } catch (Error ignored) { // Before 1.12
        }

        if (drops) {
            Location location = ve.getDriverSeat().getLocation();
            for (ItemStack item : block.getDrops(tool)) {
                QualityArmoryVehicles.giveOrDrop(ve.getTrunk(), location, item);
            }
        }
        EffectUtil.sound(block.getLocation(), "minecraft:block.deepslate.break", 0.9, 0.7);
        block.setType(Material.AIR);
        BlockCollisionUtil.invalidate(block.getLocation());
        return true;
    }

    private void consumeFuel(@NotNull VehicleEntity ve, @NotNull Player driver) {
        if (!enableFuel() || (Main.bypassCoalInCreative && driver.getGameMode() == GameMode.CREATIVE)) return;
        ve.setFuel(Math.max(0, ve.getFuel() - fuelPerBlock));
    }

    /**
     * What a drill is doing
     */
    private static final class Work {
        private volatile long lastInput;
        private int ticks;
        private double power;
        private double progress;
        private @Nullable Block target;
        /** The blocks that could not be broken, e.g. protected. Checked again after a while. */
        private final Set<Block> skipped = new HashSet<>();
        private @Nullable Player viewer;

        private void start(@NotNull Block block, @NotNull Player player) {
            stop();
            target = block;
            viewer = player;
        }

        private void showProgress(double value) {
            if (viewer == null || target == null) return;
            try {
                viewer.sendBlockDamage(target.getLocation(), (float) Math.max(0, Math.min(1, value)));
            } catch (Exception | Error ignored) { // Before 1.17
            }
        }

        private void stop() {
            showProgress(0);
            target = null;
            viewer = null;
            progress = 0;
        }
    }
}
