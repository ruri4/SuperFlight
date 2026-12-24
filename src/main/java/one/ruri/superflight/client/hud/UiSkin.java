package one.ruri.superflight.client.hud;

import one.ruri.superflight.client.theme.Hsv;
import one.ruri.superflight.client.theme.Theme;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.HudSettings;
import one.ruri.superflight.config.client.TrailSettings;

public final class UiSkin {
    public static final int DEFAULT_VANILLA_ACCENT = 8191100;
    public static final int DEFAULT_VANILLA_TEXT = 16777215;

    private UiSkin() {}

    public static HudSettings.UiStyle style() {
        return HudSettings.UI_STYLE.get();
    }

    public static boolean dark() {
        return style() == HudSettings.UiStyle.MACH_DARK;
    }

    public static boolean vanilla() {
        return HudSettings.vanillaUi();
    }

    public static void set(HudSettings.UiStyle style) {
        HudSettings.setUiStyle(style);
    }

    public static int mainRgb() {
        if (!vanilla()) {
            return Theme.rgb();
        } else {
            return HudSettings.VANILLA_ACCENT_COLOR.get() != 0 ? HudSettings.VANILLA_ACCENT_COLOR.get() : 8191100;
        }
    }

    public static int textRgb() {
        if (vanilla()) {
            return HudSettings.VANILLA_TEXT_COLOR.get();
        } else {
            return Theme.textRgb();
        }
    }

    public static void setHsv(boolean textTarget, float hueDegrees, float saturation, float value) {
        int rgb = Hsv.rgb(hueDegrees, saturation, value);
        if (vanilla()) {
            ConfigStore.set(textTarget ? HudSettings.VANILLA_TEXT_COLOR : HudSettings.VANILLA_ACCENT_COLOR, rgb);
        } else {
            Theme.setHsv(textTarget, hueDegrees, saturation, value);
        }
    }

    public static void resetColors() {
        if (vanilla()) {
            ConfigStore.set(HudSettings.VANILLA_ACCENT_COLOR, 8191100);
            ConfigStore.set(HudSettings.VANILLA_TEXT_COLOR, 16777215);
        } else {
            ConfigStore.set(TrailSettings.THEME_COLOR, 5939455);
            ConfigStore.set(TrailSettings.THEME_TEXT_COLOR, 16777215);
        }

        save();
    }

    public static void save() {
        ConfigStore.save();
    }
}
