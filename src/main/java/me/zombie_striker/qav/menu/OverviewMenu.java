package me.zombie_striker.qav.menu;

import com.cryptomorin.xseries.XMaterial;
import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.*;
import me.zombie_striker.qav.fuel.FuelItemStack;
import me.zombie_striker.qav.hitch.HitchManager;
import me.zombie_striker.qav.vehicles.AbstractCarriage;
import me.zombie_striker.qav.perms.PermissionHandler;
import me.zombie_striker.qav.ui.ChatPrompt;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.ui.VehicleStats;
import me.zombie_striker.qav.upgrades.VehiclePaint;
import me.zombie_striker.qav.util.VehicleUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OverviewMenu extends Menu {
    private static final int PREVIEW_ITEMS = 7;
    private static final int MAX_PLATE = 8;
    private final VehicleEntity ve;

    public OverviewMenu(@NotNull Player player, @NotNull VehicleEntity vehicle) {
        super(6, MessagesConfig.MENU_OVERVIEW_TITLE.replace("%cartype%", vehicle.getType().getDisplayname()), player, Glyphs.Background.OVERVIEW);
        this.ve = vehicle;
    }

    @Override
    public void setupItems() {
        this.setItem(13, new GuiItem(describeVehicle()));

        setupContents();
        setupCustomization();
        setupAccess();
    }

    /**
     * Trunk, fuel, seats and pickup
     */
    private void setupContents() {
        if (Main.enableTrunks && ve.getTrunk().getSize() > 0) {
            this.setItem(19, new GuiItem(MenuIcon.TRUNK.item(player, MessagesConfig.ICON_TRUNK, describeTrunk()), e -> {
                click();
                player.openInventory(ve.getTrunk());
            }));
        }

        if (ve.getType().enableFuel()) {
            double fuel = (double) ve.getFuel() / ve.getFuelCapacity();
            int stored = 0;
            for (ItemStack is : ve.getFuels().getContents()) {
                if (is != null) stored += FuelItemStack.getFuelForItem(is) * is.getAmount();
            }
            this.setItem(21, new GuiItem(MenuIcon.TANK.item(player, MessagesConfig.ICON_CHECK_FUEL,
                    VehicleStats.bar(fuel, ChatColor.GOLD) + " " + ChatColor.WHITE + Math.round(Math.min(1, fuel) * 100) + "%",
                    MessagesConfig.ICONLORE_TRUNK_CONTAINS + " " + (stored / 20) + "s"), e -> {
                click();
                player.openInventory(ve.getFuels());
            }));
        }

        this.setItem(23, new GuiItem(MenuIcon.SEATS.item(player, MessagesConfig.ICON_PASSAGERS), e -> {
            click();
            new PassengersMenu(player, ve).open();
        }));

        if (canPickup()) {
            boolean keepsItems = Main.enableGarage && Main.garageKeepTrunk;
            this.setItem(25, new GuiItem(MenuIcon.PICKUP.item(player, MessagesConfig.ICON_PICKUP, MessagesConfig.ICONLORE_PICKUP_OWNER,
                    keepsItems ? MessagesConfig.ICONLORE_PICKUP_GARAGE : MessagesConfig.ICONLORE_PICKUP_TRUNK), e -> pickup(keepsItems)));
        }
    }

    /**
     * Tuning, paint, plate and hitched animals
     */
    private void setupCustomization() {
        if (TuningMenu.canUse(player, ve)) {
            this.setItem(28, new GuiItem(MenuIcon.TUNING.item(player, MessagesConfig.ICON_TUNING, MessagesConfig.ICONLORE_TUNING), e -> {
                click();
                new TuningMenu(player, this, ve).open();
            }));
        }
        if (canPaint()) {
            this.setItem(30, new GuiItem(MenuIcon.PAINT.item(player, MessagesConfig.ICON_PAINT, MessagesConfig.ICONLORE_PAINT), e -> {
                click();
                new PaintMenu(player, this, ve).open();
            }));
        }
        if (canChangePlate()) {
            String plate = ve.getProperties().getPlate();
            this.setItem(32, new GuiItem(MenuIcon.PLATE.item(player, MessagesConfig.ICON_PLATE,
                    ChatColor.WHITE + (plate == null ? "-" : plate), MessagesConfig.ICONLORE_PLATE), e -> askPlate()));
        }
        if (ve.getType() instanceof AbstractCarriage && !ve.getHitchedAnimals().isEmpty()) {
            AbstractCarriage carriage = (AbstractCarriage) ve.getType();
            this.setItem(34, new GuiItem(ItemFact.a(XMaterial.LEAD.parseMaterial(), MessagesConfig.ICON_UNHITCH,
                    MessagesConfig.ICONLORE_UNHITCH.replace("%total%", String.valueOf(ve.getHitchedAnimals().size()))
                            .replace("%max%", String.valueOf(carriage.getHitchPoints().size()))), e -> {
                this.close(player);
                HitchManager.unhitchAll(ve, player);
            }));
        }
    }

    /**
     * Who can use the vehicle
     */
    private void setupAccess() {
        boolean isPublic = ve.allowsPassagers();
        this.setItem(37, new GuiItem((isPublic ? MenuIcon.PUBLIC : MenuIcon.PRIVATE).item(player, MessagesConfig.translatePublic(ve), MessagesConfig.ICONLORE_PUBLIC), e -> {
            ve.setAllowsPassagers(!ve.allowsPassagers());
            click();
            refresh();
        }));

        if (ve.getWhiteList() != null) {
            List<String> lore = new ArrayList<>();
            lore.add(MessagesConfig.ICONLORE_LIST_WHITELIST);
            for (UUID allowed : ve.getWhiteList()) {
                String name = Bukkit.getOfflinePlayer(allowed).getName();
                lore.add(ChatColor.GRAY + (name == null ? "?" : name));
            }
            this.setItem(39, new GuiItem(MenuIcon.WHITELIST_ADD.item(player, MessagesConfig.ICON_ADD_WHITELIST, lore), e -> {
                click();
                new AddWhitelistMenu(player, this, ve).open();
            }));
            this.setItem(41, new GuiItem(MenuIcon.WHITELIST_REMOVE.item(player, MessagesConfig.ICON_REMOVE_WHITELIST, lore), e -> {
                click();
                new RemoveWhitelistMenu(player, this, ve).open();
            }));
        }

        if (ve.getOwner() != null) {
            OfflinePlayer owner = Bukkit.getOfflinePlayer(ve.getOwner());
            String name = owner.getName() != null ? owner.getName() : "?";
            this.setItem(43, new GuiItem(MenuIcon.OWNER.item(player, MessagesConfig.ICON_OWNERSHIP,
                    MessagesConfig.ICONLORE_currentowner.replace("%owner%", name)), e -> {
                if (!isOwner()) return;
                ve.setOwner(null);
                player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NO_OWNER_NOW);
                this.close(player);
            }));
        }
    }

    private boolean isOwner() {
        return ve.getOwner() == null ? ve.allowUserDriver(player.getUniqueId()) : ve.getOwner().equals(player.getUniqueId());
    }

    /**
     * @return the painted vehicle with its statistics
     */
    @NotNull ItemStack describeVehicle() {
        ItemStack item = ItemFact.getItem(ve.getType());
        VehiclePaint.apply(item, ve.getType(), ve.getProperties());

        double health = ve.getHealth() / ve.getMaxHealth();
        List<String> lore = new ArrayList<>();
        lore.add(MessagesConfig.ICON_HEALTH);
        lore.add(VehicleStats.bar(health, health > 0.5 ? ChatColor.GREEN : health > 0.25 ? ChatColor.YELLOW : ChatColor.RED) + " "
                + MessagesConfig.ICONLORE_HEALTH_FORMAT.replace("%maxhealth%", format(ve.getMaxHealth())).replace("%health%", format(ve.getHealth())));
        lore.add("");
        lore.addAll(VehicleStats.describe(ve.getType(), ve.getProperties()));
        lore.add("");
        lore.add(MessagesConfig.STAT_DISTANCE + ChatColor.WHITE + String.format("%.1f km", ve.getProperties().getDistance() / 1000));

        ItemMeta meta = item.getItemMeta();
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static @NotNull String format(double value) {
        return value >= Integer.MAX_VALUE ? "∞" : String.valueOf(Math.round(value));
    }

    private @NotNull List<String> describeTrunk() {
        List<String> lore = new ArrayList<>();
        lore.add(MessagesConfig.ICONLORE_TRUNK_CONTAINS);
        int hidden = 0;
        for (ItemStack is : ve.getTrunk().getContents()) {
            if (is == null) continue;
            if (lore.size() > PREVIEW_ITEMS) hidden++;
            else lore.add(ChatColor.GRAY + is.getType().name().toLowerCase().replace('_', ' ') + " x" + is.getAmount());
        }
        if (hidden > 0) lore.add(ChatColor.DARK_GRAY + "+" + hidden);
        return lore;
    }

    private boolean canPickup() {
        return Main.allowVehiclePickup && player.hasPermission(PermissionHandler.PERM_PICKUP)
                && (ve.getOwner() == null || ve.getOwner().equals(player.getUniqueId()));
    }

    boolean canPaint() {
        return Main.enablePaint && isOwner() && VehiclePaint.isPaintable(ve.getType()) && player.hasPermission(PermissionHandler.PERM_PAINT);
    }

    private boolean canChangePlate() {
        return Main.enablePlates && isOwner() && player.hasPermission(PermissionHandler.PERM_PLATE);
    }

    private void askPlate() {
        ChatPrompt.ask(player, MessagesConfig.PLATE_CHAT, answer -> {
            String plate = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', answer)).toUpperCase();
            // Someone else may have become the owner in the meantime
            if (ve.isInvalid() || !canChangePlate()) return;
            if (!plate.matches("[A-Z0-9 -]{1," + MAX_PLATE + "}")) {
                player.sendMessage(Main.prefix + MessagesConfig.PLATE_INVALID.replace("%max%", String.valueOf(MAX_PLATE)));
                return;
            }
            ve.getProperties().setPlate(plate);
            ve.updateModel();
            success();
            this.open();
        });
    }

    private void pickup(boolean keepsItems) {
        this.close(player);
        // Someone else may have become the owner while the menu was open
        if (ve.isInvalid() || !canPickup()) return;
        if (ve.getDriverSeat().getPassenger() != null) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_CannotPickupWhileInVehicle);
            deny();
            return;
        }
        if (!keepsItems && player.getInventory().firstEmpty() == -1)
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_PICKUP_DROPPED);
        VehicleUtils.callback(ve, player, "pickup_menu");
    }
}
