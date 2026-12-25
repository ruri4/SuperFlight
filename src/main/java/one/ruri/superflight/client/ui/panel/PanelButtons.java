package one.ruri.superflight.client.ui.panel;

import java.util.List;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.client.ui.settings.ThemeColorBox;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.config.client.HudSettings;
import one.ruri.superflight.survival.network.SurvivalNetwork;

/** Button rendering and hit registration for the control panel. */
final class PanelButtons {
    private final List<PanelHit> hits;

    PanelButtons(List<PanelHit> hits) {
        this.hits = hits;
    }

    void navButton(float x, float y, float size, String label, float pixelSize, boolean enabled, Runnable action) {
        boolean hover = enabled && PanelDraw.inside(x, y, size, size);
        if (PanelPalette.vanilla()) {
            PanelShapes.vanillaButton(x, y, size, size, hover, enabled);
        } else {
            PanelShapes.box(
                    x,
                    y,
                    size,
                    size,
                    0.0F,
                    enabled ? (hover ? PanelPalette.PALE : PanelPalette.SURFACE) : PanelPalette.PALE2,
                    enabled ? (hover ? PanelPalette.BLUE : PanelPalette.LINE_BLUE) : PanelPalette.LINE,
                    1.0F);
        }

        PanelDraw.textCenter(
                label,
                x + size * 0.5F,
                y + size * 0.5F + pixelSize * 0.35F,
                pixelSize,
                enabled ? (PanelPalette.vanilla() ? PanelPalette.INK : PanelPalette.BLUE) : PanelPalette.FAINT,
                0.0F);
        if (enabled && action != null) {
            this.hits.add(new PanelHit(x, y, size, size, action));
        }
    }

    static float styleCellWidth(HudSettings.UiStyle style) {
        return PanelDraw.textWidth(style.label(), 6.2F, 0.08F) + 12.0F;
    }

    void styleCell(float x, float y, float width, float height, HudSettings.UiStyle style) {
        String label = style.label();
        boolean on = UiSkin.style() == style;
        if (PanelPalette.vanilla()) {
            if (on) {
                PanelDraw.fill(x, y, width, height, PanelPalette.BLUE_STRONG);
                PanelShapes.stroke(x, y, width, height, -1);
            }

            PanelDraw.textCenter(
                    label,
                    x + width * 0.5F,
                    PanelDraw.centeredBaseline(y, height, 6.2F),
                    6.2F,
                    on ? -1 : PanelPalette.INK,
                    0.08F);
        } else {
            if (on) {
                PanelDraw.fill(x, y, width, height, PanelPalette.BLUE);
            }

            PanelDraw.textCenter(
                    label,
                    x + width * 0.5F,
                    PanelDraw.centeredBaseline(y, height, 6.2F),
                    6.2F,
                    on ? PanelPalette.tone().onAccent() : PanelPalette.MUTED,
                    0.08F);
        }

        if (!on) {
            this.hits.add(new PanelHit(x, y, width, height, () -> {
                PanelSounds.switchValue();
                UiSkin.set(style);
                ThemeColorBox.resetEditorState();
            }));
        }
    }

    void primaryButton(
            float x, float y, float width, float height, String label, float pixelSize, int action, boolean enabled) {
        boolean hover = enabled && PanelDraw.inside(x, y, width, height);
        if (PanelPalette.vanilla()) {
            PanelShapes.vanillaButton(x, y, width, height, hover, enabled);
        } else {
            PanelShapes.box(
                    x,
                    y,
                    width,
                    height,
                    0.0F,
                    enabled ? (hover ? PanelPalette.PALE : PanelPalette.SURFACE) : PanelPalette.PALE2,
                    enabled ? (hover ? PanelPalette.BLUE : PanelPalette.LINE_BLUE) : PanelPalette.LINE,
                    1.0F);
        }

        PanelDraw.textCenter(
                label,
                x + width * 0.5F,
                y + height * 0.5F + pixelSize * 0.35F,
                pixelSize,
                enabled ? (PanelPalette.vanilla() ? PanelPalette.INK : PanelPalette.BLUE) : PanelPalette.FAINT,
                0.2F);
        if (enabled) {
            this.hits.add(new PanelHit(
                    x, y, width, height, () -> ClientNetwork.sendToServer(new SurvivalNetwork.Action(action))));
        }
    }
}
