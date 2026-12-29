package me.zombie_striker.qav.stations;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qav.Main;
import org.bukkit.block.Block;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A fuel pump or a mechanic, two blocks high. Stations without an owner belong to the server and never run out of stock.
 */
public final class Station {
	private final String world;
	private final int x, y, z;
	private final int yaw;
	private final StationType type;
	private final @Nullable UUID owner;
	private final String ownerName;
	private int price;
	private int stock;
	private int earnings;
	/** The sale in progress, null if the station is free */
	private volatile StationSale sale;

	public Station(@NotNull Block block, int yaw, @NotNull StationType type, @Nullable Player owner) {
		this(block.getWorld().getName(), block.getX(), block.getY(), block.getZ(), yaw, type,
				owner == null ? null : owner.getUniqueId(), owner == null ? "" : owner.getName());
		this.price = type.getDefaultPrice();
	}

	private Station(String world, int x, int y, int z, int yaw, StationType type, @Nullable UUID owner, String ownerName) {
		this.world = world;
		this.x = x;
		this.y = y;
		this.z = z;
		this.yaw = yaw;
		this.type = type;
		this.owner = owner;
		this.ownerName = ownerName;
	}

	/**
	 * @return true if this server can show the models of the resource pack, otherwise the stations are made of blocks
	 */
	public static boolean hasModels() {
		return Main.packInterface && !Main.useDamage && XReflection.supports(1, 21, 4);
	}

	static @Nullable Station load(@NotNull ConfigurationSection c) {
		StationType type = StationType.parse(c.getString("type", ""));
		String world = c.getString("world");
		if (type == null || world == null) return null;

		String owner = c.getString("owner");
		Station station = new Station(world, c.getInt("x"), c.getInt("y"), c.getInt("z"), c.getInt("yaw"), type,
				owner == null ? null : UUID.fromString(owner), c.getString("ownerName", ""));
		station.price = c.getInt("price", type.getDefaultPrice());
		station.stock = c.getInt("stock");
		station.earnings = c.getInt("earnings");
		return station;
	}

	synchronized void save(@NotNull ConfigurationSection c) {
		c.set("type", type.name());
		c.set("world", world);
		c.set("x", x);
		c.set("y", y);
		c.set("z", z);
		c.set("yaw", yaw);
		if (owner != null) {
			c.set("owner", owner.toString());
			c.set("ownerName", ownerName);
			c.set("stock", stock);
			c.set("earnings", earnings);
		}
		c.set("price", price);
	}

	/**
	 * @return the lower block, null if the world is not loaded
	 */
	public @Nullable Location getLocation() {
		World world = Bukkit.getWorld(this.world);
		return world == null ? null : new Location(world, x, y, z, yaw, 0);
	}

	static @NotNull Material getMaterial(@NotNull StationType type, boolean upper) {
		if (hasModels()) return Material.BARRIER;
		return upper ? type.getBlock() : Material.IRON_BLOCK;
	}

	/**
	 * Places the blocks of the station if they are missing. They change with the availability of the models.
	 */
	void placeBlocks() {
		Location location = getLocation();
		if (location == null) return;
		Block lower = location.getBlock();
		Block upper = lower.getRelative(0, 1, 0);
		Material lowerType = getMaterial(type, false), upperType = getMaterial(type, true);
		if (lower.getType() != lowerType) lower.setType(lowerType);
		if (upper.getType() != upperType) upper.setType(upperType);
	}

	void removeBlocks() {
		Location location = getLocation();
		if (location == null) return;
		location.getBlock().setType(Material.AIR);
		location.getBlock().getRelative(0, 1, 0).setType(Material.AIR);
	}

	@NotNull String getKey() {
		return key(world, x, y, z);
	}

	static @NotNull String key(@NotNull String world, int x, int y, int z) {
		return world + ";" + x + ";" + y + ";" + z;
	}

	public @NotNull StationType getType() {
		return type;
	}

	public @Nullable UUID getOwner() {
		return owner;
	}

	public @NotNull String getOwnerName() {
		return ownerName;
	}

	public boolean canManage(@NotNull Player player) {
		return player.getUniqueId().equals(owner) || player.hasPermission(StationManager.PERM_ADMIN);
	}

	/**
	 * @return the price of a litre of fuel or of a percentage of health
	 */
	public synchronized int getPrice() {
		return price;
	}

	public synchronized void setPrice(int price) {
		this.price = Math.max(0, price);
	}

	public synchronized int getStock() {
		return owner == null ? Integer.MAX_VALUE : stock;
	}

	/**
	 * @return the units added, less than the given ones if the station is full
	 */
	public synchronized int addStock(int units) {
		int added = Math.max(0, Math.min(units, Main.stationMaxStock - stock));
		stock += added;
		return added;
	}

	synchronized int getEarnings() {
		return earnings;
	}

	/**
	 * Takes a unit from the stock.
	 *
	 * @return false if the station is empty
	 */
	synchronized boolean sell(int paid) {
		if (owner == null) return true;
		if (stock <= 0) return false;
		stock--;
		earnings += paid;
		return true;
	}

	synchronized int withdraw() {
		int amount = earnings;
		earnings = 0;
		return amount;
	}

	@Nullable StationSale getSale() {
		return sale;
	}

	void setSale(@Nullable StationSale sale) {
		this.sale = sale;
	}
}
