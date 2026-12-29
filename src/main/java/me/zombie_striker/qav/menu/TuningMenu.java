package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.perms.PermissionHandler;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.ui.ColorChip;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.upgrades.Upgrade;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Buys the upgrades of a vehicle.
 */
public class TuningMenu extends Menu {
    private static final int OWNED = 0x40D6C4;
    private static final int NEXT = 0xFFB020;
    private static final int LOCKED = 0x3A404E;
    private final OverviewMenu overview;
    private final VehicleEntity ve;

    public TuningMenu(@NotNull Player player, @NotNull OverviewMenu overview, @NotNull VehicleEntity vehicle) {
        super(6, MessagesConfig.MENU_TUNING_TITLE.replace("%cartype%", vehicle.getType().getDisplayname()), player, Glyphs.Background.TUNING);
        this.overview = overview;
        this.ve = vehicle;
    }

    /**
     * @return true if the player is a mechanic, that can also tune the vehicles of the others. The automatic trains and
     * the previews are never saved, so they would lose their upgrades
     */
    public static boolean canUse(@NotNull Player player, @NotNull VehicleEntity ve) {
        return Main.enableUpgrades && !ve.isTrackAutomatic() && !ve.isDisplayOnly() && player.hasPermission(PermissionHandler.PERM_TUNING);
    }

    @Override
    public void setupItems() {
        // A mechanic can't use the other menus of the vehicle of someone else
        if (ve.allowUserDriver(player.getUniqueId()))
            this.setItem(0, new GuiItem(MenuIcon.BACK.item(player, MessagesConfig.MENU_BACK), e -> overview.open()));
        this.setItem(4, new GuiItem(overview.describeVehicle()));

        for (Upgrade upgrade : Upgrade.values()) setupUpgrade(upgrade, 9 * (upgrade.ordinal() + 1));
    }

    private void setupUpgrade(@NotNull Upgrade upgrade, int row) {
        String name = MessagesConfig.UPGRADE_NAMES.get(upgrade);
        if (!upgrade.isAvailable(ve.getType())) {
            this.setItem(row + 1, new GuiItem(upgrade.getIcon().item(player, name, MessagesConfig.UPGRADE_UNAVAILABLE)));
            return;
        }

        int level = ve.getProperties().getLevel(upgrade);
        int max = upgrade.getMaxLevel(ve.getType());
        String bonus = upgrade == Upgrade.TRUNK ? "+" + (int) (upgrade.getBonus() * 9) : "+" + Math.round(upgrade.getBonus() * 100) + "%";

        this.setItem(row + 1, new GuiItem(upgrade.getIcon().item(player, name, MessagesConfig.UPGRADE_LORE.get(upgrade),
                MessagesConfig.UPGRADE_BONUS.replace("%bonus%", bonus),
                MessagesConfig.UPGRADE_LEVEL.replace("%level%", String.valueOf(level)).replace("%max%", String.valueOf(max)))));

        for (int i = 1; i <= Math.min(3, max); i++) {
            int color = i <= level ? OWNED : i == level + 1 ? NEXT : LOCKED;
            String title = MessagesConfig.UPGRADE_LEVEL.replace("%level%", String.valueOf(i)).replace("%max%", String.valueOf(max));
            this.setItem(row + 2 + i, new GuiItem(ColorChip.item(player, color, title,
                    i <= level ? MessagesConfig.UPGRADE_INSTALLED : MessagesConfig.ICONLORE_COST + upgrade.getPrice(ve.getType(), i))));
        }

        if (level >= max) {
            this.setItem(row + 7, new GuiItem(MenuIcon.CHECK.item(player, MessagesConfig.UPGRADE_MAX)));
            return;
        }
        int price = upgrade.getPrice(ve.getType(), level + 1);
        List<String> lore = new ArrayList<>();
        if (EconHandler.isVault()) lore.add(MessagesConfig.ICONLORE_COST + price);
        this.setItem(row + 7, new GuiItem(MenuIcon.MONEY.item(player, MessagesConfig.UPGRADE_BUY.replace("%upgrade%", ChatColor.stripColor(name)), lore),
                e -> buy(upgrade, level, price)));
    }

    private void buy(@NotNull Upgrade upgrade, int level, int price) {
        // The vehicle may have been upgraded or removed while the menu was open
        if (ve.isInvalid() || ve.getProperties().getLevel(upgrade) != level) {
            this.close(player);
            return;
        }
        if (!EconHandler.hasEnough(price, player)) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NOT_ENOUGH_MONEY);
            deny();
            return;
        }

        EconHandler.pay(price, player);
        ve.setUpgrade(upgrade, level + 1);
        success();
        refresh();
    }
}
