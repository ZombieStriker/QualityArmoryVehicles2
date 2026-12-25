package me.zombie_striker.qav;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.editor.EditorElement;
import me.zombie_striker.qav.editor.EditorStat;
import me.zombie_striker.qav.upgrades.Livery;
import me.zombie_striker.qav.upgrades.Upgrade;
import me.zombie_striker.qav.util.HotbarMessager;
import me.zombie_striker.qav.util.SchedulerUtil;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

public class MessagesConfig {

	public static String MENU_OVERVIEW_TITLE = "&6%cartype%:&f Overview";
	public static String MENU_ADD_ALLOWED_TITLE = "&6%cartype%:&f Add To Whitelist";
	public static String MENU_REMOVE_ALLOWED_TITLE = "&6%cartype%:&f Remove From Whitelist";
	public static String MENU_PASSAGER_SEATS_TITLE = "&6%cartype%:&f Empty Seats";
	public static String MENU_FUELTANK_TITLE = "&6%cartype%:&f Check Fuel";
	public static String MENU_SHOP_TITLE = "&6Vehicle shop";
	public static String MENU_GARAGE_TITLE = "&6Your vehicles";
	public static String MENU_OTHER_GARAGE_TITLE = "&6%s's vehicles";
	public static String MENU_TRAM_TRACKS_TITLE = "&8Tram Tracks";
	public static String MENU_TRAM_EDIT_TITLE = "&8Edit Track";
	public static String MENU_TRAM_STOPS_TITLE = "&8Track Stops";
	public static String MENU_TRAM_TRAINS_TITLE = "&8Track Trains";
	public static String ICON_ADD_WHITELIST = "&7Add player to whitelist";
	public static String ICON_REMOVE_WHITELIST = "&7Remove player from whitelist";
	public static String ICON_CHECK_FUEL = "&7Check Fueltank";
	public static String ICON_PICKUP = "&7Pickup Vehicle";
	public static String ICON_TRUNK = "&7Open Trunk";
	public static String ICON_HEALTH = "&7Vehicle's Health:";
	public static String ICON_OWNERSHIP = "&7Remove Ownership";
	public static String ICON_ISPUBLIC = "&7Open to the public [%public%&7]";
	public static String ICON_PASSAGERS = "&7Enter a seat";
	public static String ICON_PASSAGERS_FULL = "&7Seat taken by &6&n%name%";
	public static String ICON_PASSAGERS_EMPTY = "&aEmpty";
	public static String ICONLORE_LIST_WHITELIST = "&7Currently whitelisted:";
	public static String ICONLORE_PUBLIC = "&7Public vehicles allow all players to ride as passengers.";
	public static String ICONLORE_PICKUP_OWNER = "&7Only available for owner";
	public static String ICONLORE_PICKUP_TRUNK = "&7All items in trunk will be given to the player or dropped";
	public static String ICONLORE_LIST_FUEL = "&fFuel In tank: ";
	public static String ICONLORE_TRUNK_CONTAINS = "&fContains:";
	public static String ICONLORE_HEALTH_FORMAT = "&c%health% &7/ &c%maxhealth%";
	public static String MENU_TUNING_TITLE = "&6%cartype%:&f Tuning";
	public static String MENU_PAINT_TITLE = "&6%cartype%:&f Paint shop";
	public static String MENU_TRUNK_TITLE = "%cartype%: Trunk";
	public static String MENU_BACK = "&7Back";
	public static String ICON_TUNING = "&bTuning";
	public static String ICONLORE_TUNING = "&7Upgrade the parts of this vehicle";
	public static String ICON_PAINT = "&dPaint shop";
	public static String ICONLORE_PAINT = "&7Change the color and the livery";
	public static String ICON_PLATE = "&eLicense plate";
	public static String ICONLORE_PLATE = "&7Click to change it";
	public static String ICONLORE_PICKUP_GARAGE = "&7It returns to your garage with everything inside";
	public static String PLATE_CHAT = "&e Write the new license plate in the chat";
	public static String PLATE_INVALID = "&c Use up to %max% letters, numbers, spaces and dashes";
	public static String PROMPT_CANCEL = "&7 Write \"cancel\" to stop";
	public static String UPGRADE_UNAVAILABLE = "&8Not available on this vehicle";
	public static String UPGRADE_BONUS = "&a%bonus% &7every level";
	public static String UPGRADE_LEVEL = "&7Level &f%level%&7/&f%max%";
	public static String UPGRADE_INSTALLED = "&aInstalled";
	public static String UPGRADE_MAX = "&aFully upgraded";
	public static String STATION_FUEL = "Fuel pump";
	public static String STATION_MECHANIC = "Mechanic";
	public static String STATION_FUEL_UNIT = " L";
	public static String STATION_MECHANIC_UNIT = "%";
	public static String STATION_PRICE = "$%price%";
	public static String STATION_ITEM = "&6%station%";
	public static String STATION_ITEM_LORE = "&7Place it to open your own station";
	public static String STATION_BUY = "&6Buy %amount%";
	public static String STATION_NOT_NEEDED = "&aNothing to do";
	public static String STATION_NO_VEHICLE = "&cPark a vehicle next to the station";
	public static String STATION_NOT_ATTACHED = "&cAttach the nozzle to a vehicle first";
	public static String STATION_NOZZLE_TAKEN = " &7Right click a vehicle to attach the nozzle, or the pump to put it back.";
	public static String STATION_NOZZLE_RETURNED = " &7The nozzle is back in the pump.";
	public static String STATION_NOZZLE_EXIT = " &cGet out of the vehicle to take the nozzle.";
	public static String STATION_NO_TANK = " &cThis vehicle does not need fuel.";
	public static String STATION_TANK_FULL = " &aThe tank is already full.";
	public static String STATION_TOO_FAR = " &cThe hose does not reach it. Park the vehicle closer to the pump.";
	public static String STATION_DONE = " &aDone!";
	public static String STATION_STOPPED = " &cThe station has been removed.";
	public static String STATION_MOVED = " &cThe vehicle left the station.";
	public static String STATION_PRICE_CHANGED = " &cThe price of the station has changed.";
	public static String STATION_EMPTY = " &cOut of stock";
	public static String STATION_RECEIPT = " &7Received &f%amount%&7 for &f$%price%";
	public static String STATION_BUSY = " &cThe station is already in use.";
	public static String STATION_MANAGE = "&6Manage the station";
	public static String STATION_SET_PRICE = "&6Change the price";
	public static String STATION_PRICE_PROMPT = " Write the new price, from 0 to %max%";
	public static String STATION_STOCK = "&6Stock: &f%stock%";
	public static String STATION_DEPOSIT_FUEL = "&7Click the fuel in your inventory to add it";
	public static String STATION_DEPOSIT_PARTS = "&7Click the iron in your inventory to add it";
	public static String STATION_EARNINGS = "&6Earnings: &f$%price%";
	public static String STATION_WITHDRAW = "&7Click to withdraw";
	public static String STATION_REMOVE = "&cRemove the station";
	public static String STATION_REMOVE_CONFIRM = "&cClick again to remove it, the stock is lost";
	public static String STATION_PROTECTED = " &cYou can not do this here.";
	public static String STATION_NO_SPACE = " &cThere is not enough space, a station is two blocks high.";
	public static String STATION_PLACED = " &aYour station is ready. Sneak and right click it to add the stock and choose the price.";
	public static String STATION_LOOK = " &cLook at a station.";
	public static String STATION_NOT_FOR_SALE = " &cStations are not for sale.";
	public static String STATION_BOUGHT = " &aYou bought a %station% for $%price%.";
	public static String COMMAND_STATION_DESCRIPTION = "Fuel pumps and mechanics";
	public static String MENU_RACES = "&6Races";
	public static String COMMAND_RACE_DESCRIPTION = "Join and manage the races";
	public static String RACE_JOINED = " &f%player%&7 joined the race &8(%players%/%max%)";
	public static String RACE_LEFT = " &f%player%&7 left the race";
	public static String RACE_ANNOUNCE = " &f%player%&7 is looking for opponents! Join with &6/qav race join %race%";
	public static String RACE_BAR_WAITING = "&6%race% &8| &7Waiting for players &f%players%/%min%";
	public static String RACE_BAR_LOBBY = "&6%race% &8| &7Starts in &f%seconds%s &8| &7Players &f%players%/%max%";
	public static String RACE_BAR_READY = "&6%race% &8| &fGet ready!";
	public static String RACE_BAR = "&7Lap &f%lap%/%laps%  &8|  &6%position%&7/%racers%  &8|  &f%time%  &8|  &e%arrow% &f%distance%m";
	public static String RACE_POSITION = "#%position%";
	public static String RACE_GO = "&a&lGO!";
	public static String RACE_LAP = "&6Lap %lap%/%laps%";
	public static String RACE_LAST_LAP = "&c&lLast lap!";
	public static String RACE_OUT = "&cGet back in your vehicle: %seconds%s";
	public static String RACE_FINISH = "&6&l%position%";
	public static String RACE_RECORD = "&dTrack record!";
	public static String RACE_PERSONAL_RECORD = "&bPersonal best!";
	public static String RACE_FINISHED = " &f%player%&7 finished &6%position%&7 in &f%time%";
	public static String RACE_RETIRED = " &f%player%&7 is out of the race";
	public static String RACE_CANCELLED = " &cThe race has been cancelled";
	public static String RACE_RESULTS = "&6&lResults of %race%";
	public static String RACE_RESULT = "&6%position% &f%player% &8(%vehicle%&8) &7%time% %lap%";
	public static String RACE_DNF = "&cDid not finish";
	public static String RACE_PRIZE = " &aYou won $%amount%";
	public static String RACE_NOT_READY = "&cThis race needs a starting place and a checkpoint, or two checkpoints for more than one lap";
	public static String RACE_NEED_VEHICLE = " &cYou must be driving a vehicle";
	public static String RACE_WRONG_VEHICLE = " &cThis race is only for: &f%vehicle%";
	public static String RACE_TOO_FAR = " &cGet closer to the start of the race";
	public static String RACE_NO_MONEY = " &cYou need $%amount% to race";
	public static String RACE_ALREADY = " &cYou are already in a race";
	public static String RACE_FULL = " &cThe race is full or has already started";
	public static String RACE_NOT_RACING = " &cYou are not in a race";
	public static String RACE_UNKNOWN = " &cThis race does not exist";
	public static String RACE_INVALID_NAME = " &cThe name is already used or has invalid characters";
	public static String RACE_INVALID_NUMBER = " &cInvalid number";
	public static String RACE_CREATED = " &aCreated %race%. &7Stand where the vehicles start and use &f/qav race start %race%&7, then drive the track and use &f/qav race checkpoint %race%&7. The last one is the finish line";
	public static String RACE_SAVED = " &aSaved";
	public static String RACE_CHECKPOINT_ADDED = " &aAdded the checkpoint %number%";
	public static String RACE_CHECKPOINT_REMOVED = " &aRemoved the last checkpoint";
	public static String RACE_START_ADDED = " &aAdded the starting place %number%";
	public static String RACE_OPEN = "&eClick to open";
	public static String RACE_INFO = "&7Laps: &f%laps% &8| &7Checkpoints: &f%checkpoints% &8| &f%length%m";
	public static String RACE_INFO_VEHICLE = "&7Only for: &f%vehicle%";
	public static String RACE_INFO_MONEY = "&7Entry: &f$%fee% &8| &7Prize: &f$%prize% + entries";
	public static String RACE_INFO_RECORD = "&7Record: &d%time% &7by &f%player%";
	public static String RACE_INFO_PLAYERS = "&7Waiting: &a%players%";
	public static String RACE_INFO_RUNNING = "&cStarted &7with &f%players%";
	public static String RACE_BEST = "&6Best times";
	public static String RACE_NO_RECORDS = "&7Nobody has finished it yet";
	public static String RACE_OWN_RECORD = "&7Your best: &b%time%";
	public static String RACE_JOIN = "&aJoin the race";
	public static String RACE_LEAVE = "&cLeave the race";
	public static String RACE_SET_LAPS = "&6Laps: ";
	public static String RACE_SET_MIN = "&6Players needed: ";
	public static String RACE_SET_FEE = "&6Entry fee: ";
	public static String RACE_SET_PRIZE = "&6Prize: ";
	public static String RACE_SET_LORE = "&7Click to change it";
	public static String RACE_ADD = "&6Edit the track";
	public static String RACE_ADD_LORE = "&7Left click: add a checkpoint here\n&7Right click: add a starting place here\n&7Shift click: remove the last checkpoint\n&cThe best times are deleted";
	public static String RACE_PREVIEW = "&6Show the gates";
	public static String RACE_DELETE = "&cDelete the race";
	public static String RACE_DELETE_CONFIRM = "&c&lClick again to delete it";
	public static String EDITOR_TITLE = "&6Editor: %vehicle%";
	public static String COMMAND_EDITOR_DESCRIPTION = "Edits the seats, the hitbox, the attachments and the numbers of a vehicle";
	public static String EDITOR_LOOK = " &cLook at a vehicle";
	public static String EDITOR_NO_FILE = " &cThis vehicle does not have a file";
	public static String EDITOR_BUSY = " &f%player%&c is already editing this vehicle";
	public static String EDITOR_HELP = " &aYou are editing the vehicle\n&e[Mouse wheel] &7moves the selected part, slower with &e[Shift]\n&e[F] &7changes the direction\n&e[Left click] &7opens the menu, where you can save";
	public static String EDITOR_HUD = "&e[F] &7next &e[Click] &7menu";
	public static String EDITOR_HUD_EMPTY = "&e[Click] &7menu";
	public static String EDITOR_SAVED = " &aThe vehicle has been saved";
	public static String EDITOR_DISCARDED = " &7The changes have been discarded";
	public static String EDITOR_ERROR = " &cCould not save the vehicle, check the console";
	public static String EDITOR_SAVE = "&aSave and exit";
	public static String EDITOR_DISCARD = "&cDiscard and exit";
	public static String EDITOR_DISCARD_LORE = "&7Hold shift if there are changes";
	public static String EDITOR_ADD_SEAT = "&6Add a passenger seat";
	public static String EDITOR_ADD_BOX = "&6Add a hitbox";
	public static String EDITOR_ADD_ATTACHMENT = "&6Add an attachment";
	public static String EDITOR_ASK_ATTACHMENT = " Write the type and the id of the model, for example: wheel 44";
	public static String EDITOR_HERE = "&6Bring here";
	public static String EDITOR_HERE_LORE = "&7Moves the selected part where you are standing";
	public static String EDITOR_VALUE = "&6Write the position";
	public static String EDITOR_VALUE_LORE = "&7Changes the selected direction of the selected part";
	public static String EDITOR_SELECT = "&eClick to select";
	public static String EDITOR_ELEMENT_LORE = "&eLeft click: select\n&eRight click: copy to the other side\n&cShift click: remove";
	public static final Map<EditorElement.Kind, String> EDITOR_KINDS = new EnumMap<>(EditorElement.Kind.class);
	public static final Map<EditorElement.Axis, String> EDITOR_AXES = new EnumMap<>(EditorElement.Axis.class);
	public static final Map<EditorStat, String> EDITOR_STATS = new EnumMap<>(EditorStat.class);
	public static String TORPEDO_WATER = "&cTorpedoes can only be launched under the water";
	public static String TORPEDO_EMPTY = "&cPut some TNT in the trunk to launch torpedoes";
	public static String HUD_GEAR = " &8| &6Gear: &f%gear% &7(%rpm%%) &a%shift%";
	public static String HUD_GEAR_HINT = " &7This vehicle has manual gears: change them with the &6mouse wheel&7. [S] only brakes, use &6R&7 to go back.";
	public static String EDITOR_GEARS = "&6Manual gears";
	public static String HUD_AIR = " &8| &fOxygen: &b%air%";
	public static String TRACTOR_MODE = "&6Implement: &f%mode%";
	public static String TRACTOR_FARM = "Harvest and plant";
	public static String TRACTOR_PLOW = "Plow";
	public static String TRACTOR_RAISED = "Raised";
	public static String UPGRADE_BUY = "&6Upgrade: %upgrade%";
	public static String PAINT_PREVIEW = "&7This is how it will look";
	public static String PAINT_COLOR = "&fMain color";
	public static String PAINT_ACCENT = "&fLivery color";
	public static String PAINT_SELECT = "&7Click to choose it";
	public static String PAINT_RESET = "&cOriginal look";
	public static String PAINT_CUSTOM = "&eAny color";
	public static String PAINT_CUSTOM_LORE = "&7Write a color code in the chat";
	public static String PAINT_CUSTOM_CHAT = "&e Write a color in the chat, like #FF8800";
	public static String PAINT_CUSTOM_INVALID = "&c That is not a color. Example: #FF8800";
	public static String PAINT_SWITCH = "&7Click to switch between main and livery color";
	public static String PAINT_APPLY = "&aPaint the vehicle";
	public static String STAT_SPEED = "&7Speed ";
	public static String STAT_HEALTH = "&7Health ";
	public static String STAT_HANDLING = "&7Handling ";
	public static String STAT_TRUNK = "&7Trunk ";
	public static String STAT_SEATS = "&7Seats: ";
	public static String STAT_DISTANCE = "&7Travelled: ";
	public static final Map<Upgrade, String> UPGRADE_NAMES = new EnumMap<>(Upgrade.class);
	public static final Map<Upgrade, String> UPGRADE_LORE = new EnumMap<>(Upgrade.class);
	public static final Map<Livery, String> LIVERY_NAMES = new EnumMap<>(Livery.class);
	public static String ICONLORE_COST = "&7Cost: ";
	public static String ICONLORE_GARAGE_CALLBACK = "&aIn the world &7- Click to call it back";
	public static String ICONLORE_currentowner = "&7Current owner: &6&n%owner%";
	public static String ICONLORE_PASSAGERS_DRIVERSEAT = "&aDriver Seat";
	public static String MESSAGE_ADD_PLAYER_WHITELIST = " Added player &6&n%name%&7 to whitelist";
	public static String MESSAGE_REMOVE_PLAYER_WHITELIST = " Removed player &6&n%name%&7 from whitelist";
	public static String MESSAGE_PICKUP_DROPPED = " There were too many items in the trunk. Some items have been dropped to the floor.";
	public static String MESSAGE_BLACKLIST_WORLD = "&c You are not allowed to place vehicles in this world.";
	public static String MESSAGE_BLACKLIST_PLACE = "&c You are not allowed to place vehicles in this place.";
	public static String MESSAGE_NOW_OWN_CAR = " You are now the owner of this &6&n%car%";
	public static String MESSAGE_BOUGHT_CAR = " You have bought &6%car%&7 for &6$%price%";
	public static String MESSAGE_NOT_ENOUGH_MONEY = "&c You do not have enough money!";
	public static String MESSAGE_TOO_MANY_VEHICLES = "&c You have too many vehicles spawned! Pick up some of your vehicles to use this one.";
	public static String MESSAGE_TOO_MANY_VEHICLES_Type = "&c You have spawned too many vehicles!";
	public static String MESSAGE_NO_PERM_DRIVE = "&c You do not have permission to drive this vehicle.";
	public static String MESSAGE_NO_OWNER_NOW = " This vehicle is now public. Anyone can drive it or pick it up.";
	public static String MESSAGE_CannotPickupWhileInVehicle = "&c You cannot pickup vehicles that are being driven.";
	public static String MESSAGE_HOTBAR_OUTOFFUEL = " Your vehicle is out of fuel. Find coal and Shift-click the car";
	public static String MESSAGE_REPAIR = " Your vehicle has been repaired successfully.";
	public static String MESSAGE_HITCH_NO_ANIMAL = "&c This carriage has no animal hitched. Lead a horse next to it and right-click the carriage.";
	public static String MESSAGE_HITCH_HITCHED = " Hitched &6%amount%&7 animal(s) to the carriage (&6%total%&7/&6%max%&7).";
	public static String MESSAGE_HITCH_UNHITCHED = " Unhitched &6%amount%&7 animal(s) from the carriage.";
	public static String MESSAGE_HITCH_NONE_NEARBY = "&c Lead a horse close to the carriage and right-click it to hitch the horse.";
	public static String MESSAGE_HITCH_NOT_TAMED = "&c Only tamed animals can be hitched.";
	public static String MESSAGE_HITCH_NOT_OWNER = "&c You can only hitch animals you have tamed.";
	public static String MESSAGE_HITCH_FULL = "&c There is no free hitch point on this carriage.";
	public static String MESSAGE_HITCH_NOT_ALLOWED = "&c You are not allowed to hitch animals to this carriage.";
	public static String MESSAGE_HITCH_NO_PERMISSION = "&c You do not have permission to hitch animals.";
	public static String MESSAGE_HITCH_UNSUPPORTED = "&c Hitching animals is not supported on this server version.";
	public static String MESSAGE_HITCH_ANIMAL_LOST = "&c One of the animals pulling your carriage has been lost!";
	public static String MESSAGE_HITCH_CANNOT_INTERACT = "&c This animal is hitched to a carriage. Unhitch it first.";
	public static String ICON_UNHITCH = "&7Unhitch animals";
	public static String ICONLORE_UNHITCH = "&7Hitched animals: &6%total%&7/&6%max%";
	public static String MESSAGE_ACTIOBAR_MOVE = "&6Vehicle: &f%type% | &6Fuel: &f%fuel% | &6Speed: &f%speed%km/h";
	public static String MESSAGE_TRAM_SELECT_STOP = " &7Left-click a rail block to add the next station. Type &f/qav tracks cancel&7 to exit.";
	public static String MESSAGE_TRAM_STOP_PROMPT = " &7Enter dwell time (seconds):";
	public static String MESSAGE_TRAM_STOP_ADDED = " &aAdded stop &f%name%&a (%seconds%s).";
	public static String MESSAGE_TRAM_TRACK_NOT_FOUND = "&c Track not found: &f%track%";
	public static String MESSAGE_TRAM_TRACK_NOT_FOUND_GENERIC = "&c Track not found.";
	public static String MESSAGE_TRAM_SAVE_FAILED = "&c Failed to save tracks.yml. Check console.";
	public static String MESSAGE_TRAM_DWELL_RANGE = "&c Please enter a number between 0 and 3600.";
	public static String MESSAGE_TRAM_DWELL_INVALID = "&c Please enter a valid integer.";
	public static String MESSAGE_TRAM_PLAYERS_ONLY = "&c Players only.";
	public static String MESSAGE_TRAM_DEFAULT_STOP_NAME = "Station %index%";
	public static String MESSAGE_TRAM_STOP_NAME_PROMPT = " &7Enter station name (or leave blank for default):";
	public static String MESSAGE_TRAM_TITLE_CURRENT_STOP = "&eCurrent stop: &f%current%";
	public static String MESSAGE_TRAM_TITLE_NEXT_STOP = "&7Next stop: &f%next%";
	public static String MESSAGE_TRAM_TITLE_LAST_STOP = "&7Last stop";
	public static String TRAM_CANCEL_KEYWORD = "cancel";
	public static String COMMAND_TRAM_DESCRIPTION = " : Manage train tracks";
	public static String COMMAND_TRAM_CONSOLE_HINT = "&7 Use &f/qav tracks list&7 or &f/qav tracks create <id>";
	public static String COMMAND_TRAM_UNKNOWN_SUBCOMMAND = "&c Unknown subcommand. Try: /qav tracks menu|list|create|delete|edit|assigntrain|start|stop|cancel";
	public static String COMMAND_TRAM_USAGE_CREATE = "&c Usage: /qav tracks create <id>";
	public static String COMMAND_TRAM_TRACK_ALREADY_EXISTS =  "&c A track with that id already exists.";
	public static String COMMAND_TRAM_TRACK_CREATED = "&a Created track &f%track%&a in world &f%world%";
	public static String COMMAND_TRAM_USAGE_DELETE = "&c Usage: /qav tracks delete <id>";
	public static String COMMAND_TRAM_NO_TRACK_WITH_ID = "&c No track exists with id &f%track%";
	public static String COMMAND_TRAM_TRACK_DELETED = "&e Deleted track &f%track%";
	public static String COMMAND_TRAM_TRACKS_LIST = "&7 Tracks: &f%tracks%";
	public static String COMMAND_TRAM_TRACKS_LIST_EMPTY = "(none)";
	public static String COMMAND_TRAM_USAGE_SET_RUNNING = "&c Usage: /qav tracks %action% <id>";
	public static String COMMAND_TRAM_TRACK_STARTED = "&a Started track &f%track%";
	public static String COMMAND_TRAM_TRACK_STOPPED = "&e Stopped track &f%track%";
	public static String COMMAND_TRAM_USAGE_EDIT = "&c Usage: /qav tracks edit <id>";
	public static String COMMAND_TRAM_USAGE_ASSIGNTRAIN = "&c Usage: /qav tracks assigntrain <id> <type> [spawnDelaySeconds]";
	public static String COMMAND_TRAM_ASSIGNTRAIN_INVALID_DELAY = "&c Spawn delay must be an integer from 0 to 86400 (seconds).";
	public static String COMMAND_TRAM_NO_VEHICLE_FOUND = "&c The specified vehicle does not exist";
	public static String COMMAND_TRAM_VEHICLE_NOT_TRAIN = "&c That vehicle is not a train.";
	public static String MESSAGE_TRAM_ASSIGN_PREVIEW_HINT = " &7Preview at the first stop: &fClick&7 to rotate. Run the &fsame assigntrain command again&7 to save, or &f/qav tracks cancel&7 to discard.";
	public static String MESSAGE_TRAM_ASSIGN_CONFIRMED = " &aSaved &f%train%&a on &f%track%&a (delay &f%delay%s&a, facing &f%dir%&a).";
	public static String MESSAGE_TRAM_ASSIGN_NEED_STOPS = "&c Add at least one stop to this track before assigning a train.";
	public static String MESSAGE_TRAM_ASSIGN_SPAWN_FAILED = "&c Could not spawn the preview train (blocked or invalid location).";
	public static String MESSAGE_TRAM_ASSIGN_ROTATED = " &7Facing: &f%dir%&7 — run &fassigntrain&7 again with the same arguments to save.";
	public static String MESSAGE_TRAM_DIR_SOUTH = "South";
	public static String MESSAGE_TRAM_DIR_EAST = "East";
	public static String MESSAGE_TRAM_DIR_NORTH = "North";
	public static String MESSAGE_TRAM_DIR_WEST = "West";
	public static String COMMAND_TRAM_CANCEL = "&7 Stopped track creation.";
	public static String MENU_TRAM_LABEL_STOPS = "&bStops";
	public static String MENU_TRAM_LORE_STOPS_DESCRIPTION = "&7Manage stations along the route (visit order).";
	public static String MENU_TRAM_LABEL_TRAINS = "&bTrains";
	public static String MENU_TRAM_LORE_TRAINS_DESCRIPTION = "&7Assign multiple trains to this track.";
	public static String MENU_TRAM_LABEL_LOOPING = "&bLooping";
	public static String MENU_TRAM_LORE_LOOPING_DESCRIPTION = "&7Toggle whether this track loops.";
	public static String MENU_TRAM_LORE_CURRENT = "&7Current: &f%value%";
	public static String MENU_TRAM_BACK = "&cBack";
	public static String MENU_TRAM_LOOP_ENABLED = "enabled";
	public static String MENU_TRAM_LOOP_DISABLED = "disabled";
	public static String MESSAGE_TRAM_LOOP_STATUS = "&7Looping is now &f%state%";
	public static String MENU_TRAM_STOP_ID = "&7Stop ID: &f%id%";
	public static String MENU_TRAM_STOP_ORDER = "&7Order: &f%order%";
	public static String MENU_TRAM_STOP_BLOCK = "&7Block: &f%x%, %y%, %z%";
	public static String MENU_TRAM_STOP_DWELL = "&7Dwell: &f%seconds%s";
	public static String MENU_TRAM_REMOVE_HINT = "&eRight-click to remove";
	public static String MENU_TRAM_TRAIN_STATION = "&7Station: &f%station%";
	public static String MENU_TRAM_TRAIN_STATION_UNKNOWN = "&8—";
	public static String MENU_TRAM_ADD_STOP = "&aAdd stop";
	public static String MENU_TRAM_ADD_STOP_LORE = "&7Click to start station selection mode.";
	public static String MENU_TRAM_ADD_TRAIN = "&aAdd train";
	public static String MENU_TRAM_ADD_TRAIN_LORE = "&7Use: &f/qav tracks assigntrain <id> <type> [delaySeconds]&7 — preview, right-click to face, same command to confirm.";
	public static String MENU_TRAM_TRAIN_SPAWN_DELAY = "&7Spawn delay: &f%delay%s";
	public static String MENU_TRAM_TRAIN_FACING = "&7Facing: &f%dir%";
	public static String MENU_TRAM_ADD_TRAIN_CHAT = " &7Use &f/qav tracks assigntrain %track%";
	public static String MENU_TRAM_TRACK_ID = "&7ID: &f%id%";
	public static String MENU_TRAM_TRACK_WORLD = "&7World: &f%world%";
	public static String MENU_TRAM_TRACK_STOPS = "&7Stops: &f%count%";
	public static String MENU_TRAM_TRACK_TRAINS = "&7Trains: &f%count%";
	public static String MENU_TRAM_EDIT_HINT = "&eLeft-click to edit";
	public static String MENU_TRAM_CREATE_TRACK = "&aCreate Track";
	public static String MENU_TRAM_CREATE_TRACK_LORE = "&7Use: &f/qav tracks create <id>";
	public static String MENU_TRAM_CREATE_TRACK_CHAT = " &7Create with &f/qav tracks create <id>";
	public static String subcommand_GiveVehicle = " <car> <?:player>: Gives you or another player a car";
	public static String subcommand_SpawnVehicle = " <car> : Spawns a car at your location";
	public static String subcommand_RemoveVehicle = " <car> : Removes all vehicles of a type";
	public static String subcommand_list = " : Get loaded vehicles list";
	public static String subcommand_removeNearbyVehicles = " <distance> : Removes all cars nearby";
	public static String subcommand_setAsPass = " <id> : Sets the player as a passenger for the closest car. (Seats start at 0)";
	public static String subcommand_Shop = " : Opens the vehicle shop";
	public static String subcommand_garage = " : Opens the player's garage";
	public static String subcommand_callbackAll = " <radius> : Callback all vehicles you own in the world";
	public static String subcommand_callback = " <radius> : Callback all vehicles you own within a radius";
	public static String subcommand_addToWhitelist = " <player>: Adds the player to the vehicle's whitelist";
	public static String subcommand_removeFromWhitelist = " <player>: Removes the player to the vehicle's whitelist";
	public static String subcommand_registerfuel = " <ticks of fuel>: Registers the item in the player's main hand as a fuel";
	public static String subcommand_debug = " : ADMIN ONLY: Starts the debug messages.";
	private static File messagesymlfile = new File(QualityArmoryVehicles.getPlugin().getDataFolder(), "messages.yml");
	private static FileConfiguration messagesyml;
	private static boolean forceUpdate = false;

