<p align="center">
  <img src="src/main/resources/realisticcamera_logo.png" width="220" alt="Realistic Camera logo">
</p>

# Realistic Camera

A client-side NeoForge mod for Minecraft 1.21.1. It attaches the first-person camera to the front of your player model's
head and shows your whole body, so first person matches what everyone else sees in third person. Look down and you
see your own chest, arms and legs. When you crouch, crawl, swim or play an emote, the camera follows your head.

There is also a version for Forge 1.20.1, on the [`main` branch](https://github.com/Vinceee14/realisticcamera/tree/main).

## Features

* **Your whole body in first person**, with armour and animations from other mods. You choose which parts are shown.
* **A camera you can move.** Set its height, distance and side offset while you watch the result in game.
* **TACZ guns** use their own first-person model and animations while the rest of your body stays visible. Or turn that
  off, and your body holds the gun.
* **Hold any item the vanilla way**, and choose which arms are hidden for each item or gun.
* **Hands-On stations** can show your body, or keep you in first person while you work.
* **The crosshair stays correct.** You select what it covers, even if you moved the camera.
* **Works with shaders**, including your full shadow.
* Blocks and ragdolls from Sable can be used from the realistic camera too.

## Installation

1. Install NeoForge 21.1.x for Minecraft 1.21.1.
2. Put `realisticcamera-1.2-neoforge-1.21.1.jar` in your `mods` folder.

The mod is client-side only. You don't need it on the server, and other players don't need it either.

## Controls

* **F7** - turn the mod on or off.
* **F8** - open the settings. You can also open them from the *Mods* list > Realistic Camera > Config.
* **F5** works as usual. The mod only does something in first person.

You can change F7 and F8 under *Controls > Realistic Camera*.

## Settings

The game keeps running behind the settings screen, so you can see your changes right away. Hover over a setting to see what
it does. Your settings are saved when you close the screen.

They are stored in `config/realisticcamera-client.toml`. The tables show each setting's name in that file too.

### Body

Which parts of your body you see. Hiding a part also hides its second skin layer and the armour on it.

| Setting | Name in the file | Default | What it does |
| --- | --- | --- | --- |
| Head | `showHead` | Off | Shows your own head. Leave it off, because the camera is at your face |
| Helmet / head items | `showHeadgear` | Off | Shows your own helmet, pumpkin or skull |
| Torso, Left arm, Right arm, Left leg, Right leg | `showBody`, `showLeftArm`, `showRightArm`, `showLeftLeg`, `showRightLeg` | On | Shows that part of your body |

### Camera

Where the camera sits. Distances are in model pixels (16 pixels = 1 block). Use the mouse wheel on a slider for exact steps.

| Setting | Name in the file | Default | What it does |
| --- | --- | --- | --- |
| Forward | `forwardOffset` | 4.5 | How far the camera is in front of your neck. Your face is at 4.0 |
| Height | `eyeHeightOffset` | 3.5 | How high the camera is above your neck |
| Side | `sideOffset` | 0.0 | Moves the camera sideways. Positive is right, negative is left |
| Helmet push | `headgearForwardOffset` | 1.5 | Moves the camera further forward while you wear something on your head |
| Head tilt follow | `headRotationInfluence` | 0.0 | Experimental: lets animations turn the camera. At 0, only your mouse does |

### Held

Items on this list are held like in normal first person, instead of in your body's hand. To add one, hold it and click
**+ Main hand item** or **+ Off hand item**, or type its id:

* `minecraft:bow` - one item
* `tacz:ak47` - one TACZ gun
* `somemod:*` - every item of a mod, or every gun of a TACZ gun pack
* `#minecraft:swords` - an item tag

Then choose which of your body's arms are hidden for it: the holding arm, the left arm, the right arm, both or none.
**Default** uses the *Default hidden arms* setting for normal items, and hides both arms for TACZ guns. TACZ guns
only need to be on the list if you want to change their arms.

| Setting | Name in the file | Default | What it does |
| --- | --- | --- | --- |
| The list | `vanillaHeldItems` | Empty | In the file, add `\|holding_arm`, `\|left_arm`, `\|right_arm`, `\|both_arms` or `\|none` to an entry to set its arms, for example `minecraft:bow\|both_arms` |
| Default hidden arms | `heldItemArms` | Holding arm | Which arms are hidden for items set to Default |

If more than one entry fits an item, the exact item wins over the whole mod, and the whole mod wins over a tag.

### Mods

| Setting | Name in the file | Default | What it does |
| --- | --- | --- | --- |
| TACZ: first-person gun model | `taczFirstPersonGun` | On | Uses TACZ's own first-person gun and hides your body's arms. When it's off, the gun is in your body's hands |
| TACZ: vanilla view while aiming | `taczSuspendWhileAiming` | Off | Switches to normal first person, without your body, while you aim |
| TACZ: vanilla view while holding a gun | `taczSuspendWhileHoldingGun` | Off | Switches to normal first person, without your body, while you hold a gun |
| Epic Fight: vanilla view in battle mode | `epicFightSuspendInBattleMode` | Off | Switches to normal first person in battle mode |
| Report third person to other mods | `reportThirdPersonToMods` | Off | Tells other mods the camera is in third person while your body is drawn. Try it if an animation mod only works in third person |
| Show body at Hands-On stations | `showBodyAtStations` | Off | Shows your body at stations, with your arms doing the work. It turns see-through when the cursor points at something behind it |
| First person at Hands-On stations | `firstPersonAtStations` | Off | You look out of your own eyes at stations, with your body shown, instead of using the station's camera. Move the cursor to the edge of the screen to look a little further that way |

### General

| Setting | Name in the file | Default | What it does |
| --- | --- | --- | --- |
| Realistic Camera | `enabled` | On | Turns the mod on or off, same as F7 |
| Disable view bobbing | `disableViewBobbing` | On | Turns off vanilla view bobbing, because the camera already moves with your body |
| Camera collision | `cameraCollision` | On | Keeps the camera from going through blocks, for example when you crawl |
| Aim from the camera | `aimFromCamera` | On | You select what the crosshair covers. Your reach stays the same |
| Log problems | `logProblems` | On | Writes a line in the log if the mod has to fall back to the normal camera |

## Compatibility

"Tested" means it was tried in game. The others are expected to work, but nobody has confirmed it yet.

| Mod | Status | Notes |
| --- | --- | --- |
| TACZ | **Tested** | Guns use TACZ's own first-person model and animations. The rest of your body stays visible. |
| TaCZ First to Third | **Tested** | With *TACZ: first-person gun model* on, you see TACZ's first-person gun. With it off, your body holds the gun and plays this mod's animations. |
| Iris (shaders) | **Tested** | Guns and Held items show, and your shadow has your whole body. |
| Touch'n Motion | **Tested** | Its animations show on your body in first person. |
| Cinematic Interactions, Cinematic Belongings | **Tested** | Your body is hidden while one of their scenes or the bag is open, so only their own hands show. |
| Hands-On Delight and the other Hands-On mods | **Tested** | Your body is hidden while you work at a station. Turn on *Show body at Hands-On stations* to see it, or *First person at Hands-On stations* to stay in first person. |
| Punchy! Moves | **Tested** | Its animations show in first person. |
| Sable | **Tested** | Made to work both standing on a ship and riding one. |
| Epic Fight | **Tested** | In battle mode, TACZ first-person guns and the Held list are turned off. The camera follows rolls and lunges, but not small head movements. |
| PlayerAnimator | **Tested** | The camera follows its animations. |
| Player Animation Library, Not Enough Animations, Mo' Bends | Not tested | The camera follows their animations. |
| Entity Model Features, Entity Texture Features | **Tested** | The camera follows custom player models. |
| Armourer's Workshop | Not tested | Its hats are not hidden. If one blocks your view, raise *Helmet push*. |
| Punchy! (first-person animations) | Not tested | Its hand animations only show for items on the Held list. |

## Known limitations

* Arrows, thrown items and bullets start from normal eye height, because the server decides that. If you move the
  camera a lot, they land slightly off the crosshair.
* If a TACZ sight or scope looks misaligned, turn on *TACZ: vanilla view while aiming*.
* If another mod replaces the player renderer completely, the camera falls back to normal first person.
* If another animation mod works in third person but not with this mod, try *Report third person to other mods*.
* While you ride a rotated Sable ship, aiming starts from the normal eye position.

## License

MIT - see [LICENSE](LICENSE).
