package me.zombie_striker.qav.menu;

import dev.triumphteam.gui.guis.GuiItem;
import me.zombie_striker.qav.attachments.AttachmentRegistry;
import me.zombie_striker.qav.editor.EditorElement;
import me.zombie_striker.qav.editor.EditorSession;
import me.zombie_striker.qav.editor.EditorStat;
import me.zombie_striker.qav.ItemFact;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.ui.ChatPrompt;
import me.zombie_striker.qav.ui.Glyphs;
import me.zombie_striker.qav.ui.MenuIcon;
import me.zombie_striker.qav.vehicles.AbstractCar;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.function.DoublePredicate;
import java.util.List;

/**
 * Chooses the part to edit, adds new ones and changes the numbers of the vehicle.
 */
public class EditorMenu extends Menu {
    private static final int FIRST = 9, ELEMENTS = 27, STATS = 45;
    private static final MenuIcon[] STAT_ICONS = {MenuIcon.ENGINE, MenuIcon.PREVIOUS, MenuIcon.NEXT, MenuIcon.TIRES, MenuIcon.HEALTH, MenuIcon.TANK, MenuIcon.TRUNK, MenuIcon.MONEY};
    private final EditorSession session;

    public EditorMenu(@NotNull Player player, @NotNull EditorSession session) {
        super(6, MessagesConfig.EDITOR_TITLE.replace("%vehicle%", session.getType().getName()), player, Glyphs.Background.EDITOR);
        this.session = session;
    }

    @Override
    public void setupItems() {
        for (int i = 0; i < this.getRows() * 9; i++) this.removeItem(i);

        this.setItem(0, new GuiItem(MenuIcon.CROSS.item(player, MessagesConfig.EDITOR_DISCARD, MessagesConfig.EDITOR_DISCARD_LORE), e -> {
            // Shift is needed to not lose the changes with a wrong click
            if (session.isChanged() && !e.isShiftClick()) {
                deny();
                return;
            }
            finish(false);
        }));
        this.setItem(4, new GuiItem(ItemFact.getItem(session.getType())));
        this.setItem(8, new GuiItem(MenuIcon.CHECK.item(player, MessagesConfig.EDITOR_SAVE), e -> finish(true)));

        List<EditorElement> elements = session.getElements();
        for (int i = 0; i < Math.min(ELEMENTS, elements.size()); i++) setElement(FIRST + i, elements.get(i));

        this.setItem(37, new GuiItem(MenuIcon.SEATS.item(player, MessagesConfig.EDITOR_ADD_SEAT), e -> add(session::addSeat)));
        this.setItem(38, new GuiItem(MenuIcon.ARMOR.item(player, MessagesConfig.EDITOR_ADD_BOX), e -> add(session::addBox)));
        this.setItem(39, new GuiItem(MenuIcon.TUNING.item(player, MessagesConfig.EDITOR_ADD_ATTACHMENT,
                ChatColor.GRAY + String.join(", ", AttachmentRegistry.getTypes().keySet())), e -> {
            click();
            ChatPrompt.ask(player, MessagesConfig.EDITOR_ASK_ATTACHMENT, this::addAttachment);
        }));
        this.setItem(41, new GuiItem(MenuIcon.PICKUP.item(player, MessagesConfig.EDITOR_HERE, MessagesConfig.EDITOR_HERE_LORE), e -> add(session::bringHere)));
        this.setItem(42, new GuiItem(MenuIcon.EDIT.item(player, MessagesConfig.EDITOR_VALUE, MessagesConfig.EDITOR_VALUE_LORE), e -> {
            EditorElement selected = session.getSelected();
            if (selected == null) {
                deny();
                return;
            }
            click();
            EditorElement.Axis axis = session.getAxis();
            ask(session.getName(selected) + " " + MessagesConfig.EDITOR_AXES.get(axis), value -> {
                if (Math.abs(value) > 64) return false;
                session.setValue(axis, value);
                return true;
            }, false);
        }));

        setGears();
        for (EditorStat stat : EditorStat.values()) {
            String name = MessagesConfig.EDITOR_STATS.get(stat);
            this.setItem(STATS + stat.ordinal(), new GuiItem(STAT_ICONS[stat.ordinal()].item(player, name + ": " + ChatColor.WHITE + stat.format(session.getStat(stat)),
                    ChatColor.DARK_GRAY + stat.getPath(), MessagesConfig.RACE_SET_LORE), e -> {
                click();
                ask(name, value -> {
                    if (!stat.isValid(value)) return false;
                    session.setStat(stat, value);
                    return true;
                }, true);
            }));
        }
    }

