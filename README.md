# VanillaAuctionHouse

VanillaAuctionHouse is a fully GUI-driven, transaction-secure, item-for-item auction house plugin designed for Paper and Spigot Minecraft servers. It facilitates player-to-player trading using vanilla items as currency, eliminating the need for virtual economy integrations.

## Features

### Comprehensive GUI Dashboard
The plugin is entirely operated through the `/ah` command. All actions, including listing items, claiming payments, viewing sales history, and accessing administrative controls, are integrated directly into a single unified graphical user interface.

### Item-for-Item Trading
Designed to maintain a vanilla survival feel, listings are priced in vanilla items instead of virtual cash. Players can list an item in exchange for any other block or item, such as selling a pickaxe for bread or armor for diamonds.

### Interactive Selling Interface
Setup listings through an interactive GUI that supports:
* Increment and decrement controls to adjust price amounts.
* Quick cycling through common vanilla currency items.
* Direct inventory selection (clicking any item in the player inventory sets it as the price material).
* Text-based chat helpers to input custom material names or exact price amounts.

### Transaction Integrity and Security
* Duplicate Prevention: Listings are locked during processing. Database updates are executed prior to transferring items, preventing desync and duplication exploits.
* Offline Claim Queue: In-game payments and cancelled listings are safely delivered to an offline queue database table if a player disconnects during a transaction, preventing item loss.
* Title Spoofing Protection: GUIs are validated using custom Inventory Holders rather than text-based title matching, preventing players from exploiting custom-named containers.

### Database Support
* SQLite: Supported out-of-the-box with zero configuration, writing to a local database file.
* MySQL: Supported via HikariCP connection pooling for high-performance network database setups.

## Command and Permissions

### Command
* `/ah`: Opens the main Auction House dashboard. Any subcommand arguments are automatically redirected to the GUI.

### Permission
* `vah.admin`: Allows access to the administrative panel within the GUI to view all players, manage listings, and audit history.

## Configuration

The `config.yml` file allows customization of database connections, listing limits, and visual elements:

```yaml
database:
  type: sqlite
  host: localhost
  port: 3306
  name: minecraft
  username: root
  password: ""

auction:
  max-listings-per-player: 10
  gui-title: "&8&lVanilla Auction House"
  items-per-page: 45

messages:
  prefix: "&6[VAH] &r"
```

## Compilation and Installation

### Requirements
* Java Development Kit (JDK) 17 or higher
* Gradle

### Build Instructions
To compile the plugin, execute the following command in the project root directory:

```bash
./gradlew build
```

This compiles the project and packages the dependencies. The shadowed, ready-to-run JAR file will be located in the `build/libs/` directory.

### Installation
1. Stop the Minecraft server.
2. Copy the compiled JAR file into the server's `plugins` folder.
3. Start the server to generate the default configuration.
4. Modify `plugins/VanillaAuctionHouse/config.yml` as needed.

## Credits

This project was developed by MoenyOfficial (also known as Xraid).

