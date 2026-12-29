package com.realisticcamera.client.gui;

import com.realisticcamera.client.compat.Compat;
import com.realisticcamera.config.HeldArmMode;
import com.realisticcamera.config.HeldItemRules;
import com.realisticcamera.config.RCConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleFunction;

/**
 * In-game settings. Opened with the "Open Realistic Camera Settings" key (default F8) or from the mod list.
 *
 * <p>The world keeps running behind the screen and the background is not dimmed, so every change can be seen
 * on your own body straight away. Changes apply instantly and are written to the config file when the screen
 * closes.</p>
 */
public final class RCConfigScreen extends Screen {
    private enum Page {
        BODY("body", 5, 24), CAMERA("camera", 5, 24), HELD("held", 7, 22), MODS("mods", 7, 22), GENERAL("general", 5, 24);

        final String id;
        final int rows;
        /** Vertical distance between widget rows; the Held tab is a little denser to stay short. */
        final int pitch;

        Page(String id, int rows, int pitch) {
            this.id = id;
            this.rows = rows;
            this.pitch = pitch;
        }
    }

    private static final int PANEL_LEFT = 8;
    private static final int PANEL_W = 316;
    private static final int PAD = 8;
    private static final int INNER_W = PANEL_W - 2 * PAD; // 300
    private static final int COL_W = 147;
    private static final int GAP = INNER_W - 2 * COL_W;   // 6
    private static final int ROW = 24;
    private static final int TABS_Y = 24;
    private static final int CONTENT_Y = TABS_Y + 28;
    private static final int LIST_ROWS = 3;

    private static Page lastPage = Page.BODY;

    private final Screen parent;
    private Page page = lastPage;
    private int panelBottom;

    // "Held" tab state
    private int heldPage;
    private String typedId = "";
    private EditBox idBox;
    private Component status = Component.empty();
    private long statusUntilMs;
    private List<String> shownEntries = List.of();
    private final Map<String, ItemStack> icons = new HashMap<>();

