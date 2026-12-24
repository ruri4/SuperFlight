package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.audio.SoundPreviews;
import one.ruri.superflight.client.audio.VoiceCallout;
import one.ruri.superflight.client.flight.HeatAlarm;
import one.ruri.superflight.client.flight.MachBinds;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.client.world.LodTerrain;
import one.ruri.superflight.client.world.ServerBridge;
import one.ruri.superflight.config.ConfigSpec;

public final class ControlPanelPageTwo {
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
    private static boolean draggingSlider;
    private static DoubleConsumer draggingSetter;
    private static double draggingMin;
    private static double draggingMax = 1.0;
    private static float sliderLeft;
    private static float sliderWidth;
    private static boolean colorOpen;
    private static int colorTarget;
    private static int draggingThemeSlider = -1;
    private static float themeSliderLeft;
    private static float themeSliderWidth;
    private static final float[] themeHue = new float[2];
    private static final float[] themeSat = new float[2];
    private static final float[] themeVal = new float[2];
    private static final int[] themeApplied = new int[2];
    private static boolean themeFieldsSynced;
    private static final float VISIBLE_BOTTOM = 364.0F;
    private static final float SCROLLBAR_X = 710.0F;
    private static final float SCROLLBAR_W = 4.0F;
    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;
    private static float scrollGrabOffset = -1.0F;
    private static final String[] AXIS_MIRROR = new String[] {"mousePitch", "mouseRoll", "mouseYaw", "mouseThrottle"};

    private ControlPanelPageTwo() {}

