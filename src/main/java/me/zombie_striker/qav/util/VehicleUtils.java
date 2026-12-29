package me.zombie_striker.qav.util;

import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.UnlockedVehicle;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import static com.cryptomorin.xseries.XItemStack.giveOrDrop;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VehicleUtils {
    private static final Set<UUID> OVERRIDE_WHITELIST = ConcurrentHashMap.newKeySet();

    public static void callback(VehicleEntity ve, Player player) {
        callback(ve,player,"Callback");
    }

    public static void callback(VehicleEntity ve, Player player, String message) {
        if (ve.isInvalid()) return;
        closeViewers(ve.getTrunk());
        closeViewers(ve.getFuels());

        // In the garage the vehicle keeps its items, even if the owner is not online
        UUID garage = !Main.enableGarage ? null : player != null ? player.getUniqueId() : ve.getOwner();
        if (garage != null && (Main.garageKeepTrunk || player == null)) {
            UnlockedVehicle stored = ve.toUnlockedVehicle(true);
            ve.getFuels().clear();
            ve.getTrunk().clear();
            ve.deconstruct(player, message);
            QualityArmoryVehicles.addUnlockedVehicle(Bukkit.getOfflinePlayer(garage), stored);
            return;
        }

        UnlockedVehicle stored = ve.toUnlockedVehicle(false);
        List<ItemStack> items = new ArrayList<>();
        if (player != null) {
            for (ItemStack item : ve.getTrunk()) {
                if (item != null)
                    items.add(item);
            }

            for (ItemStack item : ve.getFuels().getContents()) {
                if (item != null)
                    items.add(item);
            }
        }

        ve.getFuels().clear();
        ve.getTrunk().clear();

        // On Folia this is executed by the region owning the vehicle
        ve.deconstruct(player, message);
        if (player != null) {
            // On Folia the player may be in a different region than the vehicle
            SchedulerUtil.runAtEntity(player, () -> giveBack(stored, player, items));
        }
    }

    /**
     * Nobody can take items from a vehicle that is no longer there
     */
    private static void closeViewers(Inventory inventory) {
        for (HumanEntity viewer : new ArrayList<>(inventory.getViewers())) {
            viewer.closeInventory();
        }
    }

    private static void giveBack(UnlockedVehicle stored, Player player, List<ItemStack> items) {
        for (ItemStack item : items) {
            giveOrDrop(player, item);
        }

        if (Main.enableGarage)
            QualityArmoryVehicles.addUnlockedVehicle(player, stored);
        else
            giveOrDrop(player, VehicleItemData.write(ItemFact.getItem(stored.getVehicleType()), stored));
    }

    public static boolean isOverrideWhitelisted(UUID uuid) {
        return OVERRIDE_WHITELIST.contains(uuid);
    }

    public static void setOverrideWhitelisted(UUID uuid, boolean whitelisted) {
        if (whitelisted) {
            OVERRIDE_WHITELIST.add(uuid);
        } else {
            OVERRIDE_WHITELIST.remove(uuid);
        }
    }

    public static void toggleOverrideWhitelisted(UUID uuid) {
        setOverrideWhitelisted(uuid, !isOverrideWhitelisted(uuid));
    }

}
