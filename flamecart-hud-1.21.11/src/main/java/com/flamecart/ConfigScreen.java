package com.flamecart;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

public class ConfigScreen extends Screen {
    private static final String[] CORNERS = {"Top left", "Top right", "Bottom left", "Bottom right"};
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Component.literal("Flame Cart Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        sliderRow(0, "Rail delay", Config.railDelay, 10, val -> Config.railDelay = val);
        sliderRow(1, "TNT cart delay", Config.cartDelay, 10, val -> Config.cartDelay = val);
        sliderRow(2, "Swap back delay", Config.backDelay, 10, val -> Config.backDelay = val);
        buttonRow(3, () -> "HUD: " + (Config.hud ? "ON" : "OFF"), () -> Config.hud = !Config.hud);
        buttonRow(4, () -> "HUD position: " + CORNERS[Math.floorMod(Config.corner, 4)], () -> Config.corner = (Config.corner + 1) % 4);
        buttonRow(6, () -> "Done", this::onClose);
    }

    private void sliderRow(int i, String name, int initial, int max, IntConsumer onChange) {
        addRenderableWidget(new AbstractSliderButton(width / 2 - 100, 40 + i * 24, 200, 20,
                Component.literal(name + ": " + initial + " ticks"), (double) initial / max) {
            @Override
            protected void updateMessage() {
                int val = (int) Math.round(this.value * max);
                setMessage(Component.literal(name + ": " + val + " ticks"));
            }

            @Override
            protected void applyValue() {
                int val = (int) Math.round(this.value * max);
                onChange.accept(val);
            }
        });
    }

    private void buttonRow(int i, Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 100, 40 + i * 24, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }
}
