package dev.kryzven.aethervisuals.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.kryzven.aethervisuals.AetherVisuals;
import dev.kryzven.aethervisuals.Look;
import dev.kryzven.aethervisuals.Range;
import dev.kryzven.aethervisuals.Sanitizer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public enum SkyProfile { AETHER, SUNSET, ARCTIC, NEBULA, CUSTOM }
    public enum Preset { LOW, BALANCED, HIGH, ULTRA }
    public enum HudId { COORDS, FPS, PING, PLAYTIME, ARMOR, EFFECTS }

    public static class Sky {
        public boolean sunsets = true;
        public boolean colors = true;
        public boolean shootingStars = true;
        public boolean aurora = false;
        public boolean starfield = true;
        public SkyProfile profile = SkyProfile.AETHER;
        public int dayColor = 0x6FA8FF;
        public int nightColor = 0x14163A;
        public int duskColor = 0xFF6FA8;
        public int auroraColor = 0x45FFB0;
        @Range(min = 0, max = 1) public float strength = 0.6f;
    }

    public static class Effects {
        public boolean potionRing = true;
        public boolean speedTrail = true;
        public boolean fireResistance = true;
        public boolean nightVision = false;
    }

    public static class Anim {
        public boolean smooth = true;
        public boolean movementReaction = true;
        public boolean cameraBob = false;
        @Range(min = 0, max = 2) public float cameraBobStrength = 1;
        public boolean itemSway = false;
        public boolean reducedMotion = false;
    }

    public static class Perf {
        @Range(min = 0, max = 2) public float particles = 1;
        @Range(min = 8, max = 128) public float renderDistance = 48;
        @Range(min = 4, max = 64) public float titleDistance = 24;
        @Range(min = 1, max = 3) public int quality = 2;
        @Range(min = 0, max = 2000) public int stars = 500;
    }

    public static class HudElement {
        public boolean enabled;
        /** Position as a fraction of the free screen space, so it survives resolution and GUI scale changes. */
        @Range(min = 0, max = 1) public float x;
        @Range(min = 0, max = 1) public float y;
        @Range(min = 0.5f, max = 3) public float scale = 1;

        public HudElement() {}

        public HudElement(boolean enabled, float x, float y) {
            this.enabled = enabled;
            this.x = x;
            this.y = y;
        }

        public static HudElement initial(HudId id) {
            return switch (id) {
                case COORDS -> new HudElement(true, 0.005f, 0.01f);
                case FPS -> new HudElement(true, 0.005f, 0.09f);
                case PING -> new HudElement(true, 0.005f, 0.17f);
                case PLAYTIME -> new HudElement(true, 0.005f, 0.25f);
                case ARMOR -> new HudElement(true, 0.005f, 0.6f);
                case EFFECTS -> new HudElement(true, 0.995f, 0.3f);
            };
        }
    }

    public static class Hud {
        public boolean enabled = true;
        public boolean background = true;
        public boolean rounded = true;
        public boolean showOwnTitle = true;
        @Range(min = 0, max = 1) public float opacity = 0.55f;
        public int backgroundColor = 0x14121F;
        public int textColor = 0xE8E4FF;
        public int accentColor = 0x8B6CFF;
        public Map<HudId, HudElement> elements = new EnumMap<>(HudId.class);
    }

    public Look look = new Look();
    public Sky sky = new Sky();
    public Effects effects = new Effects();
    public Anim anim = new Anim();
    public Hud hud = new Hud();
    public Perf perf = new Perf();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("aethervisuals.json");
    }

    public static Config get() {
        if (instance == null) instance = load(file());
        return instance;
    }

    public static void reset() {
        instance = new Config().fix();
    }

    /** Replaces missing sections and out-of-range values, so a hand-edited file cannot crash the game. */
    public Config fix() {
        if (look == null) look = new Look();
        if (sky == null) sky = new Sky();
        if (effects == null) effects = new Effects();
        if (anim == null) anim = new Anim();
        if (hud == null) hud = new Hud();
        if (perf == null) perf = new Perf();
        Map<HudId, HudElement> elements = new EnumMap<>(HudId.class);
        for (HudId id : HudId.values()) {
            HudElement e = hud.elements == null ? null : hud.elements.get(id);
            elements.put(id, Sanitizer.clean(e == null ? HudElement.initial(id) : e));
        }
        hud.elements = elements;
        Sanitizer.clean(look);
        Sanitizer.clean(sky);
        Sanitizer.clean(anim);
        Sanitizer.clean(hud);
        Sanitizer.clean(perf);
        return this;
    }

    public static Config load(Path path) {
        if (Files.exists(path)) {
            try {
                Config c = GSON.fromJson(Files.readString(path), Config.class);
                if (c != null) return c.fix();
            } catch (IOException | RuntimeException e) {
                AetherVisuals.LOG.warn("Broken config, using defaults. A copy is kept as .broken", e);
                try {
                    Files.copy(path, path.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                    AetherVisuals.LOG.warn("Could not back up the broken config");
                }
            }
        }
        return new Config().fix();
    }

    public void save(Path path) {
        try {
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(this));
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            AetherVisuals.LOG.error("Could not save the config", e);
        }
    }

    public void apply(Preset p) {
        int i = p.ordinal();
        perf.particles = new float[] {0.25f, 0.75f, 1.25f, 2}[i];
        perf.renderDistance = new float[] {20, 40, 64, 128}[i];
        perf.quality = new int[] {1, 2, 3, 3}[i];
        perf.stars = new int[] {0, 400, 900, 1600}[i];
        sky.starfield = i > 0;
        sky.shootingStars = i > 0;
        sky.aurora = i > 1;
    }
}
