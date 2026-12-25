package one.ruri.superflight.client.ui.settings;

import java.util.List;
import one.ruri.superflight.client.audio.*;
import one.ruri.superflight.client.ui.draw.PanelDraw;
import one.ruri.superflight.client.ui.draw.PanelHit;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;

final class SettingsAudioBox {
    private SettingsAudioBox() {}

    static void render(List<PanelHit> hits) {
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.04F, 0.18F), 8.0F)) {
            SettingsWidgets.box(366.0F, 57.0F, 340.0F, SettingsWidgets.compactBoxHeight(15), "audio", 42.0F);
            SettingsWidgets.previewChip(697.0F, 57.0F, hits);
            float firstRow = 57.0F + SettingsWidgets.boxRowStart();
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow,
                    hits,
                    "volMaster",
                    SoundSettings.MASTER_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.MASTER_VOLUME, v),
                    SoundPreviews::master);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 18.0F,
                    hits,
                    "volWindPush",
                    SoundSettings.WIND_PUSH_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.WIND_PUSH_VOLUME, v),
                    SoundPreviews::windPush);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 36.0F,
                    hits,
                    "volWindMax",
                    SoundSettings.WIND_MAX_VOLUME_MULT.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.WIND_MAX_VOLUME_MULT, v),
                    SoundPreviews::windMax);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 54.0F,
                    hits,
                    "volWindOd",
                    SoundSettings.WIND_OD_VOLUME_MULT.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.WIND_OD_VOLUME_MULT, v),
                    SoundPreviews::windOverdrive);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 72.0F,
                    hits,
                    "volBoostBoom",
                    SoundSettings.BOOST_BOOM_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.BOOST_BOOM_VOLUME, v),
                    SoundPreviews::boostBoom);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 90.0F,
                    hits,
                    "volCrossing",
                    SoundSettings.CROSSING_BOOM_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.CROSSING_BOOM_VOLUME, v),
                    SoundPreviews::crossingBoom);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 108.0F,
                    hits,
                    "voice",
                    SoundSettings.VOICE_VOLUME.get(),
                    6.0,
                    v -> ConfigStore.set(SoundSettings.VOICE_VOLUME, v),
                    VoiceCallout::previewVoice);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 126.0F,
                    hits,
                    "alarm",
                    SoundSettings.ALARM_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.ALARM_VOLUME, v),
                    HeatAlarm::previewAlarm);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 144.0F,
                    hits,
                    "cruiseEdge",
                    SoundSettings.CRUISE_EDGE_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.CRUISE_EDGE_VOLUME, v),
                    SoundPreviews::cruiseEdge);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 162.0F,
                    hits,
                    "odBoom",
                    SoundSettings.OD_IGNITION_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.OD_IGNITION_VOLUME, v),
                    SoundPreviews::overdriveBoom);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 180.0F,
                    hits,
                    "cooldown",
                    SoundSettings.COOLDOWN_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.COOLDOWN_VOLUME, v),
                    SoundPreviews::cooldown);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 198.0F,
                    hits,
                    "panel",
                    SoundSettings.PANEL_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.PANEL_VOLUME, v),
                    SoundPreviews::panel);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 216.0F,
                    hits,
                    "engine",
                    SoundSettings.ENGINE_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.ENGINE_VOLUME, v),
                    SoundPreviews::engine);
            SettingsSliders.volumeRow(
                    366.0F,
                    340.0F,
                    firstRow + 234.0F,
                    hits,
                    "jetpackBuild",
                    SoundSettings.JETPACK_BUILD_VOLUME.get(),
                    4.0,
                    v -> ConfigStore.set(SoundSettings.JETPACK_BUILD_VOLUME, v),
                    SoundPreviews::jetpackBuild);
            SettingsWidgets.row(
                    366.0F,
                    340.0F,
                    firstRow + 252.0F,
                    "sonic",
                    null,
                    painters -> SettingsWidgets.toggle(
                            697.0F,
                            firstRow + 252.0F,
                            GeneralSettings.ENABLE_SOUND.get(),
                            true,
                            hits,
                            () -> SettingsWidgets.setBoolean(
                                    GeneralSettings.ENABLE_SOUND, !GeneralSettings.ENABLE_SOUND.get())));
            PanelDraw.popBlock();
        }
    }
}
