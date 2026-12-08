# Home Menu (Fabric, Minecraft 1.21.11)

Client-side mod. Press **Home** in-game to open the menu. Hold **C** to zoom (rebind in Controls).

Menu: Fullbright, Auto-sprint, Coordinates HUD, FPS HUD, quick commands
(day/night, weather, gamemode — require operator rights).

## Build
1. Easiest: generate a template at https://fabricmc.net/develop (MC 1.21.11, Mojang mappings),
   then copy `src/` over the template's `src/`, and set mod id `homemenu` in fabric.mod.json.
   Or use the Gradle files here (Java 21 + Gradle wrapper required: `gradle wrapper`).
2. `./gradlew build` -> `build/libs/homemenu-1.0.0.jar` -> put into `.minecraft/mods` with Fabric API.

## If something does not compile
1.21.9–1.21.11 changed several GUI/input APIs. Most likely spots:
- `KeyMapping.Category.register(...)` in HomeMenuClient (key categories)
- `HudElementRegistry` import (Fabric API HUD API)
Check names in your IDE autocomplete and the Fabric docs for 1.21.11.

## Get the .jar without installing anything (GitHub Actions)
1. Create a new GitHub repository and upload the contents of this folder (including `.github`).
2. Open the Actions tab -> run "build" (it also runs on every push).
3. Download the `homemenu-jar` artifact. Use `homemenu-1.0.0.jar` (not the `-sources` one).
