package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.components.InteractionModifier;
import dev.triumphteam.gui.guis.GuiItem;
import dev.triumphteam.gui.guis.PaginatedGui;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.util.EffectUtil;
import org.bukkit.ChatColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public abstract class Menu extends PaginatedGui {
    protected final Player player;

    public Menu(int rows, @NotNull String title, @NotNull Player player) {
        this(rows, title, player, null);
    }

    /**
     * @param background drawn behind the menu for the players with the resource pack
     */
    public Menu(int rows, @NotNull String title, @NotNull Player player, @Nullable Glyphs.Background background) {
        super(rows, (rows - 1) * 9, createTitle(title, player, background), EnumSet.noneOf(InteractionModifier.class));
        this.player = player;

        this.setDefaultClickAction((e) -> e.setCancelled(true));
    }

    private static String createTitle(String title, Player player, Glyphs.Background background) {
        String colored = ChatColor.translateAlternateColorCodes('&', title);
        return background != null && Glyphs.isSupported(player) ? Glyphs.title(background, colored) : colored;
    }

    public abstract void setupItems();

    public void open() {
        this.open(player);
    }

    @Override
    public void open(@NotNull HumanEntity player, int openPage) {
        this.setupItems();

        super.open(player, openPage);
    }

    /**
     * Creates the items again without closing the menu
     */
    protected void refresh() {
        this.clearPageItems();
        this.setupItems();
        this.update();
    }

    public void setPageButtons() {
        this.setItem(this.getRows(), 4, new GuiItem(MenuIcon.PREVIOUS.item(player, MessagesConfig.PREV_PAGE), (e) -> {
            if (this.previous()) click();
        }));
        this.setItem(this.getRows(), 6, new GuiItem(MenuIcon.NEXT.item(player, MessagesConfig.NEXT_PAGE), (e) -> {
            if (this.next()) click();
        }));
    }

    protected void click() {
        EffectUtil.sound(player, "ui.button.click", 0.4f, 1.2f);
    }

    protected void success() {
        EffectUtil.sound(player, "block.anvil.use", 0.5f, 1.4f);
        EffectUtil.sound(player, "entity.player.levelup", 0.4f, 1.6f);
    }

    protected void deny() {
        EffectUtil.sound(player, "block.note_block.bass", 0.7f, 0.6f);
    }

    public Player getPlayer() {
        return player;
    }
}
