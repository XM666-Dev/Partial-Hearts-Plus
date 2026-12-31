# Partial Hearts Plus

Partial Hearts Plus is an unofficial fork of [PartialHearts](https://modrinth.com/mod/partialhearts) for Minecraft 1.20.1 on Forge and Fabric. It preserves the original fractional heart rendering and adds a configurable **Single Row Health** mode.

- Display fractional health using customizable heart pixel patterns.
- Compress health to one row and keep absorption on its own row. When the maximum exceeds 20 health points, the row scales to fit ten hearts.
- Enable the option in the customization menu. The default keeps the usual multi-row layout.

Install the file matching your loader. This is a client-side replacement for PartialHearts and uses the same mod ID. Use only one of the two versions per instance.

## Heart Hue Shift

The vanilla HUD shifts filled health hearts by `(max health - 20) × hueShiftMultiplier` degrees when your maximum health exceeds 20, with or without Single Row Health. Set `"hueShiftMultiplier": 0.75` in `config/partialhearts.json` to control the degrees per extra health point. At the default of 0.75 degrees, 40 maximum health shifts the hue by 15 degrees. Use 0 to disable the shift or a negative value to reverse it.

## Credits and license

Original mod by DialingSpoon. Copyright © 2025 DialingSpoon527. The original work and this fork are distributed under the MIT License. See the [original project](https://github.com/DialingSpoon527/Partial-Hearts), the [upstream license](https://github.com/DialingSpoon527/Partial-Hearts/blob/1.20.1/LICENSE), and the [fork source](https://github.com/XM666-Dev/Partial-Hearts-Plus). The fork is independently maintained.

## Build

Run the Gradle build with JDK 21 or newer. The Forge and Fabric JARs target Java 17 for Minecraft 1.20.1.
