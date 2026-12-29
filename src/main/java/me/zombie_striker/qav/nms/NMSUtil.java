package me.zombie_striker.qav.nms;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.render.ModelDisplays;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class NMSUtil {
    private static Method teleport;
    private static Method getHandle;

    @SuppressWarnings("deprecation")
    public static void init() {
        if (!XReflection.supports(1, 18, 0)) {
            QualityArmoryVehicles.getPlugin().getLogger().info("[NMS] Legacy NMS support loaded.");
            return;
        }

        try {
            try {
                Class<?> entityClass = XReflection.getCraftClass("entity.CraftEntity");
                getHandle = entityClass.getMethod("getHandle");
            } catch (Exception | Error ignored) {
                Main.DEBUG("[NMS] Unable to find getHandle method. This may cause bugs. Please report this error.");
            }

            Class<?> entity = XReflection.getNMSClass("world.entity", "Entity");
            try {
                teleport = entity.getMethod("a", double.class, double.class, double.class, float.class, float.class);
            } catch (Exception | Error ignored) {
                try {
                    teleport = entity.getMethod("setLocation", double.class, double.class, double.class, float.class, float.class);
                } catch (Exception | Error ignored2) {
                    // Mojang mapped servers (Paper 1.20.5+, Folia). Without it every teleport falls back to
                    // fallbackTeleport, which ejects the rider: passenger seats then lose their passenger
                    teleport = findMojangTeleport(entity);
                    if (teleport == null)
                        Main.DEBUG("[NMS] Unable to find teleport method. This may cause bugs. Please report this error.");
                }
            }

            QualityArmoryVehicles.getPlugin().getLogger().info("[NMS] Modern NMS support loaded.");
        } catch (Exception | Error e) {
            Main.DEBUG("[NMS] An exception occurred while loading data. This may cause bugs. Please report this error.");
        }
    }

    /**
     * Paper 1.20.5+ and Folia run on Mojang mappings. Folia also does not support {@link Entity#teleport(Location)}, so the position is set directly.
     */
    private static Method findMojangTeleport(Class<?> entity) {
        for (String name : new String[]{"absSnapTo", "absMoveTo"}) {
            try {
                return entity.getMethod(name, double.class, double.class, double.class, float.class, float.class);
            } catch (Exception | Error ignored) {
            }
        }
        return null;
    }

    public static void teleport(Entity entity, Location to) {
        if (SchedulerUtil.isFolia() && (!SchedulerUtil.isOwned(entity) || !SchedulerUtil.isOwned(to) || !entity.getWorld().equals(to.getWorld()))) {
            // Moving the entity directly is only safe within the current region
            fallbackTeleport(entity, to);
            return;
        }

        if (getHandle == null || teleport == null) {
            Main.DEBUG(getHandle == null ? "getHandle is null" : "teleport is null");
            fallbackTeleport(entity, to);
            return;
        }

        try {
            Main.DEBUG("Trying to teleporting with NMS.");
            teleport.invoke(getHandle.invoke(entity), to.getX(), to.getY(), to.getZ(), to.getYaw(), to.getPitch());
        } catch (Exception | Error e) {
            Main.DEBUG("Unable to teleport with NMS. Falling back to legacy teleport.");
            fallbackTeleport(entity, to);
        }
    }

    private static void fallbackTeleport(Entity entity, Location to) {
        Main.DEBUG("Falling back to legacy teleport.");
        List<Entity> riders = new ArrayList<>();
        for (Entity passenger : VehicleEntity.getPassengers(entity)) {
            if (!ModelDisplays.isDisplay(passenger)) riders.add(passenger);
            // They can't be used from another region: new ones are spawned next to the vehicle
            else if (SchedulerUtil.isFolia()) passenger.remove();
        }
        entity.eject();

        if (SchedulerUtil.isFolia()) {
            List<CompletableFuture<Boolean>> teleports = new ArrayList<>();
            for (Entity rider : riders) teleports.add(SchedulerUtil.scheduler().teleportAsync(rider, to));
            teleports.add(SchedulerUtil.scheduler().teleportAsync(entity, to));
            if (riders.isEmpty()) return;

            CompletableFuture.allOf(teleports.toArray(new CompletableFuture[0])).whenComplete((ignored, error) ->
                    SchedulerUtil.scheduler().runAtEntityLater(entity, () -> {
                        for (Entity rider : riders) {
                            if (rider.isValid() && SchedulerUtil.isOwned(rider)) mount(entity, rider);
                        }
                    }, 2L));
            return;
        }

        for (Entity rider : riders) rider.teleport(to);
        entity.teleport(to);
        if (riders.isEmpty()) return;

        Bukkit.getScheduler().runTaskLater(QualityArmoryVehicles.getPlugin(), () -> {
            for (Entity rider : riders) mount(entity, rider);
        }, 2L);
    }

    /**
     * Adds a passenger without removing the other ones, like the displays of the model.
     */
    @SuppressWarnings("deprecation")
    private static void mount(Entity entity, Entity rider) {
        try {
            entity.addPassenger(rider);
        } catch (Error e) { // Before 1.11
            entity.setPassenger(rider);
        }
    }
}
