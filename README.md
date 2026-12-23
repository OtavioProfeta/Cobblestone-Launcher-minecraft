<p align="center">
<img src="resource/images/cobblestone_logo.png" alt="Cobblestone">
</p>

## Legal Notice

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

**You must own a legitimate copy of Minecraft: Java Edition to use this launcher.** It is a lightweight, offline option for players who already own the game. It does not provide, download or unlock any game files, and it does not support piracy.

This launcher is a third-party tool to manage local Minecraft: Java Edition installations. "Minecraft" is a registered trademark of Mojang Studios.

## Requirements

### Original game files

> [!IMPORTANT]
> **This launcher does not include or download any game files.** You must already have the original Minecraft Java Edition files on your computer, with the version you want to play installed.

Your game directory must contain **at least** these folders:

| Folder | Contents |
|---|---|
| `assets` | Sounds, languages and other game resources |
| `libraries` | Libraries the game needs to run |
| `runtime` | Java used to run the game |
| `versions` | Installed game versions |

Default game directory on each system:

| System | Location |
|---|---|
| Windows | `%APPDATA%\.minecraft` |
| Linux | `~/.minecraft` |
| macOS | `~/Library/Application Support/minecraft` |

### Java

| Download | Java needed to open the launcher |
|---|---|
| Windows (`.exe`) | None, it is already included |
| Linux and macOS (`.jar`) | **Java 11 or newer** |

This is only the minimum to open the launcher. The game itself runs on the Java set in **Caminho do Java**, and each Minecraft version requires its own Java version.

## How to Use

1. Download the latest version from the [Releases](https://github.com/OtavioProfeta/Minecraft-Launcher-offline/releases) page.

2. Open the launcher:
   - **Windows:** extract the downloaded file and run `Cobblestone Launcher.exe`. Keep the `runtime` folder that comes with it next to the `.exe`.
   - **Linux and macOS:** open a terminal in the folder of the downloaded file and run it, using the name of your file:
     ```bash
     java -jar Launcher.jar
     ```

3. Fill in the fields:

   | Field | What to enter |
   |---|---|
   | **Nome de Usuário** | Your player name |
   | **Versão do Jogo** | One of the versions installed in the `versions` folder |
   | **Diretório do Jogo** | The game directory with the folders listed above |
   | **Memória RAM** | Maximum memory for the game, for example `4G` |
   | **Caminho do Java** | The Java that runs the game: `javaw.exe` on Windows, `bin/java` on Linux and macOS. You can use the one inside the game's `runtime` folder |

4. Click **JOGAR** to start the game. Your settings are saved for the next time.

The **Abrir** button opens the game directory, and the sun/moon button switches between the light and dark themes.

## Contributing

To build the project or contribute, see [CONTRIBUTING.md](CONTRIBUTING.md).
