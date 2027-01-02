# Music Visualizer

A Fabric mod for Minecraft Java 1.21.11 that adds the **Music Projector**: a block that
displays a glowing sphere of dots that moves to whatever is playing on your PC, such as Spotify.

## Crafting

![Music Projector crafting recipe](docs/crafting.png)

| | Left | Middle | Right |
|---|---|---|---|
| **Top** | Glass | Glass | Glass |
| **Center** | Glass | Note Block | Glass |
| **Bottom** | Obsidian | Redstone Dust | Obsidian |

The block is also available in the Redstone tab of the creative inventory.

## Usage

Place the block, play some music and right-click the block to open its menu:

- **Shape:** size, height, rotation speed and dot quality
- **Look:** brightness and reaction strength
- **Color:** color picker, RGB sliders, hex code, presets, solid, gradient and rainbow modes

Each projector keeps its own settings. Visible projectors share a dot budget to help performance.

## Requirements

- Minecraft 1.21.11
- Fabric Loader 0.18.1 or newer
- Fabric API
- Java 21

## Installation

Put the mod `.jar` and Fabric API in your `mods` folder.

## Audio

- **Windows:** the default audio output is captured automatically.
- **Linux / macOS:** set a monitor device or BlackHole as the default input.
- The mod reacts to all audio on that device, including game sounds.
- Audio is analyzed locally. It is not recorded or sent anywhere.

## Building

```
./gradlew build        # Windows: .\gradlew.bat build
```

The `.jar` is created in `build/libs/` (use the one without `-sources`).