	public static String COMMANDMESSAGES_RELOAD = " Reloaded config and vehicle files in &6&n%time%ms";
	public static String COMMANDMESSAGES_NO_PERM = "&c You do not have permission to use this command.";
	public static String COMMANDMESSAGES_ONLY_PLAYERs = "&c Only players can use this command.";
	public static String COMMANDMESSAGES_VALID_VEHICLE = "&c The name provided is not of a registered vehicle.";
	public static String COMMANDMESSAGES_REMOVE_BUGGED = " Removed all bugged vehicles from your world.";
	public static String COMMANDMESSAGE_CALLBACKALL = " &7All &6&n%count%&7 vehicles have been returned to their owners.";
	public static String COMMANDMESSAGE_CALLBACK = " Called back all vehicles within a &6&n%radius%&7 radius of the player.";
	public static String COMMANDMESSAGES_TEXTURE = " Click here to download the resource pack";
	public static String COMMANDMESSAGES_NO_VEHICLE = "&c You have to ride a vehicle to perform this command.";
	public static String COMMANDMESSAGES_WHITELIST_OVERRIDE = " You have toggled whitelist override.";
	public static String COOLDOWN = " You have to wait &6&n%time%ms&7 before performing this action again.";
	public static String NEXT_PAGE = "&aNext Page";
	public static String PREV_PAGE = "&cPrevious Page";
	public static String RESOURCEPACK_TITLE = "&a&lDownloading Resourcepack...";
	public static String RESOURCEPACK_SUBTITLE = "&fAccept the resourcepack to see the custom items";
	public static String RESOURCEPACK_CRASH = " In case the resourcepack crashes your client, reject the request and use &6&n/qav getresourcepack&7 to get the resourcepack.";

