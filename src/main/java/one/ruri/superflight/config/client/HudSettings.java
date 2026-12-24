package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;

public final class HudSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section("hud");

    public static final ConfigSpec.BooleanValue ENABLE_HUD =
            SECTION.comment("Show the speed / Mach / altitude readout.").define("enableHud", true);
    public static final ConfigSpec.EnumValue<HorizonGuide> HORIZON_GUIDE = SECTION.comment(
                    "Horizon line, compass marks and pitch lines shown while flying: OFF, FAINT, SUBTLE or STRONG. They "
                            + "get stronger in steep climbs, dives and banks.")
            .defineEnum("horizonGuide", HorizonGuide.SUBTLE);
    public static final ConfigSpec.BooleanValue HORIZON_COMPASS =
            SECTION.comment("Show compass marks and names on the horizon line.").define("horizonCompass", true);
    public static final ConfigSpec.BooleanValue HORIZON_AXES = SECTION.comment(
                    "Show the X/Z direction next to N, E, S and W on the horizon line.")
            .define("horizonAxes", true);
    public static final ConfigSpec.BooleanValue HORIZON_PITCH_LINES = SECTION.comment(
                    "Show pitch lines while climbing, diving or banking steeply.")
            .define("horizonPitchLines", true);
    public static final ConfigSpec.BooleanValue HORIZON_ARROW = SECTION.comment(
                    "Show an arrow towards the horizon while it is off screen.")
            .define("horizonArrow", true);
    public static final ConfigSpec.DoubleValue HORIZON_LINE_WIDTH =
            SECTION.comment("Thickness of the horizon guide lines.").defineInRange("horizonLineWidth", 1.0, 0.5, 3.0);
    public static final ConfigSpec.DoubleValue HORIZON_LABEL_SIZE =
            SECTION.comment("Size of the horizon guide labels.").defineInRange("horizonLabelSize", 1.0, 0.5, 2.0);
    public static final ConfigSpec.DoubleValue HUD_OUTLINE = SECTION.comment(
                    "Width of the dark edge around the Mach HUD text and gauges and the horizon lines. 0 turns it off.")
            .defineInRange("hudOutline", 1.0, 0.0, 2.0);
    public static final ConfigSpec.BooleanValue ATTITUDE_FILL =
            SECTION.comment("Fill the attitude ball with sky and ground.").define("attitudeFill", true);
    public static final ConfigSpec.BooleanValue MILESTONE_SONIC_BARRIER = SECTION.comment(
                    "Internal: the sound barrier milestone has already been granted.")
            .define("milestoneSonicBarrier", false);
    public static final ConfigSpec.BooleanValue MILESTONE_OVERDRIVE = SECTION.comment(
                    "Internal: the overdrive milestone has already been granted.")
            .define("milestoneOverdrive", false);
    public static final ConfigSpec.BooleanValue MILESTONE_BORDER_LEAP = SECTION.comment(
                    "Internal: the border leap milestone has already been granted.")
            .define("milestoneBorderLeap", false);
    public static final ConfigSpec.BooleanValue HUD_ONLY_IN_OVERDRIVE = SECTION.comment(
                    "Only show the readout while an overdrive stage is burning.")
            .define("hudOnlyInOverdrive", false);
    public static final ConfigSpec.EnumValue<SpeedUnit> SPEED_UNIT = SECTION.comment(
                    "Speed unit for the HUD and the flight log: KPH (km/h), MPH or MPS (m/s).")
            .defineEnum("speedUnit", SpeedUnit.KPH);
    public static final ConfigSpec.IntValue HUD_X =
            SECTION.comment("Readout X offset in pixels.").defineInRange("hudX", 6, 0, 4000);
    public static final ConfigSpec.IntValue HUD_Y =
            SECTION.comment("Readout Y offset in pixels (positive = lower).").defineInRange("hudY", 0, -400, 4000);
    public static final ConfigSpec.BooleanValue HUD_BLINK = SECTION.comment(
                    "Blink the readout when the speed approaches the stage ceiling.")
            .define("blinkNearTopSpeed", true);
    public static final ConfigSpec.EnumValue<UiStyle> UI_STYLE = SECTION.comment(
                    "Skin of the in-game interfaces: MACH is the authored white panel and HUD design; MACH_DARK is the same "
                            + "design with dark panels; VANILLA is a Minecraft style skin (flat grey container, square beveled frames, "
                            + "no glow, shorter fades) with exactly the same pages, buttons, values and HUD readouts. The control panel "
                            + "also carries a style switch in its top right corner and the first run setup asks once, so this value can "
                            + "be changed in game.")
            .defineEnum("uiStyle", UiStyle.MACH);
    public static final ConfigSpec.IntValue VANILLA_ACCENT_COLOR = SECTION.comment(
                    "Vanilla skin accent colour as a packed 0xRRGGBB integer: gauge fills, the stick dot, active "
                            + "states and the panel accents. Edited by the control panel colour row while the vanilla skin is "
                            + "selected. It does not affect the MACH skin or any world effect.")
            .defineInRange("vanillaAccentColor", 8191100, 0, 16777215);
    public static final ConfigSpec.IntValue VANILLA_TEXT_COLOR = SECTION.comment(
                    "Vanilla skin text colour as a packed 0xRRGGBB integer: the HUD readouts and the panel text. Edited "
                            + "by the control panel colour row while the vanilla skin is selected.")
            .defineInRange("vanillaTextColor", 16777215, 0, 16777215);

    private static final double KMH_PER_MPH = 1.609344;

    private HudSettings() {}

    public static boolean usingMph() {
        return SPEED_UNIT.get() == SpeedUnit.MPH;
    }

    public static boolean usingMps() {
        return SPEED_UNIT.get() == SpeedUnit.MPS;
    }

    public static boolean vanillaUi() {
        return UI_STYLE.get() == UiStyle.VANILLA;
    }

    public static void setUiStyle(UiStyle style) {
        if (style != null && style != UI_STYLE.get()) {
            ConfigStore.set(UI_STYLE, style);
            ConfigStore.save();
        }
    }

    public static double displaySpeed(double kmh) {
        if (usingMps()) {
            return kmh / 3.6;
        } else {
            return usingMph() ? kmh / KMH_PER_MPH : kmh;
        }
    }

    public static String speedUnitLabel() {
        return usingMps() ? "m/s" : (usingMph() ? "mph" : "km/h");
    }

    public static String speedUnitChip() {
        return usingMps() ? "M/S" : (usingMph() ? "MPH" : "KPH");
    }

    public enum SpeedUnit {
        KPH,
        MPH,
        MPS;
    }

    public enum UiStyle {
        MACH("MACH"),
        MACH_DARK("DARK"),
        VANILLA("VANILLA");

        private final String label;

        UiStyle(String label) {
            this.label = label;
        }

        public String label() {
            return this.label;
        }
    }

    public enum HorizonGuide {
        OFF(0.0F),
        FAINT(0.6F),
        SUBTLE(1.0F),
        STRONG(1.6F);

        private final float strength;

        HorizonGuide(float strength) {
            this.strength = strength;
        }

        public float strength() {
            return this.strength;
        }
    }
}
