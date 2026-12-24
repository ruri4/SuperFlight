package one.ruri.superflight.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.audio.SoundPreviews;
import one.ruri.superflight.client.render.EffectOffsets;

public final class ControlPanelPageThree {
    private static final float LEFT_X = 14.0F;
    private static final float RIGHT_X = 230.0F;
    private static final float LIST_W = 206.0F;
    private static final float RIGHT_W = 476.0F;
    private static final float TOP = 57.0F;
    private static final float ROW_H = 21.0F;
    private static final float BOX_PAD_TOP = 4.0F;
    private static final float HEADER_H = 12.0F;
    private static final float PAD_X = 9.0F;
    private static final float PAD_BOTTOM = 5.0F;
    private static String selected = "afterburner";
    private static final float VISIBLE_BOTTOM = 364.0F;
    private static final float SCROLLBAR_X = 710.0F;
    private static final float SCROLLBAR_W = 4.0F;
    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;
    private static final double CONTRAIL_MIN = 20.0;
    private static final double CONTRAIL_MAX = 300.0;
    private static final double CONTRAIL_DEFAULT = 90.0;
    private static int draggingRow = -1;
    private static double draggingMin;
    private static double draggingMax;
    private static int draggingComponent;
    private static float draggingLeft;
    private static float draggingWidth;
    private static boolean draggingContrail;
    private static float contrailLeft;
    private static float contrailWidth;

    private ControlPanelPageThree() {}

