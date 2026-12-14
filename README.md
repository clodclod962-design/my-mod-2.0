# MyMod 2.0

MyMod 2.0 is a polished Minecraft Java Edition 1.20.1 Fabric client focused on an interface,
HUD, and visual utility modules. It does not provide automatic PvP combat or anti-cheat bypass
features.

## Requirements

- Minecraft Java Edition 1.20.1
- Fabric Loader 0.15.11
- Fabric API 0.92.2+1.20.1
- Java 17

## Build

```bash
./gradlew build
```

The mod JAR is produced in `build/libs/`.

## Run

1. Install Fabric Loader for Minecraft 1.20.1.
2. Copy `build/libs/mymod-2.0.0.jar` and Fabric API into `.minecraft/mods`.
3. Start Minecraft with Fabric.
4. Press Right Shift to open the Dark Premium ClickGUI. The key is registered in Minecraft's
   Controls menu under the MyMod 2.0 category and can be rebound there.

## GitHub Actions download

Open the repository **Actions** page, select the latest **Build** workflow run, and download
the `mymod-2.0-build` artifact. It contains the mod JAR, project ZIP, and resource-pack ZIP.

## Direct release download

Use the [MyMod 2.0 release](https://github.com/clodclod962-design/my-mod-2.0/releases/tag/v2.0.0)
and download `mymod-2.0.0.jar` directly. Do not download or unzip `MyMod-2.0.zip` into `.minecraft/mods`;
only the JAR belongs in the `mods` folder.

Configuration is stored at `.minecraft/config/mymod.json`.

## Included

- Dark purple ClickGUI with search, categories, settings, key rebinding, and mouse scrolling
- Module and setting persistence
- HUD elements for FPS, coordinates, facing, biome, speed, world/server, game time, and array list
- Configurable HUD color, scale, offsets, and individual information toggles
- Separate original dark samurai resource pack in `MyMod-ResourcePack/`
- Fabric 1.20.1, Yarn, Loom, Loader, and Fabric API metadata
