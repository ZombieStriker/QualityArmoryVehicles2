package me.zombie_striker.qav.editor;

import com.cryptomorin.xseries.messages.ActionBar;
import com.cryptomorin.xseries.reflection.XReflection;
import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qav.attachments.Attachment;
import me.zombie_striker.qav.config.VehicleLoader;
import me.zombie_striker.qav.hitbox.HitboxBox;
import me.zombie_striker.qav.hitbox.HitboxVisualizer;
import me.zombie_striker.qav.hitbox.VehicleFrame;
import me.zombie_striker.qav.Main;
import me.zombie_striker.qav.MessagesConfig;
import me.zombie_striker.qav.util.EffectUtil;
import me.zombie_striker.qav.util.SchedulerUtil;
import me.zombie_striker.qav.VehicleEntity;
import me.zombie_striker.qav.vehicles.AbstractVehicle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * A player that is editing a type of vehicle. The changes are shown on all of the vehicles of the type, and written to
 * its file at the end.
 */
public final class EditorSession {
	private static final double STEP = 0.1, FINE_STEP = 0.01;
	private static final double MARKER = 0.4;
	/** The height of a wheel over the feet of its armor stand */
	private static final double MODEL_HEIGHT = 1.69;
	private static final int SELECTED = 0xFFB020;
	private static final int[] AXIS_COLORS = {0xFF5555, 0x55FF55, 0x5599FF};
	private static final String[] AXIS_CODES = {"&c", "&a", "&9"};

	private final Player player;
	private final VehicleEntity vehicle;
	private final AbstractVehicle type;
	private final File file;
	private final YamlConfiguration config;
	private final List<EditorElement> elements = new ArrayList<>();
	private final Map<EditorStat, Double> stats = new EnumMap<>(EditorStat.class);
	/** To go back if the changes are discarded */
	private final List<EditorElement> originalElements = new ArrayList<>();
	private final Map<EditorStat, Double> originalStats = new EnumMap<>(EditorStat.class);
	private final List<Attachment> originalAttachments;
	private final boolean generatedHitbox;
	private final Boolean originalGears;
	private boolean seatsChanged, hitboxChanged, driverChanged, attachmentsChanged, statsChanged;
	/** EditorOverlay, not referenced by its type because it does not exist before 1.19.4 */
	private Object overlay;
	private EditorElement selected;
	private EditorElement.Axis axis = EditorElement.Axis.FORWARD;
	private int ticks = 0;
	/** Changed by the wheel, it goes back at the end */
	private final int heldSlot;

	EditorSession(@NotNull Player player, @NotNull VehicleEntity vehicle, @NotNull File file) {
		this.player = player;
		this.vehicle = vehicle;
		this.type = vehicle.getType();
		this.heldSlot = player.getInventory().getHeldItemSlot();
		this.file = file;
		this.config = load();
		this.originalGears = type.getManualGears();
		this.generatedHitbox = type.getHitbox().isGenerated();
		this.originalAttachments = new ArrayList<>(type.getAttachments());

		// Without it the driver is always on the model
		if (Main.separateModelAndDriver) elements.add(EditorElement.of(EditorElement.Kind.DRIVER, null, type.getDriverSeatLocal()));
		for (Map.Entry<Vector, Integer> seat : type.getPassagerSizes().entrySet()) elements.add(EditorElement.seat(seat.getKey(), seat.getValue()));
		for (HitboxBox box : type.getHitbox().getBoxes()) elements.add(EditorElement.of(box));
		ConfigurationSection attachments = config.getConfigurationSection("attachments");
		if (attachments != null) {
			for (String key : attachments.getKeys(false)) {
				if (getAttachment(key) != null) elements.add(EditorElement.of(EditorElement.Kind.ATTACHMENT, key, attachments.getVector(key + ".position", new Vector())));
			}
		}
		for (EditorElement element : elements) originalElements.add(copy(element));
		for (EditorStat stat : EditorStat.values()) stats.put(stat, stat.get(type));
		originalStats.putAll(stats);
		if (!elements.isEmpty()) selected = elements.get(0);
		if (!XReflection.supports(1, 19, 4)) HitboxVisualizer.toggle(player);
	}

	private YamlConfiguration load() {
		YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
		VehicleLoader.convertLegacyAttachments(config, type.getName());
		return config;
	}