    /**
     * Only for the vehicles that can have them
     */
    private void setGears() {
        if (!(session.getType() instanceof AbstractCar) || !((AbstractCar) session.getType()).canHaveManualGears()) return;
        boolean manual = session.getType().hasManualGears();
        this.setItem(STATS + EditorStat.values().length, new GuiItem((manual ? MenuIcon.CHECK : MenuIcon.CROSS).item(player,
                MessagesConfig.EDITOR_GEARS, ChatColor.DARK_GRAY + "manualGears: " + manual), e -> {
            click();
            session.toggleGears();
            refresh();
        }));
    }

    private void setElement(int slot, EditorElement element) {
        MenuIcon icon = element.getKind() == EditorElement.Kind.DRIVER ? MenuIcon.OWNER : element.getKind() == EditorElement.Kind.SEAT ? MenuIcon.SEATS
                : element.getKind() == EditorElement.Kind.BOX ? MenuIcon.ARMOR : MenuIcon.TUNING;
        List<String> lore = new ArrayList<>();
        for (EditorElement.Axis axis : EditorElement.Axis.values()) {
            if (axis.isSize() && element.getKind() != EditorElement.Kind.BOX) continue;
            lore.add(ChatColor.GRAY + MessagesConfig.EDITOR_AXES.get(axis) + ": " + ChatColor.WHITE + element.get(axis));
        }
        lore.add("");
        for (String line : (element.getKind() == EditorElement.Kind.DRIVER ? MessagesConfig.EDITOR_SELECT : MessagesConfig.EDITOR_ELEMENT_LORE).split("\n")) lore.add(line);
        boolean selected = element == session.getSelected();
        this.setItem(slot, new GuiItem(icon.item(player, (selected ? ChatColor.GOLD + "» " : ChatColor.WHITE.toString()) + session.getName(element), lore), e -> {
            click();
            if (e.isShiftClick()) {
                session.remove(element);
                refresh();
            } else if (e.isRightClick()) {
                session.mirror(element);
                refresh();
            } else {
                session.select(element);
                this.close(player);
            }
        }));
    }

    private void add(Runnable action) {
        success();
        action.run();
        this.close(player);
    }

    private void addAttachment(String answer) {
        String[] split = answer.trim().split("\\s+");
        String error;
        try {
            error = split.length != 2 ? MessagesConfig.RACE_INVALID_NUMBER : session.addAttachment(split[0], Integer.parseInt(split[1]));
        } catch (NumberFormatException e) {
            error = MessagesConfig.RACE_INVALID_NUMBER;
        }
        if (error == null) success();
        else player.sendMessage(Main.prefix + " " + ChatColor.RED + ChatColor.stripColor(error).trim());
    }

    private void ask(String question, DoublePredicate setter, boolean reopen) {
        ChatPrompt.ask(player, " " + question + ":", answer -> {
            boolean valid;
            try {
                valid = setter.test(Double.parseDouble(answer.replace(',', '.')));
            } catch (NumberFormatException e) {
                valid = false;
            }
            if (!valid) player.sendMessage(Main.prefix + MessagesConfig.RACE_INVALID_NUMBER);
            if (reopen && Main.editor.getSession(player) == session) new EditorMenu(player, session).open();
        });
    }

    private void finish(boolean save) {
        success();
        this.close(player);
        Main.editor.close(session, save);
    }
}
