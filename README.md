## PartialHearts
Did you know you can have less than half a heart? Yeah, me neither. But it turns out, Minecraft actually tracks health with more precision than the half-heart increments we see on the display.
![In-game health bar](https://cdn.modrinth.com/data/yCDCIq0C/images/1cce9ab4599e58a8784e311c6efcfaa231b6f733.gif)
PartialHearts shows you the exact health value. It works with resource packs and the Colorful Hearts mod as well. Most vanilla damage sources still remove hearts in half-heart increments, but it’s still fun to see your precise health when it does count. Plus a 1/34 heart challenge sounds much more extreme than half, doesn't it?
### Single Row Health
Enable **Single Row Health** in the customization menu or set `"singleRowHealth": true` in `config/partialhearts.json`. It defaults to off.

When enabled, the vanilla HUD shows health and absorption on separate rows. Each row keeps the usual two points per heart up to a maximum of 20 points. Above that, the row scales to ten hearts using your selected pixel pattern. For example, 25 of 40 health points fills 6¼ hearts. The absorption row uses the active Absorption effect’s capacity or the current amount if that is higher. It disappears when depleted.

### Highly customizable
![Custom health bar](https://cdn.modrinth.com/data/yCDCIq0C/images/e7a4caf4890d393b7963e4f1918f6f96ba0a5e72.gif)
You can create fun patterns etched into your hearts as they lose health. With the built-in menu you can tweak the pixel removal settings to your heart's content (pun intended).
![Config Menu](https://cdn.modrinth.com/data/yCDCIq0C/images/0809ad018712a1142f033f7a4e52b018c0c8272f.png)

### Build

Run the Gradle build with JDK 21 or newer. The Forge and Fabric JARs target Java 17 for Minecraft 1.20.1.