	private static EditorElement copy(EditorElement element) {
		return element.getKind() == EditorElement.Kind.BOX ? EditorElement.of(element.toBox())
				: element.getKind() == EditorElement.Kind.SEAT ? EditorElement.seat(element.getPosition(), element.getSeatSize())
				: EditorElement.of(element.getKind(), element.getKey(), element.getPosition());
	}

	/**
	 * The attachments are found by the name of their section, that is only known by the loaded one through its options.
	 */
	private @Nullable Attachment getAttachment(String key) {
		ConfigurationSection section = config.getConfigurationSection("attachments");
		if (section == null) return null;
		List<String> keys = new ArrayList<>(section.getKeys(false));
		int index = keys.indexOf(key);
		// An invalid section is not loaded: the others can't be recognized
		return index < 0 || type.getAttachments().size() < keys.size() ? null : type.getAttachments().get(index);
	}

	public @NotNull Player getPlayer() {
		return player;
	}

	public @NotNull AbstractVehicle getType() {
		return type;
	}

	public @NotNull List<EditorElement> getElements() {
		return elements;
	}

	public @Nullable EditorElement getSelected() {
		return selected;
	}

	public @NotNull EditorElement.Axis getAxis() {
		return axis;
	}

	public double getStat(@NotNull EditorStat stat) {
		return stats.get(stat);
	}

	public void setStat(@NotNull EditorStat stat, double value) {
		stats.put(stat, value);
		statsChanged = true;
		stat.set(type, value);
	}

	/**
	 * Enables or disables the manual gears for this type of vehicle.
	 */
	public void toggleGears() {
		type.setManualGears(!type.hasManualGears());
		statsChanged = true;
	}

	/**
	 * @return false if the vehicle has been removed or is too far
	 */
	boolean isValid() {
		return !vehicle.isInvalid() && player.isOnline() && vehicle.getDriverSeat() != null
				&& player.getWorld().equals(vehicle.getDriverSeat().getWorld())
				&& player.getLocation().distanceSquared(vehicle.getDriverSeat().getLocation()) < 64 * 64;
	}

	public void select(@NotNull EditorElement element) {
		selected = element;
		if (!element.has(axis)) axis = EditorElement.Axis.FORWARD;
	}

	/**
	 * Selects the next direction or size.
	 */
	void nextAxis() {
		if (selected == null) return;
		EditorElement.Axis[] all = EditorElement.Axis.values();
		do {
			axis = all[(axis.ordinal() + 1) % all.length];
		} while (!selected.has(axis));
		EffectUtil.sound(player, "ui.button.click", 0.3f, 1.6f);
	}

	/**
	 * Moves the selected element along the current direction.
	 */
	void nudge(int steps, boolean fine) {
		if (selected == null) return;
		setValue(axis, selected.get(axis) + steps * (fine ? FINE_STEP : STEP));
		EffectUtil.sound(player, "block.note_block.hat", 0.25f, steps > 0 ? 1.6f : 1.2f);
	}

	public void setValue(@NotNull EditorElement.Axis axis, double value) {
		if (selected == null) return;
		selected.set(axis, value);
		apply(selected.getKind());
		sendHud();
	}

	/**
	 * Puts the selected element where the player is standing.
	 */
	public void bringHere() {
		VehicleFrame frame = VehicleFrame.of(vehicle);
		if (selected == null || frame == null) return;
		Vector local = frame.toLocal(player.getLocation().toVector());
		if (selected.getKind() == EditorElement.Kind.SEAT) local.subtract(type.getDriverSeatLocal());
		selected.setPosition(local);
		apply(selected.getKind());
	}

	public void addSeat() {
		add(EditorElement.seat(new Vector(-1, 0, 0), 0));
	}

	public void addBox() {
		add(EditorElement.of(HitboxBox.of(1, 1, 1, 0, 0, 0)));
	}

	/**
	 * Copies an element to the other side of the vehicle.
	 */
	public void mirror(@NotNull EditorElement element) {
		if (element.getKind() == EditorElement.Kind.DRIVER) return;
		if (element.getKind() != EditorElement.Kind.ATTACHMENT) {
			add(element.mirror(null));
			return;
		}
		ConfigurationSection source = config.getConfigurationSection("attachments." + element.getKey());
		String key = newKey(element.getKey());
		if (source == null) return;
		for (Map.Entry<String, Object> option : source.getValues(true).entrySet())
			if (!(option.getValue() instanceof ConfigurationSection)) config.set("attachments." + key + "." + option.getKey(), option.getValue());
		addAttachment(element.mirror(key));
	}

