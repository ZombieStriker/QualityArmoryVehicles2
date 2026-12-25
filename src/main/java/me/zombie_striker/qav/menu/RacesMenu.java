package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.races.Race;
import me.zombie_striker.qav.races.RaceManager;
import me.zombie_striker.qav.races.RaceRecord;
import me.zombie_striker.qav.races.RaceTrack;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The list of the races.
 */
public class RacesMenu extends Menu {

    public RacesMenu(@NotNull Player player) {
        super(6, MessagesConfig.MENU_RACES, player, Glyphs.Background.LIST);
    }

    @Override
    public void setupItems() {
        this.setPageButtons();
        boolean admin = player.hasPermission(RaceManager.PERM_ADMIN);
        for (RaceTrack track : Main.races.getTracks()) {
            if (!track.isReady() && !admin) continue;
            List<String> lore = describe(track);
            lore.add("");
            lore.add(MessagesConfig.RACE_OPEN);
            this.addItem(new GuiItem(MenuIcon.FLAG.item(player, ChatColor.GOLD + track.getName(), lore), e -> {
                click();
                new RaceMenu(player, track).open();
            }));
        }
    }

    static @NotNull List<String> describe(@NotNull RaceTrack track) {
        List<String> lore = new ArrayList<>();
        lore.add(MessagesConfig.RACE_INFO.replace("%laps%", String.valueOf(track.getLaps())).replace("%length%", String.valueOf(track.getLength()))
                .replace("%checkpoints%", String.valueOf(track.getCheckpoints().size())));
        if (track.getVehicle() != null) lore.add(MessagesConfig.RACE_INFO_VEHICLE.replace("%vehicle%", track.getVehicle()));
        if (EconHandler.isVault()) lore.add(MessagesConfig.RACE_INFO_MONEY.replace("%fee%", String.valueOf(track.getFee())).replace("%prize%", String.valueOf(track.getPrize())));
        if (!track.getRecords().isEmpty()) {
            RaceRecord best = track.getRecords().get(0);
            lore.add(MessagesConfig.RACE_INFO_RECORD.replace("%time%", RaceRecord.format(best.getMillis())).replace("%player%", best.getName()));
        }
        Race race = Main.races.getRace(track);
        String players = (race == null ? 0 : race.getPlayers()) + "/" + track.getGrid().size();
        lore.add((race == null || race.isOpen() ? MessagesConfig.RACE_INFO_PLAYERS : MessagesConfig.RACE_INFO_RUNNING).replace("%players%", players));
        if (!track.isReady()) lore.add(MessagesConfig.RACE_NOT_READY);
        return lore;
    }
}
