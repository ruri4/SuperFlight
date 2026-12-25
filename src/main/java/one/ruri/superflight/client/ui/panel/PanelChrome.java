package one.ruri.superflight.client.ui.panel;

import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.survival.ClientFeedback;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.survival.SurvivalFeedback;

public final class PanelChrome {
    private int lastHovered = -1;
    private static String localHintText = "";
    private static long localHintExpires;
    private SurvivalFeedback lastFeedback;
    private static String version = "";

    private static String version() {
        if (version.isEmpty()) {
            version = FabricLoader.getInstance()
                    .getModContainer("superflight")
                    .map(container -> container.getMetadata().getVersion().getFriendlyString())
                    .orElse("");
        }

        return version;
    }

    public static void showHint(String text) {
        localHintText = text == null ? "" : text;
        localHintExpires = System.currentTimeMillis() + 3000L;
    }

    private static String activeHint() {
        return System.currentTimeMillis() < localHintExpires ? localHintText : "";
    }

    void resetHover() {
        this.lastHovered = -1;
    }

    void updateHoverSound(List<PanelHit> hits) {
        if (!(PanelDraw.animSeconds() < 0.45F)) {
            float logicalX = PanelDraw.mouseX();
            float logicalY = PanelDraw.mouseY();
            int hovered = -1;

            for (int i = 0; i < hits.size(); i++) {
                PanelHit hit = hits.get(i);
                if (hit.contains(logicalX, logicalY)) {
                    hovered = i;
                    break;
                }
            }

            if (hovered != this.lastHovered) {
                this.lastHovered = hovered;
                if (hovered >= 0) {
                    PanelSounds.hover();
                }
            }
        }
    }

    void updateFeedbackSound() {
        SurvivalFeedback feedback = ClientFeedback.get();
        if (feedback != this.lastFeedback) {
            this.lastFeedback = feedback;
            if (feedback != null) {
                if (feedback.success()) {
                    PanelSounds.ok();
                } else {
                    PanelSounds.deny();
                }
            }
        }
    }

    void panelBorder() {
        if (PanelPalette.vanilla()) {
            float t = 1.0F;
            PanelShapes.hline(0.0F, 0.0F, 720.0F, -6645094);
            PanelShapes.vline(0.0F, 0.0F, 393.0F, -6645094);
            PanelShapes.hline(0.0F, 393.0F - t, 720.0F, -12961222);
            PanelShapes.vline(720.0F - t, 0.0F, 393.0F, -12961222);
            PanelShapes.stroke(0.0F, 0.0F, 720.0F, 393.0F, -16777216);
        } else {
            PanelShapes.stroke(0.0F, 0.0F, 720.0F, 393.0F, PanelPalette.LINE_BLUE);
            PanelDraw.fill(0.0F, 0.0F, 15.0F, 2.0F, PanelPalette.BLUE);
            PanelDraw.fill(0.0F, 0.0F, 2.0F, 15.0F, PanelPalette.BLUE);
            PanelDraw.fill(705.0F, 0.0F, 15.0F, 2.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(718.0F, 0.0F, 2.0F, 15.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(0.0F, 391.0F, 15.0F, 2.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(0.0F, 378.0F, 2.0F, 15.0F, PanelPalette.BLUE_BRIGHT);
            PanelDraw.fill(705.0F, 391.0F, 15.0F, 2.0F, PanelPalette.BLUE);
            PanelDraw.fill(718.0F, 378.0F, 2.0F, 15.0F, PanelPalette.BLUE);
        }
    }

    void footer() {
        if (PanelPalette.vanilla()) {
            PanelShapes.hline(0.0F, 367.0F, 720.0F, -11908534);
            PanelShapes.hline(0.0F, 368.0F, 720.0F, -16777216);
            PanelDraw.fill(0.0F, 369.0F, 720.0F, 23.0F, PanelPalette.tone().footer());
        } else {
            PanelShapes.hline(0.0F, 368.0F, 720.0F, PanelPalette.LINE);
            PanelDraw.fill(0.0F, 369.0F, 720.0F, 24.0F, PanelPalette.tone().footer());
        }

        float baseline = 383.0F;
        SurvivalFeedback feedback = ClientFeedback.get();
        String feedbackText = PanelText.feedback(feedback);
        String hintText = activeHint();
        String line = !hintText.isEmpty() ? hintText : feedbackText;
        String hint = "R / ESC CLOSE";
        int feedbackColor = !hintText.isEmpty()
                ? PanelPalette.OK
                : (feedback == null ? PanelPalette.FAINT : (feedback.success() ? PanelPalette.BLUE : PanelPalette.BAD));
        PanelDraw.text(
                line.isEmpty() ? hint : line,
                12.0F,
                baseline,
                5.8F,
                line.isEmpty() ? PanelPalette.FAINT : feedbackColor,
                0.12F);
        String right = "SUPERFLIGHT" + (version().isEmpty() ? "" : " · " + version());
        PanelDraw.textRight(right, 708.0F, baseline, 5.8F, PanelPalette.FAINT, 0.16F);
    }
}
