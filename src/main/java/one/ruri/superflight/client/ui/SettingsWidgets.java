package one.ruri.superflight.client.ui;

import java.util.List;
import java.util.function.IntConsumer;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.audio.VoiceCallout;

/** Shared layout and control drawing helpers for settings pages. */
final class SettingsWidgets {
    private SettingsWidgets() {}

    static float boxHeight(int rows) {
        return 16.0F + rows * 21.0F + 5.0F;
    }

    static float compactBoxHeight(int rows) {
        return 16.0F + rows * 18.0F + 5.0F;
    }

    static float boxRowStart() {
        return 16.0F;
    }

    static void box(float x, float top, float width, float height, String section) {
        box(x, top, width, height, section, 0.0F);
    }

    static void box(float x, float top, float width, float height, String section, float ruleInset) {
        PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        float fontSize = 6.2F;
        float tracking = 0.26F;
        PanelDraw.text(sectTitle(section), x + 9.0F, top + 4.0F + 8.0F, fontSize, PanelPalette.MUTED, tracking);
        float labelWidth = PanelDraw.textWidth(sectTitle(section), fontSize, tracking);
        float ruleLeft = x + 9.0F + labelWidth + 6.0F;
        PanelShapes.hline(ruleLeft, top + 4.0F + 6.0F, x + width - 9.0F - ruleInset - ruleLeft, PanelPalette.LINE);
    }

