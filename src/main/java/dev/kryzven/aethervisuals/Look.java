package dev.kryzven.aethervisuals;

import com.google.gson.Gson;

/** Everything other players can see. This is the only data that is synchronised. */
public class Look {
    public enum WingStyle { ANGEL, DEMON, DRAGON, BUTTERFLY, CRYSTAL }
    public enum CapeStyle { STARS, ROYAL, SHADOW, CRYSTAL }
    public enum CapePattern { NONE, STRIPES, RUNES, DIAMONDS }
    public enum AuraStyle { FIRE, ICE, ELECTRIC, VOID, STARLIGHT }
    public enum HaloStyle { RING, DOUBLE, SUNBURST }
    public enum CrownStyle { ROYAL, TIARA, SHARDS }
    public enum HornStyle { DEMON, RAM, UNICORN }
    public enum BackStyle { ORBS, RUNES, BLADES }
    public enum TitlePreset { CELESTIAL, SHADOW, DRAGON, MYSTIC, CUSTOM }

    public boolean wings = true;
    public WingStyle wingStyle = WingStyle.ANGEL;
    public int wingColor = 0xFFFFFF;
    public int wingColor2 = 0xA98BFF;
    @Range(min = 0.5f, max = 1.8f) public float wingSize = 1;
    @Range(min = 0.2f, max = 3) public float wingSpeed = 1;
    public boolean wingGlow = false;

    public boolean cape = true;
    public CapeStyle capeStyle = CapeStyle.STARS;
    public CapePattern capePattern = CapePattern.NONE;
    public int capeColor = 0x3B3F9E;
    public int capePatternColor = 0xE8D27A;
    @Range(min = 0.5f, max = 1.3f) public float capeLength = 1;
    @Range(min = 0.6f, max = 1.3f) public float capeWidth = 1;
    @Range(min = 0, max = 2) public float capeMotion = 1;
    public boolean capeGlow = false;

    public boolean aura = false;
    public AuraStyle auraStyle = AuraStyle.STARLIGHT;
    public int auraColor = 0x8FA8FF;
    @Range(min = 0.2f, max = 2) public float auraIntensity = 1;
    @Range(min = 0.5f, max = 1.8f) public float auraSize = 1;
    @Range(min = 0.2f, max = 3) public float auraSpeed = 1;

    public boolean halo = false;
    public HaloStyle haloStyle = HaloStyle.RING;
    public int haloColor = 0xFFE27A;
    public boolean crown = false;
    public CrownStyle crownStyle = CrownStyle.ROYAL;
    public int crownColor = 0xFFC93C;
    public boolean horns = false;
    public HornStyle hornStyle = HornStyle.DEMON;
    public int hornColor = 0x8A1F2D;
    public boolean backDeco = false;
    public BackStyle backStyle = BackStyle.ORBS;
    public int backColor = 0x6FD6FF;
    public boolean cosmeticGlow = true;

    public boolean title = false;
    public TitlePreset titlePreset = TitlePreset.CELESTIAL;
    public String customTitle = "";
    public int titleColor = 0x8FD3FF;
    public int titleColor2 = 0xC48BFF;
    public boolean titleGlow = true;
    public boolean titleIcon = true;

    private static final Gson GSON = new Gson();

    public String toJson() {
        return GSON.toJson(this);
    }

    /** Returns null for anything that is not a valid look. */
    public static Look fromJson(String json) {
        try {
            Look l = GSON.fromJson(json, Look.class);
            return l == null ? null : Sanitizer.clean(l);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
