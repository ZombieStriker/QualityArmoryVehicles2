package me.zombie_striker.qav.command.subcommands;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.command.QAVCommand;
import me.zombie_striker.qav.command.SubCommand;
import me.zombie_striker.qav.editor.EditorSession;
import me.zombie_striker.qav.editor.VehicleEditor;
import me.zombie_striker.qav.hitbox.HitboxRaycast;
import me.zombie_striker.qav.hitbox.HitResult;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.menu.EditorMenu;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * /qav editor: edits the vehicle the player is looking at or driving.
 */
public class EditorCommand extends SubCommand {
    private static final double REACH = 24;

    public EditorCommand(QAVCommand command) {
        super(command);
    }

    @Override
    public String getName() {
        return "editor";
    }

    @Override
    public @Nullable String getDescription(@NotNull CommandSender sender) {
        return sender.hasPermission(VehicleEditor.PERM) ? " : " + MessagesConfig.COMMAND_EDITOR_DESCRIPTION : null;
    }

    @Override
    public void perform(CommandSender sender, String[] args) {
        if (!sender.hasPermission(VehicleEditor.PERM)) {
            sender.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_NO_PERM);
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_ONLY_PLAYERs);
            return;
        }

        Player player = (Player) sender;
        EditorSession session = Main.editor.getSession(player);
        if (session != null) {
            new EditorMenu(player, session).open();
            return;
        }
        VehicleEntity vehicle = player.getVehicle() == null ? null : QualityArmoryVehicles.getVehicleEntityByEntity(player.getVehicle());
        if (vehicle == null) {
            HitResult hit = HitboxRaycast.rayTrace(player, REACH);
            vehicle = hit == null ? null : hit.getVehicle();
        }
        if (vehicle == null) player.sendMessage(Main.prefix + MessagesConfig.EDITOR_LOOK);
        else Main.editor.open(player, vehicle);
    }
}
