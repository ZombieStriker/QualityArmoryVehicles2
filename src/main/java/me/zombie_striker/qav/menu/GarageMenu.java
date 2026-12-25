package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.*;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.perms.PermissionHandler;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.upgrades.VehiclePaint;
import me.zombie_striker.qav.util.VehicleItemData;
import me.zombie_striker.qav.util.VehicleUtils;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

public class GarageMenu extends Menu {
    private final Player target;

    public GarageMenu(@NotNull Player player, @NotNull Player target) {
        super(6, player.getUniqueId() == target.getUniqueId() ? MessagesConfig.MENU_GARAGE_TITLE : String.format(MessagesConfig.MENU_OTHER_GARAGE_TITLE, target.getName()), player, Glyphs.Background.LIST);
        this.target = target;
    }

    @Override
    public void setupItems() {
        this.setPageButtons();

        final List<UnlockedVehicle> list = QualityArmoryVehicles.unlockedVehicles(target);
        for (UnlockedVehicle uv : list) {
            AbstractVehicle type = uv.getVehicleType();
            // The type may have been removed from the server
            if (type == null || !uv.isInGarage()) continue;

            this.addItem(new GuiItem(VehicleItemData.write(ItemFact.getItem(type), uv), (e) -> takeOut(uv, type)));
        }

        if (!Main.enableGarageCallback) return;
        for (VehicleEntity ve : QualityArmoryVehicles.getOwnedVehicles(target.getUniqueId())) {
            ItemStack item = ItemFact.getItem(ve.getType());
            ItemMeta meta = item.getItemMeta();
            meta.setLore(Collections.singletonList(MessagesConfig.ICONLORE_GARAGE_CALLBACK));
            item.setItemMeta(meta);
            VehiclePaint.apply(item, ve.getType(), ve.getProperties());
            this.addItem(new GuiItem(item, (e) -> {
                this.close(player);
                if (!ve.isInvalid()) VehicleUtils.callback(ve, target, "Garage callback");
            }));
        }
    }

    private void takeOut(@NotNull UnlockedVehicle vehicle, @NotNull AbstractVehicle type) {
        if (!Main.enableGarage) return;

        if (Main.requirePermissionToDrive && !PermissionHandler.canDrive(player, type)) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NO_PERM_DRIVE);
            return;
        }

        if (Main.enableVehicleLimiter && QualityArmoryVehicles.getOwnedVehicles(target.getUniqueId()).size() >= PermissionHandler.getMaxOwnVehicles(target)) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_TOO_MANY_VEHICLES);
            this.close(player);
            return;
        }

        // Clicked twice, or taken from another menu
        if (!QualityArmoryVehicles.unlockedVehicles(target).contains(vehicle)) return;

        VehicleEntity ve = QualityArmoryVehicles.spawnVehicle(vehicle, player);
        if (ve == null) return;

        QualityArmoryVehicles.removeUnlockedVehicle(target, vehicle);
        if (Main.garageFuel)
            ve.setFuel(ve.getFuelCapacity());
        this.close(player);
        ve.getDriverSeat().setPassenger(player);
    }
}