    static void previewChip(float rightX, float boxTop, List<PanelHit> hits) {
        float width = 34.0F;
        float x = rightX - width;
        float y = boxTop + 4.0F + 1.0F;
        boolean hover = PanelDraw.inside(x, y, width, 12.0F);
        PanelShapes.box(
                x,
                y,
                width,
                12.0F,
                2.0F,
                hover ? PanelPalette.PALE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter("TEST", x + width * 0.5F, y + 8.6F, 4.8F, PanelPalette.BLUE, 0.04F);
        hits.add(new PanelHit(x, y, width, 12.0F, () -> {
            PanelSounds.click();
            VoiceCallout.previewVoice();
        }));
    }

    private static String sectTitle(String section) {
        return switch (section) {
            case "display" -> "DISPLAY";
            case "settings" -> "SETTINGS";
            case "audio" -> "VOLUME";
            case "remoteAudio" -> "REMOTE SOUND";
            case "keys" -> "KEY BINDINGS";
            case "flight" -> "FLIGHT CONTROLS";
            case "sfx" -> "SOUND";
            case "system" -> "SETTINGS";
            default -> "SURVIVAL RULES";
        };
    }

    static void row(
            float boxX, float boxWidth, float rowTop, String key, String chip, SettingsWidgets.ControlPainter painter) {
        float labelX = boxX + 9.0F;
        PanelDraw.text(labelName(key), labelX, rowTop + 14.0F, 6.9F, PanelPalette.INK2, 0.08F);
        float after = labelX + PanelDraw.textWidth(labelName(key), 6.9F, 0.08F) + 6.0F;
        if (chip != null) {
            keyChip(after, rowTop, chip, PanelPalette.BLUE);
        }

        painter.paint(0);
    }

    static String labelName(String key) {
        return switch (key) {
            case "hud" -> "HUD";
            case "horizonGuide" -> "HORIZON GUIDE";
            case "jetpackBuild" -> "JETPACK BUILD";
            case "hideHand" -> "HIDE HAND";
            case "unit" -> "SPEED UNIT";
            case "jetpack" -> "SUPERSONIC JETPACK";
            case "contrail" -> "CONTRAIL";
            case "chunkSkip" -> "CHUNK SKIP";
            case "chunkSkipLod" -> "LOD COLLISION IN SKIP";
            case "fxPreview" -> "EFFECT PREVIEW";
            case "sensitivity" -> "STICK SENSITIVITY";
            case "volMaster" -> "MASTER";
            case "volWindPush" -> "WIND · PUSH";
            case "volWindMax" -> "WIND · SUPERSONIC";
            case "volWindOd" -> "WIND · OVERDRIVE";
            case "volBoostBoom" -> "BOOST BOOM";
            case "volCrossing" -> "MACH 1 BOOM";
            case "voice" -> "VOICE";
            case "alarm" -> "ALARMS";
            case "sonic" -> "ALL SOUNDS";
            case "volRemoteMaster" -> "OBSERVER VOLUME";
            case "volRemoteBoom" -> "REMOTE BOOM";
            case "volRemoteOd" -> "REMOTE OD LOOP";
            case "volRemoteFlight" -> "REMOTE FLIGHT";
            case "volRemoteAir" -> "AIRFLOW";
            case "volRemoteSub" -> "SUBSONIC";
            case "volRemoteSuper" -> "SUPERSONIC";
            case "cruiseEdge" -> "CRUISE EDGE";
            case "odBoom" -> "OD BOOM";
            case "cooldown" -> "COOLDOWN";
            case "panel" -> "PANEL UI";
            case "engine" -> "JET ENGINE";
            case "resetHud" -> "RESET HUD";
            default -> key;
        };
    }

    private static void keyChip(float x, float rowTop, String text, int color) {
        float width = PanelDraw.textWidth(text, 5.2F, 0.06F) + 6.0F;
        PanelShapes.box(x, rowTop + 6.5F, width, 9.0F, 0.0F, 0, PanelPalette.LINE, 1.0F);
        PanelDraw.text(text, x + 3.0F, rowTop + 13.5F, 5.2F, PanelPalette.FAINT, 0.06F);
    }

    static void toggle(float rightX, float rowTop, boolean on, boolean enabled, List<PanelHit> hits, Runnable action) {
        String state = on ? "ON" : "OFF";
        PanelDraw.textRight(
                state,
                rightX - 32.0F,
                rowTop + 14.0F,
                5.6F,
                enabled ? (on ? PanelPalette.BLUE : PanelPalette.FAINT) : PanelPalette.FAINT,
                0.12F);
        float boxX = rightX - 24.0F;
        float boxY = rowTop + 6.0F;
        PanelShapes.box(
                boxX,
                boxY,
                24.0F,
                12.0F,
                0.0F,
                on ? PanelPalette.BLUE : PanelPalette.SURFACE,
                enabled ? PanelPalette.LINE_BLUE : PanelPalette.LINE,
                1.0F);
        PanelDraw.fill(boxX + (on ? 13.0F : 1.0F), boxY + 1.0F, 8.0F, 10.0F, on ? -1 : PanelPalette.FAINT);
        if (enabled) {
            hits.add(new PanelHit(boxX - 34.0F, boxY - 4.0F, 58.0F, 20.0F, () -> {
                PanelSounds.switchValue();
                action.run();
            }));
        }
    }

    static void segmented(
            float rightX, float rowTop, String[] labels, int active, List<PanelHit> hits, IntConsumer onPick) {
        float cellWidthsTotal = 0.0F;
        float[] widths = new float[labels.length];

        for (int i = 0; i < labels.length; i++) {
            widths[i] = PanelDraw.textWidth(labels[i], 5.8F, 0.08F) + 14.0F;
            cellWidthsTotal += widths[i];
        }

        float x = rightX - cellWidthsTotal;
        float top = rowTop + 3.0F;
        PanelShapes.box(x, top, cellWidthsTotal, 16.0F, 0.0F, PanelPalette.SURFACE, PanelPalette.LINE_BLUE, 1.0F);

        for (int i = 0; i < labels.length; i++) {
            int index = i;
            if (i == active) {
                PanelDraw.fill(x, top, widths[i], 16.0F, PanelPalette.BLUE);
            }

            PanelDraw.textCenter(
                    labels[i],
                    x + widths[i] * 0.5F,
                    top + 10.5F,
                    5.8F,
                    i == active ? PanelPalette.tone().onAccent() : PanelPalette.MUTED,
                    0.08F);
            if (i != active) {
                hits.add(new PanelHit(x, top, widths[i], 16.0F, () -> {
                    PanelSounds.switchValue();
                    onPick.accept(index);
                }));
            }

            x += widths[i];
            if (i > 0 && i < labels.length) {
                PanelShapes.vline(x, top, 16.0F, PanelPalette.LINE_BLUE);
            }
        }
    }

    private static void button(
            float rightX, float rowTop, String label, List<PanelHit> hits, Runnable action, float width) {
        float height = 16.0F;
        float x = rightX - width;
        float y = rowTop + 2.5F;
        boolean hover = PanelDraw.inside(x, y, width, height);
        PanelShapes.box(
                x,
                y,
                width,
                height,
                0.0F,
                hover ? PanelPalette.PALE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter(label, x + width * 0.5F, y + 10.5F, 5.8F, PanelPalette.BLUE, 0.08F);
        hits.add(new PanelHit(x, y, width, height, () -> {
            PanelSounds.click();
            action.run();
        }));
    }

    static void previewMini(float x, float rowTop, List<PanelHit> hits, Runnable preview) {
        float w = 24.0F;
        float h = 11.0F;
        float y = rowTop + 4.0F;
        boolean hover = PanelDraw.inside(x, y, w, h);
        PanelShapes.box(
                x, y, w, h, 2.0F, hover ? PanelPalette.PALE : PanelPalette.SURFACE, PanelPalette.LINE_BLUE, 1.0F);
        PanelDraw.textCenter("TEST", x + w * 0.5F, y + 7.8F, 4.2F, PanelPalette.BLUE, 0.0F);
        hits.add(new PanelHit(x, y, w, h, () -> {
            PanelSounds.click();
            preview.run();
        }));
    }

    static void resetChip(float rightX, float rowTop, List<PanelHit> hits, Runnable action) {
        float width = 22.0F;
        float x = rightX - width;
        float y = rowTop + 4.0F;
        boolean hover = PanelDraw.inside(x, y, width, 11.0F);
        PanelShapes.box(
                x,
                y,
                width,
                11.0F,
                2.0F,
                hover ? PanelPalette.PALE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter("DEF", x + width * 0.5F, y + 7.8F, 4.4F, PanelPalette.BLUE, 0.0F);
        hits.add(new PanelHit(x, y, width, 11.0F, () -> {
            PanelSounds.switchValue();
            action.run();
        }));
    }

    interface ControlPainter {
        void paint(int index);
    }
}
