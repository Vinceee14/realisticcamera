package com.realisticcamera.config;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Which items are "held the vanilla way": drawn by vanilla's first-person hand renderer instead of in the
 * third-person hand of your body model, plus which body arms are hidden for each of them.
 *
 * <p>An entry in the config list is {@code <what>} or {@code <what>|<arms>}, where {@code <what>} is one of</p>
 * <ul>
 *   <li>{@code minecraft:bow} - one item,</li>
 *   <li>{@code somemod:*} - every item of a mod,</li>
 *   <li>{@code #minecraft:swords} - an item tag,</li>
 *   <li>{@code tacz:ak47} - one TACZ gun, by its gun id ({@code tacz:*} is every gun of a gun pack),</li>
 * </ul>
 * <p>and {@code <arms>} is a {@link HeldArmMode} key ({@code holding_arm}, {@code left_arm}, {@code right_arm},
 * {@code both_arms}, {@code none}). Without {@code |<arms>} the global {@code heldItemArms} setting applies.
 * If several entries match one item the most specific wins: exact item, then mod wildcard, then tag.</p>
 *
 * <p>Only common classes are used here (the config is also constructed on a dedicated server).</p>
 */
public final class HeldItemRules {
    private static List<? extends String> source;
    private static final Map<ResourceLocation, HeldArmMode> IDS = new HashMap<>();
    private static final Map<String, HeldArmMode> NAMESPACES = new HashMap<>();
    private static final List<TagRule> TAGS = new ArrayList<>();

    private record TagRule(TagKey<Item> tag, HeldArmMode mode) {
    }

    /** A parsed entry: exactly one of id / namespace / tag is set. */
    private record Parsed(ResourceLocation id, String namespace, TagKey<Item> tag, HeldArmMode mode) {
    }

    private HeldItemRules() {
    }

    // ------------------------------------------------------------------ syntax

    /** Syntax check only (registries are not available while the config loads). */
    public static boolean isValidEntry(Object o) {
        return o instanceof String s && parse(s) != null;
    }

    private static Parsed parse(String raw) {
        String s = raw.trim();
        HeldArmMode mode = HeldArmMode.DEFAULT;
        int bar = s.lastIndexOf('|');
        if (bar >= 0) {
            mode = HeldArmMode.byKey(s.substring(bar + 1).trim());
            if (mode == null) {
                return null;
            }
            s = s.substring(0, bar).trim();
        }
        if (s.isEmpty()) {
            return null;
        }
        if (s.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(s.substring(1));
            return tag == null ? null : new Parsed(null, null, TagKey.create(Registries.ITEM, tag), mode);
        }
        if (s.endsWith(":*")) {
            String ns = s.substring(0, s.length() - 2);
            return ResourceLocation.isValidNamespace(ns) ? new Parsed(null, ns, null, mode) : null;
        }
        ResourceLocation id = ResourceLocation.tryParse(s);
        return id == null ? null : new Parsed(id, null, null, mode);
    }

    /** The item / wildcard / tag part of an entry (without the {@code |arms} suffix). */
    public static String specOf(String entry) {
        int bar = entry.lastIndexOf('|');
        return (bar < 0 ? entry : entry.substring(0, bar)).trim();
    }

    /** The arms setting of an entry; {@link HeldArmMode#DEFAULT} if it has none. */
    public static HeldArmMode modeOf(String entry) {
        int bar = entry.lastIndexOf('|');
        if (bar < 0) {
            return HeldArmMode.DEFAULT;
        }
        HeldArmMode mode = HeldArmMode.byKey(entry.substring(bar + 1).trim());
        return mode == null ? HeldArmMode.DEFAULT : mode;
    }

    /** The entry with its arms setting replaced (DEFAULT removes the suffix). */
    public static String withMode(String entry, HeldArmMode mode) {
        String spec = specOf(entry);
        return mode == HeldArmMode.DEFAULT ? spec : spec + "|" + mode.langKey();
    }

    /** Turns what the user typed into the form stored in the config, or null if it is not valid. */
    public static String normalize(String typed) {
        String s = typed.trim().toLowerCase(Locale.ROOT);
        HeldArmMode mode = HeldArmMode.DEFAULT;
        int bar = s.lastIndexOf('|');
        String spec = s;
        if (bar >= 0) {
            mode = HeldArmMode.byKey(s.substring(bar + 1).trim());
            if (mode == null) {
                return null;
            }
            spec = s.substring(0, bar).trim();
        }
        if (spec.isEmpty()) {
            return null;
        }
        if (!spec.startsWith("#") && !spec.contains(":")) {
            spec = "minecraft:" + spec;
        }
        String result = withMode(spec, mode);
        return parse(result) == null ? null : result;
    }

    /** True unless the entry is a plain item id that does not exist in the item registry. */
    public static boolean isKnownPlainItem(String entry) {
        String spec = specOf(entry);
        if (spec.startsWith("#") || spec.endsWith(":*")) {
            return true;
        }
        ResourceLocation id = ResourceLocation.tryParse(spec);
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    // ------------------------------------------------------------------ matching

    private static void refresh() {
        List<? extends String> current = RCConfig.VANILLA_HELD_ITEMS.get();
        if (current == source) {
            return;
        }
        source = current;
        IDS.clear();
        NAMESPACES.clear();
        TAGS.clear();
        for (String raw : current) {
            Parsed p = parse(raw);
            if (p == null) {
                continue;
            }
            if (p.id() != null) {
                IDS.put(p.id(), p.mode());
            } else if (p.namespace() != null) {
                NAMESPACES.put(p.namespace(), p.mode());
            } else {
                TAGS.add(new TagRule(p.tag(), p.mode()));
            }
        }
    }

    /**
     * The same for a TACZ gun. An entry for the gun wins over one for its item, and one for its gun pack over one for its mod.
     *
     * @param gunId which gun it is, or null if that is not known
     */
    public static HeldArmMode matchGun(ItemStack stack, ResourceLocation gunId) {
        if (gunId != null) {
            refresh();
            HeldArmMode mode = IDS.get(gunId);
            if (mode == null && !IDS.containsKey(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                mode = NAMESPACES.get(gunId.getNamespace());
            }
            if (mode != null) {
                return mode;
            }
        }
        return match(stack);
    }

    /**
     * @return the arms setting of the list entry that matches this stack (possibly
     *         {@link HeldArmMode#DEFAULT}), or {@code null} if the stack is not held the vanilla way.
     */
    public static HeldArmMode match(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        refresh();
        if (IDS.isEmpty() && NAMESPACES.isEmpty() && TAGS.isEmpty()) {
            return null;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key != null) {
            HeldArmMode mode = IDS.get(key);
            if (mode == null) {
                mode = NAMESPACES.get(key.getNamespace());
            }
            if (mode != null) {
                return mode;
            }
        }
        for (TagRule rule : TAGS) {
            if (stack.is(rule.tag())) {
                return rule.mode();
            }
        }
        return null;
    }
}