	public static void init() {
		messagesyml = YamlConfiguration.loadConfiguration(messagesymlfile);

		subcommand_GiveVehicle = (
				a("Commands.givevehicle", subcommand_GiveVehicle));
		subcommand_SpawnVehicle = (
				a("Commands.spawnvehicle", subcommand_SpawnVehicle));
		subcommand_removeNearbyVehicles = (
				a("Commands.removenearby", subcommand_removeNearbyVehicles));
		subcommand_RemoveVehicle = (
				a("Commands.removeVehicle", subcommand_RemoveVehicle));
		subcommand_setAsPass = (
				a("Commands.setAsPassagers", subcommand_setAsPass));
		subcommand_Shop = (
				a("Commands.Shop", subcommand_Shop));
		subcommand_garage = (
				a("Commands.garage", subcommand_garage));
		subcommand_callbackAll = (
				a("Commands.callbackAll", subcommand_callbackAll));
		subcommand_callback = (
				a("Commands.callback", subcommand_callback));
		subcommand_addToWhitelist = (
				a("Commands.addToWhitelist", subcommand_addToWhitelist));
		subcommand_removeFromWhitelist = (
				a("Commands.removeFromWhitelist", subcommand_removeFromWhitelist));
		subcommand_registerfuel = (
				a("Commands.RegisterFuels", subcommand_registerfuel));
		subcommand_debug = (
				a("Commands.debug", subcommand_debug));
		COMMANDMESSAGES_TEXTURE = (
				a("Commands.TexturePack", COMMANDMESSAGES_TEXTURE));
		COMMANDMESSAGES_NO_VEHICLE = (
				a("Commands.NoVehicle", COMMANDMESSAGES_NO_VEHICLE));
		COMMANDMESSAGES_WHITELIST_OVERRIDE = (
				a("Commands.WhitelistOverride", COMMANDMESSAGES_WHITELIST_OVERRIDE));

		MENU_OVERVIEW_TITLE = (
				a("Menu.Overview.Title", MENU_OVERVIEW_TITLE));
		MENU_ADD_ALLOWED_TITLE =(
				a("Menu.Add_Whitelist.Title", MENU_ADD_ALLOWED_TITLE));
		MENU_REMOVE_ALLOWED_TITLE = (
				a("Menu.Remove_Whitelist.Title", MENU_REMOVE_ALLOWED_TITLE));
		MENU_FUELTANK_TITLE = (
				a("Menu.Check_FuelTank.Title", MENU_FUELTANK_TITLE));
		MENU_SHOP_TITLE =( a("Menu.Shop.Title", MENU_SHOP_TITLE));
		MENU_GARAGE_TITLE = ( a("Menu.Garage.Title", MENU_GARAGE_TITLE));
		MENU_OTHER_GARAGE_TITLE = ( a("Menu.Garage.TitleOther", MENU_OTHER_GARAGE_TITLE));
		MENU_PASSAGER_SEATS_TITLE = (
				a("Menu.setAsPassager.Title", MENU_PASSAGER_SEATS_TITLE));

		ICON_ADD_WHITELIST = (
				a("Icon.Add_Whitelist.Title", ICON_ADD_WHITELIST));
		ICON_REMOVE_WHITELIST = (
				a("Icon.Remove_Whitelist.Title", ICON_REMOVE_WHITELIST));
		ICON_CHECK_FUEL = (a("Icon.CheckFueltank.Title", ICON_CHECK_FUEL));
		ICON_ISPUBLIC = ( a("Icon.Public_Status.Title", ICON_ISPUBLIC));
		ICON_TRUNK = ( a("Icon.Trunk.Title", ICON_TRUNK));
		ICON_PICKUP = ( a("Icon.Pickup.Title", ICON_PICKUP));
		ICON_HEALTH = ( a("Icon.Health.Title", ICON_HEALTH));
		ICON_OWNERSHIP = ( a("Icon.Remove_Ownership.Title", ICON_OWNERSHIP));
		ICON_PASSAGERS = ( a("Icon.SetAsPassager.Title", ICON_PASSAGERS));
		ICON_PASSAGERS_EMPTY = (
				a("Icon.PASSAGER.EMPTY.Title", ICON_PASSAGERS_EMPTY));
		ICON_PASSAGERS_FULL = (
				a("Icon.PASSAGER.TAKEN.Title", ICON_PASSAGERS_FULL));

		ICONLORE_LIST_FUEL = (
				a("Icon.Check_FuelTank.Lore", ICONLORE_LIST_FUEL));
		ICONLORE_currentowner = (
				a("Icon.Remove_Ownership.Lore", ICONLORE_currentowner));
		ICONLORE_LIST_WHITELIST = (
				a("Icon.Add_Whitelist.Lore", ICONLORE_LIST_WHITELIST));
		ICONLORE_PICKUP_OWNER = (
				a("Icon.Pickup.Lore_Owner", ICONLORE_PICKUP_OWNER));
		ICONLORE_PICKUP_TRUNK = (
				a("Icon.Pickup.Lore_Trunk", ICONLORE_PICKUP_TRUNK));
		ICONLORE_TRUNK_CONTAINS = (
				a("Icon.Trunk.Lore_Contains", ICONLORE_TRUNK_CONTAINS));
		ICONLORE_HEALTH_FORMAT = (
				a("Icon.Health.Lore_Format", ICONLORE_HEALTH_FORMAT));
		ICONLORE_PUBLIC = (
				a("Icon.Public_Status.Lore_Format", ICONLORE_PUBLIC));
		ICONLORE_PASSAGERS_DRIVERSEAT = (
				a("Icon.PASSAGER.DRIVERSEAT.Lore_Format", ICONLORE_PASSAGERS_DRIVERSEAT));
		ICONLORE_COST = (
				a("Icon.Shop.Cost", ICONLORE_COST));
		MENU_TUNING_TITLE = a("Menu.Tuning", MENU_TUNING_TITLE);
		MENU_PAINT_TITLE = a("Menu.Paint", MENU_PAINT_TITLE);
		MENU_TRUNK_TITLE = a("Menu.Trunk", MENU_TRUNK_TITLE);
		MENU_BACK = a("Menu.Back", MENU_BACK);
		ICON_TUNING = a("Icon.Tuning", ICON_TUNING);
		ICONLORE_TUNING = a("Icon.Lore.Tuning", ICONLORE_TUNING);
		ICON_PAINT = a("Icon.Paint", ICON_PAINT);
		ICONLORE_PAINT = a("Icon.Lore.Paint", ICONLORE_PAINT);
		ICON_PLATE = a("Icon.Plate", ICON_PLATE);
		ICONLORE_PLATE = a("Icon.Lore.Plate", ICONLORE_PLATE);
		ICONLORE_PICKUP_GARAGE = a("Icon.Lore.PickupGarage", ICONLORE_PICKUP_GARAGE);
		PLATE_CHAT = a("Chat.Plate", PLATE_CHAT);
		PLATE_INVALID = a("Chat.PlateInvalid", PLATE_INVALID);
		PROMPT_CANCEL = a("Chat.Cancel", PROMPT_CANCEL);
		UPGRADE_UNAVAILABLE = a("Upgrades.Unavailable", UPGRADE_UNAVAILABLE);
		UPGRADE_BONUS = a("Upgrades.Bonus", UPGRADE_BONUS);
		UPGRADE_LEVEL = a("Upgrades.Level", UPGRADE_LEVEL);
		UPGRADE_INSTALLED = a("Upgrades.Installed", UPGRADE_INSTALLED);
		UPGRADE_MAX = a("Upgrades.Max", UPGRADE_MAX);
		UPGRADE_BUY = a("Upgrades.Buy", UPGRADE_BUY);
		STATION_FUEL = a("Station.Name.Fuel", STATION_FUEL);
		STATION_MECHANIC = a("Station.Name.Mechanic", STATION_MECHANIC);
		STATION_FUEL_UNIT = a("Station.Unit.Fuel", STATION_FUEL_UNIT);
		STATION_MECHANIC_UNIT = a("Station.Unit.Mechanic", STATION_MECHANIC_UNIT);
		STATION_PRICE = a("Station.Price", STATION_PRICE);
		STATION_ITEM = a("Station.Item", STATION_ITEM);
		STATION_ITEM_LORE = a("Station.ItemLore", STATION_ITEM_LORE);
		STATION_BUY = a("Station.Buy", STATION_BUY);
		STATION_NOT_NEEDED = a("Station.NotNeeded", STATION_NOT_NEEDED);
		STATION_NO_VEHICLE = a("Station.NoVehicle", STATION_NO_VEHICLE);
		STATION_NOT_ATTACHED = a("Station.NotAttached", STATION_NOT_ATTACHED);
		STATION_NOZZLE_TAKEN = a("Station.NozzleTaken", STATION_NOZZLE_TAKEN);
		STATION_NOZZLE_RETURNED = a("Station.NozzleReturned", STATION_NOZZLE_RETURNED);
		STATION_NOZZLE_EXIT = a("Station.NozzleExit", STATION_NOZZLE_EXIT);
		STATION_NO_TANK = a("Station.NoTank", STATION_NO_TANK);
		STATION_TANK_FULL = a("Station.TankFull", STATION_TANK_FULL);
		STATION_TOO_FAR = a("Station.TooFar", STATION_TOO_FAR);
		STATION_DONE = a("Station.Done", STATION_DONE);
		STATION_STOPPED = a("Station.Stopped", STATION_STOPPED);
		STATION_MOVED = a("Station.Moved", STATION_MOVED);
		STATION_PRICE_CHANGED = a("Station.PriceChanged", STATION_PRICE_CHANGED);
		STATION_EMPTY = a("Station.Empty", STATION_EMPTY);
		STATION_RECEIPT = a("Station.Receipt", STATION_RECEIPT);
		STATION_BUSY = a("Station.Busy", STATION_BUSY);
		STATION_MANAGE = a("Station.Manage", STATION_MANAGE);
		STATION_SET_PRICE = a("Station.SetPrice", STATION_SET_PRICE);
		STATION_PRICE_PROMPT = a("Station.PricePrompt", STATION_PRICE_PROMPT);
		STATION_STOCK = a("Station.Stock", STATION_STOCK);
		STATION_DEPOSIT_FUEL = a("Station.DepositFuel", STATION_DEPOSIT_FUEL);
		STATION_DEPOSIT_PARTS = a("Station.DepositParts", STATION_DEPOSIT_PARTS);
		STATION_EARNINGS = a("Station.Earnings", STATION_EARNINGS);
		STATION_WITHDRAW = a("Station.Withdraw", STATION_WITHDRAW);
		STATION_REMOVE = a("Station.Remove", STATION_REMOVE);
		STATION_REMOVE_CONFIRM = a("Station.RemoveConfirm", STATION_REMOVE_CONFIRM);
		STATION_PROTECTED = a("Station.Protected", STATION_PROTECTED);
		STATION_NO_SPACE = a("Station.NoSpace", STATION_NO_SPACE);
		STATION_PLACED = a("Station.Placed", STATION_PLACED);
		STATION_LOOK = a("Station.Look", STATION_LOOK);
		STATION_NOT_FOR_SALE = a("Station.NotForSale", STATION_NOT_FOR_SALE);
		STATION_BOUGHT = a("Station.Bought", STATION_BOUGHT);
		COMMAND_STATION_DESCRIPTION = a("Station.Command", COMMAND_STATION_DESCRIPTION);
		MENU_RACES = a("Race.Menu", MENU_RACES);
		COMMAND_RACE_DESCRIPTION = a("Race.Command", COMMAND_RACE_DESCRIPTION);
		RACE_JOINED = a("Race.Joined", RACE_JOINED);
		RACE_LEFT = a("Race.Left", RACE_LEFT);
		RACE_ANNOUNCE = a("Race.Announce", RACE_ANNOUNCE);
		RACE_BAR_WAITING = a("Race.Bar.Waiting", RACE_BAR_WAITING);
		RACE_BAR_LOBBY = a("Race.Bar.Lobby", RACE_BAR_LOBBY);
		RACE_BAR_READY = a("Race.Bar.Ready", RACE_BAR_READY);
		RACE_BAR = a("Race.Bar.Running", RACE_BAR);
		RACE_POSITION = a("Race.Position", RACE_POSITION);
		RACE_GO = a("Race.Go", RACE_GO);
		RACE_LAP = a("Race.Lap", RACE_LAP);
		RACE_LAST_LAP = a("Race.LastLap", RACE_LAST_LAP);
		RACE_OUT = a("Race.Out", RACE_OUT);
		RACE_FINISH = a("Race.Finish", RACE_FINISH);
		RACE_RECORD = a("Race.Record", RACE_RECORD);
		RACE_PERSONAL_RECORD = a("Race.PersonalRecord", RACE_PERSONAL_RECORD);
		RACE_FINISHED = a("Race.Finished", RACE_FINISHED);
		RACE_RETIRED = a("Race.Retired", RACE_RETIRED);
		RACE_CANCELLED = a("Race.Cancelled", RACE_CANCELLED);
		RACE_RESULTS = a("Race.Results", RACE_RESULTS);
		RACE_RESULT = a("Race.Result", RACE_RESULT);
		RACE_DNF = a("Race.DidNotFinish", RACE_DNF);
		RACE_PRIZE = a("Race.Prize", RACE_PRIZE);
		RACE_NOT_READY = a("Race.NotReady", RACE_NOT_READY);
		RACE_NEED_VEHICLE = a("Race.NeedVehicle", RACE_NEED_VEHICLE);
		RACE_WRONG_VEHICLE = a("Race.WrongVehicle", RACE_WRONG_VEHICLE);
		RACE_TOO_FAR = a("Race.TooFar", RACE_TOO_FAR);
		RACE_NO_MONEY = a("Race.NoMoney", RACE_NO_MONEY);
		RACE_ALREADY = a("Race.Already", RACE_ALREADY);
		RACE_FULL = a("Race.Full", RACE_FULL);
		RACE_NOT_RACING = a("Race.NotRacing", RACE_NOT_RACING);
		RACE_UNKNOWN = a("Race.Unknown", RACE_UNKNOWN);
		RACE_INVALID_NAME = a("Race.InvalidName", RACE_INVALID_NAME);
		RACE_INVALID_NUMBER = a("Race.InvalidNumber", RACE_INVALID_NUMBER);
		RACE_CREATED = a("Race.Created", RACE_CREATED);
		RACE_SAVED = a("Race.Saved", RACE_SAVED);
		RACE_CHECKPOINT_ADDED = a("Race.CheckpointAdded", RACE_CHECKPOINT_ADDED);
		RACE_CHECKPOINT_REMOVED = a("Race.CheckpointRemoved", RACE_CHECKPOINT_REMOVED);
		RACE_START_ADDED = a("Race.StartAdded", RACE_START_ADDED);
		RACE_OPEN = a("Race.Open", RACE_OPEN);
		RACE_INFO = a("Race.Info", RACE_INFO);
		RACE_INFO_VEHICLE = a("Race.InfoVehicle", RACE_INFO_VEHICLE);
		RACE_INFO_MONEY = a("Race.InfoMoney", RACE_INFO_MONEY);
		RACE_INFO_RECORD = a("Race.InfoRecord", RACE_INFO_RECORD);
		RACE_INFO_PLAYERS = a("Race.InfoPlayers", RACE_INFO_PLAYERS);
		RACE_INFO_RUNNING = a("Race.InfoRunning", RACE_INFO_RUNNING);
		RACE_BEST = a("Race.Best", RACE_BEST);
		RACE_NO_RECORDS = a("Race.NoRecords", RACE_NO_RECORDS);
		RACE_OWN_RECORD = a("Race.OwnRecord", RACE_OWN_RECORD);
		RACE_JOIN = a("Race.Join", RACE_JOIN);
		RACE_LEAVE = a("Race.Leave", RACE_LEAVE);
		RACE_SET_LAPS = a("Race.SetLaps", RACE_SET_LAPS);
		RACE_SET_MIN = a("Race.SetMinPlayers", RACE_SET_MIN);
		RACE_SET_FEE = a("Race.SetFee", RACE_SET_FEE);
		RACE_SET_PRIZE = a("Race.SetPrize", RACE_SET_PRIZE);
		RACE_SET_LORE = a("Race.SetLore", RACE_SET_LORE);
		RACE_ADD = a("Race.Add", RACE_ADD);
		RACE_ADD_LORE = a("Race.AddLore", RACE_ADD_LORE);
		RACE_PREVIEW = a("Race.Preview", RACE_PREVIEW);
		RACE_DELETE = a("Race.Delete", RACE_DELETE);
		RACE_DELETE_CONFIRM = a("Race.DeleteConfirm", RACE_DELETE_CONFIRM);
		EDITOR_TITLE = a("Editor.Title", EDITOR_TITLE);
		COMMAND_EDITOR_DESCRIPTION = a("Editor.Command", COMMAND_EDITOR_DESCRIPTION);
		EDITOR_LOOK = a("Editor.Look", EDITOR_LOOK);
		EDITOR_NO_FILE = a("Editor.NoFile", EDITOR_NO_FILE);
		EDITOR_BUSY = a("Editor.Busy", EDITOR_BUSY);
		EDITOR_HELP = a("Editor.Help", EDITOR_HELP);
		EDITOR_HUD = a("Editor.Hud", EDITOR_HUD);
		EDITOR_HUD_EMPTY = a("Editor.HudEmpty", EDITOR_HUD_EMPTY);
		EDITOR_SAVED = a("Editor.Saved", EDITOR_SAVED);
		EDITOR_DISCARDED = a("Editor.Discarded", EDITOR_DISCARDED);
		EDITOR_ERROR = a("Editor.Error", EDITOR_ERROR);
		EDITOR_SAVE = a("Editor.Save", EDITOR_SAVE);
		EDITOR_DISCARD = a("Editor.Discard", EDITOR_DISCARD);
		EDITOR_DISCARD_LORE = a("Editor.DiscardLore", EDITOR_DISCARD_LORE);
		EDITOR_ADD_SEAT = a("Editor.AddSeat", EDITOR_ADD_SEAT);
		EDITOR_ADD_BOX = a("Editor.AddBox", EDITOR_ADD_BOX);
		EDITOR_ADD_ATTACHMENT = a("Editor.AddAttachment", EDITOR_ADD_ATTACHMENT);
		EDITOR_ASK_ATTACHMENT = a("Editor.AskAttachment", EDITOR_ASK_ATTACHMENT);
		EDITOR_HERE = a("Editor.Here", EDITOR_HERE);
		EDITOR_HERE_LORE = a("Editor.HereLore", EDITOR_HERE_LORE);
		EDITOR_VALUE = a("Editor.Value", EDITOR_VALUE);
		EDITOR_VALUE_LORE = a("Editor.ValueLore", EDITOR_VALUE_LORE);
		EDITOR_SELECT = a("Editor.Select", EDITOR_SELECT);
		EDITOR_ELEMENT_LORE = a("Editor.ElementLore", EDITOR_ELEMENT_LORE);
		String[] kinds = {"Driver seat", "Passenger seat", "Hitbox", "Attachment"};
		for (EditorElement.Kind kind : EditorElement.Kind.values())
			EDITOR_KINDS.put(kind, a("Editor.Kinds." + kind.name(), kinds[kind.ordinal()]));
		String[] axes = {"Forward", "Up", "Side", "Length", "Height", "Width"};
		for (EditorElement.Axis axis : EditorElement.Axis.values())
			EDITOR_AXES.put(axis, a("Editor.Axes." + axis.name(), axes[axis.ordinal()]));
		String[] stats = {"&6Speed", "&6Reverse speed", "&6Acceleration", "&6Steering", "&6Health", "&6Fuel tank", "&6Trunk slots", "&6Price"};
		for (EditorStat stat : EditorStat.values())
			EDITOR_STATS.put(stat, a("Editor.Stats." + stat.name(), stats[stat.ordinal()]));
		TORPEDO_WATER = a("Torpedo.Water", TORPEDO_WATER);
		TORPEDO_EMPTY = a("Torpedo.Empty", TORPEDO_EMPTY);
		HUD_GEAR = a("HUD.Gear", HUD_GEAR);
		HUD_GEAR_HINT = a("HUD.GearHint", HUD_GEAR_HINT);
		EDITOR_GEARS = a("Editor.ManualGears", EDITOR_GEARS);
		HUD_AIR = a("HUD.Air", HUD_AIR);
		TRACTOR_MODE = a("Tractor.Mode", TRACTOR_MODE);
		TRACTOR_FARM = a("Tractor.Farm", TRACTOR_FARM);
		TRACTOR_PLOW = a("Tractor.Plow", TRACTOR_PLOW);
		TRACTOR_RAISED = a("Tractor.Raised", TRACTOR_RAISED);
		PAINT_PREVIEW = a("Paint.Preview", PAINT_PREVIEW);
		PAINT_COLOR = a("Paint.Color", PAINT_COLOR);
		PAINT_ACCENT = a("Paint.Accent", PAINT_ACCENT);
		PAINT_SELECT = a("Paint.Select", PAINT_SELECT);
		PAINT_RESET = a("Paint.Reset", PAINT_RESET);
		PAINT_CUSTOM = a("Paint.Custom", PAINT_CUSTOM);
		PAINT_CUSTOM_LORE = a("Paint.CustomLore", PAINT_CUSTOM_LORE);
		PAINT_CUSTOM_CHAT = a("Paint.CustomChat", PAINT_CUSTOM_CHAT);
		PAINT_CUSTOM_INVALID = a("Paint.CustomInvalid", PAINT_CUSTOM_INVALID);
		PAINT_SWITCH = a("Paint.Switch", PAINT_SWITCH);
		PAINT_APPLY = a("Paint.Apply", PAINT_APPLY);
		STAT_SPEED = a("Stats.Speed", STAT_SPEED);
		STAT_HEALTH = a("Stats.Health", STAT_HEALTH);
		STAT_HANDLING = a("Stats.Handling", STAT_HANDLING);
		STAT_TRUNK = a("Stats.Trunk", STAT_TRUNK);
		STAT_SEATS = a("Stats.Seats", STAT_SEATS);
		STAT_DISTANCE = a("Stats.Distance", STAT_DISTANCE);
		String[][] upgrades = {{"Engine", "&7More speed and acceleration"}, {"Armor", "&7More health"}, {"Fuel tank", "&7Drives longer without refueling"},
				{"Tires", "&7Better steering and grip"}, {"Trunk", "&7More space"}};
		for (Upgrade upgrade : Upgrade.values()) {
			UPGRADE_NAMES.put(upgrade, a("Upgrades." + upgrade.getKey() + ".Name", "&b" + upgrades[upgrade.ordinal()][0]));
			UPGRADE_LORE.put(upgrade, a("Upgrades." + upgrade.getKey() + ".Lore", upgrades[upgrade.ordinal()][1]));
		}
		String[] liveries = {"Solid", "Racing stripes", "Camouflage", "Carbon fiber", "Flames", "Checkered", "Two-tone", "Splash"};
		for (Livery livery : Livery.values())
			LIVERY_NAMES.put(livery, a("Paint.Liveries." + livery.name().toLowerCase(), liveries[livery.ordinal()]));
		ICONLORE_GARAGE_CALLBACK = a("Icon.Lore.GarageCallback", ICONLORE_GARAGE_CALLBACK);
		NEXT_PAGE =
				a("Icon.Next", NEXT_PAGE);
		PREV_PAGE =
				a("Icon.Previous", PREV_PAGE);
		MESSAGE_ADD_PLAYER_WHITELIST = (
				a("Messages.addplayertowhitelist", MESSAGE_ADD_PLAYER_WHITELIST));
		MESSAGE_REMOVE_PLAYER_WHITELIST = (
				a("Messages.removeplayerfromwhitelist", MESSAGE_REMOVE_PLAYER_WHITELIST));
		MESSAGE_PICKUP_DROPPED = (
				a("Messages.pickup.dropped", MESSAGE_PICKUP_DROPPED));
		MESSAGE_HOTBAR_OUTOFFUEL = (
				a("MessagesHotbar.OutOfFuel", MESSAGE_HOTBAR_OUTOFFUEL));
		MESSAGE_NOT_ENOUGH_MONEY = (
				a("Messages.Not_enough_money", MESSAGE_NOT_ENOUGH_MONEY));
		MESSAGE_BOUGHT_CAR = (
				a("MessagesHotbar.Bought_car", MESSAGE_BOUGHT_CAR));
		MESSAGE_NO_OWNER_NOW = (
				a("Messages.Ownership_Removed", MESSAGE_NO_OWNER_NOW));
		MESSAGE_CannotPickupWhileInVehicle = (
				a("Messages.Cannot_Pickup_Vehicle_While_Driving", MESSAGE_CannotPickupWhileInVehicle));
		MESSAGE_NOW_OWN_CAR = (
				a("Messages.NewOwnerMessage", MESSAGE_NOW_OWN_CAR));
		MESSAGE_TOO_MANY_VEHICLES = (
				a("Messages.ToManyVehicles", MESSAGE_TOO_MANY_VEHICLES));
		MESSAGE_TOO_MANY_VEHICLES_Type = (
				a("Messages.ToManyVehiclesType", MESSAGE_TOO_MANY_VEHICLES_Type));

		MESSAGE_BLACKLIST_WORLD = (
				a("Messages.BlacklistedWorld_StopPlace", MESSAGE_BLACKLIST_WORLD));
		MESSAGE_BLACKLIST_PLACE = (
				a("Messages.BlacklistedPlace_StopPlace", MESSAGE_BLACKLIST_PLACE));
		MESSAGE_NO_PERM_DRIVE = (
				a("Messages.NoPermissionToDrive", MESSAGE_NO_PERM_DRIVE));
		COMMANDMESSAGES_NO_PERM = (
				a("Commands.NoPermission", COMMANDMESSAGES_NO_PERM));
		COMMANDMESSAGES_VALID_VEHICLE = a("Commands.InvalidVehicle", COMMANDMESSAGES_VALID_VEHICLE);
		COMMANDMESSAGES_ONLY_PLAYERs = (
				a("Commands.OnlyPlayers", COMMANDMESSAGES_ONLY_PLAYERs));
		COMMANDMESSAGES_REMOVE_BUGGED = (
				a("Messages.removeBugged", COMMANDMESSAGES_REMOVE_BUGGED));
		COMMANDMESSAGE_CALLBACKALL = (
				a("Messages.callbackAll", COMMANDMESSAGE_CALLBACKALL));
		COMMANDMESSAGE_CALLBACK = (
				a("Messages.callback", COMMANDMESSAGE_CALLBACK));
		MESSAGE_REPAIR = (
				a("Messages.repair", MESSAGE_REPAIR));
		MESSAGE_HITCH_NO_ANIMAL = a("Messages.Hitch.NoAnimal", MESSAGE_HITCH_NO_ANIMAL);
		MESSAGE_HITCH_HITCHED = a("Messages.Hitch.Hitched", MESSAGE_HITCH_HITCHED);
		MESSAGE_HITCH_UNHITCHED = a("Messages.Hitch.Unhitched", MESSAGE_HITCH_UNHITCHED);
		MESSAGE_HITCH_NONE_NEARBY = a("Messages.Hitch.NoneNearby", MESSAGE_HITCH_NONE_NEARBY);
		MESSAGE_HITCH_NOT_TAMED = a("Messages.Hitch.NotTamed", MESSAGE_HITCH_NOT_TAMED);
		MESSAGE_HITCH_NOT_OWNER = a("Messages.Hitch.NotOwner", MESSAGE_HITCH_NOT_OWNER);
		MESSAGE_HITCH_FULL = a("Messages.Hitch.Full", MESSAGE_HITCH_FULL);
		MESSAGE_HITCH_NOT_ALLOWED = a("Messages.Hitch.NotAllowed", MESSAGE_HITCH_NOT_ALLOWED);
		MESSAGE_HITCH_NO_PERMISSION = a("Messages.Hitch.NoPermission", MESSAGE_HITCH_NO_PERMISSION);
		MESSAGE_HITCH_UNSUPPORTED = a("Messages.Hitch.Unsupported", MESSAGE_HITCH_UNSUPPORTED);
		MESSAGE_HITCH_ANIMAL_LOST = a("Messages.Hitch.AnimalLost", MESSAGE_HITCH_ANIMAL_LOST);
		MESSAGE_HITCH_CANNOT_INTERACT = a("Messages.Hitch.CannotInteract", MESSAGE_HITCH_CANNOT_INTERACT);
		ICON_UNHITCH = a("Messages.Hitch.UnhitchIcon", ICON_UNHITCH);
		ICONLORE_UNHITCH = a("Messages.Hitch.UnhitchLore", ICONLORE_UNHITCH);
		MESSAGE_ACTIOBAR_MOVE = (
				a("Messages.actionBar", MESSAGE_ACTIOBAR_MOVE));
		COMMANDMESSAGES_RELOAD =
				a("Messages.reload", COMMANDMESSAGES_RELOAD);
		COOLDOWN =
				a("Messages.cooldown", COOLDOWN);
		RESOURCEPACK_TITLE = a("Messages.Resourcepack.Title", RESOURCEPACK_TITLE);
		RESOURCEPACK_SUBTITLE = a("Messages.Resourcepack.Subtitle", RESOURCEPACK_SUBTITLE);
		RESOURCEPACK_CRASH = a("Messages.Resourcepack.Crash", RESOURCEPACK_CRASH);

		MENU_TRAM_TRACKS_TITLE = a("Menu.Tram.TracksTitle", MENU_TRAM_TRACKS_TITLE);
		MENU_TRAM_EDIT_TITLE = a("Menu.Tram.EditTitle", MENU_TRAM_EDIT_TITLE);
		MENU_TRAM_STOPS_TITLE = a("Menu.Tram.StopsTitle", MENU_TRAM_STOPS_TITLE);
		MENU_TRAM_TRAINS_TITLE = a("Menu.Tram.TrainsTitle", MENU_TRAM_TRAINS_TITLE);

		MESSAGE_TRAM_SELECT_STOP = a("Tram.SelectStop", MESSAGE_TRAM_SELECT_STOP);
		MESSAGE_TRAM_STOP_PROMPT = a("Tram.StopPrompt", MESSAGE_TRAM_STOP_PROMPT);
		MESSAGE_TRAM_STOP_ADDED = a("Tram.StopAdded", MESSAGE_TRAM_STOP_ADDED);
		MESSAGE_TRAM_TRACK_NOT_FOUND = a("Tram.TrackNotFound", MESSAGE_TRAM_TRACK_NOT_FOUND);
		MESSAGE_TRAM_TRACK_NOT_FOUND_GENERIC = a("Tram.TrackNotFoundGeneric", MESSAGE_TRAM_TRACK_NOT_FOUND_GENERIC);
		MESSAGE_TRAM_SAVE_FAILED = a("Tram.SaveFailed", MESSAGE_TRAM_SAVE_FAILED);
		MESSAGE_TRAM_DWELL_RANGE = a("Tram.DwellRange", MESSAGE_TRAM_DWELL_RANGE);
		MESSAGE_TRAM_DWELL_INVALID = a("Tram.DwellInvalid", MESSAGE_TRAM_DWELL_INVALID);
		MESSAGE_TRAM_PLAYERS_ONLY = a("Tram.PlayersOnly", MESSAGE_TRAM_PLAYERS_ONLY);
		MESSAGE_TRAM_DEFAULT_STOP_NAME = a("Tram.DefaultStopName", MESSAGE_TRAM_DEFAULT_STOP_NAME);
		MESSAGE_TRAM_STOP_NAME_PROMPT = a("Tram.StopNamePrompt", MESSAGE_TRAM_STOP_NAME_PROMPT);
		MESSAGE_TRAM_TITLE_CURRENT_STOP = a("Tram.Runtime.TitleCurrentStop", MESSAGE_TRAM_TITLE_CURRENT_STOP);
		MESSAGE_TRAM_TITLE_NEXT_STOP = a("Tram.Runtime.TitleNextStop", MESSAGE_TRAM_TITLE_NEXT_STOP);
		MESSAGE_TRAM_TITLE_LAST_STOP = a("Tram.Runtime.TitleLastStop", MESSAGE_TRAM_TITLE_LAST_STOP);
		TRAM_CANCEL_KEYWORD = a("Tram.CancelKeyword", TRAM_CANCEL_KEYWORD);
		COMMAND_TRAM_DESCRIPTION = a("Tram.Commands.Description", COMMAND_TRAM_DESCRIPTION);
		COMMAND_TRAM_CONSOLE_HINT = a("Tram.Commands.ConsoleHint", COMMAND_TRAM_CONSOLE_HINT);
		COMMAND_TRAM_UNKNOWN_SUBCOMMAND = a("Tram.Commands.UnknownSubcommand", COMMAND_TRAM_UNKNOWN_SUBCOMMAND);
		COMMAND_TRAM_USAGE_CREATE = a("Tram.Commands.UsageCreate", COMMAND_TRAM_USAGE_CREATE);
		COMMAND_TRAM_TRACK_ALREADY_EXISTS = a("Tram.Commands.TrackAlreadyExists", COMMAND_TRAM_TRACK_ALREADY_EXISTS);
		COMMAND_TRAM_TRACK_CREATED = a("Tram.Commands.TrackCreated", COMMAND_TRAM_TRACK_CREATED);
		COMMAND_TRAM_USAGE_DELETE = a("Tram.Commands.UsageDelete", COMMAND_TRAM_USAGE_DELETE);
		COMMAND_TRAM_NO_TRACK_WITH_ID = a("Tram.Commands.NoTrackWithId", COMMAND_TRAM_NO_TRACK_WITH_ID);
		COMMAND_TRAM_TRACK_DELETED = a("Tram.Commands.TrackDeleted", COMMAND_TRAM_TRACK_DELETED);
		COMMAND_TRAM_TRACKS_LIST = a("Tram.Commands.TracksList", COMMAND_TRAM_TRACKS_LIST);
		COMMAND_TRAM_TRACKS_LIST_EMPTY = a("Tram.Commands.TracksListEmpty", COMMAND_TRAM_TRACKS_LIST_EMPTY);
		COMMAND_TRAM_USAGE_SET_RUNNING = a("Tram.Commands.UsageSetRunning", COMMAND_TRAM_USAGE_SET_RUNNING);
		COMMAND_TRAM_TRACK_STARTED = a("Tram.Commands.TrackStarted", COMMAND_TRAM_TRACK_STARTED);
		COMMAND_TRAM_TRACK_STOPPED = a("Tram.Commands.TrackStopped", COMMAND_TRAM_TRACK_STOPPED);
		COMMAND_TRAM_USAGE_EDIT = a("Tram.Commands.UsageEdit", COMMAND_TRAM_USAGE_EDIT);
		COMMAND_TRAM_USAGE_ASSIGNTRAIN = a("Tram.Commands.UsageAssignTrain", COMMAND_TRAM_USAGE_ASSIGNTRAIN);
		COMMAND_TRAM_ASSIGNTRAIN_INVALID_DELAY = a("Tram.Commands.AssignTrainInvalidDelay", COMMAND_TRAM_ASSIGNTRAIN_INVALID_DELAY);
		COMMAND_TRAM_NO_VEHICLE_FOUND = a("Tram.Commands.NoVehicleFound", COMMAND_TRAM_NO_VEHICLE_FOUND);
		COMMAND_TRAM_VEHICLE_NOT_TRAIN = a("Tram.Commands.VehicleNotTrain", COMMAND_TRAM_VEHICLE_NOT_TRAIN);
		MESSAGE_TRAM_ASSIGN_PREVIEW_HINT = a("Tram.Assign.PreviewHint", MESSAGE_TRAM_ASSIGN_PREVIEW_HINT);
		MESSAGE_TRAM_ASSIGN_CONFIRMED = a("Tram.Assign.Confirmed", MESSAGE_TRAM_ASSIGN_CONFIRMED);
		MESSAGE_TRAM_ASSIGN_NEED_STOPS = a("Tram.Assign.NeedStops", MESSAGE_TRAM_ASSIGN_NEED_STOPS);
		MESSAGE_TRAM_ASSIGN_SPAWN_FAILED = a("Tram.Assign.SpawnFailed", MESSAGE_TRAM_ASSIGN_SPAWN_FAILED);
		MESSAGE_TRAM_ASSIGN_ROTATED = a("Tram.Assign.Rotated", MESSAGE_TRAM_ASSIGN_ROTATED);
		MESSAGE_TRAM_DIR_SOUTH = a("Tram.Assign.Dir.South", MESSAGE_TRAM_DIR_SOUTH);
		MESSAGE_TRAM_DIR_EAST = a("Tram.Assign.Dir.East", MESSAGE_TRAM_DIR_EAST);
		MESSAGE_TRAM_DIR_NORTH = a("Tram.Assign.Dir.North", MESSAGE_TRAM_DIR_NORTH);
		MESSAGE_TRAM_DIR_WEST = a("Tram.Assign.Dir.West", MESSAGE_TRAM_DIR_WEST);
		COMMAND_TRAM_CANCEL = a("Tram.Commands.Cancel", COMMAND_TRAM_CANCEL);
		MENU_TRAM_LABEL_STOPS = a("Tram.Menu.Edit.Stops.Label", MENU_TRAM_LABEL_STOPS);
		MENU_TRAM_LORE_STOPS_DESCRIPTION = a("Tram.Menu.Edit.Stops.Description", MENU_TRAM_LORE_STOPS_DESCRIPTION);
		MENU_TRAM_LABEL_TRAINS = a("Tram.Menu.Edit.Trains.Label", MENU_TRAM_LABEL_TRAINS);
		MENU_TRAM_LORE_TRAINS_DESCRIPTION = a("Tram.Menu.Edit.Trains.Description", MENU_TRAM_LORE_TRAINS_DESCRIPTION);
		MENU_TRAM_LABEL_LOOPING = a("Tram.Menu.Edit.Looping.Label", MENU_TRAM_LABEL_LOOPING);
		MENU_TRAM_LORE_LOOPING_DESCRIPTION = a("Tram.Menu.Edit.Looping.Description", MENU_TRAM_LORE_LOOPING_DESCRIPTION);
		MENU_TRAM_LORE_CURRENT = a("Tram.Menu.Edit.Current", MENU_TRAM_LORE_CURRENT);
		MENU_TRAM_BACK = a("Tram.Menu.Back", MENU_TRAM_BACK);
		MENU_TRAM_LOOP_ENABLED = a("Tram.Menu.Looping.Enabled", MENU_TRAM_LOOP_ENABLED);
		MENU_TRAM_LOOP_DISABLED = a("Tram.Menu.Looping.Disabled", MENU_TRAM_LOOP_DISABLED);
		MESSAGE_TRAM_LOOP_STATUS = a("Tram.Menu.Looping.Status", MESSAGE_TRAM_LOOP_STATUS);
		MENU_TRAM_STOP_ID = a("Tram.Menu.Stops.StopId", MENU_TRAM_STOP_ID);
		MENU_TRAM_STOP_ORDER = a("Tram.Menu.Stops.Order", MENU_TRAM_STOP_ORDER);
		MENU_TRAM_STOP_BLOCK = a("Tram.Menu.Stops.Block", MENU_TRAM_STOP_BLOCK);
		MENU_TRAM_STOP_DWELL = a("Tram.Menu.Stops.Dwell", MENU_TRAM_STOP_DWELL);
		MENU_TRAM_REMOVE_HINT = a("Tram.Menu.RemoveHint", MENU_TRAM_REMOVE_HINT);
		MENU_TRAM_TRAIN_STATION = a("Tram.Menu.Trains.Station", MENU_TRAM_TRAIN_STATION);
		MENU_TRAM_TRAIN_STATION_UNKNOWN = a("Tram.Menu.Trains.StationUnknown", MENU_TRAM_TRAIN_STATION_UNKNOWN);
		MENU_TRAM_ADD_STOP = a("Tram.Menu.Stops.Add", MENU_TRAM_ADD_STOP);
		MENU_TRAM_ADD_STOP_LORE = a("Tram.Menu.Stops.AddLore", MENU_TRAM_ADD_STOP_LORE);
		MENU_TRAM_ADD_TRAIN = a("Tram.Menu.Trains.Add", MENU_TRAM_ADD_TRAIN);
		MENU_TRAM_ADD_TRAIN_LORE = a("Tram.Menu.Trains.AddLore", MENU_TRAM_ADD_TRAIN_LORE);
		MENU_TRAM_TRAIN_SPAWN_DELAY = a("Tram.Menu.Trains.SpawnDelay", MENU_TRAM_TRAIN_SPAWN_DELAY);
		MENU_TRAM_TRAIN_FACING = a("Tram.Menu.Trains.Facing", MENU_TRAM_TRAIN_FACING);
		MENU_TRAM_ADD_TRAIN_CHAT = a("Tram.Menu.Trains.AddChat", MENU_TRAM_ADD_TRAIN_CHAT);
		MENU_TRAM_TRACK_ID = a("Tram.Menu.Tracks.Id", MENU_TRAM_TRACK_ID);
		MENU_TRAM_TRACK_WORLD = a("Tram.Menu.Tracks.World", MENU_TRAM_TRACK_WORLD);
		MENU_TRAM_TRACK_STOPS = a("Tram.Menu.Tracks.Stops", MENU_TRAM_TRACK_STOPS);
		MENU_TRAM_TRACK_TRAINS = a("Tram.Menu.Tracks.Trains", MENU_TRAM_TRACK_TRAINS);
		MENU_TRAM_EDIT_HINT = a("Tram.Menu.Tracks.EditHint", MENU_TRAM_EDIT_HINT);
		MENU_TRAM_CREATE_TRACK = a("Tram.Menu.Tracks.Create", MENU_TRAM_CREATE_TRACK);
		MENU_TRAM_CREATE_TRACK_LORE = a("Tram.Menu.Tracks.CreateLore", MENU_TRAM_CREATE_TRACK_LORE);
		MENU_TRAM_CREATE_TRACK_CHAT = a("Tram.Menu.Tracks.CreateChat", MENU_TRAM_CREATE_TRACK_CHAT);

		b();
	}

