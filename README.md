# Realistic Camera

A **client-side Forge 1.20.1** mod. Instead of floating a camera at the vanilla eye position, it attaches the
first-person camera to the **front of your player model's head** and renders your **entire body** - so first
person finally matches what everyone else sees in third person. Look down and you see your own chest, arms and
legs; crouch, crawl, swim, swing, reload or play an emote and the camera follows the animated head.

Supported: Minecraft **1.20.1** only (Forge 47+). Other 1.20.x versions are not supported. There is a separate
NeoForge 1.21.1 version.

> **Status: tested in game.** The author has built and run it on both Minecraft 1.20.1 (Forge) and 1.21.1
> (NeoForge), and the camera and full-body view work. Only a few mod combinations have actually been run together,
> though: the [compatibility](#compatibility) table says which. The rest comes from reading the other mods' code or
> from how they work, so expect to tune the offsets, and please report anything odd. Read
> [Known limitations](#known-limitations) first.

There is already a mod called *Real Camera* with a similar idea. This one is a separate project with its own mod
id (`realisticcamera`) and its own implementation.

## Build

Requirements: **JDK 17** and an internet connection. Gradle 8.1.1 (needed by ForgeGradle 6) cannot run on
newer Java, so a default Java 21/25 fails with `Unsupported class file major version`. On Windows `build.bat`
looks for an installed JDK 17 and offers to download a portable one into `.jdk17/` if none is found; your
system Java is left alone. On Linux/macOS point `JAVA_HOME` at a JDK 17 before running `./gradlew build`.

```
./gradlew build          # Linux / macOS
build.bat                # Windows: double-click, or run it from a terminal
```

The mod jar is written to `build/libs/realisticcamera-1.1-forge-1.20.1.jar`. Drop it into your `mods` folder (client only -
do not install it on a server). To launch a dev client: `./gradlew runClient`.

If you use an IDE, import the project as a Gradle project and run `./gradlew genIntellijRuns` or
`./gradlew genEclipseRuns`.

## Controls and config

* **F7** - toggle the mod on/off (rebindable under *Controls > Realistic Camera*). The F5 camera key keeps working
  normally; the mod only acts in first person.
* **F8** - open the settings screen (also rebindable, and reachable from the *Mods* list > Realistic Camera > Config).
  The game keeps running behind it and the background is not dimmed, so you can watch your body and camera
  change while you drag the sliders. Hover a slider and use the mouse wheel for exact 0.1 px steps. Settings are
  saved when you close the screen. The tabs are **Body** (which parts are drawn), **Camera** (forward / height /
  side offsets), **Held** (items held the vanilla way, with hidden arms chosen per item), **Mods** (TACZ / Epic Fight) and **General**.
* Config file: `config/realisticcamera-client.toml` (Forge client config, also reachable from the mod list).
  Distances are in model pixels (1/16 block), the same unit a model editor uses.

| Option | Default | What it does |
| --- | --- | --- |
| `enabled` | `true` | Master switch (same as F7) |
| `showHead` | `false` | Draw your own head + hat layer (leave off: the camera is at your face) |
| `showBody`, `showLeftArm`, `showRightArm`, `showLeftLeg`, `showRightLeg` | `true` | Draw that body part. Its second-skin layer (jacket, sleeve, pants) and the armour on it follow it |
| `showHeadgear` | `false` | Draw your own helmet / pumpkin / skull |
| `eyeHeightOffset` | `3.5` | Camera height above the neck pivot |
| `sideOffset` | `0.0` | Camera sideways shift (positive = right) |
| `forwardOffset` | `4.5` | Camera distance in front of the neck pivot (face is at 4.0) |
| `headgearForwardOffset` | `1.5` | Extra forward push while something is worn on the head |
| `headRotationInfluence` | `0.0` | Experimental: let animations rotate the camera (0 = pure mouse look) |
| `taczFirstPersonGun` | `true` | TACZ: while a gun is held, use TACZ's own first-person gun model; both body arms and the third-person gun are hidden automatically |
| `taczSuspendWhileAiming` | `false` | TACZ: also switch to complete vanilla first person (no body) while aiming |
| `heldItemArms` | `HOLDING_ARM` | Default for which body arms are hidden while a listed item is held: `HOLDING_ARM` (the arm holding it), `LEFT_ARM`, `RIGHT_ARM`, `BOTH_ARMS` or `NONE` |
| `vanillaHeldItems` | `[]` | Items drawn by vanilla's first-person hand instead of in your body's hand. Entries: `minecraft:bow`, `somemod:*` (a whole mod) or `#minecraft:swords` (a tag). Add `\|holding_arm`, `\|left_arm`, `\|right_arm`, `\|both_arms` or `\|none` to set the hidden arms **for that entry only**, e.g. `minecraft:bow\|both_arms`; without it `heldItemArms` applies. If several entries match, exact item beats mod wildcard beats tag |
| `taczSuspendWhileHoldingGun` | `false` | TACZ: use vanilla first person whenever a gun is held |
| `epicFightSuspendInBattleMode` | `false` | Epic Fight: use vanilla first person in battle mode |
| `aimFromCamera` | `true` | Pick blocks and entities from the camera position, so the crosshair selects what it covers. Reach is unchanged |
| `reportThirdPersonToMods` | `false` | Tell other mods the camera is in third person while your own body is drawn. Try it if an animation mod only works in third person |
| `logProblems` | `true` | Log a line if the head pose can't be captured (camera falls back to vanilla) |

## How it works

1. A mixin at the end of `Camera#setup` moves the camera to the head position captured on the previous frame, then
   pushes it forward along the *current* look direction. Mouse look therefore has no lag; only the neck pivot is
   one frame old.
2. `Camera#isDetached` reports `true` while the mod drives the camera. That is the switch vanilla uses to decide
   whether the local player is drawn in the world, so the full body is rendered.
3. An invisible render layer (`HeadTrackLayer`) is added to the player renderers. Layers run after the model has
   been posed, so the head bone it reads already includes whatever PlayerAnimator, Not Enough Animations, Player
   Animation Library, Mo' Bends, EMF/ETF, TACZ or Epic Fight did to the `PlayerModel`.
4. Items can be "held the vanilla way": for TACZ guns and for items on the **Held** list the first-person hand
   render is left alone (vanilla / TACZ draw it in front of the view), the body arms are hidden according to the
   item's own setting or `heldItemArms` (default: only the arm holding it) and the third-person copy of the item is skipped.
5. The body parts you turned off (the head by default) are hidden for your own view, and helmet / head-item layers
   are skipped, so the camera is not inside geometry. The first-person hand render is cancelled (the arms are
   part of the body).

## Compatibility

All integrations are optional, detected at runtime and reflection-based (no compile dependency, no crash if a
mod's internals change - the integration just switches itself off). "Tested" means the author ran it in game;
everything else is based on reading the other mod's code or on how it works.

| Mod | Status | How it is handled |
| --- | --- | --- |
| Punchy! Moves (third-person animations and emotes) | Not tested on 1.20.1 | A Forge 1.20.1 build exists. It was tested by the author on NeoForge 1.21.1, where it works. |
| TACZ | **Tested**, works | Full body stays visible, but a held gun is drawn by TACZ's own **first-person gun model** (animations, hands, scopes) on top of the view; both body arms and the third-person gun are hidden automatically. Optionally the whole mod steps aside while aiming / holding a gun. Options above. |
| Epic Fight | Not tested | Head pose is read from the vanilla `PlayerModel` pose that Epic Fight keeps in sync; Epic Fight's own head mesh is hidden through the same model flags. Helmet hiding is skipped in battle mode so Epic Fight's armour cache is not disturbed. |
| PlayerAnimator, Player Animation Library, Not Enough Animations, Mo' Bends | Not tested | They pose the vanilla `PlayerModel` before layers run, so the camera follows them automatically. |
| Entity Texture Features / Entity Model Features | Not tested | Work on skins and models only; the camera reads the final pose, so custom player models are followed. |
| Touch'n Motion (and other EMF Compat mods) | **Tested**, works (Touch'n Motion only) | They skip your body in first person through one check in EMF Compat Core. This mod answers that check with "the body is visible", as the library itself does for First Person Model. |
| Oculus (shaders) | **Tested**, works | With shaders on, Oculus draws the first-person hand itself and skips it when the camera is detached. This mod reports the real camera state for that check, so TACZ guns and **Held** items show. Your shader shadow is drawn with the whole body, head and held items included. |
| Armourer's Workshop | Not tested | Skins render normally. Head-slot skins (hats) drawn by AW's own layers are *not* hidden by this mod; use `headgearForwardOffset` if one blocks your view. |
| Punchy! (first-person animations) | Not tested | It animates the first-person hands, which this mod hides in favour of your body's arms, so its hand animations mostly won't show. Items on the **Held** list keep the vanilla first-person hand, so Punchy should still animate those. |

## Known limitations

* Only the combinations marked **Tested** above have been run. The rest are expected to work from reading the
  other mods' code, not from testing.
* Mixins target `Camera#setup`, `Camera#isDetached`, `GameRenderer#bobView`, `HumanoidArmorLayer#renderArmorPiece`/`setPartVisibility`,
  `CustomHeadLayer#render` and `ItemInHandLayer#render`/`renderArmWithItem`. Only the first two are required; the others fail silently if another mod
  changed them.
* Mods that replace the player renderer *without* running vanilla render layers will never feed the head pose
  to the camera. After about 40 frames the mod falls back to vanilla first person and retries every 5 seconds
  (and logs it when `logProblems` is on).
* Rendering mods that draw the player a second time (shader shadow passes) are handled, but unusual setups
  (mirrors, reflection mods) were not examined.
* Held-the-vanilla-way (first-person gun and the Held list) is skipped while Epic Fight battle mode draws your body;
  there the normal third-person hands and items are used.
* TACZ's first-person gun is drawn in front of the view with TACZ's own camera-relative positioning. It has not
  been checked against every scope; if sights look misaligned turn on `taczSuspendWhileAiming`.
* Armour on hidden parts (and the helmet) is hidden through the vanilla armour layer. While Epic Fight battle mode
  draws your body, this is skipped on purpose so Epic Fight's cached armour meshes are not corrupted; your own
  body parts are still hidden there.
* Epic Fight battle-mode attack animations and TACZ reload animations move the head a lot; if that is
  uncomfortable keep `headRotationInfluence` at `0` (default) or use the suspend options.
* Arrows, thrown items and bullets start at the vanilla eye position (the server decides that), so with a large camera
  offset they land slightly off the crosshair at close range.
* With `showHead` on the camera sits inside the head model; that is only useful for custom head models.

## Testing with the supported mods

None of the supported mods are build dependencies. To try them in the dev client, add them to `build.gradle`
(for example `runtimeOnly fg.deobf(...)` from CurseForge Maven / Modrinth Maven) or drop their jars into
`run/mods` before `./gradlew runClient`.

## Project layout

```
src/main/java/com/realisticcamera/
  RealisticCamera.java        mod entry, registers the client config
  config/RCConfig.java        client config
  config/HeldItemRules.java   matching for the "held the vanilla way" list
  client/gui/RCConfigScreen   in-game settings screen (F8)
  client/CameraState.java     per-frame state, head-pose capture, camera maths
  client/HeadTrackLayer.java  invisible layer that reads the animated head bone
  client/ClientSetup.java     key mapping, layer registration (mod bus)
  client/ClientEvents.java    hand/head hiding, toggle key, level-end cleanup (Forge bus)
  client/compat/              TACZ + Epic Fight reflection helpers
  mixin/                      Camera, GameRenderer, HumanoidArmorLayer, CustomHeadLayer, ItemInHandLayer
```

## License

MIT - see [LICENSE](LICENSE).
