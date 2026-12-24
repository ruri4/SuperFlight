package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.Locale;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.config.client.CruiseSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.OverdriveSettings;
import one.ruri.superflight.config.client.PhysicsSettings;
import one.ruri.superflight.config.client.Stage3Settings;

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
                        PhysicsSettings.ACCEL_MULTIPLIER,
                        CruiseSettings.CRUISE_MAX,
                        CruiseSettings.CRUISE_ACCEL,
                        OverdriveSettings.STAGE1_MAX,
                        OverdriveSettings.STAGE2_MAX,
                        Stage3Settings.STAGE3_MAX,
                        GeneralSettings.ABSOLUTE_SPEED_LIMIT,
                        PhysicsSettings.DOWNSHIFT_DECEL_KMH_PER_SEC,
                        Stage3Settings.OVERDRIVE_ARM_RATIO),
                hits);
        TuningWidgets.doubleSlider(
                x,
                w,
                row,
                "ACCEL MULTIPLIER",
                PhysicsSettings.ACCEL_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + step,
                "CRUISE MAX SPEED",
                CruiseSettings.CRUISE_MAX,
                2.0,
                SliderFormat.SPEED,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "CRUISE ACCEL",
                CruiseSettings.CRUISE_ACCEL,
                2.5,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 3 * step,
                "PUSH MAX (STG 1)",
                OverdriveSettings.STAGE1_MAX,
                2.0,
                SliderFormat.SPEED,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "MAX CEILING (STG 2)",
                OverdriveSettings.STAGE2_MAX,
                2.2,
                SliderFormat.speedOr("AUTO"),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "OVERDRIVE CAP",
                Stage3Settings.STAGE3_MAX,
                3.0,
                SliderFormat.speedOr("UNCAP"),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "ABSOLUTE LIMIT",
                GeneralSettings.ABSOLUTE_SPEED_LIMIT,
                3.0,
                SliderFormat.speedOr("OFF"),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "DOWNSHIFT DECEL",
                PhysicsSettings.DOWNSHIFT_DECEL_KMH_PER_SEC,
                2.0,
                TuningWidgets::fmtKmhS,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 8 * step,
                "OD ARM RATIO",
                Stage3Settings.OVERDRIVE_ARM_RATIO,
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
                        PhysicsSettings.THRUST_PUSH_N,
                        PhysicsSettings.THRUST_MAX_N,
                        PhysicsSettings.THRUST_OVERDRIVE_N,
                        PhysicsSettings.MASS_KG,
                        PhysicsSettings.DRAG_AREA_M2,
                        PhysicsSettings.GRAVITY_MS,
                        ChunkSkipSettings.DRAG_DELAY_TICKS),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "PUSH THRUST", PhysicsSettings.THRUST_PUSH_N, 2.5, TuningWidgets::fmtNewton, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + step,
                "MAX THRUST",
                PhysicsSettings.THRUST_MAX_N,
                2.8,
                TuningWidgets::fmtNewton,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "OVERDRIVE THRUST",
                PhysicsSettings.THRUST_OVERDRIVE_N,
                2.8,
                TuningWidgets::fmtNewton,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 3 * step,
                "PILOT MASS",
                PhysicsSettings.MASS_KG,
                1.5,
                v -> String.format(Locale.ROOT, "%.0f kg", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "DRAG AREA",
                PhysicsSettings.DRAG_AREA_M2,
                2.5,
                v -> String.format(Locale.ROOT, "%.4f", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "GRAVITY",
                PhysicsSettings.GRAVITY_MS,
                1.5,
                v -> String.format(Locale.ROOT, "%.1f m/s2", v),
                hits,
                editable);
        TuningWidgets.intSlider(
                x,
                w,
                row + 6 * step,
                "COAST DELAY",
                ChunkSkipSettings.DRAG_DELAY_TICKS,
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
                        PhysicsSettings.HOVER_SPEED,
                        PhysicsSettings.HOVER_SPRINT_MULT,
                        PhysicsSettings.CRUISE_LAUNCH_SPEED,
                        PhysicsSettings.ENABLE_SAFE_LANDING,
                        PhysicsSettings.SAFE_LANDING_MARGIN),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "HOVER SPEED", PhysicsSettings.HOVER_SPEED, 2.0, SliderFormat.SPEED, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + step,
                "HOVER SPRINT MULT",
                PhysicsSettings.HOVER_SPRINT_MULT,
                1.0,
                TuningWidgets::fmtMult,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 2 * step,
                "LAUNCH SPEED",
                PhysicsSettings.CRUISE_LAUNCH_SPEED,
                2.0,
                SliderFormat.SPEED,
                hits,
                editable);
        TuningWidgets.toggleRow(x, w, row + 3 * step, "SAFE LANDING", PhysicsSettings.ENABLE_SAFE_LANDING, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "LANDING MARGIN",
                PhysicsSettings.SAFE_LANDING_MARGIN,
                1.0,
                v -> String.format(Locale.ROOT, "%.1f blk", v),
                hits,
                true);
        PanelDraw.popBlock();
        return top + height;
    }
}
