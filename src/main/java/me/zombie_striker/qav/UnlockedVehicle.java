package me.zombie_striker.qav;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * A vehicle that is not spawned: in a garage or in an item. It keeps everything the vehicle had when it was picked up.
 */
public class UnlockedVehicle implements ConfigurationSerializable {
    private static final List<String> OWN_KEYS = Arrays.asList("type", "health", "inGarage", "id", "uuid", "==");

    private final UUID id;
    private final String typeName;
    private double health;
    private boolean inGarage;
    /** The state of the vehicle, with the keys of {@link VehicleEntity#serialize()} */
    private final Map<String, Object> data = new LinkedHashMap<>();

    public UnlockedVehicle(AbstractVehicle ab, double health, boolean inGarage) {
        this(UUID.randomUUID(), ab, health, inGarage, null);
    }

    public UnlockedVehicle(@NotNull UUID id, @NotNull AbstractVehicle ab, double health, boolean inGarage, @Nullable Map<String, Object> data) {
        this.id = id;
        this.typeName = ab.getName();
        this.health = health;
        this.inGarage = inGarage;
        setData(data);
    }

    public UnlockedVehicle(Map<String, Object> data) {
        this.id = data.get("id") instanceof String ? UUID.fromString((String) data.get("id")) : UUID.randomUUID();
        this.typeName = (String) data.get("type");
        this.inGarage = (boolean) data.getOrDefault("inGarage", true);
        this.health = data.get("health") instanceof Number ? ((Number) data.get("health")).doubleValue() : 0;
        setData(data);
    }

    private void setData(@Nullable Map<String, Object> data) {
        if (data == null) return;
        this.data.putAll(data);
        this.data.keySet().removeAll(OWN_KEYS);
    }

    public @NotNull UnlockedVehicle copy() {
        return new UnlockedVehicle(serialize());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return id.equals(((UnlockedVehicle) o).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    /**
     * @return the ID of the vehicle, the same it has when it is spawned
     */
    public @NotNull UUID getId() {
        return id;
    }

    public void setHealth(double health) {
        this.health = health;
    }

    public double getHealth() {
        return health;
    }

    public void setInGarage(boolean inGarage) {
        this.inGarage = inGarage;
    }

    /**
     * @return true if the vehicle is in the garage
     */
    public boolean isInGarage() {
        return inGarage;
    }

    /**
     * @return the type, null if it is no longer available
     */
    public AbstractVehicle getVehicleType() {
        return QualityArmoryVehicles.getVehicle(typeName);
    }

    public @NotNull String getTypeName() {
        return typeName;
    }

    /**
     * @return the state of the vehicle, like its fuel and trunk
     */
    public @NotNull Map<String, Object> getData() {
        return Collections.unmodifiableMap(data);
    }

    public int getFuel() {
        return data.get("fuel") instanceof Number ? ((Number) data.get("fuel")).intValue() : 0;
    }

    public @NotNull VehicleProperties getProperties() {
        return new VehicleProperties(data.get("properties") instanceof Map ? (Map<?, ?>) data.get("properties") : null);
    }

    @NotNull
    @Override
    public Map<String, Object> serialize() {
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("id", id.toString());
        data.put("type",typeName);
        data.put("health",health);
        data.put("inGarage",inGarage);
        data.putAll(this.data);
        return data;
    }
}
