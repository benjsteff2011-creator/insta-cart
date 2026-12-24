package com.flamecart;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.Supplier;

public class ConfigScreen extends Screen {
    private static final String[] CORNERS = {"Top left", "Top right", "Bottom left", "Bottom right"};
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Component.literal("Flame Cart settings (click to cycle)"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        row(0, () -> "Rail delay: " + Config.railDelay + " ticks", () -> Config.railDelay = (Config.railDelay + 1) % 11);
        row(1, () -> "TNT cart delay: " + Config.cartDelay + " ticks", () -> Config.cartDelay = (Config.cartDelay + 1) % 11);
        row(2, () -> "Swap back delay: " + Config.backDelay + " ticks", () -> Config.backDelay = (Config.backDelay + 1) % 11);
        row(3, () -> "HUD: " + (Config.hud ? "ON" : "OFF"), () -> Config.hud = !Config.hud);
        row(4, () -> "HUD position: " + CORNERS[Math.floorMod(Config.corner, 4)], () -> Config.corner = (Config.corner + 1) % 4);
        row(6, () -> "Done", this::onClose);
    }

    private void row(int i, Supplier<String> label, Runnable action) {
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
