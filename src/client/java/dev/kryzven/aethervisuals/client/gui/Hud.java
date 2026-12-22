package dev.kryzven.aethervisuals.client.gui;

import dev.kryzven.aethervisuals.client.AetherClient;
import dev.kryzven.aethervisuals.client.Config;
import dev.kryzven.aethervisuals.client.render.Mesh;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class Hud {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Screen rectangle of an element, shared with the editor. */
    public record Box(int x, int y, int width, int height) {
        boolean contains(double px, double py) {
            return px >= x && py >= y && px < x + width && py < y + height;
        }
    }

    private record Row(ItemStack icon, String text, int color, float bar) {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.get();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditorScreen) return;
        if (c.effects.nightVision && mc.player.hasEffect(MobEffects.NIGHT_VISION)) nightVision(g);
        if (!c.hud.enabled || mc.getDebugOverlay().showDebugScreen()) return;
        for (Config.HudId id : Config.HudId.values()) {
            if (c.hud.elements.get(id).enabled) draw(g, id, false);
        }
    }

    private static void nightVision(GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight();
        g.fillGradient(0, 0, w, h / 8, 0x2838FFC8, 0x0038FFC8);
        g.fillGradient(0, h - h / 8, w, h, 0x0038FFC8, 0x2838FFC8);
    }

    /** Draws one element and returns where it ended up, or null if it has nothing to show. */
    public static Box draw(GuiGraphics g, Config.HudId id, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.get();
        List<Row> rows = rows(mc, id, preview);
        if (rows.isEmpty()) return null;
        int rowHeight = id == Config.HudId.ARMOR ? 18 : id == Config.HudId.EFFECTS ? 14 : 10;
        int width = 0;
        for (Row r : rows) width = Math.max(width, mc.font.width(r.text) + (r.icon.isEmpty() ? 0 : 20));
        width += 8;
        int height = rows.size() * rowHeight + 6;

        Config.HudElement e = c.hud.elements.get(id);
        int scaledW = Math.round(width * e.scale), scaledH = Math.round(height * e.scale);
        int x = Math.round(e.x * Math.max(0, g.guiWidth() - scaledW));
        int y = Math.round(e.y * Math.max(0, g.guiHeight() - scaledH));

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(e.scale, e.scale);
        if (c.hud.background) panel(g, 0, 0, width, height, Mesh.argb(c.hud.backgroundColor, c.hud.opacity), c.hud.rounded);
        int ry = 3;
        for (Row r : rows) {
            int tx = 4;
            if (!r.icon.isEmpty()) {
                g.renderItem(r.icon, 4, ry);
                tx = 24;
            }
            g.drawString(mc.font, r.text, tx, ry + (rowHeight == 18 ? 4 : 1), Mesh.argb(r.color, 1), true);
            if (r.bar >= 0) {
                int full = width - tx - 4;
                g.fill(tx, ry + rowHeight - 3, tx + full, ry + rowHeight - 2, 0x40FFFFFF);
                g.fill(tx, ry + rowHeight - 3, tx + Math.round(full * r.bar), ry + rowHeight - 2, Mesh.argb(r.color, 1));
            }
            ry += rowHeight;
        }
        g.pose().popMatrix();
        return new Box(x, y, scaledW, scaledH);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int color, boolean rounded) {
        if (!rounded) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static List<Row> rows(Minecraft mc, Config.HudId id, boolean preview) {
        Config.Hud hud = Config.get().hud;
        List<Row> rows = new ArrayList<>();
        var p = mc.player;
        switch (id) {
            case COORDS -> rows.add(text(p == null ? "XYZ 0 64 0" : "XYZ %d %d %d  %s".formatted(p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                p.getDirection().getName()), hud.textColor));
            case FPS -> rows.add(text(mc.getFps() + " FPS", hud.textColor));
            case PING -> {
                PlayerInfo info = p == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
                rows.add(text((info == null ? 0 : info.getLatency()) + " ms", hud.textColor));
            }
            case PLAYTIME -> {
                long s = (System.currentTimeMillis() - AetherClient.joinedAt) / 1000;
                rows.add(text("%d:%02d:%02d".formatted(s / 3600, s / 60 % 60, s % 60), hud.textColor));
            }
            case ARMOR -> {
                if (p != null) {
                    for (EquipmentSlot slot : ARMOR) {
                        ItemStack stack = p.getItemBySlot(slot);
                        if (stack.isEmpty()) continue;
                        float left = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
                        rows.add(new Row(stack, Math.round(left * 100) + "%", Mesh.mix(0xFF5555, 0x6CFF8B, left), left));
                    }
                }
                if (rows.isEmpty() && preview) rows.add(text("Armor", hud.textColor));
            }
            case EFFECTS -> {
                if (p != null) {
                    for (MobEffectInstance e : p.getActiveEffects()) {
                        String time = e.isInfiniteDuration() ? "∞" : "%d:%02d".formatted(e.getDuration() / 1200, e.getDuration() / 20 % 60);
                        String level = e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "";
                        // bar pulses while the effect is about to run out
                        boolean ending = !e.isInfiniteDuration() && e.getDuration() < 200;
                        float bar = e.isInfiniteDuration() ? 1 : Math.min(1, e.getDuration() / 3600f);
                        if (ending && !Config.get().anim.reducedMotion) bar *= 0.6f + 0.4f * (float) Math.abs(Math.sin(System.currentTimeMillis() / 150.0));
                        rows.add(new Row(ItemStack.EMPTY, e.getEffect().value().getDisplayName().getString() + level + "  " + time,
                            e.getEffect().value().getColor(), bar));
                    }
                }
                if (rows.isEmpty() && preview) rows.add(text("Speed 1:30", hud.accentColor));
            }
        }
        return rows;
    }

    private static Row text(String s, int color) {
        return new Row(ItemStack.EMPTY, s, color, -1);
    }
}
