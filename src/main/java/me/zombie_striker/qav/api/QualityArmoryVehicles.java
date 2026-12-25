package me.zombie_striker.qav.api;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qav.*;
import me.zombie_striker.qav.api.events.PlayerEnterQAVehicleEvent;
import me.zombie_striker.qav.api.events.VehicleSpawnEvent;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.attachments.AttachmentFactory;
import me.zombie_striker.qav.attachments.AttachmentRegistry;
import me.zombie_striker.qav.customitemmanager.MaterialStorage;
import me.zombie_striker.qav.hitbox.HitResult;
import me.zombie_striker.qav.hitbox.HitboxEntities;
import me.zombie_striker.qav.hitbox.HitboxRaycast;
import me.zombie_striker.qav.hitbox.SeatSelection;
import me.zombie_striker.qav.hitch.HitchManager;
import me.zombie_striker.qav.hooks.ProtectionHandler;
import me.zombie_striker.qav.hooks.model.Animation;
import me.zombie_striker.qav.perms.PermissionHandler;
import me.zombie_striker.qav.util.BlockCollisionUtil;
import me.zombie_striker.qav.vehicles.AbstractTrain;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.*;

@SuppressWarnings({"deprecation", "unused"})
public class QualityArmoryVehicles {

    private static Main main;

    public static void setPlugin(Main main) {
        QualityArmoryVehicles.main = main;
    }

    public static Main getPlugin() {
        return main;
    }

    /**
     * @return the loaded animals currently pulling the vehicle (empty if it is not a carriage)
     */
    public static @NotNull List<LivingEntity> getHitchedAnimals(@NotNull VehicleEntity vehicle) {
        return HitchManager.getHitchedAnimals(vehicle);
    }

    /**
     * @return the vehicle the given animal is hitched to, or null
     */
    public static @Nullable VehicleEntity getVehicleByHitchedAnimal(@NotNull Entity animal) {
        return HitchManager.getVehicleByAnimal(animal);
    }

    public static VehicleEntity getVehicleEntityByEntity(Entity entity) {
        if (entity == null) return null;

        VehicleEntity hitboxOwner = HitboxEntities.getOwner(entity);
        if (hitboxOwner != null) return hitboxOwner;

        for (VehicleEntity ve : Main.vehicles) {
            if (ve != null)
                if (ve.getDriverSeat() == entity || ve.getModelEntities().contains(entity) || ve.getPassagerSeats().contains(entity)
                        || ve.getAttachments().containsValue(entity)) {
                    return ve;
                }
        }
        return null;
    }

    public static Vector rotateRelToCar(Entity e, Vector offset, boolean reverse) {
        VehicleEntity ve = getVehicleEntityByEntity(e);
        Objects.requireNonNull(ve);
        return rotateRelToCar(ve, ve.getModelEntity(), offset, reverse);
    }

    public static Vector rotateRelToCar(ArmorStand model, Vector offset, boolean reverse) {
        VehicleEntity ve = getVehicleEntityByEntity(model);
        return rotateRelToCar(ve, model, offset, reverse);
    }

    public static Vector rotateRelToCar(VehicleEntity ve, Entity model, Vector offset, boolean reverse) {
        if (model == null)
            return new Vector(0, 0, 1);

        double x;
        if (ve.getDriverSeat() instanceof ArmorStand) {
            x = ((ArmorStand) ve.getDriverSeat()).getHeadPose().getX();
        } else {
            x = model.getLocation().getPitch();
        }

        // EulerAngle ea = model.getHeadPose();
        double cos = Math.cos(ve.getAngleRotation() - Main.YOFFSET);
        double sin = Math.sin(ve.getAngleRotation() - Main.YOFFSET);
        Vector newVal;
        if (x == 0) {
            newVal = new Vector((offset.getX() * cos) - (offset.getZ() * sin), offset.getY(),
                    (offset.getZ() * cos) + (offset.getX() * sin));
        } else {
            double shrinkByForY = Math.cos(x);
            double yOffset = Math.sin(x);
            double xzdistance = Math.sqrt((offset.getX() * offset.getX()) + (offset.getZ() * offset.getZ()));
            double y = xzdistance * yOffset;
            newVal = new Vector(((offset.getX() * cos) - (offset.getZ() * sin)) * shrinkByForY, offset.getY() + y,
                    ((offset.getZ() * cos) + (offset.getX() * sin)) * shrinkByForY);
        }
        if (reverse)
            newVal.multiply(-1);
        return newVal;
    }

