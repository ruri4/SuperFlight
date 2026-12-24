package one.ruri.superflight.client.ui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.audio.SoundPreviews;
import one.ruri.superflight.client.audio.VoiceCallout;
import one.ruri.superflight.client.world.LodTerrain;
import one.ruri.superflight.client.world.ServerBridge;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.EffectSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.HudSettings;
import one.ruri.superflight.config.client.ManeuverSettings;
import one.ruri.superflight.config.client.SoundSettings;

public final class SettingsPage {
    private static final float COL_A_X = 14.0F;
    private static final float COL_B_X = 366.0F;
    private static final float COL_W = 340.0F;
    private static final float CONTENT_TOP = 57.0F;
    private static final float ROW_H = 21.0F;
    private static final float COMPACT_ROW = 18.0F;
    private static final float BOX_PAD_TOP = 4.0F;
    private static final float HEADER_H = 12.0F;
    private static final float PAD_X = 9.0F;
    private static final float PAD_BOTTOM = 5.0F;
    private static final double STICK_MIN = 0.03;
    private static final double STICK_MAX = 1.0;
    private static final double STICK_DEFAULT = 0.22;
    private static final float VISIBLE_BOTTOM = 364.0F;
    private static final float SCROLLBAR_X = 710.0F;
    private static final float SCROLLBAR_W = 4.0F;
    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;
    private static float scrollGrabOffset = -1.0F;

    private SettingsPage() {}

