package dev.kryzven.aethervisuals.client.gui;

import dev.kryzven.aethervisuals.client.Config;
import dev.kryzven.aethervisuals.client.render.Mesh;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The one dark-themed widget of the menu: a button, or a slider when it has a position. */
public class Row extends AbstractWidget {
    private final Runnable action;
    private final Supplier<Component> label;
    private final DoubleSupplier position;
    private final DoubleConsumer drag;
    private Supplier<Integer> swatch;
    private boolean selected;

    public Row(int x, int y, int width, Component label, Runnable action) {
        this(x, y, width, () -> label, action, null, null);
    }

    private Row(int x, int y, int width, Supplier<Component> label, Runnable action, DoubleSupplier position, DoubleConsumer drag) {
        super(x, y, width, 18, label.get());
        this.label = label;
        this.action = action;
        this.position = position;
        this.drag = drag;
    }

    public static Row button(int x, int y, int width, Supplier<Component> label, Runnable action) {
        return new Row(x, y, width, label, action, null, null);
    }

    /** position and drag work on 0..1. */
    public static Row slider(int x, int y, int width, Supplier<Component> label, DoubleSupplier position, DoubleConsumer drag) {
        return new Row(x, y, width, label, null, position, drag);
    }

    Row swatch(Supplier<Integer> rgb) {
        swatch = rgb;
        return this;
    }

    Row selected(boolean value) {
        selected = value;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int accent = Config.get().hud.accentColor;
        boolean hover = isHoveredOrFocused();
        Hud.panel(g, getX(), getY(), width, height, hover || selected ? 0xF02E2752 : 0xE01C1930, true);
        if (position != null) {
            int fill = (int) Math.round((width - 4) * Math.clamp(position.getAsDouble(), 0, 1));
            g.fill(getX() + 2, getY() + height - 3, getX() + 2 + fill, getY() + height - 1, Mesh.argb(accent, 1));
        }
        if (selected) g.fill(getX(), getY() + 2, getX() + 2, getY() + height - 2, Mesh.argb(accent, 1));
        if (swatch != null) g.fill(getX() + width - 16, getY() + 4, getX() + width - 6, getY() + height - 4, Mesh.argb(swatch.get(), 1));
        var font = Minecraft.getInstance().font;
        String text = label.get().getString();
        int room = width - (swatch != null ? 26 : 10);
        if (font.width(text) > room) text = font.plainSubstrByWidth(text, room - 6) + "…";
        g.drawString(font, text, getX() + 6, getY() + 5, hover ? 0xFFFFFFFF : 0xFFD6D0F5);
    }

    private void move(double mouseX) {
        drag.accept(Math.clamp((mouseX - getX() - 2) / (width - 4), 0, 1));
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubled) {
        if (position != null) move(event.x());
        else action.run();
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (position != null) move(event.x());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isFocused()) return false;
        if (position != null && (event.isLeft() || event.isRight())) {
            drag.accept(Math.clamp(position.getAsDouble() + (event.isLeft() ? -0.05 : 0.05), 0, 1));
            return true;
        }
        if (position == null && event.isSelection()) {
            action.run();
            return true;
        }
        return false;
    }

    @Override
    public Component getMessage() {
        return label == null ? super.getMessage() : label.get();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
