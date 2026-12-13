package com.realisticcamera.config;

/**
 * Which of your body arms are hidden while an item from the "held the vanilla way" list is in your hand.
 * Used per list entry ({@code minecraft:bow|both_arms}) and as the global default ({@code heldItemArms}).
 */
public enum HeldArmMode {
    /** Per item only: use the global {@code heldItemArms} setting. */
    DEFAULT("default"),
    /** Only the arm that holds the item (main hand -> main arm, off hand -> the other arm). */
    HOLDING_ARM("holding_arm"),
    /** Always your left arm. */
    LEFT_ARM("left_arm"),
    /** Always your right arm. */
    RIGHT_ARM("right_arm"),
    /** Both arms. */
    BOTH_ARMS("both_arms"),
    /** No arm is hidden; the first-person item is drawn on top of the full body. */
    NONE("none");

    /** The values that make sense for the global setting (DEFAULT does not). */
    public static final HeldArmMode[] GLOBAL_CHOICES = {HOLDING_ARM, LEFT_ARM, RIGHT_ARM, BOTH_ARMS, NONE};

    private final String langKey;

    HeldArmMode(String langKey) {
        this.langKey = langKey;
    }

    /** Suffix of a list entry and of the {@code option.realisticcamera.held_arms.*} language keys. */
    public String langKey() {
        return langKey;
    }

    /** @return the mode with this key, or null if there is none. */
    public static HeldArmMode byKey(String key) {
        for (HeldArmMode m : values()) {
            if (m.langKey.equals(key)) {
                return m;
            }
        }
        return null;
    }
}
