package one.ruri.superflight.client.ui.settings;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.client.ui.keybind.KeyBindRows;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.ManeuverSettings;

public final class SettingsPage {

    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;

    private SettingsPage() {}

    public static void render(GuiGraphicsExtractor graphics, List<PanelHit> hits) {

        float colorTop = 57.0F + SettingsWidgets.boxHeight(8) + 6.0F;
        float settingsTop = colorTop + SettingsWidgets.boxHeight(0) + 6.0F;
        float keysTop = settingsTop + SettingsWidgets.boxHeight(1) + 6.0F;

        float flightTop = keysTop + SettingsWidgets.compactBoxHeight(2) + 6.0F;
        float contentBottom = Math.max(
                Math.max(
                        keysTop + SettingsWidgets.compactBoxHeight(2), flightTop + SettingsWidgets.compactBoxHeight(8)),
                57.0F + SettingsWidgets.compactBoxHeight(15));
        maxScroll = Math.max(0.0F, contentBottom - 364.0F);
        scrollY = Math.max(0.0F, Math.min(maxScroll, scrollY));
        int firstHit = hits.size();
        boolean clipped = maxScroll > 0.0F;
        if (clipped) {
            graphics.enableScissor(
                    (int) PanelDraw.sx(0.0F), (int) PanelDraw.sy(49.0F), (int) PanelDraw.sx(720.0F), (int)
                            PanelDraw.sy(364.0F));
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, -scrollY * PanelDraw.scale());
        }

        try {
            renderBody(hits);
        } finally {
            if (clipped) {
                graphics.pose().popMatrix();
                graphics.disableScissor();
            }
        }

        if (clipped) {
            for (int i = firstHit; i < hits.size(); i++) {
                PanelHit hit = hits.get(i);
                hits.set(i, new PanelHit(hit.x(), hit.y() - scrollY, hit.width(), hit.height(), hit.action()));
            }

            drawScrollbar(hits);
        }
    }

    private static void drawScrollbar(List<PanelHit> hits) {
        float trackTop = 51.0F;
        float trackH = 364.0F - trackTop;
        float thumbH = Math.max(30.0F, trackH * (trackH / (trackH + maxScroll)));
        float thumbTop = trackTop + (trackH - thumbH) * (scrollY / maxScroll);
        int track = PanelPalette.tone().scrollTrack();
        int thumb = PanelPalette.tone().scrollThumb();
        PanelDraw.fill(710.0F, trackTop, 4.0F, trackH, track);
        PanelDraw.fill(710.0F, thumbTop, 4.0F, thumbH, thumb);
        hits.add(new PanelHit(706.0F, trackTop, 12.0F, trackH, () -> scrollDragging = true));
    }

    public static void scrollBy(double delta) {
        if (!(maxScroll <= 0.0F)) {
            scrollY = Math.max(0.0F, Math.min(maxScroll, scrollY - (float) delta * 24.0F));
        }
    }

    public static boolean isScrollDragging() {
        return scrollDragging;
    }

    public static void dragScrollTo(float logicalY) {
        if (!(maxScroll <= 0.0F)) {
            float trackTop = 51.0F;
            float trackH = 364.0F - trackTop;
            float thumbH = Math.max(30.0F, trackH * (trackH / (trackH + maxScroll)));
            float travel = Math.max(1.0F, trackH - thumbH);
            float ratio = (logicalY - trackTop - thumbH * 0.5F) / travel;
            scrollY = Math.max(0.0F, Math.min(maxScroll, ratio * maxScroll));
        }
    }

    public static void releaseScroll() {
        scrollDragging = false;
    }

    private static void renderBody(List<PanelHit> hits) {

        float colorTop = 57.0F + SettingsWidgets.boxHeight(8) + 6.0F;
        float settingsTop = colorTop + SettingsWidgets.boxHeight(0) + 6.0F;

        float keysTop = settingsTop + SettingsWidgets.boxHeight(1) + 6.0F;
        SettingsDisplayBox.render(hits);

        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.1F, 0.18F), 8.0F)) {
            ThemeColorBox.colorBox(14.0F, colorTop, 340.0F, hits);
            PanelDraw.popBlock();
        }

        if (!ThemeColorBox.colorOpen && PanelDraw.pushBlock(PanelDraw.pageBlock(0.06F, 0.18F), 8.0F)) {
            SettingsWidgets.box(14.0F, settingsTop, 340.0F, SettingsWidgets.boxHeight(1), "settings");
            float rowTop = settingsTop + SettingsWidgets.boxRowStart();
            double stick = ManeuverSettings.MANEUVER_STICK_SENSITIVITY.get();
            double stickRatio = (1.0 - stick) / 0.97;
            PanelDraw.text(
                    SettingsWidgets.labelName("sensitivity"), 23.0F, rowTop + 13.0F, 6.2F, PanelPalette.INK2, 0.06F);
            SettingsSliders.slider(
                    14.0F,
                    340.0F,
                    rowTop,
                    hits,
                    "sensitivity",
                    stickRatio,
                    0.0,
                    1.0,
                    String.format("%.0f%%", stickRatio * 100.0),
                    ratio -> {
                        double cfg = 1.0 - ratio * 0.97;
                        ConfigStore.set(ManeuverSettings.MANEUVER_STICK_SENSITIVITY, cfg);
                        ConfigStore.save();
                    },
                    0.8041237113402062);
            PanelDraw.popBlock();
        }

        SettingsAudioBox.render(hits);

        if (!ThemeColorBox.colorOpen && PanelDraw.pushBlock(PanelDraw.pageBlock(0.08F, 0.18F), 8.0F)) {
            SettingsWidgets.box(14.0F, keysTop, 340.0F, SettingsWidgets.compactBoxHeight(2), "keys");
            KeyBindRows.keyBinds(14.0F, keysTop + SettingsWidgets.boxRowStart(), 340.0F, hits);
            PanelDraw.popBlock();
        }

        if (!ThemeColorBox.colorOpen && PanelDraw.pushBlock(PanelDraw.pageBlock(0.08F, 0.18F), 8.0F)) {
            float flightTop = keysTop + SettingsWidgets.compactBoxHeight(2) + 6.0F;
            SettingsWidgets.box(14.0F, flightTop, 340.0F, SettingsWidgets.compactBoxHeight(8), "flight");
            KeyBindRows.flightBinds(14.0F, flightTop + SettingsWidgets.boxRowStart(), 340.0F, hits);
            PanelDraw.popBlock();
        }
    }
}
