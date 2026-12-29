package me.zombie_striker.qav.input;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a key can do while driving, besides the names of the {@link me.zombie_striker.qav.finput.FInput}s.
 * When more keys are pressed they are used in this order.
 */
public enum VehicleAction {
    STEER_RIGHT,
    STEER_LEFT,
    BRAKE,
    ACCELERATE,
    /** Handbrake, take off or ballast tanks: it depends on the vehicle */
    SPECIAL,
    UP,
    DOWN,
    /** Manual gears, see AbstractVehicle#hasManualGears() */
    GEAR_UP,
    GEAR_DOWN,
    EXIT,
    NONE;

    /**
     * @return true if it is done once when the key is pressed, even if it is held
     */
    public boolean isSingle() {
        return this == EXIT || this == GEAR_UP || this == GEAR_DOWN;
    }

    /**
     * @return null if it is not one of these actions
     */
    public static @Nullable VehicleAction getByName(@NotNull String name) {
        for (VehicleAction action : values()) {
            if (action.name().equalsIgnoreCase(name)) return action;
        }
        return null;
    }
}
