package me.zombie_striker.qav.storage;

import me.zombie_striker.qav.api.QualityArmoryVehicles;
import me.zombie_striker.qav.UnlockedVehicle;
import me.zombie_striker.qav.VehicleEntity;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.InvalidConfigurationException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Saves the vehicles in a SQLite or MySQL database. A vehicle always has a single row, which is either spawned on a
 * server or in a garage, so it can't be duplicated or lost when it moves from one to the other.
 */
class SqlStorage implements VehicleStorage {
	private static final String SPAWNED = "SPAWNED";
	private static final String GARAGE = "GARAGE";
	private static final String[] MYSQL_DRIVERS = {"com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver", "org.mariadb.jdbc.Driver"};

	private final String url;
	private final Properties properties;
	private final boolean mysql;
	private final String table;
	private final String server;
	private final @Nullable VehicleStorage oldStorage;
	/** The rows written by this server, to only update what changed */
	private final Map<String, String> written = new HashMap<>();
	private Connection connection;

	private SqlStorage(String url, Properties properties, boolean mysql, String prefix, String server, @Nullable VehicleStorage oldStorage) {
		this.url = url;
		this.properties = properties;
		this.mysql = mysql;
		this.table = prefix.replaceAll("[^A-Za-z0-9_]", "") + "vehicles";
		this.server = server;
		this.oldStorage = oldStorage;
	}

	/**
	 * @param oldStorage the storage to import the vehicles from the first time
	 */
	static @NotNull SqlStorage sqlite(@NotNull File file, @Nullable VehicleStorage oldStorage) throws ClassNotFoundException {
		Class.forName("org.sqlite.JDBC");
		return new SqlStorage("jdbc:sqlite:" + file.getAbsolutePath(), new Properties(), false, "qav_", "default", oldStorage);
	}

	static @NotNull SqlStorage mysql(@NotNull ConfigurationSection c, @NotNull String server, @Nullable VehicleStorage oldStorage) throws ClassNotFoundException {
		boolean found = false;
		for (String driver : MYSQL_DRIVERS) {
			try {
				Class.forName(driver);
				found = true;
				break;
			} catch (ClassNotFoundException ignored) {
			}
		}
		if (!found) throw new ClassNotFoundException("No MySQL driver");

		Properties properties = new Properties();
		properties.setProperty("user", c.getString("username", "root"));
		properties.setProperty("password", c.getString("password", ""));
		properties.setProperty("useSSL", String.valueOf(c.getBoolean("useSSL", false)));
		properties.setProperty("connectTimeout", "10000");
		properties.setProperty("characterEncoding", "UTF-8");
		return new SqlStorage("jdbc:mysql://" + c.getString("host", "localhost") + ":" + c.getInt("port", 3306) + "/"
				+ c.getString("database", "minecraft"), properties, true, c.getString("tablePrefix", "qav_"), server, oldStorage);
	}

	@Override
	public void open() throws Exception {
		Connection connection = getConnection();
		boolean first;
		try (ResultSet tables = connection.getMetaData().getTables(connection.getCatalog(), null, table, null)) {
			first = !tables.next();
		}

		try (Statement statement = connection.createStatement()) {
			statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + table + " (id VARCHAR(36) NOT NULL PRIMARY KEY, "
					+ "state VARCHAR(16) NOT NULL, owner VARCHAR(36), type VARCHAR(100) NOT NULL, server VARCHAR(64), "
					+ "data " + (mysql ? "MEDIUMTEXT CHARACTER SET utf8mb4" : "TEXT") + " NOT NULL, updated BIGINT NOT NULL)");
			if (first) {
				statement.executeUpdate("CREATE INDEX " + table + "_owner ON " + table + " (owner)");
				statement.executeUpdate("CREATE INDEX " + table + "_state ON " + table + " (state)");
			}
		}

