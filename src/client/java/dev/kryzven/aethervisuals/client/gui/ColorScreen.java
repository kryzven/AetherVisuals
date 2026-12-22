package dev.kryzven.aethervisuals.client.gui;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ColorScreen extends Screen {
    private static final int[] PALETTE = {0xFFFFFF, 0x1B1B22, 0x8B6CFF, 0x4F8CFF, 0x45E0FF, 0x45FFB0, 0xFFE27A, 0xFF8C32, 0xFF4F6D, 0xFF6FD8};

    private final Screen parent;
    private final IntSupplier get;
    private final IntConsumer set;
    private EditBox hex;

    public ColorScreen(Screen parent, Component title, IntSupplier get, IntConsumer set) {
        super(title);
        this.parent = parent;
        this.get = get;
        this.set = set;
    }

    @Override
    protected void init() {
        int x = width / 2 - 80, y = Math.max(20, height / 2 - 80);
        hex = new EditBox(font, x + 40, y + 16, 120, 18, Component.literal("Hex"));
        hex.setMaxLength(6);
        hex.setValue("%06X".formatted(get.getAsInt()));
        hex.setResponder(s -> {
            if (s.matches("[0-9a-fA-F]{6}")) set.accept(Integer.parseInt(s, 16));
        });
        addRenderableWidget(hex);
        String[] names = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            int shift = 16 - i * 8;
            String name = names[i];
            addRenderableWidget(Row.slider(x, y + 40 + i * 21, 160,
                () -> Component.literal(name + ": " + (get.getAsInt() >> shift & 255)),
                () -> (get.getAsInt() >> shift & 255) / 255.0,
                v -> {
                    set.accept(get.getAsInt() & ~(255 << shift) | (int) Math.round(v * 255) << shift);
                    hex.setValue("%06X".formatted(get.getAsInt()));
                }));
        }
        for (int i = 0; i < PALETTE.length; i++) {
            int color = PALETTE[i];
            addRenderableWidget(new Row(x + i % 5 * 32, y + 106 + i / 5 * 20, 30, Component.empty(), () -> {
                set.accept(color);
                hex.setValue("%06X".formatted(color));
            }).swatch(() -> color));
        }
        addRenderableWidget(new Row(x, y + 150, 160, Component.translatable("gui.done"), this::onClose));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = width / 2 - 80, y = Math.max(20, height / 2 - 80);
        Hud.panel(g, x - 8, y - 16, 176, 190, 0xF2100E1C, true);
        g.drawString(font, title, x, y - 8, 0xFFB9A6FF);
        g.fill(x, y + 16, x + 34, y + 34, 0xFF000000 | get.getAsInt());
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