    static void render(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
        float displayTop = 57.0F;
        float colorTop = 57.0F + boxHeight(8) + 6.0F;
        float settingsTop = colorTop + boxHeight(0) + 6.0F;
        float keysTop = settingsTop + boxHeight(1) + 6.0F;
        float audioTop = 57.0F;
        float flightTop = keysTop + compactBoxHeight(2) + 6.0F;
        float contentBottom = Math.max(
                Math.max(keysTop + compactBoxHeight(2), flightTop + compactBoxHeight(8)), 57.0F + compactBoxHeight(15));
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
        int track = PanelDraw.tone().scrollTrack();
        int thumb = PanelDraw.tone().scrollThumb();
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
        float colorTop = 57.0F + boxHeight(8) + 6.0F;
        float settingsTop = colorTop + boxHeight(0) + 6.0F;
        float audioTop = 57.0F;
        float keysTop = settingsTop + boxHeight(1) + 6.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            box(14.0F, 57.0F, 340.0F, boxHeight(8), "display");
            float rowTop = 57.0F + boxRowStart();
            row(
                    14.0F,
                    340.0F,
                    rowTop,
                    "hud",
                    null,
                    painters -> toggle(
                            345.0F,
                            rowTop,
                            FxConfig.ENABLE_HUD.get(),
                            true,
                            hits,
                            () -> setBoolean(FxConfig.ENABLE_HUD, !FxConfig.ENABLE_HUD.get())));
            row(
                    14.0F,
                    340.0F,
                    rowTop + 21.0F,
                    "hideHand",
                    null,
                    painters -> toggle(
                            345.0F,
                            rowTop + 21.0F,
                            FxConfig.HIDE_HAND_FIRST_PERSON.get(),
                            true,
                            hits,
                            () -> setBoolean(FxConfig.HIDE_HAND_FIRST_PERSON, !FxConfig.HIDE_HAND_FIRST_PERSON.get())));
            row(
                    14.0F,
                    340.0F,
                    rowTop + 42.0F,
                    "unit",
                    null,
                    painters -> segmented(
                            345.0F,
                            rowTop + 42.0F,
                            new String[] {"KPH", "MPH", "M/S"},
                            FxConfig.usingMps() ? 2 : (FxConfig.usingMph() ? 1 : 0),
                            hits,
                            index -> {
                                FxConfig.setValue(
                                        FxConfig.SPEED_UNIT,
                                        index == 2
                                                ? FxConfig.SpeedUnit.MPS
                                                : (index == 1 ? FxConfig.SpeedUnit.MPH : FxConfig.SpeedUnit.KPH));
                                FxConfig.saveClient();
                            }));
            row(
                    14.0F,
                    340.0F,
                    rowTop + 63.0F,
                    "jetpack",
                    null,
                    painters -> toggle(
                            345.0F,
                            rowTop + 63.0F,
                            FxConfig.JETPACK_ENABLED.get(),
                            true,
                            hits,
                            () -> setBoolean(FxConfig.JETPACK_ENABLED, !FxConfig.JETPACK_ENABLED.get())));
            row(
                    14.0F,
                    340.0F,
                    rowTop + 84.0F,
                    "contrail",
                    null,
                    painters -> toggle(
                            345.0F,
                            rowTop + 84.0F,
                            FxConfig.ENABLE_CONTRAIL.get(),
                            true,
                            hits,
                            () -> setBoolean(FxConfig.ENABLE_CONTRAIL, !FxConfig.ENABLE_CONTRAIL.get())));
            row(14.0F, 340.0F, rowTop + 105.0F, "chunkSkip", null, painters -> {
                Minecraft mc = Minecraft.getInstance();
                boolean on = mc.level != null && FxConfig.chunkSkipEnabled(mc.level);
                toggle(345.0F, rowTop + 105.0F, on, true, hits, () -> {
                    Minecraft current = Minecraft.getInstance();
                    boolean next = current.level == null || !FxConfig.chunkSkipEnabled(current.level);
                    FxConfig.setChunkSkipForAll(next);
                    if (!next && current.player != null && ChunkSkip.isSkipping()) {
                        ServerBridge.current(current).syncPlayer(current.player);
                    }
                });
            });
            row(
                    14.0F,
                    340.0F,
                    rowTop + 126.0F,
                    "chunkSkipLod",
                    LodTerrain.isInstalled() ? null : "NO LOD",
                    painters -> {
                        boolean lod = LodTerrain.isInstalled();
                        toggle(345.0F, rowTop + 126.0F, lod && FxConfig.SKIP_SMART_LOD_PROBE.get(), lod, hits, () -> {
                            if (lod) {
                                setBoolean(FxConfig.SKIP_SMART_LOD_PROBE, !FxConfig.SKIP_SMART_LOD_PROBE.get());
                            }
                        });
                    });
            row(
                    14.0F,
                    340.0F,
                    rowTop + 147.0F,
                    "horizonGuide",
                    null,
                    painters -> segmented(
                            345.0F,
                            rowTop + 147.0F,
                            new String[] {"OFF", "FAINT", "SUBTLE", "STRONG"},
                            FxConfig.horizonGuide().ordinal(),
                            hits,
                            index -> {
                                FxConfig.setValue(FxConfig.HORIZON_GUIDE, FxConfig.HorizonGuide.values()[index]);
                                FxConfig.saveClient();
                            }));
            PanelDraw.popBlock();
        }

        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.1F, 0.18F), 8.0F)) {
            colorBox(14.0F, colorTop, 340.0F, hits);
            PanelDraw.popBlock();
        }

        if (!colorOpen && PanelDraw.pushBlock(PanelDraw.pageBlock(0.06F, 0.18F), 8.0F)) {
            box(14.0F, settingsTop, 340.0F, boxHeight(1), "settings");
            float rowTop = settingsTop + boxRowStart();
            double stick = FxConfig.MANEUVER_STICK_SENSITIVITY.get();
            double stickRatio = (1.0 - stick) / 0.97;
            PanelDraw.text(labelName("sensitivity"), 23.0F, rowTop + 13.0F, 6.2F, PanelDraw.INK2, 0.06F);
            slider(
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
                        FxConfig.setValue(FxConfig.MANEUVER_STICK_SENSITIVITY, cfg);
                        FxConfig.saveClient();
                    },
                    0.8041237113402062);
            PanelDraw.popBlock();
        }

        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.04F, 0.18F), 8.0F)) {
            box(366.0F, 57.0F, 340.0F, compactBoxHeight(15), "audio", 42.0F);
            previewChip(697.0F, 57.0F, hits);
            float firstRow = 57.0F + boxRowStart();
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow,
                    hits,
                    "volMaster",
                    FxConfig.MASTER_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.MASTER_VOLUME, v),
                    SoundPreviews::master);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 18.0F,
                    hits,
                    "volWindPush",
                    FxConfig.WIND_PUSH_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.WIND_PUSH_VOLUME, v),
                    SoundPreviews::windPush);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 36.0F,
                    hits,
                    "volWindMax",
                    FxConfig.WIND_MAX_VOLUME_MULT.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.WIND_MAX_VOLUME_MULT, v),
                    SoundPreviews::windMax);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 54.0F,
                    hits,
                    "volWindOd",
                    FxConfig.WIND_OD_VOLUME_MULT.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.WIND_OD_VOLUME_MULT, v),
                    SoundPreviews::windOverdrive);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 72.0F,
                    hits,
                    "volBoostBoom",
                    FxConfig.BOOST_BOOM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.BOOST_BOOM_VOLUME, v),
                    SoundPreviews::boostBoom);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 90.0F,
                    hits,
                    "volCrossing",
                    FxConfig.CROSSING_BOOM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.CROSSING_BOOM_VOLUME, v),
                    SoundPreviews::crossingBoom);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 108.0F,
                    hits,
                    "voice",
                    FxConfig.VOICE_VOLUME.get(),
                    6.0,
                    v -> FxConfig.setValue(FxConfig.VOICE_VOLUME, v),
                    VoiceCallout::previewVoice);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 126.0F,
                    hits,
                    "alarm",
                    FxConfig.ALARM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.ALARM_VOLUME, v),
                    HeatAlarm::previewAlarm);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 144.0F,
                    hits,
                    "cruiseEdge",
                    FxConfig.CRUISE_EDGE_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.CRUISE_EDGE_VOLUME, v),
                    SoundPreviews::cruiseEdge);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 162.0F,
                    hits,
                    "odBoom",
                    FxConfig.OD_IGNITION_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.OD_IGNITION_VOLUME, v),
                    SoundPreviews::overdriveBoom);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 180.0F,
                    hits,
                    "cooldown",
                    FxConfig.COOLDOWN_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.COOLDOWN_VOLUME, v),
                    SoundPreviews::cooldown);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 198.0F,
                    hits,
                    "panel",
                    FxConfig.PANEL_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.PANEL_VOLUME, v),
                    SoundPreviews::panel);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 216.0F,
                    hits,
                    "engine",
                    FxConfig.ENGINE_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.ENGINE_VOLUME, v),
                    SoundPreviews::engine);
            volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 234.0F,
                    hits,
                    "jetpackBuild",
                    FxConfig.JETPACK_BUILD_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.JETPACK_BUILD_VOLUME, v),
                    SoundPreviews::jetpackBuild);
            row(
                    366.0F,
                    340.0F,
                    firstRow + 252.0F,
                    "sonic",
                    null,
                    painters -> toggle(
                            697.0F,
                            firstRow + 252.0F,
                            FxConfig.ENABLE_SOUND.get(),
                            true,
                            hits,
                            () -> setBoolean(FxConfig.ENABLE_SOUND, !FxConfig.ENABLE_SOUND.get())));
            PanelDraw.popBlock();
        }

        if (!colorOpen && PanelDraw.pushBlock(PanelDraw.pageBlock(0.08F, 0.18F), 8.0F)) {
            box(14.0F, keysTop, 340.0F, compactBoxHeight(2), "keys");
            keyBinds(14.0F, keysTop + boxRowStart(), 340.0F, hits);
            PanelDraw.popBlock();
        }

        if (!colorOpen && PanelDraw.pushBlock(PanelDraw.pageBlock(0.08F, 0.18F), 8.0F)) {
            float flightTop = keysTop + compactBoxHeight(2) + 6.0F;
            box(14.0F, flightTop, 340.0F, compactBoxHeight(8), "flight");
            flightBinds(14.0F, flightTop + boxRowStart(), 340.0F, hits);
            PanelDraw.popBlock();
        }
    }

    private static void keyBinds(float boxX, float top, float width, List<PanelHit> hits) {
        float columnWidth = width / 3.0F;
        int[] actions = {
            MachBinds.PANEL,
            MachBinds.BOOST,
            MachBinds.AUTOPILOT,
            MachBinds.SPEED_LOCK,
            MachBinds.CAM_DISTANCE,
            MachBinds.DOWNSHIFT
        };

        for (int i = 0; i < actions.length; i++) {
            int action = actions[i];
            float x = boxX + i % 3 * columnWidth;
            float rowTop = top + i / 3 * 18.0F;
            PanelDraw.text(MachBinds.name(action), x + 9.0F, rowTop + 13.0F, 6.0F, PanelDraw.INK2, 0.05F);
            String text = MachBinds.describe(action);
            float chipWidth = Math.max(52.0F, PanelDraw.textWidth(text, 5.4F, 0.06F) + 12.0F);
            float chipX = x + columnWidth - 9.0F - chipWidth;
            PanelDraw.box(chipX, rowTop + 2.0F, chipWidth, 15.0F, 0.0F, PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
            PanelDraw.textCenter(text, chipX + chipWidth * 0.5F, rowTop + 12.0F, 5.4F, PanelDraw.INK2, 0.06F);
            hits.add(new PanelHit(chipX, rowTop + 2.0F, chipWidth, 15.0F, () -> {
                PanelSounds.click();
                Minecraft mc = Minecraft.getInstance();
                mc.gui.setScreen(new KeyBindScreen(action, mc.gui.screen()));
            }));
        }
    }

    private static void flightBinds(float boxX, float top, float width, List<PanelHit> hits) {
        for (int axis = 0; axis < 4; axis++) {
            int a = axis;
            float rowTop = top + axis * 2.0F * 18.0F;
            PanelDraw.text(axisName(axis), boxX + 9.0F, rowTop + 12.0F, 6.0F, PanelDraw.INK2, 0.05F);
            String spec = mouseAxis(axis);
            char mode = spec.isEmpty() ? ' ' : spec.charAt(spec.length() - 1);
            boolean inverted = spec.startsWith("-");
            float chipW = 18.0F;
            float gap = 3.0F;
            float invertW = 32.0F;
            float total = 3.0F * chipW + 2.0F * gap + 6.0F + invertW;
            float x0 = boxX + width - 9.0F - total;
            PanelDraw.text("MOUSE", x0 - 44.0F, rowTop + 12.0F, 5.2F, PanelDraw.MUTED, 0.05F);
            char[] modes = new char[] {' ', 'X', 'Y'};
            String[] labels = new String[] {"OFF", "X", "Y"};

            for (int i = 0; i < 3; i++) {
                int choice = i;
                float x = x0 + i * (chipW + gap);
                axisChip(x, rowTop + 2.0F, chipW, labels[i], mode == modes[i], hits, () -> {
                    String next = choice == 0 ? "" : (choice == 1 ? "X" : "Y");
                    if (inverted && choice != 0) {
                        next = "-" + next;
                    }

                    setMouseAxis(a, next);
                });
            }

            float invX = x0 + 3.0F * chipW + 2.0F * gap + 6.0F;
            axisChip(invX, rowTop + 2.0F, invertW, "INV", inverted, hits, () -> {
                if (!spec.isEmpty()) {
                    setMouseAxis(a, inverted ? spec.substring(1) : "-" + spec);
                }
            });
            float chipTop = rowTop + 18.0F + 1.0F;
            float bindW = (width - 18.0F - 6.0F) * 0.5F;
            bindChip(boxX + 9.0F, chipTop, bindW, axisPosAction(axis), axisPosLabel(axis), hits);
            bindChip(boxX + 9.0F + bindW + 6.0F, chipTop, bindW, axisNegAction(axis), axisNegLabel(axis), hits);
        }
    }

    private static void axisChip(
            float x, float y, float width, String label, boolean selected, List<PanelHit> hits, Runnable action) {
        boolean hover = PanelDraw.inside(x, y, width, 15.0F);
        PanelDraw.box(
                x,
                y,
                width,
                15.0F,
                2.0F,
                selected ? PanelDraw.BLUE : (hover ? PanelDraw.PALE : PanelDraw.SURFACE),
                selected ? PanelDraw.BLUE : PanelDraw.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter(label, x + width * 0.5F, y + 10.5F, 5.0F, selected ? -1 : PanelDraw.INK2, 0.04F);
        hits.add(new PanelHit(x, y, width, 15.0F, () -> {
            PanelSounds.click();
            action.run();
        }));
    }

    private static void bindChip(float x, float y, float width, int action, String dir, List<PanelHit> hits) {
        boolean hover = PanelDraw.inside(x, y, width, 15.0F);
        PanelDraw.box(x, y, width, 15.0F, 0.0F, hover ? PanelDraw.PALE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        String text = dir + ": " + MachBinds.describe(action);
        PanelDraw.text(text, x + 6.0F, y + 10.6F, 5.2F, PanelDraw.INK2, 0.04F);
        hits.add(new PanelHit(x, y, width, 15.0F, () -> {
            PanelSounds.click();
            Minecraft mc = Minecraft.getInstance();
            mc.gui.setScreen(new KeyBindScreen(action, mc.gui.screen()));
        }));
    }

    private static String axisName(int axis) {
        return switch (axis) {
            case 0 -> "PITCH";
            case 1 -> "ROLL";
            case 2 -> "YAW";
            default -> "THROTTLE";
        };
    }

    private static String axisPosLabel(int axis) {
        return switch (axis) {
            case 0 -> "NOSE DN";
            case 1 -> "ROLL R";
            case 2 -> "YAW L";
            default -> "UP";
        };
    }

    private static String axisNegLabel(int axis) {
        return switch (axis) {
            case 0 -> "NOSE UP";
            case 1 -> "ROLL L";
            case 2 -> "YAW R";
            default -> "DOWN";
        };
    }

    private static int axisPosAction(int axis) {
        return switch (axis) {
            case 0 -> 5;
            case 1 -> 7;
            case 2 -> 9;
            default -> 11;
        };
    }

    private static int axisNegAction(int axis) {
        return switch (axis) {
            case 0 -> 6;
            case 1 -> 8;
            case 2 -> 10;
            default -> 12;
        };
    }

    private static String mouseAxis(int axis) {
        if (!FxConfig.SPEC.isLoaded()) {
            return axis == 0 ? "Y" : (axis == 1 ? "X" : "");
        }

        return switch (axis) {
            case 0 -> (String) FxConfig.BIND_PITCH_MOUSE.get();
            case 1 -> (String) FxConfig.BIND_ROLL_MOUSE.get();
            case 2 -> (String) FxConfig.BIND_YAW_MOUSE.get();
            default -> (String) FxConfig.BIND_THROTTLE_MOUSE.get();
        };
    }

    private static void setMouseAxis(int axis, String spec) {
        if (FxConfig.SPEC.isLoaded()) {
            switch (axis) {
                case 0:
                    FxConfig.setValue(FxConfig.BIND_PITCH_MOUSE, spec);
                    break;
                case 1:
                    FxConfig.setValue(FxConfig.BIND_ROLL_MOUSE, spec);
                    break;
                case 2:
                    FxConfig.setValue(FxConfig.BIND_YAW_MOUSE, spec);
                    break;
                default:
                    FxConfig.setValue(FxConfig.BIND_THROTTLE_MOUSE, spec);
            }

            FxConfig.saveClient();
        }
    }

    private static float boxHeight(int rows) {
        return 16.0F + rows * 21.0F + 5.0F;
    }

    private static float compactBoxHeight(int rows) {
        return 16.0F + rows * 18.0F + 5.0F;
    }

    private static float boxRowStart() {
        return 16.0F;
    }

    private static void box(float x, float top, float width, float height, String section) {
        box(x, top, width, height, section, 0.0F);
    }

    private static void box(float x, float top, float width, float height, String section, float ruleInset) {
        PanelDraw.box(x, top, width, height, 0.0F, PanelDraw.CARD, PanelDraw.LINE, 1.0F);
        float fontSize = 6.2F;
        float tracking = 0.26F;
        PanelDraw.text(sectTitle(section), x + 9.0F, top + 4.0F + 8.0F, fontSize, PanelDraw.MUTED, tracking);
        float labelWidth = PanelDraw.textWidth(sectTitle(section), fontSize, tracking);
        float ruleLeft = x + 9.0F + labelWidth + 6.0F;
        PanelDraw.hline(ruleLeft, top + 4.0F + 6.0F, x + width - 9.0F - ruleInset - ruleLeft, PanelDraw.LINE);
    }

    private static void previewChip(float rightX, float boxTop, List<PanelHit> hits) {
        float width = 34.0F;
        float x = rightX - width;
        float y = boxTop + 4.0F + 1.0F;
        boolean hover = PanelDraw.inside(x, y, width, 12.0F);
        PanelDraw.box(x, y, width, 12.0F, 2.0F, hover ? PanelDraw.PALE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.textCenter("TEST", x + width * 0.5F, y + 8.6F, 4.8F, PanelDraw.BLUE, 0.04F);
        hits.add(new PanelHit(x, y, width, 12.0F, () -> {
            PanelSounds.click();
            VoiceCallout.previewVoice();
        }));
    }

    private static String sectTitle(String section) {
        return switch (section) {
            case "display" -> "DISPLAY";
            case "settings" -> "SETTINGS";
            case "audio" -> "VOLUME";
            case "remoteAudio" -> "REMOTE SOUND";
            case "keys" -> "KEY BINDINGS";
            case "flight" -> "FLIGHT CONTROLS";
            case "sfx" -> "SOUND";
            case "system" -> "SETTINGS";
            default -> "SURVIVAL RULES";
        };
    }

    private static void row(
            float boxX,
            float boxWidth,
            float rowTop,
            String key,
            String chip,
            ControlPanelPageTwo.ControlPainter painter) {
        float labelX = boxX + 9.0F;
        PanelDraw.text(labelName(key), labelX, rowTop + 14.0F, 6.9F, PanelDraw.INK2, 0.08F);
        float after = labelX + PanelDraw.textWidth(labelName(key), 6.9F, 0.08F) + 6.0F;
        if (chip != null) {
            keyChip(after, rowTop, chip, PanelDraw.BLUE);
        }

        painter.paint(0);
    }

    private static String labelName(String key) {
        return switch (key) {
            case "hud" -> "HUD";
            case "horizonGuide" -> "HORIZON GUIDE";
            case "jetpackBuild" -> "JETPACK BUILD";
            case "hideHand" -> "HIDE HAND";
            case "unit" -> "SPEED UNIT";
            case "jetpack" -> "SUPERSONIC JETPACK";
            case "contrail" -> "CONTRAIL";
            case "chunkSkip" -> "CHUNK SKIP";
            case "chunkSkipLod" -> "LOD COLLISION IN SKIP";
            case "fxPreview" -> "EFFECT PREVIEW";
            case "sensitivity" -> "STICK SENSITIVITY";
            case "volMaster" -> "MASTER";
            case "volWindPush" -> "WIND · PUSH";
            case "volWindMax" -> "WIND · SUPERSONIC";
            case "volWindOd" -> "WIND · OVERDRIVE";
            case "volBoostBoom" -> "BOOST BOOM";
            case "volCrossing" -> "MACH 1 BOOM";
            case "voice" -> "VOICE";
            case "alarm" -> "ALARMS";
            case "sonic" -> "ALL SOUNDS";
            case "volRemoteMaster" -> "OBSERVER VOLUME";
            case "volRemoteBoom" -> "REMOTE BOOM";
            case "volRemoteOd" -> "REMOTE OD LOOP";
            case "volRemoteFlight" -> "REMOTE FLIGHT";
            case "volRemoteAir" -> "AIRFLOW";
            case "volRemoteSub" -> "SUBSONIC";
            case "volRemoteSuper" -> "SUPERSONIC";
            case "cruiseEdge" -> "CRUISE EDGE";
            case "odBoom" -> "OD BOOM";
            case "cooldown" -> "COOLDOWN";
            case "panel" -> "PANEL UI";
            case "engine" -> "JET ENGINE";
            case "resetHud" -> "RESET HUD";
            default -> key;
        };
    }

    private static void keyChip(float x, float rowTop, String text, int color) {
        float width = PanelDraw.textWidth(text, 5.2F, 0.06F) + 6.0F;
        PanelDraw.box(x, rowTop + 6.5F, width, 9.0F, 0.0F, 0, PanelDraw.LINE, 1.0F);
        PanelDraw.text(text, x + 3.0F, rowTop + 13.5F, 5.2F, PanelDraw.FAINT, 0.06F);
    }

    private static void toggle(
            float rightX, float rowTop, boolean on, boolean enabled, List<PanelHit> hits, Runnable action) {
        String state = on ? "ON" : "OFF";
        PanelDraw.textRight(
                state,
                rightX - 32.0F,
                rowTop + 14.0F,
                5.6F,
                enabled ? (on ? PanelDraw.BLUE : PanelDraw.FAINT) : PanelDraw.FAINT,
                0.12F);
        float boxX = rightX - 24.0F;
        float boxY = rowTop + 6.0F;
        PanelDraw.box(
                boxX,
                boxY,
                24.0F,
                12.0F,
                0.0F,
                on ? PanelDraw.BLUE : PanelDraw.SURFACE,
                enabled ? PanelDraw.LINE_BLUE : PanelDraw.LINE,
                1.0F);
        PanelDraw.fill(boxX + (on ? 13.0F : 1.0F), boxY + 1.0F, 8.0F, 10.0F, on ? -1 : PanelDraw.FAINT);
        if (enabled) {
            hits.add(new PanelHit(boxX - 34.0F, boxY - 4.0F, 58.0F, 20.0F, () -> {
                PanelSounds.switchValue();
                action.run();
            }));
        }
    }

    private static void segmented(
            float rightX, float rowTop, String[] labels, int active, List<PanelHit> hits, IntConsumer onPick) {
        float cellWidthsTotal = 0.0F;
        float[] widths = new float[labels.length];

        for (int i = 0; i < labels.length; i++) {
            widths[i] = PanelDraw.textWidth(labels[i], 5.8F, 0.08F) + 14.0F;
            cellWidthsTotal += widths[i];
        }

        float x = rightX - cellWidthsTotal;
        float top = rowTop + 3.0F;
        PanelDraw.box(x, top, cellWidthsTotal, 16.0F, 0.0F, PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);

        for (int i = 0; i < labels.length; i++) {
            int index = i;
            if (i == active) {
                PanelDraw.fill(x, top, widths[i], 16.0F, PanelDraw.BLUE);
            }

            PanelDraw.textCenter(
                    labels[i],
                    x + widths[i] * 0.5F,
                    top + 10.5F,
                    5.8F,
                    i == active ? PanelDraw.tone().onAccent() : PanelDraw.MUTED,
                    0.08F);
            if (i != active) {
                hits.add(new PanelHit(x, top, widths[i], 16.0F, () -> {
                    PanelSounds.switchValue();
                    onPick.accept(index);
                }));
            }

            x += widths[i];
            if (i > 0 && i < labels.length) {
                PanelDraw.vline(x, top, 16.0F, PanelDraw.LINE_BLUE);
            }
        }
    }

    private static void button(
            float rightX, float rowTop, String label, List<PanelHit> hits, Runnable action, float width) {
        float height = 16.0F;
        float x = rightX - width;
        float y = rowTop + 2.5F;
        boolean hover = PanelDraw.inside(x, y, width, height);
        PanelDraw.box(x, y, width, height, 0.0F, hover ? PanelDraw.PALE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.textCenter(label, x + width * 0.5F, y + 10.5F, 5.8F, PanelDraw.BLUE, 0.08F);
        hits.add(new PanelHit(x, y, width, height, () -> {
            PanelSounds.click();
            action.run();
        }));
    }

    private static void slider(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double min,
            double max,
            String valueText,
            DoubleConsumer setter,
            double defaultValue) {
        float rightX = boxX + boxWidth - 9.0F;
        float chip = 26.0F;
        float valueWidth = 40.0F;
        float width = 88.0F;
        float left = rightX - chip - 4.0F - valueWidth - 6.0F - width;
        double span = Math.max(1.0E-4, max - min);
        float ratio = (float) Math.max(0.0, Math.min(1.0, (value - min) / span));
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(left, trackY, width, 2.0F, PanelDraw.TRACK_SOFT);
        PanelDraw.fill(left, trackY, width * ratio, 2.0F, PanelDraw.BLUE);
        PanelDraw.box(left + width * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelDraw.BLUE, 1.0F);
        PanelDraw.textRight(valueText, rightX - chip - 4.0F, rowTop + 12.5F, 6.0F, PanelDraw.INK2, 0.04F);
        float fLeft = left;
        float fWidth = width;
        double fMin = min;
        double fSpan = span;
        hits.add(new PanelHit(left - 4.0F, rowTop + 1.0F, width + 8.0F, 17.0F, () -> {
            draggingSlider = true;
            draggingSetter = setter;
            draggingMin = fMin;
            draggingMax = fSpan;
            sliderLeft = fLeft;
            sliderWidth = fWidth;
            drag(PanelDraw.mouseX());
        }));
        resetChip(rightX, rowTop, hits, () -> {
            draggingSetter = null;
            draggingSlider = false;
            setter.accept(defaultValue);
        });
    }

    static void thirdPersonVolumeRow(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double max,
            DoubleConsumer setter,
            Runnable preview) {
        volumeRow(boxX, boxWidth, rowTop, hits, key, value, max, setter, preview);
    }

    private static void volumeRow(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double max,
            DoubleConsumer setter,
            Runnable preview) {
        sliderWithPreview(
                boxX,
                boxWidth,
                rowTop,
                hits,
                key,
                value,
                0.0,
                max,
                String.format("%.2f", value),
                v -> {
                    setter.accept(v);
                    FxConfig.saveClient();
                },
                1.0,
                preview);
    }

    private static void sliderWithPreview(
            float boxX,
            float boxWidth,
            float rowTop,
            List<PanelHit> hits,
            String key,
            double value,
            double min,
            double max,
            String valueText,
            DoubleConsumer setter,
            double defaultValue,
            Runnable preview) {
        float labelX = boxX + 9.0F;
        PanelDraw.text(labelName(key), labelX, rowTop + 13.0F, 6.2F, PanelDraw.INK2, 0.06F);
        float rightX = boxX + boxWidth - 9.0F;
        float chip = 22.0F;
        float previewWidth = 24.0F;
        float valueWidth = 34.0F;
        float width = 70.0F;
        float previewX = rightX - chip - 4.0F - previewWidth;
        float valueRight = previewX - 4.0F;
        float left = valueRight - valueWidth - 6.0F - width;
        double span = Math.max(1.0E-4, max - min);
        float ratio = (float) Math.max(0.0, Math.min(1.0, (value - min) / span));
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(left, trackY, width, 2.0F, PanelDraw.TRACK_SOFT);
        PanelDraw.fill(left, trackY, width * ratio, 2.0F, PanelDraw.BLUE);
        PanelDraw.box(left + width * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelDraw.BLUE, 1.0F);
        PanelDraw.textRight(valueText, valueRight, rowTop + 12.5F, 5.6F, PanelDraw.INK2, 0.02F);
        previewMini(previewX, rowTop, hits, preview);
        float fLeft = left;
        float fWidth = width;
        double fMin = min;
        double fSpan = span;
        hits.add(new PanelHit(left - 4.0F, rowTop + 1.0F, width + 8.0F, 17.0F, () -> {
            draggingSlider = true;
            draggingSetter = setter;
            draggingMin = fMin;
            draggingMax = fSpan;
            sliderLeft = fLeft;
            sliderWidth = fWidth;
            drag(PanelDraw.mouseX());
        }));
        resetChip(rightX, rowTop, hits, () -> {
            draggingSetter = null;
            draggingSlider = false;
            setter.accept(defaultValue);
        });
    }

    private static void previewMini(float x, float rowTop, List<PanelHit> hits, Runnable preview) {
        float w = 24.0F;
        float h = 11.0F;
        float y = rowTop + 4.0F;
        boolean hover = PanelDraw.inside(x, y, w, h);
        PanelDraw.box(x, y, w, h, 2.0F, hover ? PanelDraw.PALE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.textCenter("TEST", x + w * 0.5F, y + 7.8F, 4.2F, PanelDraw.BLUE, 0.0F);
        hits.add(new PanelHit(x, y, w, h, () -> {
            PanelSounds.click();
            preview.run();
        }));
    }

    private static void resetChip(float rightX, float rowTop, List<PanelHit> hits, Runnable action) {
        float width = 22.0F;
        float x = rightX - width;
        float y = rowTop + 4.0F;
        boolean hover = PanelDraw.inside(x, y, width, 11.0F);
        PanelDraw.box(x, y, width, 11.0F, 2.0F, hover ? PanelDraw.PALE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.textCenter("DEF", x + width * 0.5F, y + 7.8F, 4.4F, PanelDraw.BLUE, 0.0F);
        hits.add(new PanelHit(x, y, width, 11.0F, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
    }

    static boolean isDraggingSlider() {
        return draggingSlider || draggingThemeSlider >= 0;
    }

    static void drag(float logicalX) {
        if (draggingThemeSlider >= 0) {
            themeDrag(logicalX);
        } else if (draggingSlider && !(sliderWidth <= 0.0F)) {
            double ratio = Math.max(0.0, Math.min(1.0, (logicalX - sliderLeft) / sliderWidth));
            double value = draggingMin + ratio * draggingMax;
            value = Math.round(value / 0.02) * 0.02;
            if (draggingSetter != null) {
                draggingSetter.accept(value);
                FxConfig.saveClient();
            }
        }
    }

    static void release() {
        draggingSlider = false;
        if (draggingThemeSlider >= 0) {
            draggingThemeSlider = -1;
            UiSkin.save();
        }
    }

    private static void colorBox(float x, float top, float width, List<PanelHit> hits) {
        if (!themeFieldsSynced) {
            syncThemeFields();
        }

        int rows = colorOpen ? 4 : 0;
        float height = 16.0F + rows * 21.0F + 5.0F;
        PanelDraw.box(x, top, width, height, 0.0F, PanelDraw.CARD, PanelDraw.LINE, 1.0F);
        float fontSize = 6.2F;
        float tracking = 0.26F;
        String title = "COLOUR";
        PanelDraw.text(title, x + 9.0F, top + 4.0F + 8.0F, fontSize, PanelDraw.MUTED, tracking);
        float labelWidth = PanelDraw.textWidth(title, fontSize, tracking);
        float ruleLeft = x + 9.0F + labelWidth + 6.0F;
        float arrowX = x + width - 9.0F - 9.0F;
        float textSwatchX = arrowX - 19.0F;
        float mainSwatchX = textSwatchX - 19.0F;
        float resetX = mainSwatchX - 48.0F;
        PanelDraw.hline(ruleLeft, top + 4.0F + 6.0F, resetX - 6.0F - ruleLeft, PanelDraw.LINE);
        themeSwatch(mainSwatchX, top + 4.0F + 1.5F, UiSkin.mainRgb(), colorTarget == 0);
        themeSwatch(textSwatchX, top + 4.0F + 1.5F, UiSkin.textRgb(), colorTarget == 1);
        hits.add(new PanelHit(mainSwatchX - 2.0F, top + 4.0F - 1.0F, 19.0F, 14.0F, () -> {
            PanelSounds.switchValue();
            colorTarget = 0;
            colorOpen = true;
        }));
        hits.add(new PanelHit(textSwatchX - 2.0F, top + 4.0F - 1.0F, 19.0F, 14.0F, () -> {
            PanelSounds.switchValue();
            colorTarget = 1;
            colorOpen = true;
        }));
        String reset = "DEF";
        float resetSize = 5.4F;
        float resetWidth = PanelDraw.textWidth(reset, resetSize, 0.08F) + 8.0F;
        PanelDraw.box(resetX, top + 4.0F + 1.0F, resetWidth, 10.0F, 2.0F, PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.textCenter(reset, resetX + resetWidth * 0.5F, top + 4.0F + 8.6F, resetSize, PanelDraw.BLUE, 0.08F);
        hits.add(new PanelHit(resetX, top + 4.0F, resetWidth, 12.0F, () -> {
            PanelSounds.switchValue();
            UiSkin.resetColors();
            themeFieldsSynced = false;
        }));
        PanelDraw.text(colorOpen ? "v" : ">", arrowX, top + 4.0F + 8.0F, 7.0F, PanelDraw.BLUE, 0.0F);
        hits.add(new PanelHit(x, top, width, 16.0F, () -> {
            colorOpen = !colorOpen;
            PanelSounds.switchValue();
        }));
        if (colorOpen) {
            float rowTop = top + boxRowStart();
            float innerX = x + 9.0F;
            float innerWidth = width - 18.0F;
            float gap = 6.0F;
            float cellWidth = (innerWidth - gap) * 0.5F;
            themeChoice(
                    innerX, rowTop, cellWidth, "MAIN", UiSkin.mainRgb(), colorTarget == 0, hits, () -> colorTarget = 0);
            themeChoice(
                    innerX + cellWidth + gap,
                    rowTop,
                    cellWidth,
                    "TEXT",
                    UiSkin.textRgb(),
                    colorTarget == 1,
                    hits,
                    () -> colorTarget = 1);
            float sliderTop = rowTop + 21.0F;
            themeSlider(sliderTop, 0, "HUE", hits);
            themeSlider(sliderTop + 21.0F, 1, "SATURATION", hits);
            themeSlider(sliderTop + 42.0F, 2, "BRIGHTNESS", hits);
        }
    }

    private static void themeChoice(
            float x,
            float rowTop,
            float width,
            String label,
            int rgb,
            boolean active,
            List<PanelHit> hits,
            Runnable action) {
        float y = rowTop + 2.5F;
        float height = 16.0F;
        PanelDraw.box(
                x, y, width, height, 0.0F, active ? PanelDraw.BLUE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.box(
                x + 5.0F,
                y + 3.0F,
                18.0F,
                10.0F,
                2.0F,
                0xFF000000 | rgb & 16777215,
                active ? -1 : PanelDraw.LINE,
                1.0F);
        PanelDraw.text(
                label, x + 29.0F, y + 10.5F, 6.2F, active ? PanelDraw.tone().onAccent() : PanelDraw.BLUE, 0.1F);
        PanelDraw.textRight(
                String.format("%06X", rgb & 16777215),
                x + width - 5.0F,
                y + 10.5F,
                5.2F,
                active ? PanelDraw.tone().onAccent() : PanelDraw.FAINT,
                0.03F);
        hits.add(new PanelHit(x, y, width, height, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
    }

    private static void themeSwatch(float x, float y, int rgb, boolean active) {
        PanelDraw.box(
                x,
                y,
                15.0F,
                9.0F,
                2.0F,
                0xFF000000 | rgb & 16777215,
                active ? PanelDraw.BLUE : PanelDraw.LINE,
                active ? 2.0F : 1.0F);
    }

    private static void syncThemeFields() {
        for (int i = 0; i < 2; i++) {
            syncThemeColor(i);
        }

        themeFieldsSynced = true;
    }

    private static void syncThemeColor(int i) {
        int rgb = i == 0 ? UiSkin.mainRgb() : UiSkin.textRgb();
        themeHue[i] = FxTheme.hue(rgb);
        themeSat[i] = FxTheme.saturation(rgb);
        themeVal[i] = FxTheme.brightness(rgb);
        themeApplied[i] = rgb;
    }

    private static void refreshThemeFields() {
        for (int i = 0; i < 2; i++) {
            int rgb = i == 0 ? UiSkin.mainRgb() : UiSkin.textRgb();
            if (!themeFieldsSynced || rgb != themeApplied[i]) {
                syncThemeColor(i);
            }
        }

        themeFieldsSynced = true;
    }

    static void resetEditorState() {
        colorOpen = false;
        colorTarget = 0;
        draggingSlider = false;
        draggingThemeSlider = -1;
        refreshThemeFields();
    }

    private static void themeSlider(float rowTop, int index, String label, List<PanelHit> hits) {
        int target = colorTarget;
        float ratio;
        String valueText;
        switch (index) {
            case 0:
                ratio = themeHue[target] / 360.0F;
                valueText = String.format("%d°", (int) Math.min(359.0F, Math.round(themeHue[target])));
                break;
            case 1:
                ratio = themeSat[target];
                valueText = String.format("%.0f%%", themeSat[target] * 100.0F);
                break;
            default:
                ratio = themeVal[target];
                valueText = String.format("%.0f%%", themeVal[target] * 100.0F);
        }

        float labelX = 23.0F;
        float labelSize = 6.9F;
        float tracking = 0.08F;
        PanelDraw.text(label, labelX, rowTop + 14.0F, labelSize, PanelDraw.INK2, tracking);
        float valueWidth = Math.max(34.0F, PanelDraw.textWidth(valueText, 6.6F, 0.04F) + 6.0F);
        float right = 345.0F;
        float trackLeft = labelX + Math.max(54.0F, PanelDraw.textWidth(label, labelSize, tracking) + 10.0F);
        float trackWidth = Math.max(40.0F, right - valueWidth - 8.0F - trackLeft);
        float clamped = Math.max(0.0F, Math.min(1.0F, ratio));
        float trackY = rowTop + 10.0F;
        PanelDraw.fill(trackLeft, trackY, trackWidth, 2.0F, PanelDraw.TRACK_SOFT);
        PanelDraw.fill(trackLeft, trackY, trackWidth * clamped, 2.0F, PanelDraw.BLUE);
        PanelDraw.box(
                trackLeft + trackWidth * clamped - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelDraw.BLUE, 1.0F);
        PanelDraw.textRight(valueText, right, rowTop + 14.0F, 6.6F, PanelDraw.INK2, 0.04F);
        float fLeft = trackLeft;
        float fWidth = trackWidth;
        hits.add(new PanelHit(trackLeft - 4.0F, rowTop + 2.0F, trackWidth + 8.0F, 18.0F, () -> {
            draggingThemeSlider = index;
            themeSliderLeft = fLeft;
            themeSliderWidth = fWidth;
            themeDrag(PanelDraw.mouseX());
        }));
    }

    private static void themeDrag(float logicalX) {
        if (draggingThemeSlider >= 0 && !(themeSliderWidth <= 0.0F)) {
            float ratio = (float) Math.max(0.0, Math.min(1.0, (logicalX - themeSliderLeft) / themeSliderWidth));
            int target = colorTarget;
            switch (draggingThemeSlider) {
                case 0:
                    themeHue[target] = Math.min(359.9F, ratio * 360.0F);
                    break;
                case 1:
                    themeSat[target] = ratio;
                    break;
                default:
                    themeVal[target] = ratio;
            }

            UiSkin.setHsv(target == 1, themeHue[target], themeSat[target], themeVal[target]);
            themeApplied[target] = target == 1 ? UiSkin.textRgb() : UiSkin.mainRgb();
        }
    }

    private static void setBoolean(ConfigSpec.BooleanValue value, boolean next) {
        FxConfig.setValue(value, next);
        FxConfig.saveClient();
    }

    private interface ControlPainter {
        void paint(int index);
    }
}