    public static boolean isVehicleByItem(ItemStack is) {
        return getVehicleByItem(is) != null;
    }

    public static AbstractVehicle getVehicleByItem(MaterialStorage ms) {
        for (AbstractVehicle ve : Main.vehicleTypes) {
            if (ve.getMaterial() == ms.getMat())
                if (ve.getItemData() == ms.getData())
                    return ve;
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    public static @Nullable AbstractVehicle getVehicleByItem(ItemStack is) {
        if (is == null)
            return null;
        int data;
        try {
            data = is.getItemMeta().getCustomModelData();
        } catch (Error | Exception e4) {
            data = is.getDurability();
        }
        for (AbstractVehicle ve : Main.vehicleTypes) {
            if (ve.getMaterial() == is.getType())
                if (ve.getItemData() == data)
                    return ve;
        }
        return null;
    }


    public static ItemStack getVehicleItemStack(AbstractVehicle type) {
        return ItemFact.getItem(type);
    }

    public static ItemStack getAttachmentItemStack(Attachment attachment) {
        return ItemFact.getItem(attachment);
    }

    /**
     * Registers an attachment type for the {@code attachments} section of the vehicle files.
     * It can be called at any time: vehicles already loaded that use the type are updated.
     *
     * @param type    the value of the {@code type} option, case-insensitive
     * @param factory creates the attachment from its section
     * @throws IllegalArgumentException if the type is already registered
     */
    public static void registerAttachmentType(@NotNull String type, @NotNull AttachmentFactory factory) {
        AttachmentRegistry.register(type, factory);
    }

    /**
     * Adds an attachment to a vehicle type, it is spawned on the vehicles already spawned on their next tick.
     * Attachments added this way are lost when the vehicles are reloaded.
     *
     * @return the index of the attachment in the vehicle type
     */
    public static int addAttachment(@NotNull AbstractVehicle type, @NotNull Attachment attachment) {
        return type.addAttachment(attachment);
    }

    /**
     * @return the closest vehicle the player is looking at within the hitbox reach, or null
     */
    public static VehicleEntity getVehiclePlayerLookingAt(Player player) {
        HitResult hit = getVehicleHitPlayerLookingAt(player);
        return hit == null ? null : hit.getVehicle();
    }

    /**
     * @return where the player is looking at on the closest vehicle within the hitbox reach, or null
     */
    public static @Nullable HitResult getVehicleHitPlayerLookingAt(Player player) {
        return HitboxRaycast.rayTrace(player, Main.hitboxReach);
    }


    public static AbstractVehicle getVehicle(String name) {
        for (AbstractVehicle e : Main.vehicleTypes) {
            if (e.getName().equalsIgnoreCase(name)) {
                return e;
            }
        }
        return null;
    }

    public static boolean isQAVEntity(Entity e) {
        return isVehicle(e) || isPassager(e);
    }

    public static boolean isVehicle(Entity e) {
        if (e == null || e.getCustomName() == null)
            return false;
        return (e.getCustomName().startsWith(Main.VEHICLEPREFIX)) || (e.getCustomName().startsWith(Main.MODEL_PREFIX)) || (e.getCustomName().startsWith(Main.PASSAGER_PREFIX))
                || (e.getCustomName().startsWith(Main.ATTACHMENT_PREFIX));
    }

    public static boolean isPassager(Entity e) {
        if (e == null)
            return false;
        if (e.getCustomName() == null)
            return false;
        return e.getCustomName().startsWith(Main.PASSAGER_PREFIX);
    }

    public static boolean isWithinVehicle(Location to, VehicleEntity ve) {
        return HitboxRaycast.contains(ve, to);
    }

    public static VehicleEntity spawnVehicle(UnlockedVehicle ab, @Nullable Player player) {
        return spawnVehicle(ab, player.getLocation(), player);
    }

    /**
     * Spawns a vehicle with the state it had when it was picked up.
     */
    public static VehicleEntity spawnVehicle(UnlockedVehicle ab, Location location, @Nullable Player player) {
        return spawnVehicleInternal(ab.getVehicleType(), location, player, true, ab);
    }

    public static VehicleEntity spawnVehicle(AbstractVehicle ab, @Nullable Player player) {
        return spawnVehicle(ab, player.getLocation(), player);
    }

    public static VehicleEntity spawnVehicle(AbstractVehicle ab, Location location, @Nullable Player player) {
        return spawnVehicleInternal(ab, location, player, true, null);
    }

    public static VehicleEntity spawnVehicleSystem(AbstractVehicle ab, Location location) {
        return spawnVehicleInternal(ab, location, null, false, null);
    }

    private static VehicleEntity spawnVehicleInternal(AbstractVehicle ab, Location location, @Nullable Player player, boolean checkProtectionHooks,
                                                      @Nullable UnlockedVehicle state) {
        if (location.getWorld() != null && Main.blacklistedWorlds.contains(location.getWorld().getName())) {
            if (player != null)
                player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_BLACKLIST_WORLD);
            return null;
        }

        if (checkProtectionHooks && !ProtectionHandler.canPlace(player, location)) {
            if (player != null)
                player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_BLACKLIST_PLACE);
            return null;
        }

        Block spawnBase = location.getBlock();
        if (ab instanceof AbstractTrain) {
            if (isRailMaterial(location)) {
                spawnBase = spawnBase.getRelative(BlockFace.DOWN);
            } else if (isRailMaterial(spawnBase.getRelative(BlockFace.DOWN).getType())) {
                spawnBase = spawnBase.getRelative(BlockFace.DOWN);
            }
        }

        VehicleEntity vehicleEntity = new VehicleEntity(ab, spawnBase.getRelative(BlockFace.UP).getLocation(), player != null ? player.getUniqueId() : null);
        if (state != null) vehicleEntity.restore(state);
        VehicleSpawnEvent event = new VehicleSpawnEvent(player, vehicleEntity);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCanceled()) {
            Main.vehicles.remove(vehicleEntity);
            return null;
        }
        vehicleEntity.spawn();
        if (state != null) Main.getVehicleStorage().saveNow(vehicleEntity);
        return vehicleEntity;
    }

    public static void setAddPassager(VehicleEntity vehicleEntity, Player clicker, int i) {
        spawnPassager(vehicleEntity, i).setPassenger(clicker);
    }

    @SuppressWarnings("deprecation")
    public static void addPlayerToCar(VehicleEntity ve, Player player, boolean allowDriverSeat) {
        addPlayerToCar(ve, player, allowDriverSeat, SeatSelection.NONE);
    }

    /**
     * Makes a player enter a vehicle.
     * <p>
     * The preferred seat is used if it is free. Otherwise the player drives if allowed and the driver seat is free,
     * or sits in the first free passenger seat.
     *
     * @param allowDriverSeat true if the player can drive the vehicle
     * @param preferredSeat   {@link SeatSelection#DRIVER}, a passenger seat index, or {@link SeatSelection#NONE}
     * @return true if the player entered the vehicle
     */
    @SuppressWarnings("deprecation")
    public static boolean addPlayerToCar(VehicleEntity ve, Player player, boolean allowDriverSeat, int preferredSeat) {
        if (ve == null || ve.getDriverSeat() == null)
            return false;

        int maxPassengers = ve.getType().getPassagerSpots().size();
        boolean canDrive = allowDriverSeat && ve.getDriverSeat().getPassenger() == null
                && (!Main.requirePermissionToDrive || PermissionHandler.canDrive(player, ve.getType()));

        if (preferredSeat >= 0 && preferredSeat < maxPassengers && isSeatFree(ve, preferredSeat)) {
            return enterPassengerSeat(ve, player, preferredSeat);
        }

        if (canDrive) {
            return enterDriverSeat(ve, player);
        }

        int seatId = getFreeSeat(ve);
        return seatId >= 0 && enterPassengerSeat(ve, player, seatId);
    }

    /**
     * @return true if nobody sits in the passenger seat
     */
    @SuppressWarnings("deprecation")
    public static boolean isSeatFree(VehicleEntity ve, int seatId) {
        Entity seat = ve.getPassager(seatId);
        return seat == null || !seat.isValid() || seat.getPassenger() == null;
    }

    /**
     * @return the index of the first free passenger seat, or -1 if the vehicle is full
     */
    public static int getFreeSeat(VehicleEntity ve) {
        int maxPassengers = ve.getType().getPassagerSpots().size();
        int seatId = ve.getFirstSeat();
        if (seatId >= 0 && seatId < maxPassengers) return seatId;

        for (int i = 0; i < maxPassengers; i++) {
            if (isSeatFree(ve, i)) return i;
        }
        return -1;
    }

    @SuppressWarnings("deprecation")
    private static boolean enterDriverSeat(VehicleEntity ve, Player player) {
        PlayerEnterQAVehicleEvent event = new PlayerEnterQAVehicleEvent(ve, player);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCanceled()) {
            return false;
        }

        if (ve.getOwner() == null && Main.setOwnerIfNoneExist) {
            ve.setOwner(player.getUniqueId());
            if (MessagesConfig.MESSAGE_NOW_OWN_CAR.length() > 1) {
                player.sendMessage(Main.prefix + MessagesConfig.MESSAGE_NOW_OWN_CAR.replace("%car%",
                        ChatColor.stripColor(ve.getType().getDisplayname())));
            }
        }
        ve.getType().playAnimation(ve, Animation.AnimationType.ENTER, "driver");
        ve.getDriverSeat().setPassenger(player);
        return true;
    }

    @SuppressWarnings("deprecation")
    private static boolean enterPassengerSeat(VehicleEntity ve, Player player, int seatId) {
        PlayerEnterQAVehicleEvent event = new PlayerEnterQAVehicleEvent(ve, player);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCanceled()) {
            return false;
        }

        ve.getType().playAnimation(ve, Animation.AnimationType.ENTER, seatId + "");

        Entity seat = ve.getPassager(seatId);
        if (seat != null && seat.isValid() && seat.getPassenger() == null) {
            // Reuse the empty seat instead of spawning another one on top of it
            seat.setPassenger(player);
        } else {
            if (seat != null && !seat.isValid()) ve.getPassagers().remove(seatId);
            setAddPassager(ve, player, seatId);
        }
        return true;
    }

    public static Location getPassagerOffsetLocation(ArmorStand base, AbstractVehicle cartype, int seatID) {
        return getPassagerOffsetLocation((Entity) base, cartype, seatID);
    }

    public static Location getPassagerOffsetLocation(Entity base, AbstractVehicle cartype, int seatID) {
        Vector seatid = cartype.getPassagerSpots().get(seatID);
        return base.getLocation().clone().add(rotateRelToCar(base, seatid, false));
    }

    public static Entity spawnPassager(VehicleEntity vehicleEntity, int seatID) {
        Location offset = getPassagerOffsetLocation(vehicleEntity.getModelEntity(), vehicleEntity.getType(), seatID);
        Entity passagerSeat = vehicleEntity.spawnSeat(offset.clone().subtract(0, 1, 0), seatID);
        passagerSeat.setCustomName(Main.PASSAGER_PREFIX + seatID);
        vehicleEntity.addPassager(seatID, passagerSeat);
        return passagerSeat;
    }

    /**
     * @return a copy of the vehicles in the garage of the player
     */
    public static List<UnlockedVehicle> unlockedVehicles(OfflinePlayer player) {
        return Main.getVehicleStorage().getGarage(player.getUniqueId());
    }

    /**
     * Reads the vehicles from the file of a player.
     *
     * @deprecated the vehicles may be saved in a database, use {@link #unlockedVehicles(OfflinePlayer)}
     */
    @Deprecated
    @SuppressWarnings("unchecked")
    public static List<UnlockedVehicle> parseUnlockedVehicles(File file) {
        FileConfiguration c = YamlConfiguration.loadConfiguration(file);
        return (List<UnlockedVehicle>) c.getList("unlockedVehicles", new ArrayList<>());
    }

    public static void addUnlockedVehicle(OfflinePlayer player, UnlockedVehicle ve) {
        Main.getVehicleStorage().updateGarage(player.getUniqueId(), list -> {
            list.remove(ve);
            list.add(ve);
            return list;
        });
    }

    /**
     * @deprecated the vehicles may be saved in a database
     */
    @Deprecated
    public static File getUnlockedVehiclesFile(OfflinePlayer player) {
        return new File(Main.playerUnlock, player.getUniqueId() + ".yml");
    }

    /**
     * @return the first vehicle of this type in the garage of the player, or null
     */
    public static UnlockedVehicle findUnlockedVehicle(OfflinePlayer player, AbstractVehicle ve) {
        for (UnlockedVehicle vehicle : unlockedVehicles(player)) {
            if (vehicle.getTypeName().equals(ve.getName())) return vehicle;
        }
        return null;
    }

    /**
     * @deprecated the vehicles may be saved in a database
     */
    @Deprecated
    public static List<File> getUnlockedVehiclesFiles() {
        File[] files = Main.playerUnlock.listFiles((folder, name) -> name.endsWith(".yml"));
        return files == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(files));
    }

    /**
     * Changes the garage of the player that owns the file.
     *
     * @deprecated the vehicles may be saved in a database, use {@link #setUnlockedVehicles(OfflinePlayer, List)}
     */
    @Deprecated
    public static void setUnlockedVehicles(File file, List<UnlockedVehicle> vehicles) {
        UUID owner = UUID.fromString(file.getName().replace(".yml", ""));
        Main.getVehicleStorage().updateGarage(owner, list -> vehicles);
    }

    public static void setUnlockedVehicles(OfflinePlayer player, List<UnlockedVehicle> vehicles) {
        Main.getVehicleStorage().updateGarage(player.getUniqueId(), list -> vehicles);
    }

    /**
     * Removes the first vehicle of this type from the garage of the player.
     */
    public static void removeUnlockedVehicle(OfflinePlayer player, AbstractVehicle ve) {
        UnlockedVehicle vehicle = findUnlockedVehicle(player, ve);
        if (vehicle != null) removeUnlockedVehicle(player, vehicle);
    }

    public static void removeUnlockedVehicle(OfflinePlayer player, UnlockedVehicle ve) {
        Main.getVehicleStorage().updateGarage(player.getUniqueId(), list -> {
            list.remove(ve);
            return list;
        });
    }

    /**
     * Removes every vehicle of a type from the garages. Waits for the storage, use it on another thread.
     *
     * @param player null for all the players
     */
    public static void removeUnlockedVehicles(@Nullable OfflinePlayer player, @NotNull String type) {
        Collection<UUID> owners = player != null ? Collections.singleton(player.getUniqueId()) : Main.getVehicleStorage().getGarageOwners();
        for (UUID owner : owners) {
            if (Main.getVehicleStorage().getGarage(owner).stream().noneMatch(ve -> ve.getTypeName().equalsIgnoreCase(type))) continue;
            Main.getVehicleStorage().updateGarage(owner, list -> {
                list.removeIf(ve -> ve.getTypeName().equalsIgnoreCase(type));
                return list;
            });
        }
    }

    public static Object getPlayerData(OfflinePlayer player, String path) {
        File playersFile = new File(Main.playerUnlock, player.getUniqueId() + ".yml");
        FileConfiguration c = YamlConfiguration.loadConfiguration(playersFile);
        return c.get(path);
    }

    public static void setPlayerData(OfflinePlayer player, String path, Object o) {
        File playersFile = new File(Main.playerUnlock, player.getUniqueId() + ".yml");
        FileConfiguration c = YamlConfiguration.loadConfiguration(playersFile);
        c.set(path, o);
        try {
            c.save(playersFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static List<VehicleEntity> getOwnedVehicles(UUID player) {
        List<VehicleEntity> list = new ArrayList<>();
        for (VehicleEntity ve : Main.vehicles) {
            if (ve.getOwner() != null && ve.getOwner().equals(player)) {
                list.add(ve);
            }
        }
        return list;
    }

    public static void giveOrDrop(Inventory inventory, Location location, ItemStack item) {
        if (inventory.firstEmpty() != -1) {
            inventory.addItem(item);
        } else {
            location.getWorld().dropItem(location, item);
        }

    }

    public static boolean isRailMaterial(@NotNull Location location) {
        return isRailMaterial(BlockCollisionUtil.getMaterial(location));
    }

    public static boolean isRailMaterial(@NotNull Material mat) {
        XMaterial material = XMaterial.matchXMaterial(mat);
        return material.equals(XMaterial.RAIL) || material.equals(XMaterial.ACTIVATOR_RAIL) ||
                material.equals(XMaterial.POWERED_RAIL) || material.equals(XMaterial.DETECTOR_RAIL);
    }
}
