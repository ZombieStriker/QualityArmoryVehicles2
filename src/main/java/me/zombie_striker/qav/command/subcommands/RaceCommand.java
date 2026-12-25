package me.zombie_striker.qav.command.subcommands;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.command.QAVCommand;
import me.zombie_striker.qav.command.SubCommand;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.menu.RaceMenu;
import me.zombie_striker.qav.menu.RacesMenu;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.races.Checkpoint;
import me.zombie_striker.qav.races.RaceManager;
import me.zombie_striker.qav.races.RaceTrack;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * /qav race: opens the races and creates them.
 */
public class RaceCommand extends SubCommand {
    private static final List<String> PLAYER = Arrays.asList("join", "leave", "respawn");
    private static final List<String> ADMIN = Arrays.asList("create", "delete", "checkpoint", "start", "undo", "preview", "vehicle");
    private static final double MAX_WIDTH = 60;

    public RaceCommand(QAVCommand command) {
        super(command);
    }

    @Override
    public String getName() {
        return "race";
    }

    @Override
    public @Nullable String getDescription(@NotNull CommandSender sender) {
        if (Main.races == null || !sender.hasPermission(RaceManager.PERM_USE)) return null;
        return (sender.hasPermission(RaceManager.PERM_ADMIN) ? " [" + String.join("|", PLAYER) + "|" + String.join("|", ADMIN) + "]" : " [" + String.join("|", PLAYER) + "]")
                + " : " + MessagesConfig.COMMAND_RACE_DESCRIPTION;
    }

    @Override
    public void perform(CommandSender sender, String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (Main.races == null || !sender.hasPermission(ADMIN.contains(action) ? RaceManager.PERM_ADMIN : RaceManager.PERM_USE)) {
            sender.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_NO_PERM);
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_ONLY_PLAYERs);
            return;
        }

        Player player = (Player) sender;
        if (action.equals("leave") || action.equals("respawn")) {
            boolean racing = action.equals("leave") ? Main.races.leave(player) : Main.races.respawn(player);
            if (!racing) player.sendMessage(Main.prefix + MessagesConfig.RACE_NOT_RACING);
            return;
        }
        if (!PLAYER.contains(action) && !ADMIN.contains(action)) {
            new RacesMenu(player).open();
            return;
        }
        if (args.length < 2) {
            player.sendMessage(Main.prefix + " /qav race " + action + " <race>");
            return;
        }
        if (action.equals("create")) {
            RaceTrack created = Main.races.create(args[1], player.getWorld());
            player.sendMessage(Main.prefix + (created == null ? MessagesConfig.RACE_INVALID_NAME : MessagesConfig.RACE_CREATED.replace("%race%", created.getName())));
            return;
        }

        RaceTrack track = Main.races.getTrack(args[1]);
        if (track == null) {
            player.sendMessage(Main.prefix + MessagesConfig.RACE_UNKNOWN);
            return;
        }
        switch (action) {
            case "join":
                Main.races.join(player, track);
                break;
            case "delete":
                // Asks for a confirmation
                new RaceMenu(player, track).open();
                break;
            case "checkpoint":
                double width = RaceTrack.DEFAULT_WIDTH;
                try {
                    if (args.length > 2) width = Double.parseDouble(args[2]);
                } catch (NumberFormatException e) {
                    width = Double.NaN;
                }
                if (!(width >= 2 && width <= MAX_WIDTH)) player.sendMessage(Main.prefix + MessagesConfig.RACE_INVALID_NUMBER);
                else addCheckpoint(player, track, width);
                break;
            case "start":
                addPlace(player, track);
                break;
            case "undo":
                undo(player, track);
                break;
            case "preview":
                Main.races.preview(player, track);
                break;
            case "vehicle":
                AbstractVehicle type = args.length < 3 ? null : QualityArmoryVehicles.getVehicle(args[2]);
                if (type == null && !(args.length > 2 && args[2].equalsIgnoreCase("any"))) {
                    player.sendMessage(Main.prefix + " /qav race vehicle <race> <vehicle|any>");
                    return;
                }
                track.setVehicle(type == null ? null : type.getName());
                Main.races.markDirty();
                player.sendMessage(Main.prefix + MessagesConfig.RACE_SAVED);
                break;
            default:
                break;
        }
    }

    /**
     * Adds a gate where the player is, in the direction they are looking at.
     */
    public static void addCheckpoint(@NotNull Player player, @NotNull RaceTrack track, double width) {
        Checkpoint checkpoint = getPlace(player, track, width);
        if (checkpoint == null) return;
        track.getCheckpoints().add(checkpoint);
        Main.races.onRouteChange(track, player);
        player.sendMessage(Main.prefix + MessagesConfig.RACE_CHECKPOINT_ADDED.replace("%number%", String.valueOf(track.getCheckpoints().size())));
    }

    /**
     * Adds a place to the starting grid.
     */
    public static void addPlace(@NotNull Player player, @NotNull RaceTrack track) {
        Checkpoint place = getPlace(player, track, 0);
        if (place == null) return;
        track.getGrid().add(place);
        Main.races.onRouteChange(track, player);
        player.sendMessage(Main.prefix + MessagesConfig.RACE_START_ADDED.replace("%number%", String.valueOf(track.getGrid().size())));
    }

    /**
     * Removes the last checkpoint.
     */
    public static void undo(@NotNull Player player, @NotNull RaceTrack track) {
        if (track.getCheckpoints().isEmpty()) return;
        // Stopped before, a running race must never see less checkpoints
        Main.races.stop(track);
        track.getCheckpoints().remove(track.getCheckpoints().size() - 1);
        Main.races.onRouteChange(track, player);
        player.sendMessage(Main.prefix + MessagesConfig.RACE_CHECKPOINT_REMOVED);
    }

    private static @Nullable Checkpoint getPlace(Player player, RaceTrack track, double width) {
        if (!player.getWorld().equals(track.getWorld())) {
            player.sendMessage(Main.prefix + MessagesConfig.RACE_TOO_FAR);
            return null;
        }
        Location location = player.getLocation();
        VehicleEntity vehicle = player.getVehicle() == null ? null : QualityArmoryVehicles.getVehicleEntityByEntity(player.getVehicle());
        if (vehicle != null && vehicle.getDriverSeat() != null) {
            location = vehicle.getDriverSeat().getLocation();
            location.setYaw((float) Math.toDegrees(vehicle.getAngleRotation()));
        }
        return new Checkpoint(round(location.getX()), round(location.getY()), round(location.getZ()), Math.round(location.getYaw() / 5) * 5, width);
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100d;
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        List<String> options = new ArrayList<>();
        if (Main.races == null) return options;
        boolean admin = sender.hasPermission(RaceManager.PERM_ADMIN);
        if (args.length == 1) {
            options.addAll(PLAYER);
            if (admin) options.addAll(ADMIN);
        } else if (args.length == 2 && !args[0].equalsIgnoreCase("create")) {
            for (RaceTrack track : Main.races.getTracks()) options.add(track.getName());
        } else if (args.length == 3 && admin && args[0].equalsIgnoreCase("vehicle")) {
            options.add("any");
            for (AbstractVehicle type : Main.vehicleTypes) options.add(type.getName());
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(last)).collect(Collectors.toList());
    }
}
