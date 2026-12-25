package one.ruri.superflight.client.hud.vanilla;

import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.spec.UiSpec;

/** Renders the vanilla HUD flight and idle status panels. */
final class VanillaHudPanels {

    private VanillaHudPanels() {}

    static void renderFlight(
            GuiGraphicsExtractor graphics,
            Font font,
            LocalPlayer player,
            int width,
            int height,
            double time,
            Map<String, UiSpec.Element> spec) {
        FlightState flight = FlightState.current();
        int left = width / 2 - 176;
        int top = height - 52 - 62;
        VanillaHudRenderer.backdrop(graphics, left, top, 352, 62);
        float pen = left + 8.0F;
        float row = top + 12.0F;
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "speed", player, ""),
                pen,
                row,
                1.55F,
                VanillaHudRenderer.WHITE);
        pen = VanillaHudRenderer.seg(
                graphics, font, " " + VanillaHudText.speedUnit(spec), pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(graphics, font, "   MACH ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "mach", player, "0.00"),
                pen,
                row,
                1.15F,
                VanillaHudRenderer.WHITE);
        pen = VanillaHudRenderer.seg(graphics, font, "   ALT ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "altitude", player, "0"),
                pen,
                row,
                1.55F,
                VanillaHudRenderer.WHITE);
        pen = VanillaHudRenderer.seg(graphics, font, " M   RALT ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "altitude_real", player, "0"),
                pen,
                row,
                1.15F,
                VanillaHudRenderer.WHITE);
        VanillaHudRenderer.seg(graphics, font, " M", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = left + 8.0F;
        row = top + 27.0F;
        pen = VanillaHudRenderer.seg(graphics, font, "STG ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "stage", player, ""),
                pen,
                row,
                1.0F,
                VanillaHudRenderer.WHITE);
        pen = VanillaHudRenderer.seg(graphics, font, "   ", pen, row, 1.0F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "attitude_heading", player, ""),
                pen,
                row,
                0.85F,
                VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(graphics, font, "  ", pen, row, 1.0F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "attitude_slip", player, ""),
                pen,
                row,
                0.85F,
                VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(graphics, font, "  ", pen, row, 1.0F, VanillaHudRenderer.GREY);
        VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.value(spec, "vertical", player, ""),
                pen,
                row,
                0.85F,
                VanillaHudRenderer.DIM);
        row = top + 39.0F;
        double fuel = Math.max(0.0, Math.min(100.0, flight.tank().percent()));
        int fuelColour = fuel < 10.0
                ? VanillaHudText.blink(-42422, time, 2.0, 0.3F)
                : (fuel < 25.0 ? -25027 : (fuel < 50.0 ? -11702 : VanillaHudRenderer.GREEN));
        pen = left + 8.0F;
        pen = VanillaHudRenderer.seg(graphics, font, "FUEL", pen, row, 0.85F, VanillaHudRenderer.GREY);
        VanillaHudRenderer.drawBar(graphics, pen, row + 1.0F, 56.0F, 6.0F, (float) (fuel / 100.0), fuelColour);
        pen += 60.0F;
        pen = VanillaHudRenderer.seg(
                graphics,
                font,
                VanillaHudText.fuelPercentText(spec, player),
                pen,
                row,
                0.85F,
                VanillaHudRenderer.WHITE);
        pen += 14.0F;
        double heat = Math.max(0.0, Math.min(100.0, flight.tank().heatPercent()));
        int heatColour = flight.tank().heatCritical()
                ? VanillaHudText.blink(-42422, time, 2.0, 0.35F)
                : (flight.tank().heatWarn() ? -25027 : -2528708);
        pen = VanillaHudRenderer.seg(graphics, font, "HEAT", pen, row, 0.85F, VanillaHudRenderer.GREY);
        VanillaHudRenderer.drawBar(graphics, pen, row + 1.0F, 56.0F, 6.0F, (float) (heat / 100.0), heatColour);
        pen += 60.0F;
        pen = VanillaHudRenderer.seg(
                graphics, font, String.format("%.0f%%", heat), pen, row, 0.85F, VanillaHudRenderer.WHITE);
        pen += 14.0F;
        pen = VanillaHudRenderer.seg(graphics, font, "OD", pen, row, 0.85F, VanillaHudRenderer.GREY);
        float odProgress = VanillaHudText.odProgress();
        int odColour = VanillaHudText.odColour(time);
        VanillaHudRenderer.drawBar(graphics, pen, row + 1.0F, 42.0F, 6.0F, odProgress, odColour);
        pen += 46.0F;
        VanillaHudRenderer.seg(
                graphics, font, VanillaHudText.odLabel(), pen, row, 0.78F, VanillaHudText.odTextColour(time));
        row = top + 52.0F;
        String warning = VanillaHudText.warningLine(player, spec, time);
        int warningColour = VanillaHudText.warningColour(time);
        pen = left + 8.0F;
        if (!warning.isEmpty()) {
            pen = VanillaHudRenderer.seg(graphics, font, warning, pen, row, 0.85F, warningColour) + 12.0F;
        }

        String extra = VanillaHudText.extraTags(player, spec);
        if (!extra.isEmpty() && pen + font.width(extra) * 0.85F < left + 352 - 8.0F) {
            VanillaHudRenderer.seg(graphics, font, extra, pen, row, 0.85F, VanillaHudRenderer.GREEN);
        }
    }

    static void renderIdle(
            GuiGraphicsExtractor graphics,
            Font font,
            LocalPlayer player,
            int width,
            int height,
            double time,
            Map<String, UiSpec.Element> spec) {
        FlightState flight = FlightState.current();
        String stage = VanillaHudText.value(spec, "stage", player, "");
        String alt = VanillaHudText.value(spec, "altitude", player, "0");
        String ralt = VanillaHudText.value(spec, "altitude_real", player, "0");
        String fuelPercent = VanillaHudText.fuelPercentText(spec, player);
        String heatPercent = String.format("%.0f%%", flight.tank().heatPercent());
        float row1Width = 8.0F
                + textWidth(font, "STG ", 0.85F)
                + textWidth(font, stage, 1.0F)
                + textWidth(font, "   ALT ", 0.85F)
                + textWidth(font, alt, 1.15F)
                + textWidth(font, " M   RALT ", 0.85F)
                + textWidth(font, ralt, 1.0F)
                + textWidth(font, " M", 0.85F)
                + 8.0F;
        float row2Width = 8.0F
                + textWidth(font, "FUEL", 0.85F)
                + 48.0F
                + textWidth(font, fuelPercent, 0.85F)
                + 12.0F
                + textWidth(font, "HEAT", 0.85F)
                + 48.0F
                + textWidth(font, heatPercent, 0.85F)
                + 8.0F;
        int blockW = Math.max(150, Math.round(Math.max(row1Width, row2Width)));
        int left = width / 2 - blockW / 2;
        int top = height - 52 - 34;
        VanillaHudRenderer.backdrop(graphics, left, top, blockW, 34);
        float pen = left + 8.0F;
        float row = top + 9.0F;
        pen = VanillaHudRenderer.seg(graphics, font, "STG ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(graphics, font, stage, pen, row, 1.0F, VanillaHudRenderer.WHITE);
        pen = VanillaHudRenderer.seg(graphics, font, "   ALT ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(graphics, font, alt, pen, row, 1.15F, VanillaHudRenderer.WHITE);
        pen = VanillaHudRenderer.seg(graphics, font, " M   RALT ", pen, row, 0.85F, VanillaHudRenderer.GREY);
        pen = VanillaHudRenderer.seg(graphics, font, ralt, pen, row, 1.0F, VanillaHudRenderer.WHITE);
        VanillaHudRenderer.seg(graphics, font, " M", pen, row, 0.85F, VanillaHudRenderer.GREY);
        row = top + 21.0F;
        pen = left + 8.0F;
        double fuel = Math.max(0.0, Math.min(100.0, flight.tank().percent()));
        int fuelColour = fuel < 10.0
                ? VanillaHudText.blink(-42422, time, 2.0, 0.3F)
                : (fuel < 25.0 ? -25027 : (fuel < 50.0 ? -11702 : VanillaHudRenderer.GREEN));
        pen = VanillaHudRenderer.seg(graphics, font, "FUEL", pen, row, 0.85F, VanillaHudRenderer.GREY);
        VanillaHudRenderer.drawBar(graphics, pen, row + 1.0F, 44.0F, 6.0F, (float) (fuel / 100.0), fuelColour);
        pen += 48.0F;
        pen = VanillaHudRenderer.seg(graphics, font, fuelPercent, pen, row, 0.85F, VanillaHudRenderer.WHITE);
        pen += 12.0F;
        double heat = Math.max(0.0, Math.min(100.0, flight.tank().heatPercent()));
        int heatColour = flight.tank().heatCritical()
                ? VanillaHudText.blink(-42422, time, 2.0, 0.35F)
                : (flight.tank().heatWarn() ? -25027 : -2528708);
        pen = VanillaHudRenderer.seg(graphics, font, "HEAT", pen, row, 0.85F, VanillaHudRenderer.GREY);
        VanillaHudRenderer.drawBar(graphics, pen, row + 1.0F, 44.0F, 6.0F, (float) (heat / 100.0), heatColour);
        pen += 48.0F;
        VanillaHudRenderer.seg(graphics, font, heatPercent, pen, row, 0.85F, VanillaHudRenderer.WHITE);
    }

    private static float textWidth(Font font, String text, float scale) {
        return text == null ? 0.0F : font.width(text) * scale;
    }
}
