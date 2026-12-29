package me.zombie_striker.qav.hooks;

import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.hooks.implementation.TownyHook;
import me.zombie_striker.qav.hooks.implementation.WorldGuardHook;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Location;
import org.bukkit.Material;

import java.util.HashSet;
import java.util.Set;

public class ProtectionHandler {
    private final static Set<ProtectionHook> compatibilities = new HashSet<>();

    public static void init() {
        hook("WorldGuard", WorldGuardHook::new);
        hook("Towny", TownyHook::new);
    }

    public static boolean canMove(Player player, Location target) {
        return compatibilities.stream().allMatch(compatibility -> compatibility.canMove(player, target));
    }

    public static boolean canPlace(Player player, Location target) {
        return compatibilities.stream().allMatch(compatibility -> compatibility.canPlace(player, target));
    }

    public static boolean canRemove(Player player, Location target) {
        return compatibilities.stream().allMatch(compatibility -> compatibility.canRemove(player, target));
    }

    /**
     * Places a block as if the player did it, so every protection plugin can decide and the logging plugins know about it.
     *
     * @param item what the player is placing
     * @return false if it isn't allowed, the block is not changed
     */
    public static boolean place(Player player, Block block, Material type, ItemStack item) {
        if (!canPlace(player, block.getLocation())) return false;

        BlockState replaced = block.getState();
        block.setType(type);
        BlockPlaceEvent event = new BlockPlaceEvent(block, replaced, block.getRelative(BlockFace.DOWN), item, player, true, EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(event);
        if (!event.isCancelled() && event.canBuild()) return true;

        replaced.update(true, false);
        return false;
    }

    public static void hook(String plugin, CompatibilityConstructor constructor) {
        if (Bukkit.getPluginManager().getPlugin(plugin) != null && (boolean) Main.a("hooks." + plugin, true)) {
            compatibilities.add(constructor.create());
        }
    }

    @FunctionalInterface
    private interface CompatibilityConstructor {
        ProtectionHook create();
    }
}
