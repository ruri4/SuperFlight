package one.ruri.superflight.client.ui;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.audio.SoundPreviews;
import one.ruri.superflight.client.render.EffectOffsets;
import one.ruri.superflight.config.client.SoundSettings;

public final class EffectsPage {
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
    static String selected = "afterburner";
    private static final float VISIBLE_BOTTOM = 364.0F;
    private static final float SCROLLBAR_X = 710.0F;
    private static final float SCROLLBAR_W = 4.0F;
    private static float scrollY;
    private static float maxScroll;
    private static boolean scrollDragging;

    private EffectsPage() {}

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
        EffectParamRows.renderParams(hits);
        renderSoundGroup(hits);
        ContrailRows.renderContrailGroup(hits);
    }

    private static float contentBottom() {
        float paramsHeight =
                EffectParamRows.boxHeight(EffectParamRows.rowsFor(selected).size() + 1);
        float soundHeight = 111.0F;
        float contrailHeight = 39.0F;
        float rightBottom = 57.0F + paramsHeight + 8.0F + soundHeight + 8.0F + contrailHeight;
        float leftBottom = 57.0F + EffectParamRows.boxHeight(EffectOffsets.EFFECTS.size());
        return Math.max(leftBottom, rightBottom);
    }

    private static void drawScrollbar(List<PanelHit> hits) {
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

    private static void renderSoundGroup(List<PanelHit> hits) {
        String id = selected;
        float paramsHeight =
                EffectParamRows.boxHeight(EffectParamRows.rowsFor(id).size() + 1);
        float top = 57.0F + paramsHeight + 8.0F;
        float rows = 5.0F;
        float rowH = 18.0F;
        float height = 16.0F + rows * rowH + 5.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.11F, 0.18F), 8.0F)) {
            PanelShapes.box(230.0F, top, 476.0F, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
            EffectParamRows.header(230.0F, top, 476.0F, "THIRD PERSON SOUND", null);
            float rowTop = top + 4.0F + 12.0F;
            SettingsSliders.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop,
                    hits,
                    "volRemoteMaster",
                    SoundSettings.REMOTE_MASTER_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.REMOTE_MASTER_VOLUME, v),
                    SoundPreviews::remoteMaster);
            SettingsSliders.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + rowH,
                    hits,
                    "volRemoteBoom",
                    SoundSettings.REMOTE_BOOM_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.REMOTE_BOOM_VOLUME, v),
                    SoundPreviews::remoteBoomPass);
            SettingsSliders.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + 2.0F * rowH,
                    hits,
                    "volRemoteAir",
                    SoundSettings.REMOTE_AIR_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.REMOTE_AIR_VOLUME, v),
                    SoundPreviews::remoteAir);
            SettingsSliders.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + 3.0F * rowH,
                    hits,
                    "volRemoteSuper",
                    SoundSettings.REMOTE_SUPER_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.REMOTE_SUPER_VOLUME, v),
                    SoundPreviews::remoteSuper);
            SettingsSliders.thirdPersonVolumeRow(
                    230.0F,
                    476.0F,
                    rowTop + 4.0F * rowH,
                    hits,
                    "volRemoteOd",
                    SoundSettings.REMOTE_OD_VOLUME.get(),
                    4.0,
                    v -> FxConfig.setValue(SoundSettings.REMOTE_OD_VOLUME, v),
                    SoundPreviews::remoteOdPass);
            PanelDraw.popBlock();
        }
    }

    private static void renderList(List<PanelHit> hits) {
        List<EffectOffsets.Entry> effects = EffectOffsets.EFFECTS;
        float height = EffectParamRows.boxHeight(effects.size());
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            PanelShapes.box(14.0F, 57.0F, 206.0F, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
            EffectParamRows.header(14.0F, 57.0F, 206.0F, "EFFECTS", null);

            for (int i = 0; i < effects.size(); i++) {
                EffectOffsets.Entry entry = effects.get(i);
                float rowTop = 57.0F + EffectParamRows.boxRowStart() + i * 21.0F;
                boolean active = entry.id().equals(selected);
                if (active) {
                    PanelDraw.fill(14.0F, rowTop, 206.0F, 21.0F, PanelPalette.PALE);
                    PanelDraw.fill(14.0F, rowTop, 2.0F, 21.0F, PanelPalette.BLUE);
                }

                PanelDraw.text(
                        name(entry),
                        23.0F + (active ? 4.0F : 0.0F),
                        rowTop + 14.0F,
                        6.9F,
                        active ? PanelPalette.BLUE : PanelPalette.INK2,
                        0.08F);
                String id = entry.id();
                boolean shown = EffectOffsets.visible(id);
                float toggleW = 34.0F;
                float toggleH = 15.0F;
                float toggleX = 220.0F - toggleW - 4.0F;
                float toggleY = rowTop + 3.0F;
                PanelDraw.fill(toggleX, toggleY, toggleW, toggleH, shown ? PanelPalette.BLUE : PanelPalette.PALE);
                PanelDraw.textCenter(
                        shown ? "ON" : "OFF",
                        toggleX + toggleW * 0.5F,
                        toggleY + toggleH * 0.5F + 2.0F,
                        5.2F,
                        shown ? PanelPalette.tone().onAccent() : PanelPalette.INK2,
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

    static boolean isDragging() {
        return EffectParamRows.draggingRow >= 0 || ContrailRows.draggingContrail;
    }

    static void release() {
        if (EffectParamRows.draggingRow >= 0) {
            EffectParamRows.draggingRow = -1;
            EffectOffsets.flush();
        }

        if (ContrailRows.draggingContrail) {
            ContrailRows.draggingContrail = false;
            FxConfig.saveClient();
        }
    }

    public static void dragOnPage(float logicalX) {
        if (ContrailRows.draggingContrail) {
            ContrailRows.dragContrail(logicalX);
        } else {
            EffectParamRows.drag(logicalX, selected);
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
}
