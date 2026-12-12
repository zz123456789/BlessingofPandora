# Minecraft 1.21.1 / NeoForge

This is the separate NeoForge development line for Blessing of Pandora 1.7.8fix.
The parent project remains the Minecraft 1.20.1 Forge edition.

## Build

Use Java 21 and the included Gradle 9.2.1 wrapper. The build uses ModDevGradle 2.0.148
and NeoForge 21.1.266, matching the official 1.21.1 ModDevGradle MDK.

```powershell
./scripts/download-dependencies.ps1
./gradlew.bat build
```

The downloader verifies the SHA-512 values published by Modrinth. It downloads
official mod distributions and extracts their embedded API libraries for compilation.
All dependency JARs stay outside the produced mod JAR.

By default, dependencies are stored in `../build/validation175-neoforge/dependencies`.
For another location, pass the same folder to both commands:

```powershell
./scripts/download-dependencies.ps1 -Destination 'D:/mod-dependencies'
./gradlew.bat build -PdependencyDirectory='D:/mod-dependencies'
```

The output is `build/libs/blessingofpandora-neoforge-1.21.1-1.7.8fix.jar`.
Install it in a Minecraft **1.21.1 NeoForge** instance with the required mods below.
The Forge 1.20.1 and NeoForge 1.21.1 editions are separate artifacts.

## Dependencies used for the port

| Mod | Version | Role |
| --- | --- | --- |
| Curse of Pandora | 3.0.7 | Required; upstream beta |
| L2 Library | 3.0.10 | Required by Pandora; upstream beta |
| L2 Complements | 3.1.3 | Required by Pandora |
| Curios API | 9.5.1+1.21.1 | Required |
| Touhou Little Maid | 1.5.3-neoforge+mc1.21.1 | Optional; Love items and maid integration |
| JEI | 19.64.0.455 | Optional; client recipe and reversal guides |
| Iron's Spells 'n Spellbooks | 1.21.1-3.16.3 | Optional; typed summon-owner adapter |
| Ars Nouveau | 5.13.5 | Optional; typed familiar-owner adapter |

Iron's Spells and Ars Nouveau are compile-only inputs by default. A player does not
need them to load Blessing of Pandora. Their adapters are used only when the
corresponding mod is installed. Their additional runtime dependencies must be
installed when testing those optional mods.

Development runs are isolated under `build/runs`. `runClient` and `runServer` include
Pandora's required dependencies, JEI, and Touhou Little Maid. Use `-PwithMaid=false`
to exercise the no-maid runtime. No run task points at an existing Minecraft save.

## Upstream sources

- [Official NeoForge 1.21.1 MDK](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle)
- [Curse of Pandora](https://modrinth.com/mod/curse-of-pandora)
- [L2 Library](https://modrinth.com/mod/l2library)
- [L2 Complements](https://modrinth.com/mod/l2-complements)
- [Curios API](https://modrinth.com/mod/curios)
- [Touhou Little Maid](https://modrinth.com/mod/touhou-little-maid)
- [JEI](https://modrinth.com/mod/jei)

Exact download URLs and checksums are preserved in `scripts/dependency-manifest.json`.
