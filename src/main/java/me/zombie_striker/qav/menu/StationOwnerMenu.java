package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.stations.Station;
import me.zombie_striker.qav.stations.StationManager;
import me.zombie_striker.qav.stations.StationType;
import me.zombie_striker.qav.ui.ChatPrompt;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * Price, stock and earnings of a station.
 */
public class StationOwnerMenu extends Menu {
    private final StationManager manager;
    private final Station station;
    private boolean confirm = false;

    public StationOwnerMenu(@NotNull Player player, @NotNull StationManager manager, @NotNull Station station) {
        super(3, MessagesConfig.STATION_MANAGE, player, Glyphs.Background.SMALL);
        this.manager = manager;
        this.station = station;
        this.setPlayerInventoryAction(this::deposit);
    }

    @Override
    public void setupItems() {
        StationType type = station.getType();
        this.setItem(0, new GuiItem(MenuIcon.BACK.item(player, MessagesConfig.MENU_BACK), e -> {
            click();
            new StationMenu(player, manager, station).open();
        }));
        this.setItem(10, new GuiItem(MenuIcon.PLATE.item(player, MessagesConfig.STATION_SET_PRICE,
                MessagesConfig.STATION_PRICE.replace("%price%", String.valueOf(station.getPrice())) + " / " + type.getUnit().trim()), e -> askPrice()));
        if (station.getOwner() != null) {
            this.setItem(12, new GuiItem((type == StationType.FUEL ? MenuIcon.TANK : MenuIcon.TRUNK).item(player,
                    MessagesConfig.STATION_STOCK.replace("%stock%", station.getStock() + type.getUnit()),
                    type == StationType.FUEL ? MessagesConfig.STATION_DEPOSIT_FUEL : MessagesConfig.STATION_DEPOSIT_PARTS)));
            this.setItem(14, new GuiItem(MenuIcon.MONEY.item(player,
                    MessagesConfig.STATION_EARNINGS.replace("%price%", String.valueOf(manager.getEarnings(station))), MessagesConfig.STATION_WITHDRAW), e -> {
                int amount = manager.withdraw(station);
                if (amount <= 0) {
                    deny();
                    return;
                }
                EconHandler.deposit(amount, player);
                success();
                refresh();
            }));
        }
        this.setItem(16, new GuiItem(MenuIcon.CROSS.item(player, confirm ? MessagesConfig.STATION_REMOVE_CONFIRM : MessagesConfig.STATION_REMOVE), e -> {
            if (!confirm) {
                confirm = true;
                click();
                refresh();
                return;
            }
            this.close(player);
            if (!manager.exists(station)) return;
            manager.remove(station);
            if (station.getOwner() != null) QualityArmoryVehicles.giveOrDrop(player.getInventory(), player.getLocation(), type.createItem());
        }));
    }

    private void askPrice() {
        ChatPrompt.ask(player, MessagesConfig.STATION_PRICE_PROMPT.replace("%max%", String.valueOf(Main.stationMaxPrice)), answer -> {
            try {
                int price = Integer.parseInt(answer);
                if (price < 0 || price > Main.stationMaxPrice) throw new NumberFormatException();
                manager.setPrice(station, price);
                success();
            } catch (NumberFormatException e) {
                player.sendMessage(Main.prefix + MessagesConfig.STATION_PRICE_PROMPT.replace("%max%", String.valueOf(Main.stationMaxPrice)));
                deny();
            }
            new StationOwnerMenu(player, manager, station).open();
        });
    }

    /**
     * Clicking the fuel or the iron in the inventory adds it to the stock.
     */
    private void deposit(InventoryClickEvent e) {
        e.setCancelled(true);
        ItemStack item = e.getCurrentItem();
        if (item == null || item.getType() == Material.AIR || station.getOwner() == null || e.getClickedInventory() == null) return;
        int units = station.getType().getUnits(item);
        if (units <= 0 || !manager.exists(station)) return;

        int items = Math.min(item.getAmount(), (Main.stationMaxStock - station.getStock()) / units);
        if (items <= 0) {
            deny();
            return;
        }
        manager.addStock(station, items * units);
        boolean bucket = item.getType() == Material.LAVA_BUCKET;
        if (items == item.getAmount()) {
            e.getClickedInventory().setItem(e.getSlot(), bucket ? new ItemStack(Material.BUCKET, items) : null);
        } else {
            item.setAmount(item.getAmount() - items);
            e.getClickedInventory().setItem(e.getSlot(), item);
            if (bucket) QualityArmoryVehicles.giveOrDrop(player.getInventory(), player.getLocation(), new ItemStack(Material.BUCKET, items));
        }
        click();
        refresh();
    }
}
