package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.survival.OperatorCheat;
import one.ruri.superflight.survival.OperatorClientState;
import one.ruri.superflight.survival.OperatorControls;
import one.ruri.superflight.survival.SurvivalConfig;
import one.ruri.superflight.survival.SurvivalNetwork;

public final class ControlPanelPageFive {
    private static final float VISIBLE_TOP = 49.0F;
    private static final float VISIBLE_BOTTOM = 364.0F;
    private static final int SPEED_ROWS = 9;
    private static final int PHYSICS_ROWS = 8;
    private static final int HOVER_ROWS = 6;
    private static final int OVERDRIVE_ROWS = 9;
    private static final int HANDLING_ROWS = 9;
    private static final int CAMERA_ROWS = 6;
    private static final int SURVIVAL_ROWS = 8;
    private static final int CHUNK_SKIP_ROWS = 2;
    private static final int RADAR_ROWS = 10;
    private static final int HORIZON_ROWS = 9;
    private static final int CHEAT_ROWS = OperatorCheat.values().length;
    private static final String LOCKED = "OP ONLY";

    private ControlPanelPageFive() {}

    static void render(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
        if (!FxConfig.SPEC.isLoaded()) {
            return;
        }

        float leftBottom = OperatorClientState.operator()
                ? columnBottom(CHEAT_ROWS, SPEED_ROWS, PHYSICS_ROWS, HOVER_ROWS, CHUNK_SKIP_ROWS, RADAR_ROWS)
                : columnBottom(SPEED_ROWS, PHYSICS_ROWS, HOVER_ROWS, CHUNK_SKIP_ROWS, RADAR_ROWS);
        float contentBottom = Math.max(
                        leftBottom,
                        columnBottom(OVERDRIVE_ROWS, HANDLING_ROWS, CAMERA_ROWS, HORIZON_ROWS, SURVIVAL_ROWS))
                + 6.0F;
        TuningWidgets.updateMaxScroll(contentBottom);
        int hitStart = hits.size();
        float sy = TuningWidgets.scrollY();
        graphics.enableScissor(
                (int) Math.floor(PanelDraw.sx(0.0F)), (int) Math.floor(PanelDraw.sy(VISIBLE_TOP)),
                (int) Math.ceil(PanelDraw.sx(720.0F)), (int) Math.ceil(PanelDraw.sy(VISIBLE_BOTTOM)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(0.0F, -sy * PanelDraw.scale());

        try {
            renderLeft(hits);
            renderRight(hits);
        } finally {
            graphics.pose().popMatrix();
            graphics.disableScissor();
        }

        cropHits(hits, hitStart, sy);
        TuningWidgets.drawScrollbar(hits);
    }

    private static float columnBottom(int... rows) {
        float bottom = TuningWidgets.TOP;
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) {
                bottom += TuningWidgets.SECTION_GAP;
            }

            bottom += TuningWidgets.boxHeight(rows[i]);
        }

        return bottom;
    }

    private static void renderLeft(List<PanelHit> hits) {
        float top = TuningWidgets.TOP;
        if (OperatorClientState.operator()) {
            top = cheats(hits, top) + TuningWidgets.SECTION_GAP;
        }
        top = speedStages(hits, top) + TuningWidgets.SECTION_GAP;
        top = thrustPhysics(hits, top) + TuningWidgets.SECTION_GAP;
        top = hoverLaunch(hits, top) + TuningWidgets.SECTION_GAP;
        top = chunkSkip(hits, top) + TuningWidgets.SECTION_GAP;
        radar(hits, top);
    }

    private static void renderRight(List<PanelHit> hits) {
        float top = TuningWidgets.TOP;
        top = overdrive(hits, top) + TuningWidgets.SECTION_GAP;
        top = handlingBrakes(hits, top) + TuningWidgets.SECTION_GAP;
        top = cameraFov(hits, top) + TuningWidgets.SECTION_GAP;
        top = horizon(hits, top) + TuningWidgets.SECTION_GAP;
        survival(hits, top);
    }

