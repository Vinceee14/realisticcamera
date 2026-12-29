package com.realisticcamera.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Client config: {@code config/realisticcamera-client.toml}. Edits are picked up live.
 *
 * <p>Distances are in model "pixels" (1/16 of a block, before the player model's 0.9375 scale) so they
 * line up with what you see in a model editor: the head is an 8x8x8 box whose centre is 4 px above the
 * neck pivot and whose front face is 4 px in front of it.</p>
 */
public final class RCConfig {
    public static final ForgeConfigSpec SPEC;

    // general
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue DISABLE_VIEW_BOB;
    public static final ForgeConfigSpec.BooleanValue COLLISION;
    public static final ForgeConfigSpec.BooleanValue AIM_FROM_CAMERA;

    // body parts that are drawn in your own view (the matching overlay layer and armour follow the part)
    public static final ForgeConfigSpec.BooleanValue SHOW_HEAD;
    public static final ForgeConfigSpec.BooleanValue SHOW_BODY;
    public static final ForgeConfigSpec.BooleanValue SHOW_LEFT_ARM;
    public static final ForgeConfigSpec.BooleanValue SHOW_RIGHT_ARM;
    public static final ForgeConfigSpec.BooleanValue SHOW_LEFT_LEG;
    public static final ForgeConfigSpec.BooleanValue SHOW_RIGHT_LEG;
    public static final ForgeConfigSpec.BooleanValue SHOW_HEADGEAR;

    // camera
    public static final ForgeConfigSpec.DoubleValue EYE_UP;
    public static final ForgeConfigSpec.DoubleValue EYE_SIDE;
    public static final ForgeConfigSpec.DoubleValue FORWARD;
    public static final ForgeConfigSpec.DoubleValue HEADGEAR_FORWARD;
    public static final ForgeConfigSpec.DoubleValue ROTATION_INFLUENCE;

    // compat
    public static final ForgeConfigSpec.BooleanValue TACZ_FIRST_PERSON_GUN;
    public static final ForgeConfigSpec.BooleanValue TACZ_SUSPEND_AIMING;
    public static final ForgeConfigSpec.BooleanValue TACZ_SUSPEND_HOLDING;
    public static final ForgeConfigSpec.BooleanValue EPICFIGHT_SUSPEND_BATTLE;
    public static final ForgeConfigSpec.BooleanValue REPORT_THIRD_PERSON;
    public static final ForgeConfigSpec.BooleanValue BODY_AT_STATIONS;
    public static final ForgeConfigSpec.BooleanValue FIRST_PERSON_AT_STATIONS;

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> VANILLA_HELD_ITEMS;
    public static final ForgeConfigSpec.EnumValue<HeldArmMode> HELD_ARM_MODE;

    // debug
    public static final ForgeConfigSpec.BooleanValue LOG_PROBLEMS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("General behaviour").push("general");
        ENABLED = b
                .comment("Master switch. Also toggled in game with the 'Toggle Realistic Camera' key (default F7).")
                .define("enabled", true);
        DISABLE_VIEW_BOB = b
                .comment("Turn off vanilla view bobbing while active. The camera already moves with the body, so bobbing would be applied twice.")
                .define("disableViewBobbing", true);
        COLLISION = b
                .comment("Stop the camera from poking through blocks when your head leans out of your hit box (crawling, swimming, elytra...).")
                .define("cameraCollision", true);
        AIM_FROM_CAMERA = b
                .comment("Pick blocks and entities from the camera position, so the crosshair selects exactly what it covers.",
                        "Off = from the vanilla eye position. Reach is the same either way. Arrows and bullets always start at the vanilla eyes.")
                .define("aimFromCamera", true);
        b.pop();

        b.comment("Which parts of your own body are drawn in your own view.",
                "A hidden part also hides its second skin layer (hat, jacket, sleeves, pants) and the armour worn on it.",
                "Parts are only ever hidden here, never forced visible: your skin-settings (hat, jacket...) still apply.").push("body");
        SHOW_HEAD = b
                .comment("Draw your own head + hat layer. Keep this off: the camera sits at your face, so you would see the inside of the head.")
                .define("showHead", false);
        SHOW_BODY = b.comment("Draw your torso (and jacket layer).").define("showBody", true);
        SHOW_LEFT_ARM = b.comment("Draw your left arm (and sleeve).").define("showLeftArm", true);
        SHOW_RIGHT_ARM = b.comment("Draw your right arm (and sleeve).").define("showRightArm", true);
        SHOW_LEFT_LEG = b.comment("Draw your left leg (and pants layer).").define("showLeftLeg", true);
        SHOW_RIGHT_LEG = b.comment("Draw your right leg (and pants layer).").define("showRightLeg", true);
        SHOW_HEADGEAR = b
                .comment("Draw your own helmet and any item worn on the head (pumpkin, skull, ...).",
                        "Cosmetic mods that draw their own head parts (e.g. Armourer's Workshop hats) are not covered;",
                        "see 'headgearForwardOffset' for a generic workaround.")
                .define("showHeadgear", false);
        b.pop();

        b.comment("Where the camera sits relative to the neck pivot of the head model").push("camera");
        EYE_UP = b
                .comment("Camera height above the neck pivot, in model pixels. Vanilla eyes are 3.5 px above the pivot (head centre is 4).")
                .defineInRange("eyeHeightOffset", 3.5D, -16.0D, 16.0D);
        EYE_SIDE = b
                .comment("Camera sideways shift in model pixels. Positive = to your right, negative = to your left.",
                        "Handy for an over-the-shoulder look or to keep a long gun out of the middle of the screen.")
                .defineInRange("sideOffset", 0.0D, -16.0D, 16.0D);
        FORWARD = b
                .comment("Camera distance in front of the neck pivot along your view direction, in model pixels.",
                        "The face is 4.0 px in front of the pivot; the default sits just in front of it so the near plane never clips the face.")
                .defineInRange("forwardOffset", 4.5D, -8.0D, 16.0D);
        HEADGEAR_FORWARD = b
                .comment("Extra forward push (model pixels) applied while something is worn in the helmet slot.",
                        "Helmets / hats that are drawn by other mods are inflated around the head; moving the camera in front of them keeps you from seeing their insides.")
                .defineInRange("headgearForwardOffset", 1.5D, 0.0D, 16.0D);
        ROTATION_INFLUENCE = b
                .comment("EXPERIMENTAL. 0 = camera rotation always equals your mouse look (aim stays exact).",
                        "1 = camera also follows rotation that animation mods add to the head bone (emote nods, Mo' Bends head tilt, Epic Fight attack poses...).",
                        "Values in between blend. The camera POSITION always follows the animated head/neck.")
                .defineInRange("headRotationInfluence", 0.0D, 0.0D, 1.0D);
        b.pop();

        b.comment("Integration with other mods (all optional, all detected at runtime)").push("compat");
        TACZ_FIRST_PERSON_GUN = b
                .comment("Timeless and Classics Zero: while a gun is in your main hand, use TACZ's own FIRST-PERSON gun model",
                        "(with its reload / inspect / shoot animations and hands) instead of the third-person gun on your body.",
                        "Both of your body arms and the third-person gun are hidden automatically; the rest of your body stays visible.")
                .define("taczFirstPersonGun", true);
        TACZ_SUSPEND_AIMING = b
                .comment("Timeless and Classics Zero: ALSO fall back to complete vanilla first person (no body) while aiming down sights.",
                        "Normally not needed: the first-person gun model already lines its sights up with the camera.",
                        "Turn on if a scope or sight looks misaligned with the realistic camera.")
                .define("taczSuspendWhileAiming", false);
        TACZ_SUSPEND_HOLDING = b
                .comment("Timeless and Classics Zero: fall back to vanilla first person whenever a gun is held (not just while aiming).",
                        "Use this if you prefer TACZ's first-person gun animations (reload/inspect/draw) over the full-body view.")
                .define("taczSuspendWhileHoldingGun", false);
        EPICFIGHT_SUSPEND_BATTLE = b
                .comment("Epic Fight: fall back to vanilla first person while in Epic Fight battle mode.")
                .define("epicFightSuspendInBattleMode", false);
        REPORT_THIRD_PERSON = b
                .comment("Tell other mods the camera is in third person while your own body is being drawn.",
                        "Try this if an animation mod works in third person but not with this mod.",
                        "Touch'n Motion and the other EMF Compat mods do not need it: they are handled automatically.")
                .define("reportThirdPersonToMods", false);
        BODY_AT_STATIONS = b
                .comment("Hands-On mods: show your body, with its arms at work, at a station.",
                        "It turns see-through while the cursor points at something behind it.")
                .define("showBodyAtStations", false);
        FIRST_PERSON_AT_STATIONS = b
                .comment("Hands-On mods: stay in first person at a station and look out of your own eyes, with your body shown,",
                        "instead of using the station's camera.")
                .define("firstPersonAtStations", false);
        b.pop();

        b.comment("Items held the vanilla way").push("heldItems");
        VANILLA_HELD_ITEMS = b
                .comment("Items drawn by vanilla's FIRST-PERSON hand renderer (like normal first person) instead of in the hand of your body.",
                        "The arm holding such an item is hidden. TACZ guns only need an entry to change which arms are hidden for them: see 'taczFirstPersonGun'.",
                        "Entries: 'minecraft:bow' (one item), 'somemod:*' (all items of a mod) '#minecraft:swords' (an item tag) or 'tacz:ak47' (one TACZ gun).",
                        "Add '|holding_arm', '|left_arm', '|right_arm', '|both_arms' or '|none' to choose which arms are hidden for that entry,",
                        "e.g. 'minecraft:bow|both_arms'. Without it, 'heldItemArms' applies.")
                .<String>defineListAllowEmpty("vanillaHeldItems", List.of(), HeldItemRules::isValidEntry);
        HELD_ARM_MODE = b
                .comment("Default for which of your body arms are hidden while an item from 'vanillaHeldItems' is in your hand.",
                        "HOLDING_ARM = only the arm that holds it, LEFT_ARM / RIGHT_ARM = always that arm,",
                        "BOTH_ARMS = both arms, NONE = no arm is hidden. A single list entry can override this: 'minecraft:bow|both_arms'.",
                        "TACZ guns hide both arms unless their own entry in 'vanillaHeldItems' says otherwise.")
                .defineEnum("heldItemArms", HeldArmMode.HOLDING_ARM, HeldArmMode.GLOBAL_CHOICES);
        b.pop();

        b.comment("Diagnostics").push("debug");
        LOG_PROBLEMS = b
                .comment("Write a log line when the head pose cannot be captured and the camera falls back to vanilla.")
                .define("logProblems", true);
        b.pop();

        SPEC = b.build();
    }

    private RCConfig() {
    }
}
