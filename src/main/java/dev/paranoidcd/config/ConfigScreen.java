package dev.paranoidcd.config;

import dev.paranoidcd.tracker.WeaponDetector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private EditBox nameFilterBox;
    private EditBox chatRegexBox;
    private Button clearLearnedBtn;

    public ConfigScreen(Screen parent) {
        super(Component.literal("ParanoidCD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config cfg = Config.INSTANCE;
        int colW = 150;
        int gap = 10;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;
        int y = 28;
        int step = 24;

        addRenderableWidget(CycleButton.onOffBuilder(cfg.enabled)
                .create(leftX, y, colW, 20, Component.literal("Mod"), (btn, val) -> cfg.enabled = val));
        addRenderableWidget(CycleButton.onOffBuilder(cfg.showReadyOverlay)
                .create(rightX, y, colW, 20, Component.literal("Green Ready"), (btn, val) -> cfg.showReadyOverlay = val));
        y += step;

        addRenderableWidget(new OpacitySlider(leftX, y, colW, 20, "Red Alpha", cfg.cooldownOpacity, v -> cfg.cooldownOpacity = v));
        addRenderableWidget(new OpacitySlider(rightX, y, colW, 20, "Green Alpha", cfg.readyOpacity, v -> cfg.readyOpacity = v));
        y += step;

        addRenderableWidget(CycleButton.onOffBuilder(cfg.renderInHands)
                .create(leftX, y, colW, 20, Component.literal("Hands"), (btn, val) -> cfg.renderInHands = val));
        addRenderableWidget(CycleButton.onOffBuilder(cfg.renderInGui)
                .create(rightX, y, colW, 20, Component.literal("GUI / Hotbar"), (btn, val) -> cfg.renderInGui = val));
        y += step;

        addRenderableWidget(CycleButton.onOffBuilder(cfg.renderInWorld)
                .create(leftX, y, colW, 20, Component.literal("Ground / Frames"), (btn, val) -> cfg.renderInWorld = val));
        addRenderableWidget(CycleButton.<Config.DetectionMode>builder(m -> Component.literal(m.label), cfg.detectionMode)
                .withValues(Config.DetectionMode.values())
                .create(rightX, y, colW, 20, Component.literal("Mode"), (btn, val) -> cfg.detectionMode = val));
        y += step;

        addRenderableWidget(CycleButton.onOffBuilder(cfg.detectVanillaCooldown)
                .create(leftX, y, colW, 20, Component.literal("Vanilla CD"), (btn, val) -> cfg.detectVanillaCooldown = val));
        addRenderableWidget(CycleButton.onOffBuilder(cfg.detectChatCooldown)
                .create(rightX, y, colW, 20, Component.literal("Chat CD"), (btn, val) -> cfg.detectChatCooldown = val));
        y += step + 10;

        int fullW = colW * 2 + gap;
        nameFilterBox = new EditBox(this.font, leftX, y, fullW, 20, Component.literal("Name Filter"));
        nameFilterBox.setMaxLength(256);
        nameFilterBox.setValue(cfg.nameFilter);
        nameFilterBox.setHint(Component.literal("Name / lore filter (comma-separated, optional)"));
        nameFilterBox.setResponder(v -> cfg.nameFilter = v);
        addRenderableWidget(nameFilterBox);
        y += step + 10;

        chatRegexBox = new EditBox(this.font, leftX, y, fullW, 20, Component.literal("Chat Regex"));
        chatRegexBox.setMaxLength(256);
        chatRegexBox.setValue(cfg.chatRegex);
        chatRegexBox.setHint(Component.literal("Custom chat regex with 1st group = seconds (optional)"));
        chatRegexBox.setResponder(v -> cfg.chatRegex = v);
        addRenderableWidget(chatRegexBox);
        y += step + 4;

        ItemStack held = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getMainHandItem() : ItemStack.EMPTY;
        boolean hasHeld = !held.isEmpty();
        boolean heldTracked = hasHeld && WeaponDetector.isTrackedWeapon(held);
        Button toggleHeldBtn = addRenderableWidget(Button.builder(
                        Component.literal(!hasHeld ? "Held Item: None" : (heldTracked ? "Held: Tracked (Ignore)" : "Held: Ignored (Add)")),
                        btn -> {
                            ItemStack cur = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getMainHandItem() : ItemStack.EMPTY;
                            if (cur.isEmpty()) return;
                            boolean now = Config.toggleHeldWeapon(WeaponDetector.getWeaponKey(cur), WeaponDetector.isTrackedWeapon(cur));
                            btn.setMessage(Component.literal(now ? "Held: Tracked (Ignore)" : "Held: Ignored (Add)"));
                            if (clearLearnedBtn != null) {
                                clearLearnedBtn.setMessage(Component.literal("Reset Lists (" + (cfg.learnedWeapons.size() + cfg.ignoredWeapons.size()) + ")"));
                            }
                        })
                .bounds(leftX, y, fullW, 20)
                .build());
        toggleHeldBtn.active = hasHeld;

        clearLearnedBtn = addRenderableWidget(Button.builder(
                        Component.literal("Reset Lists (" + (cfg.learnedWeapons.size() + cfg.ignoredWeapons.size()) + ")"),
                        btn -> {
                            cfg.learnedWeapons.clear();
                            cfg.ignoredWeapons.clear();
                            Config.save();
                            btn.setMessage(Component.literal("Reset Lists (0)"));
                        })
                .bounds(leftX, this.height - 28, colW, 20)
                .build());

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> onClose())
                .bounds(rightX, this.height - 28, colW, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

        if (nameFilterBox != null) {
            graphics.drawString(this.font, "Name / Lore Filter:", nameFilterBox.getX(), nameFilterBox.getY() - 10, 0xFFA0A0A0);
        }
        if (chatRegexBox != null) {
            graphics.drawString(this.font, "Chat Regex:", chatRegexBox.getX(), chatRegexBox.getY() - 10, 0xFFA0A0A0);
        }
    }

    @Override
    public void onClose() {
        Config.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private static final class OpacitySlider extends AbstractSliderButton {
        private final String label;
        private final FloatConsumer consumer;

        OpacitySlider(int x, int y, int width, int height, String label, float initial, FloatConsumer consumer) {
            super(x, y, width, height, Component.empty(), initial);
            this.label = label;
            this.consumer = consumer;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int pct = (int) Math.round(this.value * 100.0);
            setMessage(Component.literal(label + ": " + pct + "%"));
        }

        @Override
        protected void applyValue() {
            consumer.accept((float) this.value);
        }
    }

    @FunctionalInterface
    private interface FloatConsumer {
        void accept(float value);
    }
}
