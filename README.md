# Realistic Camera

A client-side NeoForge mod for Minecraft 1.21.1. It attaches the first-person camera to the front of your player model's
head and shows your whole body, so first person matches what everyone else sees in third person. Look down and you
see your own chest, arms and legs. When you crouch, crawl, swim or play an emote, the camera follows your head.

There is also a version for Forge 1.20.1.

## Installation

1. Install NeoForge 21.1.x for Minecraft 1.21.1.
2. Put `realisticcamera-1.2-neoforge-1.21.1.jar` in your `mods` folder.

The mod is client-side only. You don't need it on the server, and other players don't need it either.

## Controls and config

* **F7** - toggle the mod on/off (rebindable under *Controls > Realistic Camera*). The F5 camera key keeps working
  normally; the mod only acts in first person.
* **F8** - open the settings screen (also rebindable, and reachable from the *Mods* list > Realistic Camera > Config).
  The game keeps running behind it and the background is not dimmed, so you can watch your body and camera
  change while you drag the sliders. Hover a slider and use the mouse wheel for exact 0.1 px steps. Settings are
  saved when you close the screen. The tabs are **Body** (which parts are drawn), **Camera** (forward / height /
  side offsets), **Held** (items held the vanilla way, with hidden arms chosen per item), **Mods** (TACZ / Epic Fight) and **General**.
* Config file: `config/realisticcamera-client.toml` (NeoForge client config, also reachable from the mod list).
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
| `taczFirstPersonGun` | `true` | TACZ: while a gun is held, use TACZ's own first-person gun model; both body arms and the third-person gun are hidden automatically. To hide other arms for a gun, add it on the Held tab |
| `taczSuspendWhileAiming` | `false` | TACZ: also switch to complete vanilla first person (no body) while aiming |
| `heldItemArms` | `HOLDING_ARM` | Default for which body arms are hidden while a listed item is held: `HOLDING_ARM` (the arm holding it), `LEFT_ARM`, `RIGHT_ARM`, `BOTH_ARMS` or `NONE` |
| `vanillaHeldItems` | `[]` | Items drawn by vanilla's first-person hand instead of in your body's hand. Entries: `minecraft:bow`, `somemod:*` (a whole mod), `#minecraft:swords` (a tag) or `tacz:ak47` (one TACZ gun). Add `\|holding_arm`, `\|left_arm`, `\|right_arm`, `\|both_arms` or `\|none` to set the hidden arms **for that entry only**, e.g. `minecraft:bow\|both_arms`; without it `heldItemArms` applies. If several entries match, exact item beats mod wildcard beats tag |
| `taczSuspendWhileHoldingGun` | `false` | TACZ: use vanilla first person whenever a gun is held |
| `epicFightSuspendInBattleMode` | `false` | Epic Fight: use vanilla first person in battle mode |
| `aimFromCamera` | `true` | Pick blocks and entities from the camera position, so the crosshair selects what it covers. Reach is unchanged |
| `showBodyAtStations` | `false` | Hands-On mods: show your body at stations, with your arms doing the work. It turns see-through when the cursor points at something behind it |
| `firstPersonAtStations` | `false` | Hands-On mods: stay in first person at stations and look out of your own eyes, with your body shown, instead of using the station's camera |
| `reportThirdPersonToMods` | `false` | Tell other mods the camera is in third person while your own body is drawn. Try it if an animation mod only works in third person |
| `logProblems` | `true` | Log a line if the head pose can't be captured (camera falls back to vanilla) |

## Compatibility

"Tested" means it was tried in game. The others are expected to work, but nobody has confirmed it yet.

| Mod | Status | Notes |
| --- | --- | --- |
| TACZ | **Tested** | Guns use TACZ's own first-person model and animations. The rest of your body stays visible. |
| TaCZ First to Third | **Tested** | With `taczFirstPersonGun` on you see TACZ's first-person gun. With it off, your body holds the gun and plays this mod's animations. |
| Iris (shaders) | **Tested** | Guns and Held items show, and your shadow has your whole body. |
| Touch'n Motion | **Tested** | Its animations show on your body in first person. |
| Cinematic Interactions, Cinematic Belongings | **Tested** | Your body is hidden while one of their scenes or the bag is open, so only their own hands show. |
| Hands-On Delight and the other Hands-On mods | **Tested** | Your body is hidden while you work at a station. Turn on `showBodyAtStations` to see it, with your arms doing the work, or `firstPersonAtStations` to stay in first person. |
| Punchy! Moves | **Tested** | Its animations show in first person. |
| Sable | **Tested** | Made to work both standing on a ship and riding one. |
| Epic Fight | **Tested** | In battle mode, TACZ first-person guns and the Held list are turned off. The camera follows rolls and lunges, but not small head movements. |
| PlayerAnimator | **Tested** | The camera follows its animations. |
| Player Animation Library, Not Enough Animations, Mo' Bends | Not tested | The camera follows their animations. |
| Entity Model Features, Entity Texture Features | **Tested** | The camera follows custom player models. |
| Armourer's Workshop | Not tested | Its hats are not hidden. If one blocks your view, raise `headgearForwardOffset`. |
| Punchy! (first-person animations) | Not tested | Its hand animations only show for items on the Held list. |

## Known limitations

* Arrows, thrown items and bullets start from normal eye height, because the server decides that. If you move the
  camera a lot, they land slightly off the crosshair.
* If a TACZ sight or scope looks misaligned, turn on `taczSuspendWhileAiming`.
* If another mod replaces the player renderer completely, the camera falls back to normal first person.
* If another animation mod works in third person but not with this mod, try `reportThirdPersonToMods`.
* While you ride a rotated Sable ship, aiming starts from the normal eye position.

## License

MIT - see [LICENSE](LICENSE).
