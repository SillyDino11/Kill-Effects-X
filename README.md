# Kill Effects X

Custom, fully configurable kill effects for Minecraft Java Edition. Land a kill and the target is
sent off with a lightning strike, a beacon laser, a falling ban hammer, a TNT blast, and more.
Each weapon type gets its own effect, and everything is tuned from an in-game settings screen.

- **Minecraft:** Java Edition 1.21.11
- **Loader:** Fabric (Loader 0.18+) with Fabric API
- **Side:** client only (nothing to install on the server)
- **Settings key:** **J** (rebindable in Controls)

> **Status:** this source has not been compiled or play-tested yet. Minecraft 1.21.9+ renamed a number
> of APIs, so the first build may need small fixes. See [Troubleshooting](#troubleshooting).

---

## Features

- Separate effect for **Sword, Axe, Mace, Bow, Crossbow, Trident, Spear** and **Other** (fists, tools, anything else)
- 10 kill effects, plus "None" to switch a weapon off
- In-game settings screen with a **Test** button for every weapon, so you can preview an effect without hunting a mob
- Global **intensity** and **volume** sliders
- Target filter: all living things, hostile mobs only, or players only
- Beacon laser color presets
- Optional joke chat message for the ban hammer
- Settings save automatically to a JSON file

## Kill effects

| Effect | What you see and hear |
| --- | --- |
| **Lightning Strike** | A jagged bolt from the sky with sparks, smoke and a thunderclap |
| **Beacon Laser** | A tall colored beam with a bright core and a rotating ring at the base, for about 3.5 seconds |
| **Ban Hammer** | A giant hammer falls on the target, slams down with an anvil crash and a shockwave, and prints a `[BANNED]` line in your chat |
| **TNT** | A flashing red and white TNT cube that blows up after a short fuse |
| **Fireworks** | A rocket launches from the body and bursts overhead |
| **Soul Release** | Two spiraling streams of souls rise from the target |
| **Blood Burst** | A burst of red particles and damage indicators |
| **Void Implosion** | Portal particles collapse inward, then burst outward |
| **Meteor Strike** | A flaming meteor streaks down from the sky and explodes on the spot |
| **Totem Pop** | The totem-of-undying burst |

**Default setup**

| Weapon | Default effect |
| --- | --- |
| Sword | Soul Release |
| Axe | Ban Hammer |
| Mace | TNT |
| Bow | Fireworks |
| Crossbow | Beacon Laser |
| Trident | Lightning Strike |
| Spear | Meteor Strike |
| Other | None |

## Using it

Press **J** in game to open the settings screen.

- **Per-weapon rows:** click an effect button to cycle forward, or the small **<** button beside it to cycle backward.
  Click **Test** to close the menu and play that effect a few blocks in front of you.
- **Kill Effects ON/OFF:** master switch.
- **Intensity:** scales particle counts (0.25 to 3.0). Lower it if your frame rate dips.
- **Volume:** scales effect sounds (0.0 to 1.5).
- **Targets:** all living things, hostile mobs only, or players only.
- **Beacon Color:** cycles Cyan, White, Red, Green, Gold, Purple, Orange.
- **Ban Hammer Chat Message:** toggles the local `[BANNED]` chat line.

To change the key, go to *Options > Controls > Key Binds > Kill Effects X*.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 1.21.11.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11 and put it in your `mods` folder.
3. Put `kill-effects-x-<version>.jar` in the same `mods` folder.
4. Launch the game and press **J** in a world.

## Build the JAR with GitHub (no local setup)

1. Create a new GitHub repository and upload everything in this folder.
   Keep the `.github/workflows/build.yml` path intact. Hidden folders are sometimes skipped by
   drag-and-drop uploads, so confirm it appears in the repo.
2. Open the repo's **Actions** tab. The *Build Kill Effects X* workflow runs on every push.
3. When the run is green, open it and download the **kill-effects-x** artifact. The JAR is inside.
4. For a permanent download link, push a tag such as `v1.0.0`. The workflow then publishes the
   JAR on the repo's **Releases** page.

The workflow installs JDK 21 and Gradle 9.2.1 itself, so the repo does not need a Gradle wrapper.

## Build locally (optional)

Requires JDK 21 and Gradle 9.2 or newer.

```
gradle build
```

The JAR is written to `build/libs/`. Use the one without the `-sources` suffix.
To launch a test client from the project, run `gradle runClient`.

## How kill detection works

Kill Effects X is client-only, so it never talks to the server. It decides that *you* made a kill
by watching what your own game can see:

- **Melee** (sword, axe, mace, fists, spear stabs): when you attack an entity, the hit is remembered
  along with the weapon in your main hand. If that entity dies within 3 seconds, the kill is yours.
- **Ranged** (bow, crossbow, trident): every tick, projectiles you own are sampled. If a mob dies
  right next to one of your projectiles, the kill is credited to the weapon that fired it.
- **Spear charge attacks:** these are not normal attack clicks, so a kill within 8 blocks while you
  were using a spear in the last second counts as a spear kill.

Because of this, a few edge cases can misfire, for example a mob dying to something else right
next to your arrow. Effects are also purely visual and audible and only appear on your screen;
other players will not see them and nothing in the world is changed.

## Configuration file

Settings are stored in `config/killeffectsx.json` inside your game directory. You can edit it
by hand while the game is closed.

```json
{
  "enabled": true,
  "intensity": 1.0,
  "volume": 1.0,
  "targets": "ALL",
  "colorIndex": 0,
  "banMessage": true,
  "effects": {
    "SWORD": "SOUL_RELEASE",
    "AXE": "BAN_HAMMER",
    "MACE": "TNT",
    "BOW": "FIREWORKS",
    "CROSSBOW": "BEACON_LASER",
    "TRIDENT": "LIGHTNING",
    "SPEAR": "METEOR",
    "OTHER": "NONE"
  }
}
```

| Field | Values |
| --- | --- |
| `targets` | `ALL`, `HOSTILE`, `PLAYERS` |
| `colorIndex` | 0 Cyan, 1 White, 2 Red, 3 Green, 4 Gold, 5 Purple, 6 Orange |
| `effects` values | `NONE`, `LIGHTNING`, `BEACON_LASER`, `BAN_HAMMER`, `TNT`, `FIREWORKS`, `SOUL_RELEASE`, `BLOOD_BURST`, `VOID_SWIRL`, `METEOR`, `TOTEM_POP` |

Delete the file to reset everything to defaults.

## Troubleshooting

**The build fails with "cannot find symbol" or a method-not-found error.**
Minecraft 1.21.9+ changed several Yarn names (particle and sound calls, key binding categories,
dust particles). Open the failed Actions run, copy the red error lines, and the exact name that
needs changing will be in them.

**The build fails because a dependency version cannot be found.**
Copy the current Loader, Yarn, Loom and Fabric API versions for 1.21.11 from
[fabricmc.net/develop](https://fabricmc.net/develop) into `gradle.properties`.

**Pressing J does nothing.**
Make sure no screen or chat box is open, and check *Controls > Kill Effects X* for a key conflict.

**No effect plays when I kill something.**
Check that the master switch is on, that the weapon's effect is not "None", and that the
**Targets** filter includes what you killed. Use **Test** to confirm the effect itself works.

**Frame rate drops during effects.**
Lower **Intensity**. The Beacon Laser and Meteor effects spawn the most particles.

## Project layout

```
src/main/java/com/killeffectsx/
  KillEffectsXClient.java   entrypoint, keybind
  KillTracker.java          melee/projectile tracking and death detection
  KillConfig.java           config load/save
  WeaponType.java           weapon classes and item detection
  EffectType.java           list of effects
  fx/Effects.java           all effect implementations
  fx/Fx.java, ActiveEffect  particle/sound helpers and the effect runner
  gui/SettingsScreen.java   the J menu
```

To add a new effect: add a name to `EffectType`, write an `ActiveEffect` subclass in
`Effects.java`, and add it to the `switch` in `Effects.spawn`. It then shows up in the settings
screen automatically.

## License

MIT. See [LICENSE](LICENSE).