    public RCConfigScreen(Screen parent) {
        super(Component.translatable("gui.realisticcamera.title"));
        this.parent = parent;
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected void init() {
        int x0 = PANEL_LEFT + PAD;

        Page[] pages = Page.values();
        int tabW = (INNER_W - (pages.length - 1) * 2) / pages.length;
        for (int i = 0; i < pages.length; i++) {
            Page p = pages[i];
            Button tab = Button.builder(Component.translatable("gui.realisticcamera.tab." + p.id), b -> {
                page = p;
                lastPage = p;
                rebuildWidgets();
            }).bounds(x0 + i * (tabW + 2), TABS_Y, tabW, 20).build();
            tab.active = p != page;
            addRenderableWidget(tab);
        }

        switch (page) {
            case BODY -> {
                toggle(0, 0, COL_W, "show_head", RCConfig.SHOW_HEAD);
                toggle(1, 0, COL_W, "show_headgear", RCConfig.SHOW_HEADGEAR);
                toggle(0, 1, COL_W, "show_body", RCConfig.SHOW_BODY);
                toggle(1, 1, COL_W, "show_left_arm", RCConfig.SHOW_LEFT_ARM);
                toggle(0, 2, COL_W, "show_right_arm", RCConfig.SHOW_RIGHT_ARM);
                toggle(1, 2, COL_W, "show_left_leg", RCConfig.SHOW_LEFT_LEG);
                toggle(0, 3, COL_W, "show_right_leg", RCConfig.SHOW_RIGHT_LEG);
            }
            case CAMERA -> {
                slider(0, "forward", RCConfig.FORWARD, -8.0D, 16.0D, 0.1D, v -> fmt(v, 1) + " px");
                slider(1, "eye_up", RCConfig.EYE_UP, -16.0D, 16.0D, 0.1D, v -> fmt(v, 1) + " px");
                slider(2, "eye_side", RCConfig.EYE_SIDE, -16.0D, 16.0D, 0.1D, v -> fmt(v, 1) + " px");
                slider(3, "headgear_forward", RCConfig.HEADGEAR_FORWARD, 0.0D, 16.0D, 0.1D, v -> fmt(v, 1) + " px");
                slider(4, "rotation", RCConfig.ROTATION_INFLUENCE, 0.0D, 1.0D, 0.05D, v -> Math.round(v * 100.0D) + "%");
            }
            case HELD -> initHeld(x0);
            case MODS -> {
                toggle(0, 0, INNER_W, "tacz_fp", RCConfig.TACZ_FIRST_PERSON_GUN);
                toggle(0, 1, INNER_W, "tacz_aim", RCConfig.TACZ_SUSPEND_AIMING);
                toggle(0, 2, INNER_W, "tacz_hold", RCConfig.TACZ_SUSPEND_HOLDING);
                toggle(0, 3, INNER_W, "ef_battle", RCConfig.EPICFIGHT_SUSPEND_BATTLE);
                toggle(0, 4, INNER_W, "report_third", RCConfig.REPORT_THIRD_PERSON);
                toggle(0, 5, INNER_W, "station_body", RCConfig.BODY_AT_STATIONS);
                toggle(0, 6, INNER_W, "station_first_person", RCConfig.FIRST_PERSON_AT_STATIONS);
            }
            case GENERAL -> {
                toggle(0, 0, INNER_W, "enabled", RCConfig.ENABLED);
                toggle(0, 1, INNER_W, "view_bob", RCConfig.DISABLE_VIEW_BOB);
                toggle(0, 2, INNER_W, "collision", RCConfig.COLLISION);
                toggle(0, 3, INNER_W, "log", RCConfig.LOG_PROBLEMS);
                toggle(0, 4, INNER_W, "aim", RCConfig.AIM_FROM_CAMERA);
            }
        }

        int hintHeight = page == Page.HELD ? 24 : 12;
        int bottomY = CONTENT_Y + page.rows * page.pitch + hintHeight;
        addRenderableWidget(Button.builder(Component.translatable("gui.realisticcamera.reset"), b -> {
            for (ModConfigSpec.ConfigValue<?> v : valuesOf(page)) {
                reset(v);
            }
            rebuildWidgets();
        }).bounds(x0, bottomY, COL_W, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.realisticcamera.done"), b -> onClose())
                .bounds(x0 + COL_W + GAP, bottomY, COL_W, 20).build());

        panelBottom = bottomY + 20 + PAD;
    }

    // ---- "Held" tab: list of items held the vanilla way ----

    private void initHeld(int x0) {
        List<String> entries = new ArrayList<>(RCConfig.VANILLA_HELD_ITEMS.get());
        int pages = Math.max(1, (entries.size() + LIST_ROWS - 1) / LIST_ROWS);
        heldPage = Mth.clamp(heldPage, 0, pages - 1);
        int start = heldPage * LIST_ROWS;
        shownEntries = entries.subList(start, Math.min(entries.size(), start + LIST_ROWS));

        int pitch = Page.HELD.pitch;
        int removeW = 50;
        int modeW = 96;
        for (int r = 0; r < shownEntries.size(); r++) {
            int index = start + r;
            int y = CONTENT_Y + r * pitch;

            // which body arms are hidden while THIS item is held
            CycleButton<HeldArmMode> entryArms = CycleButton.builder((HeldArmMode m) ->
                            Component.translatable("option.realisticcamera.held_arms." + m.langKey()))
                    .withValues(HeldArmMode.values())
                    .withInitialValue(HeldItemRules.modeOf(shownEntries.get(r)))
                    .displayOnlyValue()
                    .withTooltip(m -> tooltip("gui.realisticcamera.entry_arms.tooltip"))
                    .create(x0 + INNER_W - removeW - 2 - modeW, y, modeW, 20, Component.empty(), (btn, mode) -> {
                        List<String> copy = new ArrayList<>(RCConfig.VANILLA_HELD_ITEMS.get());
                        if (index < copy.size()) {
                            copy.set(index, HeldItemRules.withMode(copy.get(index), mode));
                            RCConfig.VANILLA_HELD_ITEMS.set(copy);
                        }
                    });
            addRenderableWidget(entryArms);

            addRenderableWidget(Button.builder(Component.translatable("gui.realisticcamera.remove"), b -> {
                List<String> copy = new ArrayList<>(RCConfig.VANILLA_HELD_ITEMS.get());
                if (index < copy.size()) {
                    copy.remove(index);
                    RCConfig.VANILLA_HELD_ITEMS.set(copy);
                }
                rebuildWidgets();
            }).bounds(x0 + INNER_W - removeW, y, removeW, 20).build());
        }

        Button prev = Button.builder(Component.literal("<"), b -> {
            heldPage--;
            rebuildWidgets();
        }).bounds(x0, CONTENT_Y + LIST_ROWS * pitch, 40, 20).build();
        prev.active = heldPage > 0;
        addRenderableWidget(prev);
        Button next = Button.builder(Component.literal(">"), b -> {
            heldPage++;
            rebuildWidgets();
        }).bounds(x0 + INNER_W - 40, CONTENT_Y + LIST_ROWS * pitch, 40, 20).build();
        next.active = heldPage < pages - 1;
        addRenderableWidget(next);

        CycleButton<HeldArmMode> armMode = CycleButton.builder((HeldArmMode m) ->
                        Component.translatable("option.realisticcamera.held_arms." + m.langKey()))
                .withValues(HeldArmMode.GLOBAL_CHOICES)
                .withInitialValue(RCConfig.HELD_ARM_MODE.get())
                .withTooltip(m -> tooltip("option.realisticcamera.held_arms.tooltip"))
                .create(x0, CONTENT_Y + (LIST_ROWS + 1) * pitch, INNER_W, 20,
                        Component.translatable("option.realisticcamera.held_arms"),
                        (btn, mode) -> RCConfig.HELD_ARM_MODE.set(mode));
        addRenderableWidget(armMode);

        int y4 = CONTENT_Y + (LIST_ROWS + 2) * pitch;
        Button addMain = Button.builder(Component.translatable("gui.realisticcamera.add_main"),
                b -> addHeld(InteractionHand.MAIN_HAND)).bounds(x0, y4, COL_W, 20).build();
        tip(addMain, "gui.realisticcamera.add_main.tooltip");
        addRenderableWidget(addMain);
        Button addOff = Button.builder(Component.translatable("gui.realisticcamera.add_off"),
                b -> addHeld(InteractionHand.OFF_HAND)).bounds(x0 + COL_W + GAP, y4, COL_W, 20).build();
        tip(addOff, "gui.realisticcamera.add_off.tooltip");
        addRenderableWidget(addOff);

        int y5 = CONTENT_Y + (LIST_ROWS + 3) * pitch;
        int addW = 60;
        idBox = new EditBox(font, x0, y5, INNER_W - addW - 4, 20, Component.translatable("gui.realisticcamera.id_box"));
        idBox.setMaxLength(120);
        idBox.setHint(Component.translatable("gui.realisticcamera.id_hint").withStyle(ChatFormatting.DARK_GRAY));
        idBox.setValue(typedId);
        idBox.setResponder(text -> typedId = text);
        tip(idBox, "gui.realisticcamera.id_box.tooltip");
        addRenderableWidget(idBox);
        addRenderableWidget(Button.builder(Component.translatable("gui.realisticcamera.add"), b -> addTyped())
                .bounds(x0 + INNER_W - addW, y5, addW, 20).build());
    }

    private void addHeld(InteractionHand hand) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            setStatus(Component.translatable("gui.realisticcamera.status.empty_hand"), false);
            return;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            return;
        }
        ResourceLocation gun = Compat.taczGunId(stack);
        if (gun != null) {
            addEntry(HeldItemRules.withMode(gun.toString(), HeldArmMode.BOTH_ARMS)); // what it did so far, ready to be changed
            return;
        }
        addEntry(id.toString());
    }

