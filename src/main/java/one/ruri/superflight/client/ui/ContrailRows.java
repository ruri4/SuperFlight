package one.ruri.superflight.client.ui;

import java.util.List;
import one.ruri.superflight.FxConfig;

/** Contrail duration slider row and drag state for page three. */
final class ContrailRows {
    private static final double CONTRAIL_MIN = 20.0;
    private static final double CONTRAIL_MAX = 300.0;
    private static final double CONTRAIL_DEFAULT = 90.0;
    static boolean draggingContrail;
    private static float contrailLeft;
    private static float contrailWidth;

    private ContrailRows() {}

    static void renderContrailGroup(List<PanelHit> hits) {
        float paramsHeight = EffectParamRows.boxHeight(
                EffectParamRows.rowsFor(EffectsPage.selected).size() + 1);
        float soundHeight = 111.0F;
        float top = 57.0F + paramsHeight + 8.0F + soundHeight + 8.0F;
        float rowH = 18.0F;
        float height = 16.0F + rowH + 5.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.11F, 0.18F), 8.0F)) {
            PanelShapes.box(230.0F, top, 476.0F, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
            EffectParamRows.header(230.0F, top, 476.0F, "CONTRAIL", "LOCAL + OBSERVERS");
            float rowTop = top + 4.0F + 12.0F;
            double value = FxConfig.SPEC.isLoaded() ? FxConfig.CONTRAIL_LIFETIME_SECONDS.get() : 90.0;
            PanelDraw.text("DURATION", 239.0F, rowTop + 14.0F, 6.9F, PanelPalette.INK2, 0.08F);
            float rightX = 697.0F;
            float ratio = (float) Math.max(0.0, Math.min(1.0, (value - 20.0) / 280.0));
            float valueWidth = 40.0F;
            float chip = 20.0F;
            float trackWidth = 150.0F;
            float trackLeft = rightX - chip - 5.0F - valueWidth - 5.0F - trackWidth;
            float trackY = rowTop + 9.5F;
            PanelDraw.fill(trackLeft, trackY, trackWidth, 2.0F, PanelPalette.TRACK_SOFT);
            PanelDraw.fill(trackLeft, trackY, trackWidth * ratio, 2.0F, PanelPalette.BLUE);
            PanelShapes.box(
                    trackLeft + trackWidth * ratio - 4.0F,
                    trackY - 3.0F,
                    8.0F,
                    8.0F,
                    4.0F,
                    -1,
                    PanelPalette.BLUE,
                    1.0F);
            PanelDraw.textRight(
                    String.format("%.0f s", value),
                    rightX - chip - 5.0F,
                    rowTop + 12.5F,
                    6.2F,
                    PanelPalette.INK2,
                    0.04F);
            EffectParamRows.resetChip(rightX, rowTop, hits, () -> {
                setContrailLifetime(90.0);
                if (FxConfig.SPEC.isLoaded()) {
                    FxConfig.saveClient();
                }
            });
            float fLeft = trackLeft;
            float fWidth = trackWidth;
            hits.add(new PanelHit(trackLeft - 4.0F, rowTop + 1.0F, trackWidth + 8.0F, 18.0F, () -> {
                draggingContrail = true;
                contrailLeft = fLeft;
                contrailWidth = fWidth;
                dragContrail(PanelDraw.mouseX());
            }));
            PanelDraw.popBlock();
        }
    }

    private static void setContrailLifetime(double seconds) {
        double clamped = Math.max(20.0, Math.min(300.0, Math.round(seconds)));
        if (FxConfig.SPEC.isLoaded()) {
            FxConfig.setValue(FxConfig.CONTRAIL_LIFETIME_SECONDS, clamped);
        }
    }

    static void dragContrail(float logicalX) {
        if (draggingContrail && !(contrailWidth <= 0.0F)) {
            float ratio = (float) Math.max(0.0, Math.min(1.0, (logicalX - contrailLeft) / contrailWidth));
            double seconds = 20.0 + ratio * 280.0;
            seconds = Math.round(seconds / 5.0) * 5.0;
            setContrailLifetime(seconds);
        }
    }
}