		if (!first || oldStorage == null) return;
		try {
			importGarages(oldStorage);
		} catch (Exception e) {
			// Without the table they are imported again the next time, instead of leaving the garages empty
			try (Statement statement = getConnection().createStatement()) {
				statement.executeUpdate("DROP TABLE " + table);
			} catch (SQLException suppressed) {
				e.addSuppressed(suppressed);
			}
			throw e;
		}
	}

	private void importGarages(@NotNull VehicleStorage old) throws Exception {
		int count = 0;
		for (UUID owner : old.getGarageOwners()) {
			List<UnlockedVehicle> vehicles = new ArrayList<>(old.loadGarage(owner));
			if (vehicles.removeIf(vehicle -> vehicle.getTypeName() == null))
				logger().warning("Some vehicles of " + owner + " don't have a type, they were not imported");
			if (vehicles.isEmpty()) continue;
			saveGarage(owner, vehicles);
			count += vehicles.size();
		}
		if (count > 0) logger().info("Imported " + count + " vehicles from the garages into the database");
	}

	@Override
	public void close() throws SQLException {
		if (connection != null) connection.close();
	}

	private @NotNull Connection getConnection() throws SQLException {
		// MySQL closes the connections that are not used for a while
		if (connection != null && (!mysql || connection.isValid(5))) return connection;

		connection = DriverManager.getConnection(url, properties);
		if (!mysql) {
			try (Statement statement = connection.createStatement()) {
				statement.execute("PRAGMA journal_mode=WAL");
				statement.execute("PRAGMA synchronous=NORMAL");
			}
		}
		return connection;
	}

	@Override
	public @NotNull List<VehicleEntity> loadSpawned() throws SQLException {
		List<VehicleEntity> vehicles = new ArrayList<>();
		try (PreparedStatement statement = getConnection().prepareStatement("SELECT id, data FROM " + table + " WHERE state = ? AND server = ?")) {
			statement.setString(1, SPAWNED);
			statement.setString(2, server);
			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					String id = result.getString(1);
					String data = result.getString(2);
					try {
						VehicleEntity ve = new VehicleEntity(read(data));
						if (ve.getType() == null) {
							logger().warning("The type of the vehicle " + id + " is missing, it will be loaded when it is added back");
							continue;
						}
						if (ve.getDriverSeat() == null && !ve.isLoading()) {
							logger().warning("The world of the vehicle " + id + " is missing, it will be loaded when it is added back");
							continue;
						}
						vehicles.add(ve);
						// Only the vehicles that are loaded can be removed when they are no longer spawned
						written.put(id, data);
					} catch (Exception e) {
						logger().log(Level.WARNING, "Could not load the vehicle " + id + ": " + e.getMessage());
					}
				}
			}
		}
		return vehicles;
	}

	@Override
	public void saveSpawned(@NotNull Map<String, Map<String, Object>> vehicles) throws SQLException {
		Connection connection = getConnection();
		Map<String, String> changed = new HashMap<>();
		Set<String> removed = new HashSet<>(written.keySet());
		removed.removeAll(vehicles.keySet());

		connection.setAutoCommit(false);
		try {
			try (PreparedStatement statement = prepareReplace(connection)) {
				for (Map.Entry<String, Map<String, Object>> entry : vehicles.entrySet()) {
					String data = write(entry.getValue());
					if (data.equals(written.get(entry.getKey()))) continue;
					addReplace(statement, entry.getKey(), SPAWNED, (String) entry.getValue().get("owner"),
							String.valueOf(entry.getValue().get("type")), data);
					changed.put(entry.getKey(), data);
				}
				if (!changed.isEmpty()) statement.executeBatch();
			}

			if (!removed.isEmpty()) {
				// The vehicles moved to a garage already have another state
				try (PreparedStatement statement = connection.prepareStatement("DELETE FROM " + table + " WHERE id = ? AND state = ? AND server = ?")) {
					for (String id : removed) {
						statement.setString(1, id);
						statement.setString(2, SPAWNED);
						statement.setString(3, server);
						statement.addBatch();
					}
					statement.executeBatch();
				}
			}
			connection.commit();
		} catch (SQLException e) {
			rollback(connection);
			throw e;
		} finally {
			connection.setAutoCommit(true);
		}

		written.keySet().removeAll(removed);
		written.putAll(changed);
	}

	@Override
	public void saveSpawned(@NotNull String id, @NotNull Map<String, Object> vehicle) throws SQLException {
		String data = write(vehicle);
		try (PreparedStatement statement = prepareReplace(getConnection())) {
			addReplace(statement, id, SPAWNED, (String) vehicle.get("owner"), String.valueOf(vehicle.get("type")), data);
			statement.executeBatch();
		}
		written.put(id, data);
	}

	@Override
	public @NotNull List<UnlockedVehicle> loadGarage(@NotNull UUID owner) throws SQLException {
		List<UnlockedVehicle> vehicles = new ArrayList<>();
		try (PreparedStatement statement = getConnection().prepareStatement("SELECT id, data FROM " + table + " WHERE owner = ? AND state = ?")) {
			statement.setString(1, owner.toString());
			statement.setString(2, GARAGE);
			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					try {
						vehicles.add(new UnlockedVehicle(read(result.getString(2))));
					} catch (Exception e) {
						logger().log(Level.WARNING, "Could not load the vehicle " + result.getString(1) + " of " + owner + ": " + e.getMessage());
					}
				}
			}
		}
		return vehicles;
	}

	@Override
	public void saveGarage(@NotNull UUID owner, @NotNull List<UnlockedVehicle> vehicles) throws SQLException {
		Connection connection = getConnection();
		Set<String> removed = new HashSet<>();
		try (PreparedStatement statement = connection.prepareStatement("SELECT id FROM " + table + " WHERE owner = ? AND state = ?")) {
			statement.setString(1, owner.toString());
			statement.setString(2, GARAGE);
			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) removed.add(result.getString(1));
			}
		}

		connection.setAutoCommit(false);
		try {
			if (!vehicles.isEmpty()) {
				try (PreparedStatement statement = prepareReplace(connection)) {
					for (UnlockedVehicle vehicle : vehicles) {
						String id = vehicle.getId().toString();
						addReplace(statement, id, GARAGE, owner.toString(), vehicle.getTypeName(), write(vehicle.serialize()));
						removed.remove(id);
						written.remove(id);
					}
					statement.executeBatch();
				}
			}
			if (!removed.isEmpty()) {
				try (PreparedStatement statement = connection.prepareStatement("DELETE FROM " + table + " WHERE id = ? AND state = ?")) {
					for (String id : removed) {
						statement.setString(1, id);
						statement.setString(2, GARAGE);
						statement.addBatch();
					}
					statement.executeBatch();
				}
			}
			connection.commit();
		} catch (SQLException e) {
			rollback(connection);
			throw e;
		} finally {
			connection.setAutoCommit(true);
		}
	}

	@Override
	public @NotNull Set<UUID> getGarageOwners() throws SQLException {
		Set<UUID> owners = new HashSet<>();
		try (PreparedStatement statement = getConnection().prepareStatement("SELECT DISTINCT owner FROM " + table + " WHERE state = ?")) {
			statement.setString(1, GARAGE);
			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) owners.add(UUID.fromString(result.getString(1)));
			}
		}
		return owners;
	}

	private @NotNull PreparedStatement prepareReplace(@NotNull Connection connection) throws SQLException {
		return connection.prepareStatement("REPLACE INTO " + table + " (id, state, owner, type, server, data, updated) VALUES (?, ?, ?, ?, ?, ?, ?)");
	}

	private void addReplace(@NotNull PreparedStatement statement, @NotNull String id, @NotNull String state, @Nullable String owner,
							@NotNull String type, @NotNull String data) throws SQLException {
		statement.setString(1, id);
		statement.setString(2, state);
		statement.setString(3, owner);
		statement.setString(4, type);
		statement.setString(5, state.equals(SPAWNED) ? server : null);
		statement.setString(6, data);
		statement.setLong(7, System.currentTimeMillis());
		statement.addBatch();
	}

	private static void rollback(@NotNull Connection connection) {
		try {
			connection.rollback();
		} catch (SQLException ignored) {
		}
	}

	private static @NotNull String write(@NotNull Map<String, Object> data) {
		YamlConfiguration yaml = new YamlConfiguration();
		data.forEach(yaml::set);
		return yaml.saveToString();
	}

	private static @NotNull Map<String, Object> read(@NotNull String data) throws InvalidConfigurationException {
		YamlConfiguration yaml = new YamlConfiguration();
		yaml.loadFromString(data);
		return toMap(yaml);
	}

	private static @NotNull Map<String, Object> toMap(@NotNull ConfigurationSection section) {
		Map<String, Object> map = new LinkedHashMap<>();
		for (String key : section.getKeys(false)) {
			Object value = section.get(key);
			map.put(key, value instanceof ConfigurationSection ? toMap((ConfigurationSection) value) : value);
		}
		return map;
	}

	private static @NotNull Logger logger() {
		return QualityArmoryVehicles.getPlugin().getLogger();
	}
}