    private void addTyped() {
        String entry = HeldItemRules.normalize(typedId);
        if (entry == null) {
            setStatus(Component.translatable("gui.realisticcamera.status.invalid"), false);
            return;
        }
        if (!HeldItemRules.isKnownPlainItem(entry) && !isGun(HeldItemRules.specOf(entry))) {
            setStatus(Component.translatable("gui.realisticcamera.status.unknown", entry), false);
            return;
        }
        typedId = "";
        addEntry(entry);
    }

    private static boolean isGun(String spec) {
        ResourceLocation id = ResourceLocation.tryParse(spec);
        return id != null && Compat.isTaczGun(id);
    }

    private void addEntry(String entry) {
        List<String> list = new ArrayList<>(RCConfig.VANILLA_HELD_ITEMS.get());
        String spec = HeldItemRules.specOf(entry);
        for (String existing : list) {
            if (HeldItemRules.specOf(existing).equals(spec)) {
                setStatus(Component.translatable("gui.realisticcamera.status.already", spec), false);
                return;
            }
        }
        list.add(entry);
        RCConfig.VANILLA_HELD_ITEMS.set(list);
        heldPage = (list.size() - 1) / LIST_ROWS; // jump to the page that shows the new entry
        setStatus(Component.translatable("gui.realisticcamera.status.added", entry), true);
        rebuildWidgets();
    }

