package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.survival.SurvivalConfig;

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
                        FxConfig.MANEUVER_PITCH_RATE,
                        FxConfig.MANEUVER_ROLL_RATE,
                        FxConfig.MANEUVER_YAW_RATE,
                        FxConfig.MANEUVER_VELOCITY_ALIGN,
                        FxConfig.MANEUVER_BRAKE_DECAY,
                        FxConfig.MANEUVER_BRAKE_LINEAR),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "PITCH RATE", FxConfig.MANEUVER_PITCH_RATE, 1.5, SliderFormat.DEGREES, hits, editable);
        TuningWidgets.doubleSlider(
                x, w, row + step, "ROLL RATE", FxConfig.MANEUVER_ROLL_RATE, 1.5, SliderFormat.DEGREES, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "YAW RATE",
                FxConfig.MANEUVER_YAW_RATE,
                1.5,
                SliderFormat.DEGREES,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 3 * step,
                "VELOCITY ALIGN",
                FxConfig.MANEUVER_VELOCITY_ALIGN,
                1.0,
                SliderFormat.PERCENT,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "BRAKE DECAY",
                FxConfig.MANEUVER_BRAKE_DECAY,
                1.0,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "BRAKE LINEAR",
                FxConfig.MANEUVER_BRAKE_LINEAR,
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
                        FxConfig.PUSH_FOV,
                        FxConfig.MAX_FOV,
                        FxConfig.OVERDRIVE_FOV,
                        FxConfig.MANEUVER_CAMERA_SMOOTHING,
                        FxConfig.MANEUVER_CAMERA_ROLL_GAIN,
                        FxConfig.ENABLE_SHAKE),
                hits);
        TuningWidgets.doubleSlider(x, w, row, "PUSH FOV", FxConfig.PUSH_FOV, 1.0, TuningWidgets::fmtMult, hits, true);
        TuningWidgets.doubleSlider(
                x, w, row + step, "MAX FOV", FxConfig.MAX_FOV, 1.0, TuningWidgets::fmtMult, hits, true);
        TuningWidgets.doubleSlider(
                x, w, row + 2 * step, "OVERDRIVE FOV", FxConfig.OVERDRIVE_FOV, 1.0, TuningWidgets::fmtMult, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 3 * step,
                "CAM SMOOTHING",
                FxConfig.MANEUVER_CAMERA_SMOOTHING,
                1.5,
                v -> String.format(Locale.ROOT, "%.0f/s", v),
                hits,
                true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "CAM ROLL GAIN",
                FxConfig.MANEUVER_CAMERA_ROLL_GAIN,
                1.0,
                SliderFormat.PERCENT,
                hits,
                true);
        TuningWidgets.toggleRow(x, w, row + 5 * step, "CAMERA SHAKE", FxConfig.ENABLE_SHAKE, hits, true);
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
                        FxConfig.HORIZON_GUIDE,
                        FxConfig.HORIZON_COMPASS,
                        FxConfig.HORIZON_AXES,
                        FxConfig.HORIZON_PITCH_LINES,
                        FxConfig.HORIZON_ARROW,
                        FxConfig.HORIZON_LINE_WIDTH,
                        FxConfig.HORIZON_LABEL_SIZE,
                        FxConfig.HUD_OUTLINE,
                        FxConfig.ATTITUDE_FILL),
                hits);
        TuningWidgets.enumRow(x, w, row, "HORIZON GUIDE", FxConfig.HORIZON_GUIDE, guide -> guide.name(), hits, true);
        TuningWidgets.toggleRow(x, w, row + step, "COMPASS MARKS", FxConfig.HORIZON_COMPASS, hits, true);
        TuningWidgets.toggleRow(x, w, row + 2 * step, "X/Z DIRECTIONS", FxConfig.HORIZON_AXES, hits, true);
        TuningWidgets.toggleRow(x, w, row + 3 * step, "PITCH LINES", FxConfig.HORIZON_PITCH_LINES, hits, true);
        TuningWidgets.toggleRow(x, w, row + 4 * step, "HORIZON ARROW", FxConfig.HORIZON_ARROW, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "LINE THICKNESS",
                FxConfig.HORIZON_LINE_WIDTH,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "LABEL SIZE",
                FxConfig.HORIZON_LABEL_SIZE,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "HUD OUTLINE",
                FxConfig.HUD_OUTLINE,
                1.0,
                v -> v <= 0.001 ? "OFF" : TuningWidgets.fmtMult(v),
                hits,
                true);
        TuningWidgets.toggleRow(x, w, row + 8 * step, "FILLED ATTITUDE BALL", FxConfig.ATTITUDE_FILL, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    static float survival(List<PanelHit> hits, float top) {
        boolean canEditServer =
                SurvivalConfig.SPEC.isLoaded() && Minecraft.getInstance().getSingleplayerServer() != null;
        Runnable reset = canEditServer
                ? () -> TuningPage.resetAll(
                        SurvivalConfig.SURVIVAL_ENABLED,
                        SurvivalConfig.DROP_CORE_ON_DEATH,
                        SurvivalConfig.MAX_MK_LEVEL,
                        SurvivalConfig.FUEL_RATE_MULTIPLIER,
                        SurvivalConfig.HEAT_RATE_MULTIPLIER,
                        SurvivalConfig.COOLING_MULTIPLIER,
                        SurvivalConfig.XP_COST_MULTIPLIER,
                        SurvivalConfig.NATURAL_REFUEL_ENABLED)
                : null;
        String badge = canEditServer ? null : "SERVER ONLY";
        float height = TuningWidgets.boxHeight(TuningPage.SURVIVAL_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.12F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_B_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(x, top, w, height, "SURVIVAL RULES", badge, reset, hits);
        TuningWidgets.toggleRow(x, w, row, "SURVIVAL MODE", SurvivalConfig.SURVIVAL_ENABLED, hits, canEditServer);
        TuningWidgets.toggleRow(
                x, w, row + step, "DROP CORE ON DEATH", SurvivalConfig.DROP_CORE_ON_DEATH, hits, canEditServer);
        TuningWidgets.intSlider(
                x,
                w,
                row + 2 * step,
                "MAX MK LEVEL",
                SurvivalConfig.MAX_MK_LEVEL,
                1.0,
                v -> "MK-" + (int) v,
                hits,
                canEditServer);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 3 * step,
                "FUEL RATE",
                SurvivalConfig.FUEL_RATE_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "HEAT RATE",
                SurvivalConfig.HEAT_RATE_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "COOLING RATE",
                SurvivalConfig.COOLING_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "XP COST MULT",
                SurvivalConfig.XP_COST_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningWidgets.toggleRow(
                x, w, row + 7 * step, "NATURAL REFUEL", SurvivalConfig.NATURAL_REFUEL_ENABLED, hits, canEditServer);
        PanelDraw.popBlock();
        return top + height;
    }
}
