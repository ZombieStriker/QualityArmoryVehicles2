<div align="center">

![QualityArmory Vehicles](images/banner.png)

[![Spigot](https://img.shields.io/spiget/downloads/59129?style=for-the-badge&logo=spigotmc&color=%23ED8106&label=Spigot)](https://www.spigotmc.org/resources/qualityarmory-vehicles-2.59129/)
[![Version](https://img.shields.io/spiget/version/59129?style=for-the-badge&logo=spigotmc&color=lightgray&label=Version)](https://www.spigotmc.org/resources/qualityarmory-vehicles-2.59129/updates)
[![License](https://img.shields.io/github/license/ZombieStriker/QualityArmoryVehicles2?style=for-the-badge&color=blue)](LICENSE)

**Cars, planes, boats, helicopters and more for Minecraft servers, with custom 3D models**

</div>

---

## ✨ Features

### 🚗 Vehicles

- **Cars** - Drivable cars with fuel, health and adjustable speed
- **Planes & Helicopters** - Take off, fly and land
- **Boats & Submarines** - Sail, or dive with oxygen, ballast tanks and torpedoes
- **Hovercrafts** - Glide over the ground and the water
- **Trains & Trams** - Rail vehicles that run on configurable tram/underground tracks
- **Tractors & Drills** - Farm whole fields and bore tunnels
- **Horse-drawn Carriages** - Hitch horses to carriages by hand
- **Custom Models** - 3D vehicle models through the resource pack, with ModelEngine support

### 🛠️ Gameplay

- **Driving Physics & HUD** - Gears, grip, slopes, drifts and crashes, with a speedometer on the screen
- **Upgrades & Paint** - Engine, armor, tank, tires and trunk upgrades, colors, liveries and license plates
- **Persistent Vehicles** - Every vehicle keeps its health, fuel, trunk and upgrades (SQLite, MySQL or YAML)
- **Fuel Pumps & Mechanics** - Placed by the server, or bought and managed by the players
- **Races** - Checkpoints, laps, live positions, best times, entry fees and prizes
- **Manual Gears** - Optional, for every car or only for some: shift with the mouse wheel and watch the revs
- **Custom Controls** - Choose what every key does in the file of each vehicle
- **In-Game Editor** - Move seats, hitboxes and attachments with the mouse wheel and see the changes live
- **Fuel & Repair** - Register fuel items and repair damaged vehicles
- **Garage** - Store vehicles and call them back with `/garage`
- **Passenger Seats** - Configurable seats, seat sizes and passenger whitelists
- **Accurate Hitboxes** - Click anywhere on a vehicle to enter it, or click a seat to sit there
- **Turrets & Attachments** - Extra model parts such as wheels or turrets, aimed and fired from a passenger seat (e.g. the T50 cannon)
- **Shop & Crafting** - Buy or craft vehicles from in-game menus
- **Vehicle Limits** - Cap the number of vehicles per player with permissions
- **Multi-Version Support** - Runs on Minecraft 1.9 up to the latest releases

### 🔌 Plugin Integrations

- **Protection**: WorldGuard, Towny
- **Economy**: Vault, QuickShop
- **Models**: ModelEngine
- **Utilities**: QualityArmory, ViaVersion

---

## 📥 Download

[![Download on Spigot](https://img.shields.io/badge/Download-Spigot-%23ED8106?style=for-the-badge&logo=spigotmc)](https://www.spigotmc.org/resources/qualityarmory-vehicles-2.59129/)

---

## 🚀 Quick Start

1. **Download** QualityArmoryVehicles from Spigot
2. **Install** [ProtocolLib](https://www.spigotmc.org/resources/protocollib.1997/) (required)
3. **Place** both jars in your server's `plugins` folder
4. **Start** your server
5. **Configure** vehicles, fuel and shops in the generated config files

### Optional Enhancements

- **[QualityArmory resource pack](https://github.com/ZombieStriker/QualityArmory-Resourcepack)** - Models, menus and HUD (the new ones need 1.21.4+)
- **QualityArmory** - Shared resource pack and gun integration
- **ModelEngine** - Animated vehicle models
- **Vault** - Economy for the vehicle shop
- **WorldGuard / Towny** - Control where vehicles can be used
- **ViaVersion** - Cross-version compatibility

---

## 👨‍💻 For Developers

### Building

The project uses Gradle and targets Java 8:

```bash
./gradlew build
```

The shaded jar is written to `build/libs/`.

### API

The API lives in the `me.zombie_striker.qav.api` package. `QualityArmoryVehicles` is the entry point, and the
`api.events` package has Bukkit events you can listen to:

- `VehicleSpawnEvent`, `VehicleDestroyEvent`, `VehicleDamageEvent`, `VehicleRepairEvent`
- `PlayerEnterQAVehicleEvent`, `PlayerExitQAVehicleEvent`
- `VehicleChangeSpeedEvent`, `VehicleTurnEvent`
- `VehicleHitchEvent`, `VehicleUnhitchEvent`

#### Custom attachments

Attachments are extra model parts that follow a vehicle (the built-in types are `Wheel`, `Turret`, `Rotor`, `Drill` and `Implement`). Extend
`me.zombie_striker.qav.attachments.Attachment` and register a type to use it in the `attachments` section of the
vehicle files. It can be registered at any time, vehicles already loaded are updated:

```java
QualityArmoryVehicles.registerAttachmentType("Radar", (name, id, material, position, config) -> {
    RadarAttachment radar = new RadarAttachment(name, id, material, position);
    radar.setSpeed(config.getDouble("speed", 0.1)); // custom options
    return radar;
});
```

```yaml
attachments:
  radar:
    type: Radar
    material: RABBIT_HIDE
    id: 50
    position: {==: Vector, x: -1.0, y: 0.0, z: 0.0}
    seat: none # driver, none or a passenger seat index: that player's keys are sent to onInput
    speed: 0.2
```

Attachments can also be added to a vehicle type directly with `QualityArmoryVehicles.addAttachment(type, attachment)`.
Override `update` to change the per-vehicle `AttachmentState` every tick, `getLocation` to move the armor stand,
`animate` to set its pose and `onInput` to react to the keys of the controlling seat.

---

## 🎮 Commands & Permissions

### Main Commands

- `/qav` or `/qualityarmoryvehicles` - Main command
- `/qav give <vehicle> [player]` - Give a vehicle to yourself or a player
- `/qav spawnVehicle <vehicle>` - Spawn a vehicle where you stand
- `/qav shop` - Open the vehicle shop
- `/qav callback` - Call your vehicle back
- `/qav tracks` - Set up tram/underground tracks
- `/qav reload` - Reload the configuration
- `/qav hitbox` - Show the vehicle hitboxes and seats
- `/qav editor` - Edit the vehicle you are looking at
- `/qav station` - Buy, place and remove fuel pumps and mechanics
- `/qav race` - Open the races, `/qav race create <name>` to make a new one
- `/garage` - Open your garage

### Key Permissions

- `qualityarmoryvehicles.*` - All permissions
- `qualityarmoryvehicles.admin` - Admin commands
- `qualityarmoryvehicles.default` - Default player permissions (given to everyone)
- `qualityarmoryvehicles.use` - Drive vehicles
- `qualityarmoryvehicles.shop` - Open the shop
- `qualityarmoryvehicles.craft` - Craft vehicles
- `qualityarmoryvehicles.garage` - Use the garage
- `qualityarmoryvehicles.tuning` - For the mechanics (not given by default): upgrade any vehicle with sneak + right click
- `qualityarmoryvehicles.paint`, `.plate` - Paint your vehicles and change their license plate
- `qualityarmoryvehicles.station.use`, `.station.buy`, `.station.admin` - Use, buy and manage the stations
- `qualityarmoryvehicles.race`, `.race.admin` - Join and create the races
- `qualityarmoryvehicles.editor` - Use the vehicle editor
- `qualityarmoryvehicles.vehiclelimit.<n>` - Own up to `<n>` vehicles

The full list is in [`plugin.yml`](src/main/resources/plugin.yml).

---

## 🤝 Contributing

Contributions are welcome! Feel free to:

- Report bugs
- Suggest features
- Submit pull requests

---

## 👥 Authors

- **Zombie_Striker** - Original Creator
- **Lorenzo0111** - Maintainer

---

## 📄 License

See the [LICENSE](LICENSE) file for details.

---

## 🔗 Links

- [Spigot Resource Page](https://www.spigotmc.org/resources/qualityarmory-vehicles-2.59129/)
- [QualityArmory](https://github.com/ZombieStriker/QualityArmory)
