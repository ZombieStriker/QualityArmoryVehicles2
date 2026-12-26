package me.zombie_striker.qav.vehicles;

import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.hooks.ProtectionHandler;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AbstractDrill extends AbstractCar {
    private static final List<String> UNBREAKABLE = Arrays.asList("BEDROCK", "BARRIER", "COMMAND", "ENDER_PORTAL",
            "ENDER_PORTAL_FRAME", "PORTAL", "END_GATEWAY", "STRUCTURE_BLOCK");
    private final ItemStack pickaxe = new ItemStack(Material.DIAMOND_PICKAXE);

    public AbstractDrill(String name, int id) {
        super(name, id);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(VehicleEntity vehicleEntity) {
        super.tick(vehicleEntity);

        if (vehicleEntity.isInvalid() || vehicleEntity.getModelEntities().isEmpty()) return;

        // The drill only works while a player is driving it, with the permissions of that player
        Entity driver = vehicleEntity.getDriverSeat().getPassenger();
        if (!(driver instanceof Player)) return;

        Location location = vehicleEntity.getCenter().clone().add(0, 2, 0).add(vehicleEntity.getDirection());
        for (Block block : near(location.getBlock())) {
            if (!canDrill(block)) continue;
            if (!hasFuel(vehicleEntity)) return;
            if (!breakBlock(vehicleEntity, (Player) driver, block, location)) continue;
            handleFuel(vehicleEntity, (Player) driver);
        }
    }

    /**
     * @return false if the block can't be mined, or would lose its contents
     */
    private boolean canDrill(@NotNull Block block) {
        Material type = block.getType();
        if (type == Material.AIR || !type.isBlock() || block.isLiquid() || block.isEmpty()) return false;
        if (Main.drillBlacklist.contains(type.name())) return false;

        float hardness;
        try {
            hardness = type.getHardness();
        } catch (Error ignored) { // Before 1.13
            hardness = UNBREAKABLE.contains(type.name()) ? -1 : 0;
        }
        return hardness >= 0 && hardness <= Main.drillMaxHardness && !(block.getState() instanceof InventoryHolder);
    }

    private boolean breakBlock(@NotNull VehicleEntity ve, @NotNull Player driver, @NotNull Block block, @NotNull Location location) {
        if (!ProtectionHandler.canRemove(driver, block.getLocation())) return false;

        // Lets every protection plugin decide, and the logging plugins know about the block
        BlockBreakEvent event = new BlockBreakEvent(block, driver);
        event.setExpToDrop(0);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        boolean drops = true;
        try {
            drops = event.isDropItems();
        } catch (Error ignored) { // Before 1.12
        }

        if (drops) {
            block.getDrops(pickaxe).forEach(item -> QualityArmoryVehicles.giveOrDrop(ve.getTrunk(), location, item));
        }
        block.setType(Material.AIR);
        BlockCollisionUtil.invalidate(block.getLocation());
        return true;
    }

    private @NotNull List<Block> near(@NotNull Block center) {
        ArrayList<Block> blocks = new ArrayList<>();
        for (int x = -2; x <= 0; x++) {
            for (int y = -2; y <= 0; y++) {
                blocks.add(center.getRelative(x, y, 0));
            }
        }
        return blocks;
    }
}