    private void setStatus(Component message, boolean ok) {
        status = message.copy().withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED);
        statusUntilMs = System.currentTimeMillis() + 4000L;
    }

    // ---- shared widgets ----

    private void toggle(int col, int row, int width, String id, ModConfigSpec.BooleanValue value) {
        int x = PANEL_LEFT + PAD + col * (COL_W + GAP);
        int y = CONTENT_Y + row * page.pitch;
        CycleButton<Boolean> button = CycleButton.onOffBuilder(value.get())
                .withTooltip(v -> tooltip("option.realisticcamera." + id + ".tooltip"))
                .create(x, y, width, 20,
                Component.translatable("option.realisticcamera." + id), (btn, v) -> value.set(v));
        addRenderableWidget(button);
    }

    private void slider(int row, String id, ModConfigSpec.DoubleValue value, double min, double max, double step,
                        DoubleFunction<String> format) {
        RangeSlider s = new RangeSlider(PANEL_LEFT + PAD, CONTENT_Y + row * ROW, INNER_W, 20,
                "option.realisticcamera." + id, value, min, max, step, format);
        tip(s, "option.realisticcamera." + id + ".tooltip");
        addRenderableWidget(s);
    }

    private static void tip(AbstractWidget widget, String key) {
        widget.setTooltip(tooltip(key));
    }

    /** Buttons that cycle through values drop a tooltip that was set from outside when clicked; they ask for it here. */
    private static Tooltip tooltip(String key) {
        return I18n.exists(key) ? Tooltip.create(Component.translatable(key)) : null;
    }

    private static String fmt(double v, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", v);
    }

    private static List<ModConfigSpec.ConfigValue<?>> valuesOf(Page page) {
        return switch (page) {
            case BODY -> List.of(RCConfig.SHOW_HEAD, RCConfig.SHOW_HEADGEAR, RCConfig.SHOW_BODY, RCConfig.SHOW_LEFT_ARM,
                    RCConfig.SHOW_RIGHT_ARM, RCConfig.SHOW_LEFT_LEG, RCConfig.SHOW_RIGHT_LEG);
            case CAMERA -> List.of(RCConfig.FORWARD, RCConfig.EYE_UP, RCConfig.EYE_SIDE, RCConfig.HEADGEAR_FORWARD,
                    RCConfig.ROTATION_INFLUENCE);
            case HELD -> List.of(RCConfig.VANILLA_HELD_ITEMS, RCConfig.HELD_ARM_MODE);
            case MODS -> List.of(RCConfig.TACZ_FIRST_PERSON_GUN, RCConfig.TACZ_SUSPEND_AIMING,
                    RCConfig.TACZ_SUSPEND_HOLDING, RCConfig.EPICFIGHT_SUSPEND_BATTLE,
                    RCConfig.REPORT_THIRD_PERSON, RCConfig.BODY_AT_STATIONS, RCConfig.FIRST_PERSON_AT_STATIONS);
            case GENERAL -> List.of(RCConfig.AIM_FROM_CAMERA, RCConfig.ENABLED, RCConfig.DISABLE_VIEW_BOB, RCConfig.COLLISION, RCConfig.LOG_PROBLEMS);
        };
    }

    private static <T> void reset(ModConfigSpec.ConfigValue<T> value) {
        value.set(value.getDefault());
    }

    // ------------------------------------------------------------------ screen plumbing

    /** The world keeps running so the camera / body changes can be watched live. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Since 1.21 Screen#render draws the background itself; skipping it keeps the view behind the screen undimmed. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(PANEL_LEFT, 4, PANEL_LEFT + PANEL_W, panelBottom, 0xB0000000);
        g.drawCenteredString(font, title, PANEL_LEFT + PANEL_W / 2, 10, 0xFFFFFF);

        super.render(g, mouseX, mouseY, partialTick);

        int x0 = PANEL_LEFT + PAD;
        switch (page) {
            case MODS -> g.drawString(font, Component.translatable("gui.realisticcamera.detected",
                            detected("TACZ", Compat.isLoaded("tacz")), detected("Epic Fight", Compat.isLoaded("epicfight"))),
                    x0, CONTENT_Y + page.rows * page.pitch, 0xA0A0A0, false);
            case CAMERA -> g.drawString(font, Component.translatable("gui.realisticcamera.camera_hint"),
                    x0, CONTENT_Y + 5 * ROW, 0xA0A0A0, false);
            case HELD -> renderHeld(g, x0);
            default -> {
            }
        }
    }

    private void renderHeld(GuiGraphics g, int x0) {
        for (int r = 0; r < shownEntries.size(); r++) {
            String spec = HeldItemRules.specOf(shownEntries.get(r));
            int y = CONTENT_Y + r * page.pitch;
            int textW = INNER_W - 50 - 2 - 96 - 4; // left of the arms + remove buttons
            g.fill(x0, y, x0 + textW, y + 20, 0x60000000);
            ItemStack icon = icons.computeIfAbsent(spec, RCConfigScreen::iconFor);
            if (!icon.isEmpty()) {
                g.renderItem(icon, x0 + 2, y + 2);
            }
            String label = spec.startsWith("minecraft:") ? spec.substring("minecraft:".length()) : spec;
            g.drawString(font, font.plainSubstrByWidth(label, textW - 26), x0 + 24, y + 6, 0xFFFFFF, false);
        }
        if (shownEntries.isEmpty()) {
            g.drawString(font, Component.translatable("gui.realisticcamera.list_empty"), x0 + 4, CONTENT_Y + 6, 0x909090, false);
        }

        int total = RCConfig.VANILLA_HELD_ITEMS.get().size();
        int pages = Math.max(1, (total + LIST_ROWS - 1) / LIST_ROWS);
        g.drawCenteredString(font, Component.translatable("gui.realisticcamera.page", heldPage + 1, pages, total),
                PANEL_LEFT + PANEL_W / 2, CONTENT_Y + LIST_ROWS * page.pitch + 6, 0xFFFFFF);

        int hintY = CONTENT_Y + page.rows * page.pitch + 2;
        if (System.currentTimeMillis() < statusUntilMs) {
            g.drawWordWrap(font, status, x0, hintY, INNER_W, 0xFFFFFF);
        } else {
            g.drawWordWrap(font, Component.translatable("gui.realisticcamera.held_hint"), x0, hintY, INNER_W, 0xA0A0A0);
        }
    }

    private static ItemStack iconFor(String entry) {
        if (entry.startsWith("#") || entry.endsWith(":*")) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(entry);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        // The item registry is a "defaulted" one: an unknown id gives air, which makes an empty stack.
        Item item = BuiltInRegistries.ITEM.get(id);
        ItemStack icon = item == null ? ItemStack.EMPTY : new ItemStack(item);
        if (icon.isEmpty() && Compat.isTaczGun(id)) {
            Item gun = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("tacz", "modern_kinetic_gun"));
            ItemStack stack = gun == null ? ItemStack.EMPTY : new ItemStack(gun);
            return Compat.makeTaczGun(stack, id) ? stack : ItemStack.EMPTY;
        }
        return icon;
    }

    private static Component detected(String name, boolean loaded) {
        return Component.translatable(loaded ? "gui.realisticcamera.found" : "gui.realisticcamera.not_found", name);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    /** Called on every way of leaving the screen: write the file once, not on every slider tick. */
    @Override
    public void removed() {
        try {
            RCConfig.ENABLED.save();
        } catch (RuntimeException ignored) {
            // config not attached to a file yet: values still apply for this session
        }
    }

    // ------------------------------------------------------------------ slider

    private static final class RangeSlider extends AbstractSliderButton {
        private final String key;
        private final ModConfigSpec.DoubleValue config;
        private final double min;
        private final double max;
        private final double step;
        private final DoubleFunction<String> format;

        RangeSlider(int x, int y, int w, int h, String key, ModConfigSpec.DoubleValue config,
                    double min, double max, double step, DoubleFunction<String> format) {
            super(x, y, w, h, Component.empty(), Mth.clamp((config.get() - min) / (max - min), 0.0D, 1.0D));
            this.key = key;
            this.config = config;
            this.min = min;
            this.max = max;
            this.step = step;
            this.format = format;
            updateMessage();
        }

        private double current() {
            double v = min + value * (max - min);
            v = Math.round(v / step) * step;
            return Mth.clamp(Math.round(v * 1000.0D) / 1000.0D, min, max);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(key).append(": " + format.apply(current())));
        }

        @Override
        protected void applyValue() {
            config.set(current());
        }

        /** Mouse wheel over a slider nudges it by one step for exact values. */
        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (!isMouseOver(mouseX, mouseY) || scrollY == 0.0D) {
                return false;
            }
            double v = Mth.clamp(current() + Math.signum(scrollY) * step, min, max);
            value = (v - min) / (max - min);
            applyValue();
            updateMessage();
            return true;
        }
    }
}