	public static String colorize(String string) {
		return ChatColor.translateAlternateColorCodes('&', string);
	}

	public static String translatePublic(VehicleEntity ve) {
		return ICON_ISPUBLIC.replaceAll("%public%",
				(ve.allowsPassagers ? ChatColor.GREEN + "" : ChatColor.DARK_RED + "") + ve.allowsPassagers);
	}

	public static String translateLocked(VehicleEntity ve) {
		return ICON_ISPUBLIC.replaceAll("%locked%",
				(ve.allowsPassagers ? ChatColor.GREEN + "" : ChatColor.DARK_RED + "") + ve.allowsPassagers);
	}


	public static void sendOutOfFuel(final Player player) {
		SchedulerUtil.runAtEntityNextTick(player, () -> {
            if (!Main.useChatForMessage) {
                try {
                    HotbarMessager.sendHotBarMessage(player, MessagesConfig.MESSAGE_HOTBAR_OUTOFFUEL);
                } catch (Error | Exception r5) {
                }
            } else {
                player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_HOTBAR_OUTOFFUEL);
            }
		});
	}

	private static String a(String path, String o) {
		if (messagesyml.contains(path))
			return colorize(messagesyml.getString(path));
		messagesyml.set(path, o);
		forceUpdate = true;
		return colorize(o);
	}

	private static void b() {
		if (forceUpdate) {
			try {
				messagesyml.save(messagesymlfile);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}

}
