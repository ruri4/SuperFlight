package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.Locale;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.survival.OperatorClientState;

/** Renders the speed, thrust, and hover sections on the tuning page. */
final class TuningThrustBoxes {
    static final String LOCKED = "OP ONLY";

    private TuningThrustBoxes() {}

    static float speedStages(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.SPEED_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        boolean editable = !OperatorClientState.tuningLocked();
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "SPEED & STAGES",
                editable ? null : LOCKED,
                TuningPage.tuningReset(
                        FxConfig.ACCEL_MULTIPLIER,
                        FxConfig.CRUISE_MAX,
                        FxConfig.CRUISE_ACCEL,
                        FxConfig.STAGE1_MAX,
                        FxConfig.STAGE2_MAX,
                        FxConfig.STAGE3_MAX,
                        FxConfig.ABSOLUTE_SPEED_LIMIT,
                        FxConfig.DOWNSHIFT_DECEL_KMH_PER_SEC,
                        FxConfig.OVERDRIVE_ARM_RATIO),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "ACCEL MULTIPLIER", FxConfig.ACCEL_MULTIPLIER, 2.0, TuningWidgets::fmtMult, hits, editable);
        TuningWidgets.doubleSlider(
                x, w, row + step, "CRUISE MAX SPEED", FxConfig.CRUISE_MAX, 2.0, SliderFormat.SPEED, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "CRUISE ACCEL",
                FxConfig.CRUISE_ACCEL,
                2.5,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x, w, row + 3 * step, "PUSH MAX (STG 1)", FxConfig.STAGE1_MAX, 2.0, SliderFormat.SPEED, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "MAX CEILING (STG 2)",
                FxConfig.STAGE2_MAX,
                2.2,
                SliderFormat.speedOr("AUTO"),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "OVERDRIVE CAP",
                FxConfig.STAGE3_MAX,
                3.0,
                SliderFormat.speedOr("UNCAP"),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "ABSOLUTE LIMIT",
                FxConfig.ABSOLUTE_SPEED_LIMIT,
                3.0,
                SliderFormat.speedOr("OFF"),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "DOWNSHIFT DECEL",
                FxConfig.DOWNSHIFT_DECEL_KMH_PER_SEC,
                2.0,
                TuningWidgets::fmtKmhS,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 8 * step,
                "OD ARM RATIO",
                FxConfig.OVERDRIVE_ARM_RATIO,
                1.0,
                SliderFormat.PERCENT,
                hits,
                editable);
        PanelDraw.popBlock();
        return top + height;
    }

    static float thrustPhysics(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.PHYSICS_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.05F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        boolean editable = !OperatorClientState.tuningLocked();
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "THRUST & PHYSICS",
                editable ? null : LOCKED,
                TuningPage.tuningReset(
                        FxConfig.THRUST_PUSH_N,
                        FxConfig.THRUST_MAX_N,
                        FxConfig.THRUST_OVERDRIVE_N,
                        FxConfig.MASS_KG,
                        FxConfig.DRAG_AREA_M2,
                        FxConfig.GRAVITY_MS,
                        FxConfig.DRAG_DELAY_TICKS),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "PUSH THRUST", FxConfig.THRUST_PUSH_N, 2.5, TuningWidgets::fmtNewton, hits, editable);
        TuningWidgets.doubleSlider(
                x, w, row + step, "MAX THRUST", FxConfig.THRUST_MAX_N, 2.8, TuningWidgets::fmtNewton, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "OVERDRIVE THRUST",
                FxConfig.THRUST_OVERDRIVE_N,
                2.8,
                TuningWidgets::fmtNewton,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 3 * step,
                "PILOT MASS",
                FxConfig.MASS_KG,
                1.5,
                v -> String.format(Locale.ROOT, "%.0f kg", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "DRAG AREA",
                FxConfig.DRAG_AREA_M2,
                2.5,
                v -> String.format(Locale.ROOT, "%.4f", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "GRAVITY",
                FxConfig.GRAVITY_MS,
                1.5,
                v -> String.format(Locale.ROOT, "%.1f m/s2", v),
                hits,
                editable);
        TuningWidgets.intSlider(
                x,
                w,
                row + 6 * step,
                "COAST DELAY",
                FxConfig.DRAG_DELAY_TICKS,
                1.5,
                SliderFormat.SECONDS,
                hits,
                editable);
        PanelDraw.popBlock();
        return top + height;
    }

    static float hoverLaunch(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(TuningPage.HOVER_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.08F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        boolean editable = !OperatorClientState.tuningLocked();
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "HOVER & LAUNCH",
                editable ? null : LOCKED,
                TuningPage.tuningReset(
                        FxConfig.HOVER_SPEED,
                        FxConfig.HOVER_SPRINT_MULT,
                        FxConfig.CRUISE_LAUNCH_SPEED,
                        FxConfig.ENABLE_SAFE_LANDING,
                        FxConfig.SAFE_LANDING_MARGIN),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "HOVER SPEED", FxConfig.HOVER_SPEED, 2.0, SliderFormat.SPEED, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + step,
                "HOVER SPRINT MULT",
                FxConfig.HOVER_SPRINT_MULT,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "LAUNCH SPEED",
                FxConfig.CRUISE_LAUNCH_SPEED,
                2.0,
                SliderFormat.SPEED,
                hits,
                editable);
        TuningWidgets.toggleRow(x, w, row + 3 * step, "SAFE LANDING", FxConfig.ENABLE_SAFE_LANDING, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "LANDING MARGIN",
                FxConfig.SAFE_LANDING_MARGIN,
                1.0,
                v -> String.format(Locale.ROOT, "%.1f blk", v),
                hits,
                true);
        PanelDraw.popBlock();
        return top + height;
    }
}