	/**
	 * @return why it is not valid, null if it has been added
	 */
	public @Nullable String addAttachment(@NotNull String typeName, int id) {
		String key = newKey(typeName.toLowerCase(Locale.ROOT));
		config.set("attachments." + key + ".type", typeName);
		config.set("attachments." + key + ".material", type.getMaterial().name());
		config.set("attachments." + key + ".id", id);
		return addAttachment(EditorElement.of(EditorElement.Kind.ATTACHMENT, key, new Vector()));
	}

	private String addAttachment(EditorElement element) {
		String path = "attachments." + element.getKey();
		config.set(path + ".position", element.getPosition());
		int index = config.getConfigurationSection("attachments").getKeys(false).size() - 1;
		try {
			Attachment attachment = VehicleLoader.loadAttachment(config.getConfigurationSection(path));
			VehicleLoader.registerItem(attachment.getMaterial(), attachment.getId());
			// The ones of the other plugins are after the ones of the file
			type.getAttachments().add(Math.min(index, type.getAttachments().size()), attachment);
		} catch (RuntimeException e) {
			config.set(path, null);
			return e.getMessage();
		}
		respawnAttachments();
		add(element);
		return null;
	}

	private String newKey(String base) {
		String name = base.replaceAll("_\\d+$", "");
		int i = 2;
		while (config.contains("attachments." + name + "_" + i)) i++;
		return config.contains("attachments." + name) ? name + "_" + i : name;
	}

	private void add(EditorElement element) {
		int index = 0;
		for (int i = 0; i < elements.size(); i++) if (elements.get(i).getKind().compareTo(element.getKind()) <= 0) index = i + 1;
		elements.add(index, element);
		select(element);
		apply(element.getKind());
	}

	public void remove(@NotNull EditorElement element) {
		if (element.getKind() == EditorElement.Kind.DRIVER) return;
		if (element.getKind() == EditorElement.Kind.ATTACHMENT) {
			type.getAttachments().remove(getAttachment(element.getKey()));
			config.set("attachments." + element.getKey(), null);
			respawnAttachments();
		}
		elements.remove(element);
		if (selected == element) selected = elements.isEmpty() ? null : elements.get(0);
		if (selected != null) select(selected);
		apply(element.getKind());
	}

	private void respawnAttachments() {
		for (VehicleEntity ve : Main.vehicles) {
			if (ve.getType() != type || ve.getDriverSeat() == null) continue;
			SchedulerUtil.runAtEntity(ve.getDriverSeat(), ve::respawnAttachments);
		}
	}

	private List<EditorElement> get(EditorElement.Kind kind) {
		List<EditorElement> list = new ArrayList<>();
		for (EditorElement element : elements) if (element.getKind() == kind) list.add(element);
		return list;
	}

	/**
	 * Shows the changes on the vehicles.
	 */
	private void apply(EditorElement.Kind kind) {
		switch (kind) {
			case DRIVER:
				driverChanged = true;
				for (EditorElement element : get(kind)) type.setDriverSeat(element.getPosition());
				break;
			case SEAT:
				seatsChanged = true;
				LinkedHashMap<Vector, Integer> seats = new LinkedHashMap<>();
				for (EditorElement element : get(kind)) {
					Vector position = element.getPosition();
					// Two seats can't be in the same place
					while (seats.containsKey(position)) position.setZ(position.getZ() + 0.001);
					seats.put(position, element.getSeatSize());
				}
				type.setPassagerSpots(seats);
				break;
			case BOX:
				hitboxChanged = true;
				List<HitboxBox> boxes = new ArrayList<>();
				for (EditorElement element : get(kind)) boxes.add(element.toBox());
				type.setHitbox(boxes);
				break;
			case ATTACHMENT:
				attachmentsChanged = true;
				for (EditorElement element : get(kind)) {
					Attachment attachment = getAttachment(element.getKey());
					if (attachment != null) attachment.getVector().copy(element.getPosition());
				}
				break;
		}
	}

