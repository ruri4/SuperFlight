package one.ruri.superflight.client.hud;

import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;

public final class UiSkin {
    public static final int DEFAULT_VANILLA_ACCENT = 8191100;
    public static final int DEFAULT_VANILLA_TEXT = 16777215;

    private UiSkin() {}

    public static boolean vanilla() {
        return FxConfig.vanillaUi();
    }

    public static String label() {
        return vanilla() ? "VANILLA" : "MACH";
    }

    public static void toggle() {
        FxConfig.setUiStyle(vanilla() ? FxConfig.UiStyle.MACH : FxConfig.UiStyle.VANILLA);
    }

    public static void set(boolean vanilla) {
        FxConfig.setUiStyle(vanilla ? FxConfig.UiStyle.VANILLA : FxConfig.UiStyle.MACH);
    }

    public static int mainRgb() {
        if (!vanilla()) {
            return FxTheme.rgb();
        } else {
            return FxConfig.SPEC.isLoaded() && FxConfig.VANILLA_ACCENT_COLOR.get() != 0 ? FxConfig.VANILLA_ACCENT_COLOR.get() : 8191100;
        }
    }

    public static int textRgb() {
        if (vanilla()) {
            return FxConfig.SPEC.isLoaded() ? FxConfig.VANILLA_TEXT_COLOR.get() : 16777215;
        } else {
            return FxTheme.textRgb();
        }
    }

    public static void setHsv(boolean textTarget, float hueDegrees, float saturation, float value) {
        if (FxConfig.SPEC.isLoaded()) {
            int rgb = FxTheme.hsvRgb(hueDegrees, saturation, value);
            if (vanilla()) {
                FxConfig.setValue(textTarget ? FxConfig.VANILLA_TEXT_COLOR : FxConfig.VANILLA_ACCENT_COLOR, rgb);
            } else {
                FxTheme.setHsv(textTarget, hueDegrees, saturation, value);
            }
        }
    }

    public static void resetColors() {
        if (FxConfig.SPEC.isLoaded()) {
            if (vanilla()) {
                FxConfig.setValue(FxConfig.VANILLA_ACCENT_COLOR, 8191100);
                FxConfig.setValue(FxConfig.VANILLA_TEXT_COLOR, 16777215);
            } else {
                FxConfig.setValue(FxConfig.THEME_COLOR, 5939455);
                FxConfig.setValue(FxConfig.THEME_TEXT_COLOR, 16777215);
            }

            save();
        }
    }

    public static void save() {
        FxConfig.saveClient();
    }
}
