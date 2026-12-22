package dev.kryzven.aethervisuals.client.gui;

import dev.kryzven.aethervisuals.client.Config;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag to move, scroll to scale, right click to toggle, R to reset the element under the mouse. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private final Map<Config.HudId, Hud.Box> boxes = new EnumMap<>(Config.HudId.class);
    private Config.HudId dragging;
    private double grabX, grabY, mouseX, mouseY;

    public HudEditorScreen(Screen parent) {
        super(Component.translatable("aethervisuals.hud_editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(new Row(width / 2 - 102, height - 26, 100, Component.translatable("aethervisuals.reset_hud"), () -> {
            for (Config.HudId id : Config.HudId.values()) Config.get().hud.elements.put(id, Config.HudElement.initial(id));
        }));
        addRenderableWidget(new Row(width / 2 + 2, height - 26, 100, Component.translatable("gui.done"), this::onClose));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        mouseX = mx;
        mouseY = my;
        g.fill(0, 0, width, height, 0x70080612);
        g.drawCenteredString(font, Component.translatable("aethervisuals.hud_help"), width / 2, height - 42, 0xFFB9B0E8);
        for (Config.HudId id : Config.HudId.values()) {
            Hud.Box box = Hud.draw(g, id, true);
            if (box == null) continue;
            boxes.put(id, box);
            boolean enabled = Config.get().hud.elements.get(id).enabled;
            if (!enabled) g.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), 0xB0300010);
            if (box.contains(mx, my) || dragging == id) g.renderOutline(box.x() - 1, box.y() - 1, box.width() + 2, box.height() + 2, 0xFF9B7CFF);
        }
        super.render(g, mx, my, partialTick);
    }

    private Config.HudId at(double x, double y) {
        for (var e : boxes.entrySet()) {
            if (e.getValue().contains(x, y)) return e.getKey();
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        Config.HudId id = at(event.x(), event.y());
        if (id == null) return false;
        if (event.button() == 1) {
            Config.HudElement e = Config.get().hud.elements.get(id);
            e.enabled = !e.enabled;
        } else {
            dragging = id;
            grabX = event.x() - boxes.get(id).x();
            grabY = event.y() - boxes.get(id).y();
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        Config.HudElement e = Config.get().hud.elements.get(dragging);
        Hud.Box box = boxes.get(dragging);
        e.x = (float) Math.clamp((event.x() - grabX) / Math.max(1, width - box.width()), 0, 1);
        e.y = (float) Math.clamp((event.y() - grabY) / Math.max(1, height - box.height()), 0, 1);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Config.HudId id = at(x, y);
        if (id == null) return false;
        Config.HudElement e = Config.get().hud.elements.get(id);
        e.scale = (float) Math.clamp(e.scale + Math.signum(scrollY) * 0.1f, 0.5f, 3);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        Config.HudId id = at(mouseX, mouseY);
        if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_R && id != null) {
            Config.get().hud.elements.put(id, Config.HudElement.initial(id));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Config.get().save(Config.file());
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
