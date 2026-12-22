package dev.kryzven.aethervisuals.client.render;

import dev.kryzven.aethervisuals.Look;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

public final class Titles {
    /** Colour gradient with a soft travelling shimmer. Returns null if there is nothing to show. */
    public static Component of(Look look, float time) {
        if (!look.title) return null;
        String text = switch (look.titlePreset) {
            case CELESTIAL -> "Celestial";
            case SHADOW -> "Shadow";
            case DRAGON -> "Dragon";
            case MYSTIC -> "Mystic";
            case CUSTOM -> look.customTitle;
        };
        if (text.isEmpty()) return null;
        String icon = switch (look.titlePreset) {
            case CELESTIAL -> "✦";
            case SHADOW -> "☽";
            case DRAGON -> "♦";
            case MYSTIC -> "❖";
            case CUSTOM -> "★";
        };
        if (look.titleIcon) text = icon + " " + text + " " + icon;
        int[] points = text.codePoints().toArray();
        MutableComponent out = Component.empty();
        for (int i = 0; i < points.length; i++) {
            float f = points.length == 1 ? 0 : i / (float) (points.length - 1);
            int color = Mesh.mix(look.titleColor, look.titleColor2, f);
            if (look.titleGlow) color = Mesh.mix(color, 0xFFFFFF, 0.55f * (float) Math.pow(Math.max(0, Mth.sin(time * 0.12f - i * 0.5f)), 4));
            out.append(Component.literal(new String(points, i, 1)).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(color))));
        }
        return out;
    }
}
