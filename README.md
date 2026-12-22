# Zombie Apocalypse PM — Forge 1.20.1

Minecraft Java 1.20.1 · Forge 47.2.0 · Java 17.

## Build

Run `gradle build` with JDK 17. GitHub Actions builds the mod on pushes and manual workflow dispatches; the JAR is uploaded as an artifact.

## Test in game

Give the pistol: `/give @p zombieapocalypsepm:pm`

Give ammunition: `/give @p minecraft:spectral_arrow 64`

Right-click once to fire. Each accepted shot consumes one spectral arrow (Creative mode is free). Range is 20 blocks. Damage is 10 body / 20 upper hit zone. The upper-zone calculation is approximate: vanilla entities do not have a separate head hitbox.

## Current scope

This initial commit implements the PM item and its server-side hitscan shot. The item model currently uses a vanilla placeholder texture; a dedicated PM texture/model and other apocalypse weapons/features are not included yet.
