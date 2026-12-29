package me.zombie_striker.qav.command.subcommands;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.command.QAVCommand;
import me.zombie_striker.qav.command.SubCommand;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.qamini.EconHandler;
import me.zombie_striker.qav.stations.Station;
import me.zombie_striker.qav.stations.StationManager;
import me.zombie_striker.qav.stations.StationType;
import org.bukkit.block.Block;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Location;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * /qav station: buys and places the fuel pumps and the mechanics.
 */
public class StationCommand extends SubCommand {
    private static final List<String> TYPES = Arrays.asList("fuel", "mechanic");

    public StationCommand(QAVCommand command) {
        super(command);
    }

    @Override
    public String getName() {
        return "station";
    }

    @Override
    public @Nullable String getDescription(@NotNull CommandSender sender) {
        if (Main.stations == null) return null;
        if (sender.hasPermission(StationManager.PERM_ADMIN)) return " <buy|give|create|remove|list> : " + MessagesConfig.COMMAND_STATION_DESCRIPTION;
        return EconHandler.isVault() && sender.hasPermission(StationManager.PERM_BUY) ? " buy <fuel|mechanic> : " + MessagesConfig.COMMAND_STATION_DESCRIPTION : null;
    }

    @Override
    public void perform(CommandSender sender, String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        boolean buy = action.equals("buy");
        if (Main.stations == null || !sender.hasPermission(buy ? StationManager.PERM_BUY : StationManager.PERM_ADMIN)) {
            sender.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_NO_PERM);
            return;
        }

        if (action.equals("list")) {
            for (Station station : Main.stations.getStations()) {
                Location location = station.getLocation();
                if (location == null) continue;
                sender.sendMessage(station.getType().getName() + ChatColor.GRAY + " " + location.getWorld().getName() + " " + location.getBlockX() + " "
                        + location.getBlockY() + " " + location.getBlockZ() + " " + station.getOwnerName());
            }
            return;
        }
        if (action.equals("give")) {
            Player target = args.length < 2 ? null : Bukkit.getPlayer(args[1]);
            StationType type = args.length < 3 ? null : StationType.parse(args[2]);
            if (target == null || type == null) {
                sender.sendMessage(Main.prefix + " /qav station give <player> <fuel|mechanic>");
                return;
            }
            give(target, type);
            return;
        }
        if (!(sender instanceof Player)) {
            sender.sendMessage(Main.prefix + MessagesConfig.COMMANDMESSAGES_ONLY_PLAYERs);
            return;
        }

        Player player = (Player) sender;
        if (action.equals("remove")) {
            Block block = player.getTargetBlock(null, 6);
            Station station = Main.stations.getStation(block);
            if (station == null) player.sendMessage(Main.prefix + MessagesConfig.STATION_LOOK);
            else Main.stations.remove(station);
            return;
        }

        StationType type = args.length < 2 ? null : StationType.parse(args[1]);
        if (type == null || !(buy || action.equals("create"))) {
            help(sender);
            return;
        }
        if (action.equals("create")) {
            Block block = player.getTargetBlock(null, 6);
            if (block.getType() == Material.AIR || !StationManager.hasSpace(block.getRelative(0, 1, 0)))
                player.sendMessage(Main.prefix + MessagesConfig.STATION_NO_SPACE);
            else Main.stations.create(block.getRelative(0, 1, 0), player, type, null);
            return;
        }

        if (!EconHandler.isVault() || type.getCost() < 0) {
            player.sendMessage(Main.prefix + MessagesConfig.STATION_NOT_FOR_SALE);
        } else if (!EconHandler.hasEnough(type.getCost(), player)) {
            player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NOT_ENOUGH_MONEY);
        } else {
            EconHandler.pay(type.getCost(), player);
            give(player, type);
            player.sendMessage(Main.prefix + MessagesConfig.STATION_BOUGHT.replace("%station%", type.getName()).replace("%price%", String.valueOf(type.getCost())));
        }
    }

    private static void give(Player player, StationType type) {
        ItemStack item = type.createItem();
        QualityArmoryVehicles.giveOrDrop(player.getInventory(), player.getLocation(), item);
    }

    @Override
    public List<String> complete(CommandSender sender, String[] args) {
        if (Main.stations == null) return new ArrayList<>();
        boolean admin = sender.hasPermission(StationManager.PERM_ADMIN);
        List<String> options = new ArrayList<>();
        if (args.length == 1) options = admin ? Arrays.asList("buy", "give", "create", "remove", "list") : Collections.singletonList("buy");
        else if (args.length == 2 && admin && args[0].equalsIgnoreCase("give"))
            options = Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        else if (args.length == (args[0].equalsIgnoreCase("give") ? 3 : 2)) options = TYPES;

        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(last)).collect(Collectors.toList());
    }
}
