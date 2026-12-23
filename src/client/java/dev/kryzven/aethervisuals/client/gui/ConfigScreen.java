package dev.kryzven.aethervisuals.client.gui;

import dev.kryzven.aethervisuals.Range;
import dev.kryzven.aethervisuals.Sanitizer;
import dev.kryzven.aethervisuals.client.AetherClient;
import dev.kryzven.aethervisuals.client.Config;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class ConfigScreen extends Screen {
    public enum Category { WINGS, CAPES, AURAS, COSMETICS, TITLES, SKY, EFFECTS, ANIMATIONS, HUD, PERFORMANCE }

    private static Category category = Category.WINGS;
    private static int scroll;
    private float previewYaw = 155;
    private boolean turning;
    private int left, top, listWidth, previewLeft, panelRight, panelBottom, hidden;

    public ConfigScreen() {
        super(Component.literal("AetherVisuals"));
    }

    public ConfigScreen(Category start) {
        this();
        category = start;
        scroll = 0;
    }

    private static List<String> fields(Category c) {
        return switch (c) {
            case WINGS -> List.of("look.wings", "look.wingStyle", "look.wingColor", "look.wingColor2", "look.wingSize", "look.wingSpeed", "look.wingGlow");
            case CAPES -> List.of("look.cape", "look.capeStyle", "look.capeColor", "look.capePattern", "look.capePatternColor", "look.capeLength",
                "look.capeWidth", "look.capeMotion", "look.capeGlow");
            case AURAS -> List.of("look.aura", "look.auraStyle", "look.auraColor", "look.auraIntensity", "look.auraSize", "look.auraSpeed");
            case COSMETICS -> List.of("look.halo", "look.haloStyle", "look.haloColor", "look.crown", "look.crownStyle", "look.crownColor",
                "look.horns", "look.hornStyle", "look.hornColor", "look.backDeco", "look.backStyle", "look.backColor", "look.cosmeticGlow");
            case TITLES -> List.of("look.title", "look.titlePreset", "look.customTitle", "look.titleColor", "look.titleColor2", "look.titleGlow",
                "look.titleIcon", "hud.showOwnTitle", "perf.titleDistance");
            case SKY -> List.of("sky.sunsets", "sky.colors", "sky.strength", "sky.profile", "sky.dayColor", "sky.nightColor", "sky.duskColor",
                "sky.starfield", "sky.shootingStars", "sky.aurora", "sky.auroraColor");
            case EFFECTS -> List.of("effects.potionRing", "effects.speedTrail", "effects.fireResistance", "effects.nightVision");
            case ANIMATIONS -> List.of("anim.smooth", "anim.movementReaction", "anim.cameraBob", "anim.cameraBobStrength", "anim.itemSway",
                "anim.reducedMotion");
            case HUD -> List.of("hud.enabled", "hud.background", "hud.rounded", "hud.opacity", "hud.backgroundColor", "hud.textColor", "hud.accentColor");
            case PERFORMANCE -> List.of("perf.particles", "perf.renderDistance", "perf.quality", "perf.stars");
        };
    }

    private static Object section(String name) {
        Config c = Config.get();
        return switch (name) {
            case "look" -> c.look;
            case "sky" -> c.sky;
            case "effects" -> c.effects;
            case "anim" -> c.anim;
            case "hud" -> c.hud;
            default -> c.perf;
        };
    }

    private static Component tr(String key) {
        return Component.translatable("aethervisuals." + key);
    }

    private static Component labelled(String name, Object value) {
        return tr("opt." + name).copy().append(": ").append(value instanceof Component c ? c : Component.literal(String.valueOf(value)));
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(width - 8, 480), panelHeight = Math.min(height - 8, 290);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        panelRight = left + panelWidth;
        panelBottom = top + panelHeight;
        int sidebar = 84;
        int preview = panelWidth >= 360 ? Math.min(150, panelWidth - sidebar - 180) : 0;
        listWidth = panelWidth - sidebar - preview - 16;
        previewLeft = preview > 0 ? panelRight - preview - 4 : 0;

        Category[] categories = Category.values();
        int step = Math.min(20, (panelHeight - 24) / categories.length);
        for (int i = 0; i < categories.length; i++) {
            Category c = categories[i];
            Row row = new Row(left + 4, top + 20 + i * step, sidebar - 8, tr("cat." + c.name().toLowerCase(Locale.ROOT)), () -> {
                category = c;
                scroll = 0;
                rebuildWidgets();
            }).selected(c == category);
            row.setHeight(step - 2);
            addRenderableWidget(row);
        }

        List<Function<Integer, net.minecraft.client.gui.components.AbstractWidget>> rows = new ArrayList<>();
        int x = left + sidebar + 4;
        if (category == Category.PERFORMANCE) {
            for (Config.Preset p : Config.Preset.values()) {
                rows.add(y -> new Row(x, y, listWidth, labelled("preset", tr("val." + p.name())), () -> {
                    Config.get().apply(p);
                    rebuildWidgets();
                }));
            }
        }
        if (category == Category.HUD) {
            rows.add(y -> new Row(x, y, listWidth, tr("hud_editor"), () -> minecraft.setScreen(new HudEditorScreen(this))));
            for (Config.HudId id : Config.HudId.values()) {
                Config.HudElement e = Config.get().hud.elements.get(id);
                rows.add(y -> Row.button(x, y, listWidth,
                    () -> labelled(id.name().toLowerCase(Locale.ROOT), tr(e.enabled ? "on" : "off")), () -> e.enabled = !e.enabled));
            }
        }
        for (String path : fields(category)) rows.add(y -> widget(path, x, y));

        int visible = Math.max(1, (panelHeight - 46) / 20);
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - visible));
        hidden = rows.size() - visible - scroll;
        for (int i = 0; i < visible && i + scroll < rows.size(); i++) addRenderableWidget(rows.get(i + scroll).apply(top + 20 + i * 20));

        int bw = (listWidth - 4) / 2;
        addRenderableWidget(new Row(x, panelBottom - 22, bw, tr("reset_all"), () -> {
            // a second screen guards against losing everything with one stray click
            minecraft.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(yes -> {
                if (yes) Config.reset();
                minecraft.setScreen(this);
            }, tr("reset_all"), tr("reset_confirm")));
        }));
        addRenderableWidget(new Row(x + bw + 4, panelBottom - 22, bw, Component.translatable("gui.done"), this::onClose));
    }

    private net.minecraft.client.gui.components.AbstractWidget widget(String path, int x, int y) {
        String[] parts = path.split("\\.");
        Object target = section(parts[0]);
        String name = parts[1];
        try {
            Field f = target.getClass().getField(name);
            Range range = f.getAnnotation(Range.class);
            Class<?> type = f.getType();
            if (type == boolean.class) {
                return Row.button(x, y, listWidth, () -> labelled(name, tr((boolean) read(f, target) ? "on" : "off")),
                    () -> write(f, target, !(boolean) read(f, target)));
            }
            if (type.isEnum()) {
                Object[] values = type.getEnumConstants();
                return Row.button(x, y, listWidth, () -> labelled(name, tr("val." + ((Enum<?>) read(f, target)).name())),
                    () -> write(f, target, values[(((Enum<?>) read(f, target)).ordinal() + 1) % values.length]));
            }
            if (type == String.class) {
                EditBox box = new EditBox(font, x, y, listWidth, 18, tr("opt." + name));
                box.setMaxLength(Sanitizer.MAX_TEXT);
                box.setHint(tr("opt." + name));
                box.setValue((String) read(f, target));
                box.setResponder(s -> write(f, target, Sanitizer.text(s)));
                return box;
            }
            if (range == null) {
                return Row.button(x, y, listWidth, () -> tr("opt." + name), () -> minecraft.setScreen(new ColorScreen(this, tr("opt." + name),
                    () -> (int) read(f, target), v -> write(f, target, v)))).swatch(() -> (Integer) read(f, target));
            }
            float span = range.max() - range.min();
            boolean whole = type == int.class || range.max() >= 16;
            return Row.slider(x, y, listWidth,
                () -> {
                    float v = ((Number) read(f, target)).floatValue();
                    return labelled(name, whole ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.2f", v));
                },
                () -> (((Number) read(f, target)).floatValue() - range.min()) / span,
                t -> {
                    float v = range.min() + (float) t * span;
                    write(f, target, type == int.class ? (Object) Math.round(v) : (Object) (whole ? (float) Math.round(v) : v));
                });
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(path, e);
        }
    }

    private static Object read(Field f, Object target) {
        try {
            return f.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void write(Field f, Object target, Object value) {
        try {
            f.set(target, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x60050410);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Hud.panel(g, left, top, panelRight - left, panelBottom - top, 0xF00E0C18, true);
        g.fillGradient(left + 2, top + 16, panelRight - 2, top + 18, 0xFF8B6CFF, 0xFF4F8CFF);
        g.drawString(font, "✦ AetherVisuals", left + 8, top + 5, 0xFFB9A6FF);
        super.render(g, mouseX, mouseY, partialTick);
        int arrowX = left + 84 + 4 + listWidth + 2;
        if (scroll > 0) g.drawString(font, "▲", arrowX, top + 24, 0xFFB9A6FF);
        if (hidden > 0) g.drawString(font, "▼", arrowX, panelBottom - 36, 0xFFB9A6FF);
        if (previewLeft > 0) preview(g, partialTick);
    }

    private void preview(GuiGraphics g, float partialTick) {
        int x1 = previewLeft, y1 = top + 22, x2 = panelRight - 4, y2 = panelBottom - 6;
        Hud.panel(g, x1, y1, x2 - x1, y2 - y1, 0xB0191630, true);
        g.drawCenteredString(font, tr("preview"), (x1 + x2) / 2, y1 + 4, 0xFF9A92C8);
        if (minecraft.player == null) {
            g.drawCenteredString(font, tr("preview_world"), (x1 + x2) / 2, (y1 + y2) / 2, 0xFF9A92C8);
            return;
        }
        @SuppressWarnings("unchecked")
        EntityRenderer<? super LivingEntity, ?> renderer =
            (EntityRenderer<? super LivingEntity, ?>) minecraft.getEntityRenderDispatcher().getRenderer(minecraft.player);
        EntityRenderState state = renderer.createRenderState(minecraft.player, partialTick);
        state.lightCoords = LightTexture.FULL_BRIGHT;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        if (state instanceof AvatarRenderState avatar) {
            avatar.bodyRot = 180 + previewYaw;
            avatar.yRot = 0;
            avatar.xRot = 0;
        }
        float scale = Math.min((y2 - y1) / 3.4f, (x2 - x1) / 2.4f);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        g.submitEntityRenderState(state, scale, new Vector3f(0, state.boundingBoxHeight / 2 + 0.1f, 0), rotation, null, x1, y1 + 12, x2, y2);
        Component title = dev.kryzven.aethervisuals.client.render.Titles.of(Config.get().look,
            (System.currentTimeMillis() % 100000) / 50f);
        if (title != null) g.drawCenteredString(font, title, (x1 + x2) / 2, y2 - 12, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        turning = previewLeft > 0 && event.x() >= previewLeft;
        return turning;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!turning) return super.mouseDragged(event, dx, dy);
        previewYaw += (float) dx * 2;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        turning = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        rebuildWidgets();
        return true;
    }

    @Override
    public void removed() {
        Config.get().fix().save(Config.file());
        AetherClient.sendLook();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Every option must resolve to a field; used by the automated test. */
    public static int checkFields() {
        int n = 0;
        for (Category c : Category.values()) {
            for (String path : fields(c)) {
                String[] parts = path.split("\\.");
                try {
                    section(parts[0]).getClass().getField(parts[1]);
                } catch (NoSuchFieldException e) {
                    throw new IllegalStateException(path, e);
                }
                n++;
            }
        }
        return n;
    }
}