    static void render(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
        float displayTop = 57.0F;
        float colorTop = 57.0F + SettingsWidgets.boxHeight(8) + 6.0F;
        float settingsTop = colorTop + SettingsWidgets.boxHeight(0) + 6.0F;
        float keysTop = settingsTop + SettingsWidgets.boxHeight(1) + 6.0F;
        float audioTop = 57.0F;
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
            renderBody(graphics, hits);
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

            drawScrollbar(graphics, hits);
        }
    }

    private static void drawScrollbar(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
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

    static void scrollBy(double delta) {
        if (!(maxScroll <= 0.0F)) {
            scrollY = Math.max(0.0F, Math.min(maxScroll, scrollY - (float) delta * 24.0F));
        }
    }

    static boolean isScrollDragging() {
        return scrollDragging;
    }

    static void dragScrollTo(float logicalY) {
        if (!(maxScroll <= 0.0F)) {
            float trackTop = 51.0F;
            float trackH = 364.0F - trackTop;
            float thumbH = Math.max(30.0F, trackH * (trackH / (trackH + maxScroll)));
            float travel = Math.max(1.0F, trackH - thumbH);
            float ratio = (logicalY - trackTop - thumbH * 0.5F) / travel;
            scrollY = Math.max(0.0F, Math.min(maxScroll, ratio * maxScroll));
        }
    }

    static void releaseScroll() {
        scrollDragging = false;
    }

    private static void renderBody(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
        float displayTop = 57.0F;
        float colorTop = 57.0F + SettingsWidgets.boxHeight(8) + 6.0F;
        float settingsTop = colorTop + SettingsWidgets.boxHeight(0) + 6.0F;
        float audioTop = 57.0F;
        float keysTop = settingsTop + SettingsWidgets.boxHeight(1) + 6.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            SettingsWidgets.box(14.0F, 57.0F, 340.0F, SettingsWidgets.boxHeight(8), "display");
            float rowTop = 57.0F + SettingsWidgets.boxRowStart();
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop,
                    "hud",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop,
                            HudSettings.ENABLE_HUD.get(),
                            true,
                            hits,
                            () -> setBoolean(HudSettings.ENABLE_HUD, !HudSettings.ENABLE_HUD.get())));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 21.0F,
                    "hideHand",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop + 21.0F,
                            EffectSettings.HIDE_HAND_FIRST_PERSON.get(),
                            true,
                            hits,
                            () -> setBoolean(
                                    EffectSettings.HIDE_HAND_FIRST_PERSON,
                                    !EffectSettings.HIDE_HAND_FIRST_PERSON.get())));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 42.0F,
                    "unit",
                    null,
                    painters -> SettingsWidgets.segmented(
                            345.0F,
                            rowTop + 42.0F,
                            new String[] {"KPH", "MPH", "M/S"},
                            HudSettings.usingMps() ? 2 : (HudSettings.usingMph() ? 1 : 0),
                            hits,
                            index -> {
                                FxConfig.setValue(
                                        HudSettings.SPEED_UNIT,
                                        index == 2
                                                ? HudSettings.SpeedUnit.MPS
                                                : (index == 1 ? HudSettings.SpeedUnit.MPH : HudSettings.SpeedUnit.KPH));
                                FxConfig.saveClient();
                            }));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 63.0F,
                    "jetpack",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop + 63.0F,
                            EffectSettings.JETPACK_ENABLED.get(),
                            true,
                            hits,
                            () -> setBoolean(EffectSettings.JETPACK_ENABLED, !EffectSettings.JETPACK_ENABLED.get())));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 84.0F,
                    "contrail",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop + 84.0F,
                            EffectSettings.ENABLE_CONTRAIL.get(),
                            true,
                            hits,
                            () -> setBoolean(EffectSettings.ENABLE_CONTRAIL, !EffectSettings.ENABLE_CONTRAIL.get())));
            SettingsWidgets.row(14.0F, 340.0F, rowTop + 105.0F, "chunkSkip", null, painters -> {
                Minecraft mc = Minecraft.getInstance();
                boolean on = mc.level != null && ChunkSkipSettings.chunkSkipEnabled(mc.level);
                SettingsWidgets.toggle(345.0F, rowTop + 105.0F, on, true, hits, () -> {
                    Minecraft current = Minecraft.getInstance();
                    boolean next = current.level == null || !ChunkSkipSettings.chunkSkipEnabled(current.level);
                    ChunkSkipSettings.setChunkSkipForAll(next);
                    if (!next && current.player != null && ChunkSkip.isSkipping()) {
                        ServerBridge.current(current).syncPlayer(current.player);
                    }
                });
            });
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 126.0F,
                    "chunkSkipLod",
                    LodTerrain.isInstalled() ? null : "NO LOD",
                    painters -> {
                        boolean lod = LodTerrain.isInstalled();
                        SettingsWidgets.toggle(
                                345.0F,
                                rowTop + 126.0F,
                                lod && ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get(),
                                lod,
                                hits,
                                () -> {
                                    if (lod) {
                                        setBoolean(
                                                ChunkSkipSettings.SKIP_SMART_LOD_PROBE,
                                                !ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get());
                                    }
                                });
                    });
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 147.0F,
                    "horizonGuide",
                    null,
                    painters -> SettingsWidgets.segmented(
                            345.0F,
                            rowTop + 147.0F,
                            new String[] {"OFF", "FAINT", "SUBTLE", "STRONG"},
                            HudSettings.HORIZON_GUIDE.get().ordinal(),
                            hits,
                            index -> {
                                FxConfig.setValue(HudSettings.HORIZON_GUIDE, HudSettings.HorizonGuide.values()[index]);
                                FxConfig.saveClient();
                            }));
            PanelDraw.popBlock();
        }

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
                        FxConfig.setValue(ManeuverSettings.MANEUVER_STICK_SENSITIVITY, cfg);
                        FxConfig.saveClient();
                    },
                    0.8041237113402062);
            PanelDraw.popBlock();
        }

        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.04F, 0.18F), 8.0F)) {
            SettingsWidgets.box(366.0F, 57.0F, 340.0F, SettingsWidgets.compactBoxHeight(15), "audio", 42.0F);
            SettingsWidgets.previewChip(697.0F, 57.0F, hits);
            float firstRow = 57.0F + SettingsWidgets.boxRowStart();
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow,
                    hits,
                    "volMaster",
                    SoundSettings.MASTER_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.MASTER_VOLUME, v),
                    SoundPreviews::master);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 18.0F,
                    hits,
                    "volWindPush",
                    SoundSettings.WIND_PUSH_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.WIND_PUSH_VOLUME, v),
                    SoundPreviews::windPush);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 36.0F,
                    hits,
                    "volWindMax",
                    SoundSettings.WIND_MAX_VOLUME_MULT.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.WIND_MAX_VOLUME_MULT, v),
                    SoundPreviews::windMax);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 54.0F,
                    hits,
                    "volWindOd",
                    SoundSettings.WIND_OD_VOLUME_MULT.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.WIND_OD_VOLUME_MULT, v),
                    SoundPreviews::windOverdrive);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 72.0F,
                    hits,
                    "volBoostBoom",
                    SoundSettings.BOOST_BOOM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.BOOST_BOOM_VOLUME, v),
                    SoundPreviews::boostBoom);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 90.0F,
                    hits,
                    "volCrossing",
                    SoundSettings.CROSSING_BOOM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.CROSSING_BOOM_VOLUME, v),
                    SoundPreviews::crossingBoom);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 108.0F,
                    hits,
                    "voice",
                    SoundSettings.VOICE_VOLUME.get(),
                    6.0,
                    v -> FxConfig.setValue(SoundSettings.VOICE_VOLUME, v),
                    VoiceCallout::previewVoice);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 126.0F,
                    hits,
                    "alarm",
                    SoundSettings.ALARM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.ALARM_VOLUME, v),
                    HeatAlarm::previewAlarm);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 144.0F,
                    hits,
                    "cruiseEdge",
                    SoundSettings.CRUISE_EDGE_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.CRUISE_EDGE_VOLUME, v),
                    SoundPreviews::cruiseEdge);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 162.0F,
                    hits,
                    "odBoom",
                    SoundSettings.OD_IGNITION_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.OD_IGNITION_VOLUME, v),
                    SoundPreviews::overdriveBoom);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 180.0F,
                    hits,
                    "cooldown",
                    SoundSettings.COOLDOWN_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.COOLDOWN_VOLUME, v),
                    SoundPreviews::cooldown);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 198.0F,
                    hits,
                    "panel",
                    SoundSettings.PANEL_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.PANEL_VOLUME, v),
                    SoundPreviews::panel);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 216.0F,
                    hits,
                    "engine",
                    SoundSettings.ENGINE_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.ENGINE_VOLUME, v),
                    SoundPreviews::engine);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 234.0F,
                    hits,
                    "jetpackBuild",
                    SoundSettings.JETPACK_BUILD_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.JETPACK_BUILD_VOLUME, v),
                    SoundPreviews::jetpackBuild);
            SettingsWidgets.row(
                    366.0F,
                    340.0F,
                    firstRow + 252.0F,
                    "sonic",
                    null,
                    painters -> SettingsWidgets.toggle(
                            697.0F,
                            firstRow + 252.0F,
                            GeneralSettings.ENABLE_SOUND.get(),
                            true,
                            hits,
                            () -> setBoolean(GeneralSettings.ENABLE_SOUND, !GeneralSettings.ENABLE_SOUND.get())));
            PanelDraw.popBlock();
        }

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

    private static void setBoolean(ConfigSpec.BooleanValue value, boolean next) {
        FxConfig.setValue(value, next);
        FxConfig.saveClient();
    }
}