    static void render(GuiGraphicsExtractor graphics, List<PanelHit> hits) {
        if (!EffectOffsets.EFFECTS.isEmpty()) {
            if (indexOf(selected) < 0) {
                selected = EffectOffsets.EFFECTS.get(0).id();
            }

            maxScroll = Math.max(0.0F, contentBottom() - 364.0F);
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
    }

    private static void renderBody(List<PanelHit> hits) {
        renderList(hits);
        renderParams(hits);
        renderSoundGroup(hits);
        renderContrailGroup(hits);
    }

    private static float contentBottom() {
        float paramsHeight = boxHeight(rowsFor(selected).size() + 1);
        float soundHeight = 111.0F;
        float contrailHeight = 39.0F;
        float rightBottom = 57.0F + paramsHeight + 8.0F + soundHeight + 8.0F + contrailHeight;
        float leftBottom = 57.0F + boxHeight(EffectOffsets.EFFECTS.size());
        return Math.max(leftBottom, rightBottom);
    }

    private static void drawScrollbar(List<PanelHit> hits) {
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

    private static void renderSoundGroup(List<PanelHit> hits) {
        String id = selected;
        float paramsHeight = boxHeight(rowsFor(id).size() + 1);
        float top = 57.0F + paramsHeight + 8.0F;
        float rows = 5.0F;
        float rowH = 18.0F;
        float height = 16.0F + rows * rowH + 5.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.11F, 0.18F), 8.0F)) {
            PanelDraw.box(230.0F, top, 476.0F, height, 0.0F, PanelDraw.CARD, PanelDraw.LINE, 1.0F);
            header(230.0F, top, 476.0F, "THIRD PERSON SOUND", null);
            float rowTop = top + 4.0F + 12.0F;
            ControlPanelPageTwo.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop,
                    hits,
                    "volRemoteMaster",
                    FxConfig.REMOTE_MASTER_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.REMOTE_MASTER_VOLUME, v),
                    SoundPreviews::remoteMaster);
            ControlPanelPageTwo.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + rowH,
                    hits,
                    "volRemoteBoom",
                    FxConfig.REMOTE_BOOM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.REMOTE_BOOM_VOLUME, v),
                    SoundPreviews::remoteBoomPass);
            ControlPanelPageTwo.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + 2.0F * rowH,
                    hits,
                    "volRemoteAir",
                    FxConfig.REMOTE_AIR_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.REMOTE_AIR_VOLUME, v),
                    SoundPreviews::remoteAir);
            ControlPanelPageTwo.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + 3.0F * rowH,
                    hits,
                    "volRemoteSuper",
                    FxConfig.REMOTE_SUPER_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.REMOTE_SUPER_VOLUME, v),
                    SoundPreviews::remoteSuper);
            ControlPanelPageTwo.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + 4.0F * rowH,
                    hits,
                    "volRemoteOd",
                    FxConfig.REMOTE_OD_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(FxConfig.REMOTE_OD_VOLUME, v),
                    SoundPreviews::remoteOdPass);
            PanelDraw.popBlock();
        }
    }

    private static void renderContrailGroup(List<PanelHit> hits) {
        float paramsHeight = boxHeight(rowsFor(selected).size() + 1);
        float soundHeight = 111.0F;
        float top = 57.0F + paramsHeight + 8.0F + soundHeight + 8.0F;
        float rowH = 18.0F;
        float height = 16.0F + rowH + 5.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.11F, 0.18F), 8.0F)) {
            PanelDraw.box(230.0F, top, 476.0F, height, 0.0F, PanelDraw.CARD, PanelDraw.LINE, 1.0F);
            header(230.0F, top, 476.0F, "CONTRAIL", "LOCAL + OBSERVERS");
            float rowTop = top + 4.0F + 12.0F;
            double value = FxConfig.SPEC.isLoaded() ? FxConfig.CONTRAIL_LIFETIME_SECONDS.get() : 90.0;
            PanelDraw.text("DURATION", 239.0F, rowTop + 14.0F, 6.9F, PanelDraw.INK2, 0.08F);
            float rightX = 697.0F;
            float ratio = (float) Math.max(0.0, Math.min(1.0, (value - 20.0) / 280.0));
            float valueWidth = 40.0F;
            float chip = 20.0F;
            float trackWidth = 150.0F;
            float trackLeft = rightX - chip - 5.0F - valueWidth - 5.0F - trackWidth;
            float trackY = rowTop + 9.5F;
            PanelDraw.fill(trackLeft, trackY, trackWidth, 2.0F, PanelDraw.TRACK_SOFT);
            PanelDraw.fill(trackLeft, trackY, trackWidth * ratio, 2.0F, PanelDraw.BLUE);
            PanelDraw.box(
                    trackLeft + trackWidth * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelDraw.BLUE, 1.0F);
            PanelDraw.textRight(
                    String.format("%.0f s", value), rightX - chip - 5.0F, rowTop + 12.5F, 6.2F, PanelDraw.INK2, 0.04F);
            resetChip(rightX, rowTop, hits, () -> {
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

    private static void dragContrail(float logicalX) {
        if (draggingContrail && !(contrailWidth <= 0.0F)) {
            float ratio = (float) Math.max(0.0, Math.min(1.0, (logicalX - contrailLeft) / contrailWidth));
            double seconds = 20.0 + ratio * 280.0;
            seconds = Math.round(seconds / 5.0) * 5.0;
            setContrailLifetime(seconds);
        }
    }

    private static void renderList(List<PanelHit> hits) {
        List<EffectOffsets.Entry> effects = EffectOffsets.EFFECTS;
        float height = boxHeight(effects.size());
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            PanelDraw.box(14.0F, 57.0F, 206.0F, height, 0.0F, PanelDraw.CARD, PanelDraw.LINE, 1.0F);
            header(14.0F, 57.0F, 206.0F, "EFFECTS", null);

            for (int i = 0; i < effects.size(); i++) {
                EffectOffsets.Entry entry = effects.get(i);
                float rowTop = 57.0F + boxRowStart() + i * 21.0F;
                boolean active = entry.id().equals(selected);
                if (active) {
                    PanelDraw.fill(14.0F, rowTop, 206.0F, 21.0F, PanelDraw.PALE);
                    PanelDraw.fill(14.0F, rowTop, 2.0F, 21.0F, PanelDraw.BLUE);
                }

                PanelDraw.text(
                        name(entry),
                        23.0F + (active ? 4.0F : 0.0F),
                        rowTop + 14.0F,
                        6.9F,
                        active ? PanelDraw.BLUE : PanelDraw.INK2,
                        0.08F);
                String id = entry.id();
                boolean shown = EffectOffsets.visible(id);
                float toggleW = 34.0F;
                float toggleH = 15.0F;
                float toggleX = 220.0F - toggleW - 4.0F;
                float toggleY = rowTop + 3.0F;
                PanelDraw.fill(toggleX, toggleY, toggleW, toggleH, shown ? PanelDraw.BLUE : PanelDraw.PALE);
                PanelDraw.textCenter(
                        shown ? "ON" : "OFF",
                        toggleX + toggleW * 0.5F,
                        toggleY + toggleH * 0.5F + 2.0F,
                        5.2F,
                        shown ? PanelDraw.tone().onAccent() : PanelDraw.INK2,
                        0.05F);
                hits.add(new PanelHit(toggleX, toggleY, toggleW, toggleH, () -> {
                    PanelSounds.click();
                    EffectOffsets.toggleVisible(id);
                }));
                hits.add(new PanelHit(14.0F, rowTop, 206.0F, 21.0F, () -> {
                    PanelSounds.click();
                    selected = id;
                }));
            }

            PanelDraw.popBlock();
        }
    }

    private static List<ControlPanelPageThree.Row> rowsFor(String id) {
        List<ControlPanelPageThree.Row> rows = new ArrayList<>(6);
        rows.add(new ControlPanelPageThree.Row(
                "LEFT / RIGHT", 0, EffectOffsets.componentMin(id, 0), EffectOffsets.componentMax(id, 0), "%+.2f"));
        rows.add(new ControlPanelPageThree.Row(
                "FRONT / BACK", 1, EffectOffsets.componentMin(id, 1), EffectOffsets.componentMax(id, 1), "%+.2f"));
        rows.add(new ControlPanelPageThree.Row(
                "UP / DOWN", 2, EffectOffsets.componentMin(id, 2), EffectOffsets.componentMax(id, 2), "%+.2f"));
        if (EffectOffsets.scalable(id)) {
            rows.add(new ControlPanelPageThree.Row(
                    "SIZE", 3, EffectOffsets.componentMin(id, 3), EffectOffsets.componentMax(id, 3), "%.2f"));
        }

        if (EffectOffsets.lengthAdjustable(id)) {
            rows.add(new ControlPanelPageThree.Row(
                    "LENGTH", 4, EffectOffsets.componentMin(id, 4), EffectOffsets.componentMax(id, 4), "%.2f"));
        }

        if (EffectOffsets.spacingAdjustable(id)) {
            rows.add(new ControlPanelPageThree.Row(
                    "SPACING", 5, EffectOffsets.componentMin(id, 5), EffectOffsets.componentMax(id, 5), "%.2f"));
        }

        return rows;
    }

    private static void renderParams(List<PanelHit> hits) {
        String id = selected;
        List<ControlPanelPageThree.Row> rows = rowsFor(id);
        float height = boxHeight(rows.size() + 1);
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.06F, 0.18F), 8.0F)) {
            PanelDraw.box(230.0F, 57.0F, 476.0F, height, 0.0F, PanelDraw.CARD, PanelDraw.LINE, 1.0F);
            header(230.0F, 57.0F, 476.0F, "PARAMETERS", "LEFT/RIGHT · FRONT/BACK · UP/DOWN");
            float firstTop = 57.0F + boxRowStart();

            for (int i = 0; i < rows.size(); i++) {
                ControlPanelPageThree.Row row = rows.get(i);
                sliderRow(230.0F, 476.0F, firstTop + i * 21.0F, hits, row, id);
            }

            float resetTop = firstTop + rows.size() * 21.0F;
            button(
                    697.0F,
                    resetTop,
                    "RESET EFFECT",
                    hits,
                    () -> {
                        for (int component = 0; component <= 5; component++) {
                            EffectOffsets.setComponent(id, component, EffectOffsets.componentDefault(id, component));
                        }

                        EffectOffsets.flush();
                        ControlPanelScreen.showHint("Effect placement reset");
                    },
                    88.0F);
            button(599.0F, resetTop, "EDIT", hits, () -> EffectEditScreen.open(selected), 88.0F);
            PanelDraw.text(
                    "POSITION / SIZE / LENGTH / SPACING", 239.0F, resetTop + 14.0F, 6.2F, PanelDraw.MUTED, 0.06F);
            PanelDraw.popBlock();
        }
    }

    private static void sliderRow(
            float boxX, float boxWidth, float rowTop, List<PanelHit> hits, ControlPanelPageThree.Row row, String id) {
        float labelX = boxX + 9.0F;
        PanelDraw.text(row.label(), labelX, rowTop + 14.0F, 6.9F, PanelDraw.INK2, 0.08F);
        float rightX = boxX + boxWidth - 9.0F;
        double value = EffectOffsets.component(id, row.component());
        double span = Math.max(1.0E-4, row.max() - row.min());
        float ratio = (float) Math.max(0.0, Math.min(1.0, (value - row.min()) / span));
        float valueWidth = 40.0F;
        float chip = 20.0F;
        float trackWidth = 150.0F;
        float trackLeft = rightX - chip - 5.0F - valueWidth - 5.0F - trackWidth;
        float trackY = rowTop + 9.5F;
        PanelDraw.fill(trackLeft, trackY, trackWidth, 2.0F, PanelDraw.TRACK_SOFT);
        PanelDraw.fill(trackLeft, trackY, trackWidth * ratio, 2.0F, PanelDraw.BLUE);
        PanelDraw.box(trackLeft + trackWidth * ratio - 4.0F, trackY - 3.0F, 8.0F, 8.0F, 4.0F, -1, PanelDraw.BLUE, 1.0F);
        PanelDraw.textRight(
                String.format(row.format(), value), rightX - chip - 5.0F, rowTop + 12.5F, 6.2F, PanelDraw.INK2, 0.04F);
        resetChip(rightX, rowTop, hits, () -> {
            EffectOffsets.setComponent(id, row.component(), EffectOffsets.componentDefault(id, row.component()));
            EffectOffsets.flush();
        });
        float fLeft = trackLeft;
        float fWidth = trackWidth;
        double fMin = row.min();
        double fSpan = span;
        int component = row.component();
        hits.add(new PanelHit(trackLeft - 4.0F, rowTop + 1.0F, trackWidth + 8.0F, 18.0F, () -> {
            draggingRow = component;
            draggingComponent = component;
            draggingMin = fMin;
            draggingMax = fSpan;
            draggingLeft = fLeft;
            draggingWidth = fWidth;
            drag(PanelDraw.mouseX(), id);
        }));
    }

    private static void resetChip(float rightX, float rowTop, List<PanelHit> hits, Runnable action) {
        float width = 20.0F;
        float x = rightX - width;
        float y = rowTop + 3.0F;
        boolean hover = PanelDraw.inside(x, y, width, 13.0F);
        PanelDraw.box(x, y, width, 13.0F, 2.0F, hover ? PanelDraw.PALE : PanelDraw.SURFACE, PanelDraw.LINE_BLUE, 1.0F);
        PanelDraw.textCenter("DEF", x + width * 0.5F, y + 9.0F, 4.6F, PanelDraw.BLUE, 0.02F);
        hits.add(new PanelHit(x, y, width, 13.0F, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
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

    private static void header(float x, float top, float width, String label, String right) {
        float pixelSize = 6.2F;
        float tracking = 0.26F;
        PanelDraw.text(label, x + 9.0F, top + 4.0F + 8.0F, pixelSize, PanelDraw.MUTED, tracking);
        float left = x + 9.0F + PanelDraw.textWidth(label, pixelSize, tracking) + 6.0F;
        float rightEdge = x + width - 9.0F;
        if (right != null) {
            PanelDraw.textRight(right, x + width - 9.0F, top + 4.0F + 8.0F, 5.2F, PanelDraw.FAINT, 0.04F);
            rightEdge -= PanelDraw.textWidth(right, 5.2F, 0.04F) + 6.0F;
        }

        if (rightEdge > left) {
            PanelDraw.hline(left, top + 4.0F + 6.0F, rightEdge - left, PanelDraw.LINE);
        }
    }

    private static float boxHeight(int rows) {
        return 16.0F + rows * 21.0F + 5.0F;
    }

    private static float boxRowStart() {
        return 16.0F;
    }

    static boolean isDragging() {
        return draggingRow >= 0 || draggingContrail;
    }

    static void drag(float logicalX, String id) {
        if (draggingRow >= 0 && !(draggingWidth <= 0.0F)) {
            float ratio = (float) Math.max(0.0, Math.min(1.0, (logicalX - draggingLeft) / draggingWidth));
            double value = draggingMin + ratio * draggingMax;
            EffectOffsets.setComponent(id, draggingComponent, value);
        }
    }

    static void release() {
        if (draggingRow >= 0) {
            draggingRow = -1;
            EffectOffsets.flush();
        }

        if (draggingContrail) {
            draggingContrail = false;
            if (FxConfig.SPEC.isLoaded()) {
                FxConfig.saveClient();
            }
        }
    }

    public static void dragOnPage(float logicalX) {
        if (draggingContrail) {
            dragContrail(logicalX);
        } else {
            drag(logicalX, selected);
        }
    }

    private static String name(EffectOffsets.Entry entry) {
        return entry.name();
    }

    private static int indexOf(String id) {
        for (int i = 0; i < EffectOffsets.EFFECTS.size(); i++) {
            if (EffectOffsets.EFFECTS.get(i).id().equals(id)) {
                return i;
            }
        }

        return -1;
    }

    private record Row(String label, int component, double min, double max, String format) {}
}
