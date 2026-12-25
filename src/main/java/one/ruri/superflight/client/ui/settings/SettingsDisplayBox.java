package one.ruri.superflight.client.ui.settings;

import java.util.List;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.ui.draw.PanelDraw;
import one.ruri.superflight.client.ui.draw.PanelHit;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.client.world.lod.LodTerrain;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.*;

final class SettingsDisplayBox {
    private SettingsDisplayBox() {}

    // HorizonGuide ordinal is the segmented control option index matching its labels.
    @SuppressWarnings("EnumOrdinal")
    static void render(List<PanelHit> hits) {
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            SettingsWidgets.box(14.0F, 57.0F, 340.0F, SettingsWidgets.boxHeight(8), "display");
            float rowTop = 57.0F + SettingsWidgets.boxRowStart();
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop,
                    "hud",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop,
                            HudSettings.ENABLE_HUD.get(),
                            true,
                            hits,
                            () -> SettingsWidgets.setBoolean(HudSettings.ENABLE_HUD, !HudSettings.ENABLE_HUD.get())));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 21.0F,
                    "hideHand",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop + 21.0F,
                            EffectSettings.HIDE_HAND_FIRST_PERSON.get(),
                            true,
                            hits,
                            () -> SettingsWidgets.setBoolean(
                                    EffectSettings.HIDE_HAND_FIRST_PERSON,
                                    !EffectSettings.HIDE_HAND_FIRST_PERSON.get())));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 42.0F,
                    "unit",
                    null,
                    painters -> SettingsWidgets.segmented(
                            345.0F,
                            rowTop + 42.0F,
                            new String[] {"KPH", "MPH", "M/S"},
                            HudSettings.usingMps() ? 2 : (HudSettings.usingMph() ? 1 : 0),
                            hits,
                            index -> {
                                ConfigStore.set(
                                        HudSettings.SPEED_UNIT,
                                        index == 2
                                                ? HudSettings.SpeedUnit.MPS
                                                : (index == 1 ? HudSettings.SpeedUnit.MPH : HudSettings.SpeedUnit.KPH));
                                ConfigStore.save();
                            }));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 63.0F,
                    "jetpack",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop + 63.0F,
                            EffectSettings.JETPACK_ENABLED.get(),
                            true,
                            hits,
                            () -> SettingsWidgets.setBoolean(
                                    EffectSettings.JETPACK_ENABLED, !EffectSettings.JETPACK_ENABLED.get())));
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 84.0F,
                    "contrail",
                    null,
                    painters -> SettingsWidgets.toggle(
                            345.0F,
                            rowTop + 84.0F,
                            EffectSettings.ENABLE_CONTRAIL.get(),
                            true,
                            hits,
                            () -> SettingsWidgets.setBoolean(
                                    EffectSettings.ENABLE_CONTRAIL, !EffectSettings.ENABLE_CONTRAIL.get())));
            SettingsWidgets.row(14.0F, 340.0F, rowTop + 105.0F, "chunkSkip", null, painters -> {
                Minecraft mc = Minecraft.getInstance();
                boolean on = mc.level != null && ChunkSkipSettings.chunkSkipEnabled(mc.level);
                SettingsWidgets.toggle(345.0F, rowTop + 105.0F, on, true, hits, () -> {
                    Minecraft current = Minecraft.getInstance();
                    boolean next = current.level == null || !ChunkSkipSettings.chunkSkipEnabled(current.level);
                    ChunkSkipSettings.setChunkSkipForAll(next);
                    if (!next && current.player != null && ChunkSkip.isSkipping()) {
                        ServerBridge.current(current).syncPlayer(current.player);
                    }
                });
            });
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 126.0F,
                    "chunkSkipLod",
                    LodTerrain.isInstalled() ? null : "NO LOD",
                    painters -> {
                        boolean lod = LodTerrain.isInstalled();
                        SettingsWidgets.toggle(
                                345.0F,
                                rowTop + 126.0F,
                                lod && ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get(),
                                lod,
                                hits,
                                () -> {
                                    if (lod) {
                                        SettingsWidgets.setBoolean(
                                                ChunkSkipSettings.SKIP_SMART_LOD_PROBE,
                                                !ChunkSkipSettings.SKIP_SMART_LOD_PROBE.get());
                                    }
                                });
                    });
            SettingsWidgets.row(
                    14.0F,
                    340.0F,
                    rowTop + 147.0F,
                    "horizonGuide",
                    null,
                    painters -> SettingsWidgets.segmented(
                            345.0F,
                            rowTop + 147.0F,
                            new String[] {"OFF", "FAINT", "SUBTLE", "STRONG"},
                            HudSettings.HORIZON_GUIDE.get().ordinal(),
                            hits,
                            index -> {
                                ConfigStore.set(HudSettings.HORIZON_GUIDE, HudSettings.HorizonGuide.values()[index]);
                                ConfigStore.save();
                            }));
            PanelDraw.popBlock();
        }
    }
}
