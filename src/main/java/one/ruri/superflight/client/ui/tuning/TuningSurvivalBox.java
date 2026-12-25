package one.ruri.superflight.client.ui.tuning;

import java.util.List;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.ui.draw.PanelDraw;
import one.ruri.superflight.client.ui.draw.PanelHit;
import one.ruri.superflight.config.SurvivalConfig;

final class TuningSurvivalBox {
    private TuningSurvivalBox() {}

    static float survival(List<PanelHit> hits, float top) {
        boolean canEditServer = Minecraft.getInstance().getSingleplayerServer() != null;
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
        TuningToggleRows.toggleRow(x, w, row, "SURVIVAL MODE", SurvivalConfig.SURVIVAL_ENABLED, hits, canEditServer);
        TuningToggleRows.toggleRow(
                x, w, row + step, "DROP CORE ON DEATH", SurvivalConfig.DROP_CORE_ON_DEATH, hits, canEditServer);
        TuningSliders.intSlider(
                x,
                w,
                row + 2 * step,
                "MAX MK LEVEL",
                SurvivalConfig.MAX_MK_LEVEL,
                1.0,
                v -> "MK-" + (int) v,
                hits,
                canEditServer);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 3 * step,
                "FUEL RATE",
                SurvivalConfig.FUEL_RATE_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 4 * step,
                "HEAT RATE",
                SurvivalConfig.HEAT_RATE_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 5 * step,
                "COOLING RATE",
                SurvivalConfig.COOLING_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningSliders.doubleSlider(
                x,
                w,
                row + 6 * step,
                "XP COST MULT",
                SurvivalConfig.XP_COST_MULTIPLIER,
                2.0,
                TuningWidgets::fmtMult,
                hits,
                canEditServer);
        TuningToggleRows.toggleRow(
                x, w, row + 7 * step, "NATURAL REFUEL", SurvivalConfig.NATURAL_REFUEL_ENABLED, hits, canEditServer);
        PanelDraw.popBlock();
        return top + height;
    }
}
