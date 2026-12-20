# Opponent Indicator

A client-side Fabric mod for **Minecraft 1.21.11**. It shows opponents' armor, armor durability, held items and health above their heads.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 1.21.11.
2. Put these in your `.minecraft/mods` folder:
   - the Opponent Indicator jar
   - [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11
   - [Mod Menu](https://modrinth.com/mod/modmenu) for 1.21.11 (needed for the settings screen)
3. Start the game. Open **Mods**, click **Opponent Indicator**, then click its settings button.

## Settings

Whole mod, armor, held items and health can each be turned on or off. Scale, height offset and max distance are sliders. Changes apply instantly and are saved in `config/opponentindicator.json`.

## Build

GitHub builds the mod on every push: open the **Actions** tab, click the latest run, and download the jar under **Artifacts**.

To build on your own computer, install JDK 25 and run `./gradlew build` (`gradlew.bat build` on Windows). The jar appears in `build/libs`.

## Limits

- The mod only knows what the server sends. If a server hides or fakes armor durability or health, the bars show that hidden or fake value.
- Every other visible player counts as an opponent, including teammates and player-shaped NPCs.
- Some servers ban mods that show enemy health or armor. Check the rules first.

## License

MIT
