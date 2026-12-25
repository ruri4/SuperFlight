package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import java.util.Locale;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.ui.draw.PanelDraw;
import one.ruri.superflight.client.ui.draw.PanelHit;
import one.ruri.superflight.config.client.*;

/** Renders the handling, camera, horizon, and survival sections on the tuning page. */
final class TuningHandlingBoxes {
    private TuningHandlingBoxes() {}

    static float handlingBrakes(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.HANDLING_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.06F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_B_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        boolean editable = !OperatorClientState.tuningLocked();
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "HANDLING & BRAKES",
                editable ? null : TuningThrustBoxes.LOCKED,
                TuningPage.tuningReset(
                        ManeuverSettings.MANEUVER_PITCH_RATE,
                        ManeuverSettings.MANEUVER_ROLL_RATE,
                        ManeuverSettings.MANEUVER_YAW_RATE,
                        ManeuverSettings.MANEUVER_VELOCITY_ALIGN,
                        ManeuverSettings.MANEUVER_BRAKE_DECAY,
                        ManeuverSettings.MANEUVER_BRAKE_LINEAR),
                hits);
        TuningSliders.doubleSlider(
                x,
                w,
                row,
                "PITCH RATE",
                ManeuverSettings.MANEUVER_PITCH_RATE,
                1.5,
                SliderFormat.DEGREES,
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + step,
                "ROLL RATE",
                ManeuverSettings.MANEUVER_ROLL_RATE,
                1.5,
                SliderFormat.DEGREES,
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 2 * step,
                "YAW RATE",
                ManeuverSettings.MANEUVER_YAW_RATE,
                1.5,
                SliderFormat.DEGREES,
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 3 * step,
                "VELOCITY ALIGN",
                ManeuverSettings.MANEUVER_VELOCITY_ALIGN,
                1.0,
                SliderFormat.PERCENT,
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 4 * step,
                "BRAKE DECAY",
                ManeuverSettings.MANEUVER_BRAKE_DECAY,
                1.0,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 5 * step,
                "BRAKE LINEAR",
                ManeuverSettings.MANEUVER_BRAKE_LINEAR,
                2.0,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        PanelDraw.popBlock();
        return top + height;
    }

    static float cameraFov(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.CAMERA_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.09F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_B_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "CAMERA & FOV",
                null,
                () -> TuningPage.resetAll(
                        StageFxSettings.PUSH_FOV,
                        StageFxSettings.MAX_FOV,
                        StageFxSettings.OVERDRIVE_FOV,
                        ManeuverSettings.MANEUVER_CAMERA_SMOOTHING,
                        ManeuverSettings.MANEUVER_CAMERA_ROLL_GAIN,
                        GeneralSettings.ENABLE_SHAKE),
                hits);
        TuningSliders.doubleSlider(
                x, w, row, "PUSH FOV", StageFxSettings.PUSH_FOV, 1.0, TuningWidgets::fmtMult, hits, true);
        TuningSliders.doubleSlider(
                x, w, row + step, "MAX FOV", StageFxSettings.MAX_FOV, 1.0, TuningWidgets::fmtMult, hits, true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 2 * step,
                "OVERDRIVE FOV",
                StageFxSettings.OVERDRIVE_FOV,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 3 * step,
                "CAM SMOOTHING",
                ManeuverSettings.MANEUVER_CAMERA_SMOOTHING,
                1.5,
                v -> String.format(Locale.ROOT, "%.0f/s", v),
                hits,
                true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 4 * step,
                "CAM ROLL GAIN",
                ManeuverSettings.MANEUVER_CAMERA_ROLL_GAIN,
                1.0,
                SliderFormat.PERCENT,
                hits,
                true);
        TuningToggleRows.toggleRow(x, w, row + 5 * step, "CAMERA SHAKE", GeneralSettings.ENABLE_SHAKE, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    static float horizon(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.HORIZON_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.105F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_B_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "HORIZON & READABILITY",
                null,
                () -> TuningPage.resetAll(
                        HudSettings.HORIZON_GUIDE,
                        HudSettings.HORIZON_COMPASS,
                        HudSettings.HORIZON_AXES,
                        HudSettings.HORIZON_PITCH_LINES,
                        HudSettings.HORIZON_ARROW,
                        HudSettings.HORIZON_LINE_WIDTH,
                        HudSettings.HORIZON_LABEL_SIZE,
                        HudSettings.HUD_OUTLINE,
                        HudSettings.ATTITUDE_FILL),
                hits);
        TuningToggleRows.enumRow(
                x, w, row, "HORIZON GUIDE", HudSettings.HORIZON_GUIDE, guide -> guide.name(), hits, true);
        TuningToggleRows.toggleRow(x, w, row + step, "COMPASS MARKS", HudSettings.HORIZON_COMPASS, hits, true);
        TuningToggleRows.toggleRow(x, w, row + 2 * step, "X/Z DIRECTIONS", HudSettings.HORIZON_AXES, hits, true);
        TuningToggleRows.toggleRow(x, w, row + 3 * step, "PITCH LINES", HudSettings.HORIZON_PITCH_LINES, hits, true);
        TuningToggleRows.toggleRow(x, w, row + 4 * step, "HORIZON ARROW", HudSettings.HORIZON_ARROW, hits, true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 5 * step,
                "LINE THICKNESS",
                HudSettings.HORIZON_LINE_WIDTH,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 6 * step,
                "LABEL SIZE",
                HudSettings.HORIZON_LABEL_SIZE,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                true);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 7 * step,
                "HUD OUTLINE",
                HudSettings.HUD_OUTLINE,
                1.0,
                v -> v <= 0.001 ? "OFF" : TuningWidgets.fmtMult(v),
                hits,
                true);
        TuningToggleRows.toggleRow(x, w, row + 8 * step, "FILLED ATTITUDE BALL", HudSettings.ATTITUDE_FILL, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }
}