	/**
	 * Goes back to how the vehicle was.
	 */
	void discard() {
		elements.clear();
		elements.addAll(originalElements);
		type.getAttachments().clear();
		type.getAttachments().addAll(originalAttachments);
		config.set("attachments", load().get("attachments"));
		for (EditorElement.Kind kind : EditorElement.Kind.values()) if (kind != EditorElement.Kind.BOX) apply(kind);
		if (generatedHitbox) type.setHitbox(null);
		else apply(EditorElement.Kind.BOX);
		respawnAttachments();
		type.setManualGears(originalGears);
		for (Map.Entry<EditorStat, Double> stat : originalStats.entrySet()) stat.getKey().set(type, stat.getValue());
	}

	public boolean isChanged() {
		return seatsChanged || hitboxChanged || driverChanged || attachmentsChanged || statsChanged;
	}

	/**
	 * Writes the changes to the vehicle file, the old one is kept in the backups folder. The file is read again to keep what
	 * has been changed by hand in the meantime.
	 */
	void save() throws IOException {
		if (!isChanged()) return;
		YamlConfiguration config = new YamlConfiguration();
		try {
			config.load(file);
		} catch (InvalidConfigurationException e) {
			throw new IOException(e);
		}
		if (driverChanged) for (EditorElement element : get(EditorElement.Kind.DRIVER)) config.set("driverseat.Offset", element.getPosition());
		if (seatsChanged) {
			List<Vector> seats = new ArrayList<>();
			for (EditorElement element : get(EditorElement.Kind.SEAT)) seats.add(encode(element));
			config.set("passagers", seats);
		}
		if (hitboxChanged) {
			List<Map<String, Object>> boxes = new ArrayList<>();
			for (EditorElement element : get(EditorElement.Kind.BOX)) {
				Map<String, Object> box = new LinkedHashMap<>();
				box.put("length", element.get(EditorElement.Axis.LENGTH));
				box.put("width", element.get(EditorElement.Axis.WIDTH));
				box.put("height", element.get(EditorElement.Axis.HEIGHT));
				box.put("x", element.get(EditorElement.Axis.FORWARD));
				box.put("y", element.get(EditorElement.Axis.UP));
				box.put("z", element.get(EditorElement.Axis.SIDE));
				boxes.add(box);
			}
			config.set("hitbox", boxes.isEmpty() ? null : boxes);
		}
		if (attachmentsChanged) {
			config.set("attachments", this.config.get("attachments"));
			for (EditorElement element : get(EditorElement.Kind.ATTACHMENT)) config.set("attachments." + element.getKey() + ".position", element.getPosition());
		}
		if (statsChanged) {
			if (!Objects.equals(type.getManualGears(), originalGears)) config.set("manualGears", type.getManualGears());
			for (Map.Entry<EditorStat, Double> stat : stats.entrySet())
				if (!stat.getValue().equals(originalStats.get(stat.getKey()))) config.set(stat.getKey().getPath(), stat.getKey().toConfig(stat.getValue()));
		}

		// Outside of the folder of the vehicles, or it would be loaded
		File backups = new File(file.getParentFile().getParentFile(), "backups");
		if (!backups.isDirectory() && !backups.mkdirs()) throw new IOException("Could not create " + backups);
		Files.copy(file.toPath(), new File(backups, file.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
		config.save(file);
	}

	/**
	 * The whole part of the height of a seat from 0 to 2 is ignored by the loader, see VehicleLoader.
	 */
	private static Vector encode(EditorElement seat) {
		Vector position = seat.getPosition();
		double y = position.getY();
		if (y >= 1) y += 2;
		else if (y >= 0) y += seat.getSeatSize();
		return position.setY(y);
	}

	/**
	 * Draws the parts of the vehicle.
	 */
	void tick() {
		if (ticks++ % 5 == 0) sendHud();
		if (!XReflection.supports(1, 19, 4)) return;
		VehicleFrame frame = VehicleFrame.of(vehicle);
		if (frame == null) return;
		if (overlay == null) overlay = new EditorOverlay(player);
		EditorOverlay boxes = (EditorOverlay) overlay;

		for (EditorElement element : elements) {
			boolean active = element == selected;
			Vector position = element.getPosition();
			if (element.getKind() == EditorElement.Kind.BOX) {
				// The other boxes would hide what is inside
				draw(boxes, element, frame, position, element.get(EditorElement.Axis.LENGTH), element.get(EditorElement.Axis.HEIGHT),
						element.get(EditorElement.Axis.WIDTH), active ? XMaterial.ORANGE_STAINED_GLASS : XMaterial.GLASS, active ? SELECTED : 0x40D6C4);
				if (active) drawAxis(boxes, frame, position.add(new Vector(0, element.get(EditorElement.Axis.HEIGHT) / 2, 0)));
				continue;
			}
			XMaterial material = element.getKind() == EditorElement.Kind.DRIVER ? XMaterial.RED_CONCRETE
					: element.getKind() == EditorElement.Kind.SEAT ? XMaterial.LIME_CONCRETE : XMaterial.PURPLE_CONCRETE;
			int color = element.getKind() == EditorElement.Kind.DRIVER ? 0xEC483E : element.getKind() == EditorElement.Kind.SEAT ? 0x68D662 : 0xC66EF0;
			if (element.getKind() == EditorElement.Kind.SEAT) position.add(type.getDriverSeatLocal());
			position.add(new Vector(0, element.getKind() == EditorElement.Kind.ATTACHMENT ? MODEL_HEIGHT : 0.5, 0));
			draw(boxes, element, frame, position.clone().subtract(new Vector(0, MARKER / 2, 0)), MARKER, MARKER, MARKER,
					active ? XMaterial.ORANGE_CONCRETE : material, active ? SELECTED : color);
			if (active) drawAxis(boxes, frame, position);
		}
		boxes.flush();
	}

	/**
	 * A line in the direction the element is moved to.
	 */
	private void drawAxis(EditorOverlay boxes, VehicleFrame frame, Vector center) {
		int direction = axis == EditorElement.Axis.FORWARD || axis == EditorElement.Axis.LENGTH ? 0
				: axis == EditorElement.Axis.UP || axis == EditorElement.Axis.HEIGHT ? 1 : 2;
		XMaterial material = direction == 0 ? XMaterial.RED_CONCRETE : direction == 1 ? XMaterial.LIME_CONCRETE : XMaterial.BLUE_CONCRETE;
		double length = 4, thick = 0.06;
		Vector bottom = center.clone().subtract(new Vector(0, direction == 1 ? length / 2 : thick / 2, 0));
		draw(boxes, "axis", frame, bottom, direction == 0 ? length : thick, direction == 1 ? length : thick, direction == 2 ? length : thick,
				material, AXIS_COLORS[direction]);
	}

	private void draw(EditorOverlay boxes, Object key, VehicleFrame frame, Vector local, double length, double height, double width, XMaterial material, int color) {
		Location location = frame.toWorldLocation(local);
		location.setYaw((float) Math.toDegrees(vehicle.getAngleRotation()));
		Material block = material.parseMaterial();
		boxes.draw(key, location, length, height, width, block == null ? Material.STONE : block, color);
	}

	private void sendHud() {
		if (selected == null) {
			ActionBar.sendActionBar(player, MessagesConfig.colorize(MessagesConfig.EDITOR_HUD_EMPTY));
			return;
		}
		// The sign is always written, or the whole line would move when a number changes it
		StringBuilder text = new StringBuilder("&6").append(getName(selected)).append(" &8| ");
		for (EditorElement.Axis other : EditorElement.Axis.values()) {
			if (!selected.has(other) || other.isSize() != axis.isSize()) continue;
			String name = MessagesConfig.EDITOR_AXES.get(other), value = String.format(Locale.ROOT, "%+.2f", selected.get(other));
			text.append(other == axis ? AXIS_CODES[other.ordinal() % 3] + "&l« " + name + " " + value + " » " : "&7" + name + " " + value + " ");
		}
		ActionBar.sendActionBar(player, MessagesConfig.colorize(text + "&8| " + MessagesConfig.EDITOR_HUD));
	}

	/**
	 * @return the name of an element with its number
	 */
	public @NotNull String getName(@NotNull EditorElement element) {
		String name = MessagesConfig.EDITOR_KINDS.get(element.getKind());
		if (element.getKind() == EditorElement.Kind.DRIVER) return name;
		if (element.getKind() == EditorElement.Kind.ATTACHMENT) return name + " " + element.getKey();
		return name + " " + (get(element.getKind()).indexOf(element) + 1);
	}

	/**
	 * Removes what was drawn.
	 */
	void close() {
		if (overlay != null) ((EditorOverlay) overlay).remove();
		overlay = null;
		HitboxVisualizer.remove(player.getUniqueId());
		player.getInventory().setHeldItemSlot(heldSlot);
		ActionBar.sendActionBar(player, " ");
	}
}
