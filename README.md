# Useful Horse Armor

A NeoForge mod for **Minecraft 1.21.1** and **NeoForge 21.1.235** that turns vanilla horse armor into a tiered utility harness.

## Features

| Armor | Slots per side | Total module slots | Light strength | Built-in riding bonuses |
|---|---:|---:|---:|---|
| Leather | 1 | 2 | 12 | +5% speed |
| Iron | 2 | 4 | 13 | +8% speed, step height, knockback resistance, +4 max health |
| Gold | 3 | 6 | 14 | +15% speed, jump/step boost, regeneration, +4 max health |
| Diamond | 4 | 8 | 15 | +12% speed, high step/jump/fall bonuses, fire resistance, +8 max health |

## Version 0.3.0 final polish

- Redesigned self-explaining utility screen with named stations, locked-state requirements, slot hover help, and an in-game module guide.
- Fixed survival sneak-right-click by handling both NeoForge entity interaction routes.
- Compact wide layout that fits high GUI scales, with visible borders for every crafting, cargo, and inventory slot.
- Overpowered tier-scaled lighting: up to a 24-block headlight beam and 14-block overhead studio-light radius.

## Using the utility harness

1. Tame a horse and equip vanilla leather, iron, gold, or diamond horse armor.
2. **Sneak + right-click** your own horse to open its utility screen.
3. Put supported vanilla blocks into the left/right module slots.
4. Install a lantern, then hold a lantern and **sneak + right-click** the horse to cycle `OFF -> HEADLIGHTS -> HALO`.

Supported modules:

- Chest, trapped chest, barrel, or any shulker box: adds 9 persistent cargo slots each, up to 36.
- Crafting table: enables the portable 3x3 crafting grid.
- Furnace, blast furnace, or smoker: enables the persistent three-slot smelter and uses that block's recipe type.
- Lantern or soul lantern: enables moving headlights and halo lighting. Light radius/brightness scales with armor tier.
- Hay bale: applies passive regeneration to the horse.

Only the horse's owner (or a creative-mode player) can open the harness. If armor is removed or downgraded, modules and cargo that no longer fit are dropped at the horse instead of being deleted. Moving light blocks are only placed in air/source water, tracked, and restored safely.

## Building

Install Java 21, then run:

```powershell
.\gradlew.bat build
```

The mod JAR is written to `build/libs/useful_horse_armor-0.3.0.jar`.

## Development controls

- Client: `.\gradlew.bat runClient`
- Dedicated server: `.\gradlew.bat runServer`

Released under the [MIT License](LICENSE). Minecraft/NeoForge mappings and APIs remain subject to their respective licenses.
