package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.command.subcommands.RaceCommand;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.races.RaceManager;
import me.zombie_striker.qav.races.RaceRecord;
import me.zombie_striker.qav.races.RaceTrack;
import me.zombie_striker.qav.ui.ChatPrompt;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.function.IntConsumer;
import java.util.List;

/**
 * Joins a race, shows its best times and changes its settings.
 */
public class RaceMenu extends Menu {
    private static final int BEST = 10;
    private final RaceTrack track;
    private final boolean admin;
    private boolean deleting = false;

    public RaceMenu(@NotNull Player player, @NotNull RaceTrack track) {
        super(player.hasPermission(RaceManager.PERM_ADMIN) ? 5 : 3, "&6" + track.getName(), player,
                player.hasPermission(RaceManager.PERM_ADMIN) ? Glyphs.Background.RACE_ADMIN : Glyphs.Background.RACE);
        this.track = track;
        this.admin = player.hasPermission(RaceManager.PERM_ADMIN);
    }

    @Override
    public void setupItems() {
        this.setItem(0, new GuiItem(MenuIcon.BACK.item(player, MessagesConfig.MENU_BACK), e -> {
            click();
            new RacesMenu(player).open();
        }));

        List<String> best = new ArrayList<>();
        for (RaceRecord record : track.getRecords().subList(0, Math.min(BEST, track.getRecords().size())))
            best.add(MessagesConfig.RACE_RESULT.replace("%position%", MessagesConfig.RACE_POSITION.replace("%position%", String.valueOf(best.size() + 1)))
                    .replace("%player%", record.getName()).replace("%vehicle%", record.getVehicle()).replace("%time%", RaceRecord.format(record.getMillis())).replace("%lap%", ""));
        if (best.isEmpty()) best.add(MessagesConfig.RACE_NO_RECORDS);
        RaceRecord own = track.getRecord(player.getUniqueId());
        if (own != null) {
            best.add("");
            best.add(MessagesConfig.RACE_OWN_RECORD.replace("%time%", RaceRecord.format(own.getMillis())));
        }
        this.setItem(11, new GuiItem(MenuIcon.OWNER.item(player, MessagesConfig.RACE_BEST, best)));

        boolean racing = Main.races.getRace(player) != null;
        this.setItem(13, new GuiItem((racing ? MenuIcon.CROSS : MenuIcon.CHECK).item(player, racing ? MessagesConfig.RACE_LEAVE : MessagesConfig.RACE_JOIN), e -> {
            if (racing) Main.races.leave(player);
            else if (!Main.races.join(player, track)) {
                deny();
                return;
            }
            click();
            this.close(player);
        }));
        this.setItem(15, new GuiItem(MenuIcon.FLAG.item(player, ChatColor.GOLD + track.getName(), RacesMenu.describe(track))));
        if (admin) setupSettings();
    }

    private void setupSettings() {
        setNumber(28, MenuIcon.NEXT, MessagesConfig.RACE_SET_LAPS, track.getLaps(), value -> {
            track.setLaps(value);
            // The times of a different number of laps can't be compared
            Main.races.onRouteChange(track, player);
        });
        setNumber(29, MenuIcon.SEATS, MessagesConfig.RACE_SET_MIN, track.getMinPlayers(), track::setMinPlayers);
        setNumber(30, MenuIcon.MONEY, MessagesConfig.RACE_SET_FEE, track.getFee(), track::setFee);
        setNumber(31, MenuIcon.SHOP, MessagesConfig.RACE_SET_PRIZE, track.getPrize(), track::setPrize);
        this.setItem(32, new GuiItem(MenuIcon.EDIT.item(player, MessagesConfig.RACE_ADD, MessagesConfig.RACE_ADD_LORE.split("\n")), e -> {
            click();
            if (e.isShiftClick()) RaceCommand.undo(player, track);
            else if (e.isRightClick()) RaceCommand.addPlace(player, track);
            else RaceCommand.addCheckpoint(player, track, RaceTrack.DEFAULT_WIDTH);
            refresh();
        }));
        this.setItem(33, new GuiItem(MenuIcon.FLAG.item(player, MessagesConfig.RACE_PREVIEW), e -> {
            click();
            Main.races.preview(player, track);
            this.close(player);
        }));
        this.setItem(34, new GuiItem(MenuIcon.CROSS.item(player, deleting ? MessagesConfig.RACE_DELETE_CONFIRM : MessagesConfig.RACE_DELETE), e -> {
            if (!deleting) {
                deleting = true;
                deny();
                refresh();
                return;
            }
            Main.races.delete(track);
            success();
            new RacesMenu(player).open();
        }));
    }

    private void setNumber(int slot, MenuIcon icon, String name, int current, IntConsumer setter) {
        this.setItem(slot, new GuiItem(icon.item(player, name + ChatColor.WHITE + current, MessagesConfig.RACE_SET_LORE), e -> {
            click();
            ChatPrompt.ask(player, name, answer -> {
                try {
                    setter.accept(Integer.parseInt(answer));
                    Main.races.markDirty();
                } catch (NumberFormatException ex) {
                    player.sendMessage(Main.prefix + MessagesConfig.RACE_INVALID_NUMBER);
                }
                new RaceMenu(player, track).open();
            });
        }));
    }
}
