# Bedrock Cords HUD

Shows Bedrock players their exact coordinates, like Java.

## Install

1. Put the jar from [Releases](../../releases) into the server's `mods` folder, next to Fabric API and Geyser-Fabric.
2. Put the `.mcpack` into `config/Geyser-Fabric/packs`.
3. Restart the server.

Made for Minecraft 26.4.1.

## Commands

- `/cordshud` turns it on or off
- `/cordshud cus` opens its settings

## Build

Needs Java 25. Put a Geyser-Fabric jar into `libs`, then run `./gradlew build`. The mod ends up in `build/libs`.

`pack` is the resource pack. To make the `.mcpack`, zip what is inside that folder. The scripts in `tools` generated it. They read Minecraft's own files and have fixed paths in them, so they need changing before they run anywhere else.

## License

[GPL 3.0](LICENSE). See [NOTICE](NOTICE) for what it doesn't cover.
