package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.stations.Station;
import me.zombie_striker.qav.stations.StationManager;
import me.zombie_striker.qav.stations.StationType;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.ui.VehicleStats;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Chooses how much fuel or how many repairs to buy.
 */
public class StationMenu extends Menu {
    private static final int[] SLOTS = {29, 31, 33};
    private static final double[] PARTS = {0.25, 0.5, 1};
    private final StationManager manager;
    private final Station station;
    private int selected = 0;

    public StationMenu(@NotNull Player player, @NotNull StationManager manager, @NotNull Station station) {
        super(5, station.getType().getName(), player, Glyphs.Background.STATION);
        this.manager = manager;
        this.station = station;
    }

    @Override
    public void setupItems() {
        List<VehicleEntity> vehicles = manager.getVehicles(station, player);
        if (station.canManage(player)) {
            this.setItem(8, new GuiItem(MenuIcon.OWNER.item(player, MessagesConfig.STATION_MANAGE), e -> {
                click();
                new StationOwnerMenu(player, manager, station).open();
            }));
        }
        if (vehicles.isEmpty()) {
            this.setItem(13, new GuiItem(MenuIcon.CROSS.item(player,
                    StationManager.needsNozzle(station) ? MessagesConfig.STATION_NOT_ATTACHED : MessagesConfig.STATION_NO_VEHICLE)));
            return;
        }

        VehicleEntity ve = vehicles.get(selected % vehicles.size());
        ItemStack item = new OverviewMenu(player, ve).describeVehicle();
        this.setItem(13, new GuiItem(item, e -> {
            if (vehicles.size() < 2) return;
            click();
            selected++;
            refresh();
        }));

        StationType type = station.getType();
        MenuIcon icon = type == StationType.FUEL ? MenuIcon.PUMP : MenuIcon.HEALTH;
        int needed = type.getNeeded(ve);
        int price = station.getPrice();
        double level = type.getLevel(ve);
        String gauge = VehicleStats.bar(level, type == StationType.FUEL ? ChatColor.GOLD : ChatColor.GREEN)
                + " " + ChatColor.WHITE + Math.round(level * 100) + "%";
        if (needed <= 0) {
            this.setItem(SLOTS[1], new GuiItem(MenuIcon.CHECK.item(player, MessagesConfig.STATION_NOT_NEEDED, gauge)));
            return;
        }

        for (int i = 0; i < SLOTS.length; i++) {
            int units = Math.max(1, (int) Math.ceil(needed * PARTS[i]));
            List<String> lore = new ArrayList<>();
            lore.add(gauge);
            if (EconHandler.isVault()) lore.add(MessagesConfig.ICONLORE_COST + units * (long) price);
            if (station.getStock() < units) lore.add(ChatColor.RED + MessagesConfig.STATION_STOCK.replace("%stock%", station.getStock() + type.getUnit()));
            ItemStack button = icon.item(player, MessagesConfig.STATION_BUY.replace("%amount%", units + type.getUnit()), lore);
            button.setAmount(i + 1);
            this.setItem(SLOTS[i], new GuiItem(button, e -> buy(ve, units, price)));
        }
    }

    private void buy(VehicleEntity ve, int units, int price) {
        if (!manager.exists(station)) {
            player.sendMessage(Main.prefix + MessagesConfig.STATION_STOPPED);
            deny();
            this.close(player);
            return;
        }
        if (!manager.isBusy(station) && !manager.isConnected(station, player, ve)) {
            player.sendMessage(Main.prefix + " " + MessagesConfig.STATION_NOT_ATTACHED);
            deny();
            this.close(player);
            return;
        }
        if (EconHandler.isVault() && station.getPrice() != price) {
            player.sendMessage(Main.prefix + MessagesConfig.STATION_PRICE_CHANGED);
            deny();
            refresh();
            return;
        }
        if (!EconHandler.hasEnough(price, player)) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NOT_ENOUGH_MONEY);
            deny();
            return;
        }
        if (station.getStock() <= 0) {
            player.sendMessage(Main.prefix + MessagesConfig.STATION_EMPTY);
            deny();
            return;
        }
        if (manager.isBusy(station)) {
            player.sendMessage(Main.prefix + MessagesConfig.STATION_BUSY);
            deny();
            return;
        }
        click();
        this.close(player);
        if (!ve.isInvalid()) manager.sell(station, player, ve, units, price);
    }
}
