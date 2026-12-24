package one.ruri.superflight.client.ui;

import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.config.client.HudSettings;

/** Theme palettes and active style flags for panel drawing. */
public final class PanelPalette {
    public static int INK = -16049623;
    public static int INK2 = -12822933;
    public static int MUTED = -9336934;
    public static int FAINT = -6311231;
    public static int BLUE = -13996120;
    public static int BLUE_STRONG = -14721904;
    public static int BLUE_BRIGHT = -11625512;
    public static int PALE = -1182213;
    public static int PALE2 = -656642;
    public static int LINE = 520821289;
    public static int LINE_BLUE = 1110077352;
    public static int PAPER = -1;
    public static int PAPER_BOTTOM = -525314;
    public static int CARD = -525314;
    public static int BAR_TRACK = -1839627;
    public static int HEAT = -2531536;
    public static int HEAT_SOFT = -1002646;
    public static int HEAT_TRACK = -924198;
    public static int OK = -13730462;
    public static int WARN = -4954069;
    public static int BAD = -4950161;
    public static int RED = -6079942;
    public static int SURFACE = -1;
    public static int TRACK_SOFT = -2234127;
    private static final int V_INK = -1513240;
    private static final int V_INK2 = -657931;
    private static final int V_MUTED = -5197648;
    private static final int V_FAINT = -7434610;
    private static final int V_BLUE = -9454006;
    private static final int V_BLUE_STRONG = -11757004;
    private static final int V_BLUE_BRIGHT = -7348118;
    private static final int V_PALE = -12698050;
    private static final int V_PALE2 = -14013910;
    private static final int V_LINE = 1090519039;
    private static final int V_LINE_BLUE = -2130706433;
    private static final int V_PAPER = -535818224;
    private static final int V_PAPER_BOTTOM = -535818224;
    private static final int V_CARD = -2147483648;
    private static final int V_BAR_TRACK = -12961222;
    private static final int V_HEAT = -34235;
    private static final int V_HEAT_SOFT = -19846;
    private static final int V_HEAT_TRACK = -11908534;
    private static final int V_OK = -9449617;
    private static final int V_WARN = -16310;
    private static final int V_BAD = -38037;
    private static final int V_RED = -43691;
    private static final int V_SURFACE = -7631989;
    private static final int V_TRACK_SOFT = -11908534;
    static boolean vanilla;
    static boolean dark;
    static PanelTone tone = PanelTone.MACH;

    private PanelPalette() {}

    public static boolean vanilla() {
        return vanilla;
    }

    static PanelTone tone() {
        return tone;
    }

    static void applyStyle(HudSettings.UiStyle style) {
        vanilla = style == HudSettings.UiStyle.VANILLA;
        dark = style == HudSettings.UiStyle.MACH_DARK;
        tone = PanelTone.of(style);
        switch (style) {
            case MACH -> machPalette();
            case MACH_DARK -> darkPalette();
            case VANILLA -> vanillaPalette();
        }
    }

    private static void vanillaPalette() {
        int text = UiSkin.textRgb() & 16777215;
        int accent = UiSkin.mainRgb() & 16777215;
        INK = 0xFF000000 | text;
        INK2 = 0xFF000000 | liftRgb(text, 0.1F);
        MUTED = 0xFF000000 | scaleRgb(text, 0.62F);
        FAINT = 0xFF000000 | scaleRgb(text, 0.45F);
        BLUE = 0xFF000000 | accent;
        BLUE_STRONG = 0xFF000000 | scaleRgb(accent, 0.78F);
        BLUE_BRIGHT = 0xFF000000 | liftRgb(accent, 0.22F);
        PALE = -12698050;
        PALE2 = -14013910;
        LINE = 1090519039;
        LINE_BLUE = -2130706433;
        PAPER = -535818224;
        PAPER_BOTTOM = -535818224;
        CARD = -2147483648;
        BAR_TRACK = -12961222;
        HEAT = -34235;
        HEAT_SOFT = -19846;
        HEAT_TRACK = -11908534;
        OK = -9449617;
        WARN = -16310;
        BAD = -38037;
        RED = -43691;
        SURFACE = -7631989;
        TRACK_SOFT = -11908534;
    }

    private static void machPalette() {
        INK = -16049623;
        INK2 = -12822933;
        MUTED = -9336934;
        FAINT = -6311231;
        BLUE = -13996120;
        BLUE_STRONG = -14721904;
        BLUE_BRIGHT = -11625512;
        PALE = -1182213;
        PALE2 = -656642;
        LINE = 520821289;
        LINE_BLUE = 1110077352;
        PAPER = -1;
        PAPER_BOTTOM = -525314;
        CARD = -525314;
        BAR_TRACK = -1839627;
        HEAT = -2531536;
        HEAT_SOFT = -1002646;
        HEAT_TRACK = -924198;
        OK = -13730462;
        WARN = -4954069;
        BAD = -4950161;
        RED = -6079942;
        SURFACE = -1;
        TRACK_SOFT = -2234127;
    }

    private static void darkPalette() {
        INK = 0xFFEAF2F9;
        INK2 = 0xFFC3D3E0;
        MUTED = 0xFF8CA3B7;
        FAINT = 0xFF6F879D;
        BLUE = 0xFF5BA8E5;
        BLUE_STRONG = 0xFF3F8CCB;
        BLUE_BRIGHT = 0xFF8CCBFA;
        PALE = 0xFF1B3044;
        PALE2 = 0xFF111C27;
        LINE = 0x24A9CBE8;
        LINE_BLUE = 0x595BA8E5;
        PAPER = 0xFF0F1924;
        PAPER_BOTTOM = 0xFF0B131C;
        CARD = 0xFF13202D;
        BAR_TRACK = 0xFF22364A;
        HEAT = 0xFFF0784A;
        HEAT_SOFT = 0xFFF5BE7C;
        HEAT_TRACK = 0xFF3A2A20;
        OK = 0xFF5CC79C;
        WARN = 0xFFF2A65A;
        BAD = 0xFFEE8F86;
        RED = 0xFFFF7A74;
        SURFACE = 0xFF172636;
        TRACK_SOFT = 0xFF26394C;
    }

    private static int scaleRgb(int rgb, float k) {
        int r = Math.round((rgb >> 16 & 0xFF) * k);
        int g = Math.round((rgb >> 8 & 0xFF) * k);
        int b = Math.round((rgb & 0xFF) * k);
        return Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    private static int liftRgb(int rgb, float amount) {
        float k = Math.max(0.0F, Math.min(1.0F, amount));
        int r = Math.round((rgb >> 16 & 0xFF) + (255 - (rgb >> 16 & 0xFF)) * k);
        int g = Math.round((rgb >> 8 & 0xFF) + (255 - (rgb >> 8 & 0xFF)) * k);
        int b = Math.round((rgb & 0xFF) + (255 - (rgb & 0xFF)) * k);
        return r << 16 | g << 8 | b;
    }
}
