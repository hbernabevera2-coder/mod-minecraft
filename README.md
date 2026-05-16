# SlayFrame

[![Repository](https://img.shields.io/badge/GitHub-mod--minecraft-blue)](https://github.com/hbernabevera2-coder/mod-minecraft)

Client-side Fabric mod for Minecraft **1.21.11** only.

Custom kill overlay when **you** eliminate another **player**: your face, custom text, aura sound, and optional **HD golden apple** texture (256×256, not pixelated 16×16).

## Requirements

- Minecraft **1.21.11**
- Fabric Loader 0.18+
- Fabric API **0.141.4+1.21.11**
- Java 21
- Mod Menu (optional)

## Install

1. Install [Fabric](https://fabricmc.net/use/).
2. Add **Fabric API** to `mods`.
3. Add `slayframe-1.3.0.jar` to `mods`.

## Menu

- **Mods** → **SlayFrame** → config
- Key **M** (Controls → SlayFrame)
- `/slayframe` or `/slayframe menu`

## Features

- Kill overlay on/off
- Custom text, colors, scale, duration
- Face image picker
- **HD gap texture** (256px golden apple)
- Grayscale face, aura sound

Config: `.minecraft/config/slayframe/`

## Build

```bash
./gradlew build
```

## License

MIT
