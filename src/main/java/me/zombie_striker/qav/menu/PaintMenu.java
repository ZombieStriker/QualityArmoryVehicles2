package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.ui.ChatPrompt;
import me.zombie_striker.qav.ui.ColorChip;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.upgrades.Livery;
import me.zombie_striker.qav.upgrades.VehiclePaint;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.VehicleProperties;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Chooses the colors and the livery of a vehicle. Nothing changes until the player pays.
 */
public class PaintMenu extends Menu {
    private static final int[] COLORS = {
            0xF4F4F4, 0xB8BEC8, 0x6B7280, 0x2A2D34, 0x0E0F12, 0x7A1F1F, 0xD81E1E, 0xFF5A1F, 0xFF9A1F,
            0xFFD21F, 0xB6E03A, 0x35A84A, 0x1F5A34, 0x1FB5A8, 0x3AA0FF, 0x1F48D8, 0x7A35E0, 0xF05AB8};
    private static final int FIRST_LIVERY = 36;
    private final OverviewMenu overview;
    private final VehicleEntity ve;
    private final VehicleProperties preview;
    private boolean accent = false;

    public PaintMenu(@NotNull Player player, @NotNull OverviewMenu overview, @NotNull VehicleEntity vehicle) {
        super(6, MessagesConfig.MENU_PAINT_TITLE.replace("%cartype%", vehicle.getType().getDisplayname()), player, Glyphs.Background.PAINT);
        this.overview = overview;
        this.ve = vehicle;
        this.preview = vehicle.getProperties().copy();
    }

    @Override
    public void setupItems() {
        this.setItem(4, new GuiItem(item(preview, ChatColor.GOLD + ve.getType().getDisplayname(), MessagesConfig.PAINT_PREVIEW)));

        for (int i = 0; i < COLORS.length; i++) {
            int color = COLORS[i];
            this.setItem(9 + i, new GuiItem(ColorChip.item(player, color, accent ? MessagesConfig.PAINT_ACCENT : MessagesConfig.PAINT_COLOR), e -> setColor(color)));
        }

        for (Livery livery : Livery.values()) {
            VehicleProperties look = preview.copy();
            look.setPaint(preview.getColor(), preview.getAccent(), livery);
            String name = (livery == preview.getLivery() ? ChatColor.GREEN : ChatColor.GRAY) + MessagesConfig.LIVERY_NAMES.get(livery);
            this.setItem(FIRST_LIVERY + livery.ordinal(), new GuiItem(item(look, name, MessagesConfig.PAINT_SELECT), e -> {
                preview.setPaint(preview.getColor(), preview.getAccent(), livery);
                click();
                refresh();
            }));
        }

        this.setItem(45, new GuiItem(MenuIcon.BACK.item(player, MessagesConfig.MENU_BACK), e -> overview.open()));
        this.setItem(47, new GuiItem(MenuIcon.CROSS.item(player, MessagesConfig.PAINT_RESET), e -> {
            preview.removePaint();
            click();
            refresh();
        }));
        this.setItem(51, new GuiItem(MenuIcon.EDIT.item(player, MessagesConfig.PAINT_CUSTOM, MessagesConfig.PAINT_CUSTOM_LORE), e -> askColor()));
        this.setItem(53, new GuiItem(ColorChip.item(player, accent ? preview.getAccent() : preview.getColor(),
                accent ? MessagesConfig.PAINT_ACCENT : MessagesConfig.PAINT_COLOR, MessagesConfig.PAINT_SWITCH), e -> {
            accent = !accent;
            click();
            refresh();
        }));

        int price = getPrice();
        List<String> lore = new ArrayList<>();
        if (EconHandler.isVault()) lore.add(MessagesConfig.ICONLORE_COST + price);
        this.setItem(49, new GuiItem(MenuIcon.PAINT.item(player, MessagesConfig.PAINT_APPLY, lore), e -> apply(price)));
    }

    private void setColor(int color) {
        preview.setPaint(accent ? preview.getColor() : color, accent ? color : preview.getAccent(), preview.getLivery());
        click();
        refresh();
    }

    private void askColor() {
        ChatPrompt.ask(player, MessagesConfig.PAINT_CUSTOM_CHAT, answer -> {
            try {
                String hex = answer.startsWith("#") ? answer.substring(1) : answer;
                if (hex.length() != 6) throw new NumberFormatException();
                int color = Integer.parseInt(hex, 16);
                preview.setPaint(accent ? preview.getColor() : color, accent ? color : preview.getAccent(), preview.getLivery());
            } catch (NumberFormatException e) {
                player.sendMessage(Main.prefix + MessagesConfig.PAINT_CUSTOM_INVALID);
            }
            this.open();
        });
    }

    private int getPrice() {
        if (!preview.isPainted()) return 0;
        return preview.getLivery() == Livery.NONE ? Main.paintPrice : Main.paintPrice + Main.liveryPrice;
    }

    private void apply(int price) {
        // Someone else may have become the owner while the menu was open
        if (ve.isInvalid() || !overview.canPaint()) {
            this.close(player);
            return;
        }
        VehicleProperties current = ve.getProperties();
        if (preview.isPainted() == current.isPainted() && preview.getColor() == current.getColor()
                && preview.getAccent() == current.getAccent() && preview.getLivery() == current.getLivery()) {
            overview.open();
            return;
        }
        if (!EconHandler.hasEnough(price, player)) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NOT_ENOUGH_MONEY);
            deny();
            return;
        }

        EconHandler.pay(price, player);
        if (preview.isPainted()) current.setPaint(preview.getColor(), preview.getAccent(), preview.getLivery());
        else current.removePaint();
        ve.updateModel();
        success();
        this.close(player);
    }

    private @NotNull ItemStack item(@NotNull VehicleProperties look, @NotNull String name, @NotNull String lore) {
        ItemStack item = ItemFact.getItem(ve.getType());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Collections.singletonList(lore));
        item.setItemMeta(meta);
        VehiclePaint.apply(item, ve.getType(), look);
        return item;
    }
}