    private static float cheats(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(CHEAT_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.01F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float row = TuningWidgets.box(x, top, w, height, "OPERATOR CHEATS", "UNTIL LOGOUT", null, hits);
        for (OperatorCheat cheat : OperatorCheat.values()) {
            TuningWidgets.switchRow(
                    x,
                    w,
                    row + cheat.ordinal() * TuningWidgets.ROW_H,
                    cheat.title().toUpperCase(Locale.ROOT),
                    OperatorClientState.cheat(cheat),
                    () -> SurvivalNetwork.sendAction(OperatorControls.TOGGLE_CHEAT + cheat.ordinal()),
                    hits);
        }
        PanelDraw.popBlock();
        return top + height;
    }

    private static Runnable tuningReset(ConfigSpec.ConfigValue<?>... values) {
        return OperatorClientState.tuningLocked() ? null : () -> resetAll(values);
    }

    private static float speedStages(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(SPEED_ROWS);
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
                tuningReset(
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

    private static float thrustPhysics(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(PHYSICS_ROWS);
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
                tuningReset(
                        FxConfig.THRUST_PUSH_N,
                        FxConfig.THRUST_MAX_N,
                        FxConfig.THRUST_OVERDRIVE_N,
                        FxConfig.MASS_KG,
                        FxConfig.DRAG_AREA_M2,
                        FxConfig.GRAVITY_MS,
                        FxConfig.DRAG_DELAY_TICKS,
                        FxConfig.GLIDE_DAMPING_PCT),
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
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "GLIDE DAMPING",
                FxConfig.GLIDE_DAMPING_PCT,
                1.0,
                v -> String.format(Locale.ROOT, "%.1f%%/s", v),
                hits,
                editable);
        PanelDraw.popBlock();
        return top + height;
    }

    private static float hoverLaunch(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(HOVER_ROWS);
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
                tuningReset(
                        FxConfig.HOVER_SPEED,
                        FxConfig.HOVER_SPRINT_MULT,
                        FxConfig.CRUISE_LAUNCH_SPEED,
                        FxConfig.STALL_SPEED,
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
        TuningWidgets.doubleSlider(
                x, w, row + 3 * step, "STALL SPEED", FxConfig.STALL_SPEED, 1.5, SliderFormat.SPEED, hits, editable);
        TuningWidgets.toggleRow(x, w, row + 4 * step, "SAFE LANDING", FxConfig.ENABLE_SAFE_LANDING, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "LANDING MARGIN",
                FxConfig.SAFE_LANDING_MARGIN,
                1.0,
                v -> String.format(Locale.ROOT, "%.1f blk", v),
                hits,
                true);
        PanelDraw.popBlock();
        return top + height;
    }

    private static float chunkSkip(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(CHUNK_SKIP_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.10F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "CHUNK SKIP",
                null,
                () -> resetAll(FxConfig.CHUNK_SKIP_EXIT_SPEED, FxConfig.CHUNK_SKIP_EXIT_HOLD_TICKS),
                hits);
        TuningWidgets.doubleSlider(
                x,
                w,
                row,
                "SKIP EXIT SPEED",
                FxConfig.CHUNK_SKIP_EXIT_SPEED,
                1.0,
                new SliderFormat.Speed("OFF", SliderFormat.KMH),
                hits,
                true);
        TuningWidgets.intSlider(
                x,
                w,
                row + step,
                "SKIP EXIT DELAY",
                FxConfig.CHUNK_SKIP_EXIT_HOLD_TICKS,
                1.5,
                SliderFormat.SECONDS,
                hits,
                true);
        PanelDraw.popBlock();
        return top + height;
    }

    private static float radar(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(RADAR_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.12F, 0.18F), 8.0F)) {
            return top + height;
        }

        float x = TuningWidgets.COL_A_X;
        float w = TuningWidgets.COL_W;
        float step = TuningWidgets.ROW_H;
        float row = TuningWidgets.box(
                x,
                top,
                w,
                height,
                "RADAR HSD",
                null,
                () -> resetAll(
                        FxConfig.ENABLE_RADAR,
                        FxConfig.RADAR_ALWAYS_SHOW,
                        FxConfig.RADAR_CORNER,
                        FxConfig.RADAR_SIZE,
                        FxConfig.RADAR_OPACITY,
                        FxConfig.RADAR_RANGE_SCALE,
                        FxConfig.RADAR_TERRAIN,
                        FxConfig.RADAR_BLIPS,
                        FxConfig.RADAR_COORDINATES,
                        FxConfig.RADAR_RANGE_LABEL),
                hits);
        TuningWidgets.toggleRow(x, w, row, "RADAR", FxConfig.ENABLE_RADAR, hits, true);
        TuningWidgets.toggleRow(x, w, row + step, "ON GROUND", FxConfig.RADAR_ALWAYS_SHOW, hits, true);
        TuningWidgets.enumRow(
                x,
                w,
                row + 2 * step,
                "CORNER",
                FxConfig.RADAR_CORNER,
                corner -> switch (corner) {
                    case TOP_RIGHT -> "TOP RIGHT";
                    case TOP_LEFT -> "TOP LEFT";
                    case BOTTOM_RIGHT -> "BTM RIGHT";
                    case BOTTOM_LEFT -> "BTM LEFT";
                },
                hits,
                true);
        TuningWidgets.intSlider(
                x, w, row + 3 * step, "SIZE", FxConfig.RADAR_SIZE, 1.0, v -> (int) v + "px", hits, true);
        TuningWidgets.doubleSlider(
                x, w, row + 4 * step, "OPACITY", FxConfig.RADAR_OPACITY, 1.0, SliderFormat.PERCENT, hits, true);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "RANGE SCALE",
                FxConfig.RADAR_RANGE_SCALE,
                1.2,
                v -> String.format(Locale.ROOT, "%.2fx", v),
                hits,
                true);
        TuningWidgets.toggleRow(x, w, row + 6 * step, "TERRAIN TAWS", FxConfig.RADAR_TERRAIN, hits, true);
        TuningWidgets.toggleRow(x, w, row + 7 * step, "PILOT BLIPS", FxConfig.RADAR_BLIPS, hits, true);
        TuningWidgets.toggleRow(x, w, row + 8 * step, "COORDINATES", FxConfig.RADAR_COORDINATES, hits, true);
        TuningWidgets.toggleRow(x, w, row + 9 * step, "RANGE LABEL", FxConfig.RADAR_RANGE_LABEL, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    private static float overdrive(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(OVERDRIVE_ROWS);
        if (!PanelDraw.pushBlock(PanelDraw.pageBlock(0.03F, 0.18F), 8.0F)) {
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
                "OVERDRIVE",
                editable ? null : LOCKED,
                tuningReset(
                        FxConfig.STAGE3_ACCEL_KMH_PER_SEC,
                        FxConfig.STAGE3_DURATION,
                        FxConfig.STAGE3_COOLDOWN,
                        FxConfig.STAGE3_CANCEL_COOLDOWN,
                        FxConfig.COAST_DRAG_MULTIPLIER,
                        FxConfig.AIR_THINNING_BLOCKS,
                        FxConfig.AIR_THINNING_START,
                        FxConfig.AIR_MIN_DENSITY,
                        FxConfig.BORDER_DASH),
                hits);
        TuningWidgets.doubleSlider(
                x, w, row, "OD ACCEL", FxConfig.STAGE3_ACCEL_KMH_PER_SEC, 2.2, TuningWidgets::fmtKmhS, hits, editable);
        TuningWidgets.intSlider(
                x, w, row + step, "OD DURATION", FxConfig.STAGE3_DURATION, 2.0, SliderFormat.SECONDS, hits, editable);
        TuningWidgets.intSlider(
                x,
                w,
                row + 2 * step,
                "OD COOLDOWN",
                FxConfig.STAGE3_COOLDOWN,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningWidgets.intSlider(
                x,
                w,
                row + 3 * step,
                "CANCEL COOLDOWN",
                FxConfig.STAGE3_CANCEL_COOLDOWN,
                2.0,
                SliderFormat.SECONDS,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 4 * step,
                "COAST DRAG",
                FxConfig.COAST_DRAG_MULTIPLIER,
                2.0,
                v -> v <= 0.001 ? "OFF" : TuningWidgets.fmtMult(v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "AIR THINNING",
                FxConfig.AIR_THINNING_BLOCKS,
                2.0,
                v -> v < 0.5 ? "OFF" : fmtBlocks(v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "THIN AIR STARTS",
                FxConfig.AIR_THINNING_START,
                2.5,
                ControlPanelPageFive::fmtBlocks,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "THINNEST AIR",
                FxConfig.AIR_MIN_DENSITY,
                2.0,
                SliderFormat.PERCENT_FINE,
                hits,
                editable);
        TuningWidgets.toggleRow(x, w, row + 8 * step, "BORDER DASH", FxConfig.BORDER_DASH, hits, true);
        PanelDraw.popBlock();
        return top + height;
    }

    private static String fmtBlocks(double v) {
        return String.format(Locale.ROOT, "%.0f blk", v);
    }

    private static float handlingBrakes(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(HANDLING_ROWS);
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
                editable ? null : LOCKED,
                tuningReset(
                        FxConfig.MANEUVER_PITCH_RATE,
                        FxConfig.MANEUVER_ROLL_RATE,
                        FxConfig.MANEUVER_YAW_RATE,
                        FxConfig.MANEUVER_VELOCITY_ALIGN,
                        FxConfig.ENABLE_TURN_ASSIST,
                        FxConfig.TURN_RATE,
                        FxConfig.TURN_SPEED_COST,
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
        TuningWidgets.toggleRow(x, w, row + 4 * step, "TURN ASSIST", FxConfig.ENABLE_TURN_ASSIST, hits, editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 5 * step,
                "TURN RATE",
                FxConfig.TURN_RATE,
                2.0,
                v -> String.format(Locale.ROOT, "%.0f deg/t", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 6 * step,
                "TURN SPEED COST",
                FxConfig.TURN_SPEED_COST,
                1.0,
                SliderFormat.PERCENT,
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 7 * step,
                "BRAKE DECAY",
                FxConfig.MANEUVER_BRAKE_DECAY,
                1.0,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        TuningWidgets.doubleSlider(
                x,
                w,
                row + 8 * step,
                "BRAKE LINEAR",
                FxConfig.MANEUVER_BRAKE_LINEAR,
                2.0,
                v -> String.format(Locale.ROOT, "%.3f", v),
                hits,
                editable);
        PanelDraw.popBlock();
        return top + height;
    }

    private static float cameraFov(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(CAMERA_ROWS);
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
                () -> resetAll(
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

    private static float horizon(List<PanelHit> hits, float top) {
        float height = TuningWidgets.boxHeight(HORIZON_ROWS);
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
                () -> resetAll(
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

    private static float survival(List<PanelHit> hits, float top) {
        boolean canEditServer =
                SurvivalConfig.SPEC.isLoaded() && Minecraft.getInstance().getSingleplayerServer() != null;
        Runnable reset = canEditServer
                ? () -> resetAll(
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
        float height = TuningWidgets.boxHeight(SURVIVAL_ROWS);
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

    private static void cropHits(List<PanelHit> hits, int hitStart, float sy) {
        int write = hitStart;

        for (int i = hitStart; i < hits.size(); i++) {
            PanelHit hit = hits.get(i);
            float y = hit.y() - sy;
            if (y + hit.height() <= VISIBLE_TOP || y >= VISIBLE_BOTTOM) {
                continue;
            }

            hits.set(write++, new PanelHit(hit.x(), y, hit.width(), hit.height(), hit.action()));
        }

        while (hits.size() > write) {
            hits.remove(hits.size() - 1);
        }
    }

    private static void resetAll(ConfigSpec.ConfigValue<?>... values) {
        for (ConfigSpec.ConfigValue<?> value : values) {
            resetOne(value);
        }
    }

    private static <T> void resetOne(ConfigSpec.ConfigValue<T> cfg) {
        cfg.set(cfg.getDefault());
    }

    static void scrollBy(double delta) {
        TuningWidgets.scrollBy(delta);
    }

    static boolean isScrollDragging() {
        return TuningWidgets.isScrollDragging();
    }

    static void dragScrollTo(float logicalY) {
        TuningWidgets.dragScrollTo(logicalY);
    }

    static void releaseScroll() {
        TuningWidgets.releaseScroll();
    }

    static boolean isDragging() {
        return TuningWidgets.isDragging();
    }

    static void drag(float logicalX) {
        TuningWidgets.drag(logicalX);
    }

    static void release() {
        TuningWidgets.release();
    }

    static void resetState() {
        TuningWidgets.resetState();
    }
}
