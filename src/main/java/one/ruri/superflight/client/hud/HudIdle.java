package one.ruri.superflight.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.theme.Theme;

/** Ground/hover compact HUD slot placement and idle chrome rendering. */
final class HudIdle {
    private static final float IDLE_RING_SIZE = 43.2F;
    private static final float IDLE_TEXT_SIZE = 19.8F;
    private static final float IDLE_PCT_SIZE = 11.7F;
    private static final float IDLE_GAP = 10.8F;
    private static final float IDLE_SUFFIX_SIZE = 8.55F;
    private static final float IDLE_CENTER_DROP = 133.6F;
    private static final float IDLE_PCT_BASELINE = 3.98F;
    private static final float IDLE_STAGE_SIZE = 10.8F;
    private static final float IDLE_STAGE_LIFT = 36.0F;
    private static final float IDLE_REFUEL_SIZE = 6.75F;
    private static final float IDLE_REFUEL_DROP = 36.0F;
    private static final float IDLE_CHROME_FADE = 2.5F;

    private HudIdle() {}

    static float idleCenterY(int h) {
        return h / 2.0F + 133.6F;
    }

    static boolean idleHovering(LocalPlayer player) {
        return player != null && FlightState.current().hovering();
    }

    static IdleSlot idleSlot(UiSpec.Element element, int w, int h) {
        float cx = w / 2.0F;
        float cy = idleCenterY(h);

        return switch (element.name) {
            case "chunk" -> new IdleSlot(cx, cy + 36.0F, 6.75F, "center", -1.0F);
            case "fuel_pct" -> new IdleSlot(cx, cy + 3.98F, 11.7F, "center", -1.0F);
            case "speed" ->
                new IdleSlot(cx - HudInstruments.IDLE_RING_HALF - 10.8F, cy + 6.732F, 19.8F, "right", 8.55F);
            case "altitude_real" ->
                new IdleSlot(cx + HudInstruments.IDLE_RING_HALF + 10.8F, cy + 6.732F, 19.8F, "left", 8.55F);
            default -> null;
        };
    }

    static void drawIdleChrome(GuiGraphicsExtractor graphics, LocalPlayer player, int w, int h) {
        float formM = HudDepth.hudBootFade();
        float alpha = Math.max(0.0F, 1.0F - Math.min(1.0F, formM * 2.5F));
        if (!(alpha <= 0.004F)) {
            float cx = w / 2.0F;
            float cy = idleCenterY(h);
            UiSpec.Element stageElement = null;

            for (UiSpec.Element candidate : UiSpec.elements()) {
                if ("stage.en".equals(candidate.bind) && candidate.visible) {
                    stageElement = candidate;
                    break;
                }
            }

            if (stageElement != null) {
                String word = HudReadouts.resolve(stageElement, player);
                if (word != null && !word.isEmpty()) {
                    float size = 10.8F;
                    float width = Math.max(1.0F, MsdfFont.width(word, size));
                    float baseline = cy - 36.0F;
                    int rgb = Theme.remap(stageElement.color != 0 ? stageElement.color : -1378561) & 16777215;
                    int argb = HudColors.withAlphaFraction(0xFF000000 | rgb, alpha);
                    HudGather.begin(graphics, HudGather.Side.ABOVE);
                    HudChips.drawChip(
                            graphics,
                            cx,
                            baseline - size * 0.34F,
                            width * 0.5F + 5.0F,
                            size * 0.5F + 2.2F,
                            0xFF000000 | rgb,
                            1.0F,
                            false,
                            false,
                            true,
                            alpha);
                    if (!MsdfFont.drawTintFree(graphics, word, cx - width / 2.0F, baseline, size, argb)) {
                        Font font = Minecraft.getInstance().font;
                        HudText.drawScaledFont(
                                graphics,
                                font,
                                word,
                                Math.round(cx - width / 2.0F),
                                Math.round(baseline - size * 0.84F),
                                size / 8.0F,
                                argb,
                                stageElement.font);
                    }

                    HudGather.end(graphics);
                }
            }

            String refuel = idleRefuelText();
            if (!refuel.isEmpty() && HudReadouts.chunkLabel().isEmpty()) {
                float size = 6.75F;
                float width = Math.max(1.0F, MsdfFont.width(refuel, size));
                int refuelRgb = Theme.remap(-1378561) & 16777215;
                int argb = HudColors.withAlphaFraction(0xFF000000 | refuelRgb, alpha);
                HudGather.begin(graphics, HudGather.Side.BELOW);
                HudChips.drawChip(
                        graphics,
                        cx,
                        cy + 36.0F - size * 0.34F,
                        width * 0.5F + 5.0F,
                        size * 0.5F + 2.2F,
                        0xFF000000 | refuelRgb,
                        1.0F,
                        false,
                        false,
                        true,
                        alpha);
                if (!MsdfFont.drawTintFree(graphics, refuel, cx - width / 2.0F, cy + 36.0F, size, argb)) {
                    Font font = Minecraft.getInstance().font;
                    HudText.drawScaledFont(
                            graphics,
                            font,
                            refuel,
                            Math.round(cx - width / 2.0F),
                            Math.round(cy + 36.0F - size * 0.84F),
                            size / 8.0F,
                            argb,
                            "michroma");
                }

                HudGather.end(graphics);
            }
        }
    }

    static String idleRefuelText() {
        FlightState flight = FlightState.current();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !player.isFallFlying() && ElytraPhysics.wearingUnit(player)) {
            if (!idleHovering(player) && !(flight.tank().percent() >= 99.95)) {
                double remaining = flight.tank().refuelSeconds();
                if (remaining < 0.5) {
                    return "";
                }

                long secs = Math.max(1L, Math.round(remaining));
                String time = secs >= 60L ? String.format("%dm%02ds", secs / 60L, secs % 60L) : secs + "s";
                return "FULL IN " + time;
            } else {
                return "";
            }
        } else {
            return "";
        }
    }

    record IdleSlot(float x, float baseline, float size, String align, float suffix) {}
}
