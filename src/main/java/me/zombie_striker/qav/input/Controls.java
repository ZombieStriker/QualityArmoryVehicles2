package me.zombie_striker.qav.input;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.finput.FInput;
import me.zombie_striker.qav.finput.FInputManager;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The action of every key: chosen by the vehicle files, the same for every player.
 */
public final class Controls implements Listener {
    /** How long a packet is valid for, on the versions that send the keys every tick */
    private static final long SHIFT_MILLIS = 250;

    private static final Map<UUID, Long> SHIFT = new ConcurrentHashMap<>();
    private static final Set<UUID> LEAVING = ConcurrentHashMap.newKeySet();

    /**
     * @return the name of a {@link VehicleAction} or of a {@link FInput}
     */
    public static @NotNull String get(@NotNull AbstractVehicle type, @NotNull VehicleInput key) {
        // There must always be a way out
        if (key == VehicleInput.SHIFT && !hasOtherExit(type)) return VehicleAction.EXIT.name();
        return getAction(type, key);
    }

    private static boolean hasOtherExit(AbstractVehicle type) {
        for (VehicleInput other : VehicleInput.values())
            if (other != VehicleInput.SHIFT && getAction(type, other).equals(VehicleAction.EXIT.name())) return true;
        return false;
    }

    /**
     * @return true if a key of the vehicle does the action
     */
    public static boolean isUsed(@NotNull AbstractVehicle type, @NotNull VehicleAction action) {
        for (String used : type.getControls().values()) if (used.equalsIgnoreCase(action.name())) return true;
        return false;
    }

    /**
     * @return how much the wheel of the mouse has been moved, positive when it goes up
     */
    public static int getWheelSteps(@NotNull PlayerItemHeldEvent e) {
        // From the last slot to the first one is a single step
        return Math.floorMod(e.getPreviousSlot() - e.getNewSlot() + 4, 9) - 4;
    }

    /**
     * @return true if it is the name of an action or of an input
     */
    public static boolean isValid(@NotNull String action) {
        return VehicleAction.getByName(action) != null || FInputManager.getHandler(action) != null;
    }

    /**
     * @return the action chosen by the file of the vehicle
     */
    public static @NotNull String getAction(@NotNull AbstractVehicle type, @NotNull VehicleInput key) {
        String action = type.getControls().get(key);
        if (action != null) return action.toUpperCase(Locale.ROOT);
        FInput input;
        switch (key) {
            case FORWARD: return VehicleAction.ACCELERATE.name();
            case BACKWARD: return VehicleAction.BRAKE.name();
            case LEFT: return VehicleAction.STEER_LEFT.name();
            case RIGHT: return VehicleAction.STEER_RIGHT.name();
            case SPACE: return VehicleAction.SPECIAL.name();
            case SHIFT: return VehicleAction.EXIT.name();
            // Inputs added by other plugins
            case LMB: input = type.getInput(FInput.ClickType.LEFT); break;
            case RMB: input = type.getInput(FInput.ClickType.RIGHT); break;
            default: input = type.getInput(FInput.ClickType.F); break;
        }
        return input == null ? VehicleAction.NONE.name() : input.getName().toUpperCase(Locale.ROOT);
    }

    /**
     * Called when a packet with the keys is received.
     */
    static void updateShift(@NotNull Player player, boolean pressed) {
        if (pressed) SHIFT.put(player.getUniqueId(), System.currentTimeMillis());
        else SHIFT.remove(player.getUniqueId());
    }

    /**
     * Makes the driver leave the vehicle with a key that is not the one of the game.
     */
    public static void leave(@NotNull Player player) {
        LEAVING.add(player.getUniqueId());
        try {
            player.leaveVehicle();
        } finally {
            LEAVING.remove(player.getUniqueId());
        }
    }

    /**
     * The game always leaves the vehicles with shift: it is stopped when the key does something else. The event has been
     * moved to another package, so it is registered by its name.
     */
    @SuppressWarnings("unchecked")
    public static void register(@NotNull Main plugin) {
        Controls listener = new Controls();
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        for (String name : new String[]{"org.bukkit.event.entity.EntityDismountEvent", "org.spigotmc.event.entity.EntityDismountEvent"}) {
            try {
                Class<? extends Event> event = (Class<? extends Event>) Class.forName(name);
                Method getDismounted = event.getMethod("getDismounted");
                if (!Cancellable.class.isAssignableFrom(event)) return;
                Bukkit.getPluginManager().registerEvent(event, listener, EventPriority.LOW, (l, e) -> {
                    if (!event.isInstance(e)) return;
                    try {
                        if (((EntityEvent) e).getEntity() instanceof Player
                                && keepsRiding((Player) ((EntityEvent) e).getEntity(), (Entity) getDismounted.invoke(e)))
                            ((Cancellable) e).setCancelled(true);
                    } catch (ReflectiveOperationException ex) {
                        Main.DEBUG("Could not read the dismount event: " + ex);
                    }
                }, plugin);
                return;
            } catch (ReflectiveOperationException | LinkageError ignored) { // Another version
            }
        }
    }

    private static boolean keepsRiding(Player player, Entity seat) {
        if (LEAVING.contains(player.getUniqueId()) || player.isDead() || !player.isOnline() || !seat.isValid()) return false;
        Long pressed = SHIFT.get(player.getUniqueId());
        if (!player.isSneaking() && (pressed == null || System.currentTimeMillis() - pressed > SHIFT_MILLIS)) return false;
        VehicleEntity ve = QualityArmoryVehicles.getVehicleEntityByEntity(seat);
        if (ve == null || ve.isInvalid() || !seat.equals(ve.getDriverSeat())) return false;
        return !get(ve.getType(), VehicleInput.SHIFT).equals(VehicleAction.EXIT.name());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        SHIFT.remove(e.getPlayer().getUniqueId());
    }
}
