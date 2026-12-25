package one.ruri.superflight.client.ui.draw;

import one.ruri.superflight.config.client.HudSettings;

/** Surface colors that sit beside the PanelDraw palette, one set per interface style. */
public record PanelTone(
        int headerTop,
        int headerBottom,
        int footer,
        int empty,
        int onAccent,
        int scrollTrack,
        int scrollThumb,
        int coreTick,
        int coreTrack,
        int discTop,
        int discBottom,
        int offlineBanner,
        int heatBanner) {
    static final PanelTone MACH = new PanelTone(
            0xFFFBFDFF,
            0xFFF4F9FD,
            0xFFFBFDFF,
            0xFFFFFFFF,
            0xFFFFFFFF,
            0x1A0B2A3E,
            0xFF5A8FBF,
            0x382A6FA8,
            0xFFE4EEF6,
            0xFFFFFFFF,
            0xFFEAF2F9,
            0xFFFBEDEA,
            0xFFFDF4EA);
    static final PanelTone MACH_DARK = new PanelTone(
            0xFF152230,
            0xFF101B27,
            0xFF0D1620,
            0xFF0F1924,
            0xFF08121C,
            0x24A9CBE8,
            0xFF3F6E98,
            0x665BA8E5,
            0xFF1E3042,
            0xFF172636,
            0xFF0F1A26,
            0xFF35191A,
            0xFF33251A);
    static final PanelTone VANILLA = new PanelTone(
            0xFF2C2C2C,
            0xFF2C2C2C,
            0xFF1E1E1E,
            0xFFFFFFFF,
            0xFFFFFFFF,
            0xFF2A2A2A,
            0xFF8C8C8C,
            0x382A6FA8,
            0xFFE4EEF6,
            0xFFFFFFFF,
            0xFFEAF2F9,
            0xFFFBEDEA,
            0xFFFDF4EA);

    static PanelTone of(HudSettings.UiStyle style) {
        return switch (style) {
            case MACH -> MACH;
            case MACH_DARK -> MACH_DARK;
            case VANILLA -> VANILLA;
        };
    }
}
