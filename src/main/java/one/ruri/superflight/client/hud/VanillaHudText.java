package one.ruri.superflight.client.hud;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.HudSettings;

/**
 * Formats readouts, warnings, overdrive labels, and blink colors for the vanilla HUD.
 */
final class VanillaHudText {
    private VanillaHudText() {}

    static String value(Map<String, UiSpec.Element> spec, String name, LocalPlayer player, String fallback) {
        UiSpec.Element element = spec.get(name);
        if (element != null && element.visible) {
            String value = HudReadouts.resolve(element, player);
            return value == null ? fallback : value;
        } else {
            return fallback;
        }
    }

    static String speedUnit(Map<String, UiSpec.Element> spec) {
        UiSpec.Element element = spec.get("speed");
        String suffix =
                element != null && element.suffix != null && !element.suffix.isEmpty() ? element.suffix.trim() : "km/h";
        if (HudSettings.usingMps() && suffix.contains("km/h")) {
            suffix = suffix.replace("km/h", "m/s");
        }

        if (HudSettings.usingMph() && suffix.contains("km/h")) {
            suffix = suffix.replace("km/h", "mph");
        }

        return suffix;
    }

    static String fuelPercentText(Map<String, UiSpec.Element> spec, LocalPlayer player) {
        String value = value(spec, "fuel_pct", player, "");
        return value.isEmpty()
                ? String.format("%.0f%%", FlightState.current().tank().percent())
                : value;
    }

    static String warningLine(LocalPlayer player, Map<String, UiSpec.Element> spec, double time) {
        StringBuilder out = new StringBuilder();
        appendWarning(out, terrainWarning(spec, player));
        appendWarning(out, heatWarning());
        if (ChunkSkip.isSkipping()) {
            appendWarning(out, "CHUNK SKIP  HOVER TO LOAD");
        } else if (ChunkSkip.isFallbackLoading()) {
            appendWarning(out, "GROUND CONTACT  LOADING CHUNKS");
        } else if (ChunkSkip.isLandingCountdownActive() || ChunkSkip.isTerrainLoading()) {
            appendWarning(out, "CHUNK LOADING");
        }

        appendWarning(out, fuelWarning(spec, player));
        return out.toString();
    }

    private static void appendWarning(StringBuilder out, String text) {
        if (text != null && !text.isEmpty()) {
            if (out.length() > 0) {
                out.append("   ");
            }

            out.append(text);
        }
    }

    static int warningColour(double time) {
        if (!terrainWarningText(player()).isEmpty()) {
            return blink(-42422, time, 2.6, 0.2F);
        } else if (HeatAlarm.active()) {
            return blink(-42422, time, 2.2, 0.35F);
        } else if (ChunkSkip.isSkipping()) {
            return blink(-11702, time, 2.0, 0.35F);
        } else {
            return !ChunkSkip.isFallbackLoading()
                            && !ChunkSkip.isLandingCountdownActive()
                            && !ChunkSkip.isTerrainLoading()
                    ? -25027
                    : -11702;
        }
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private static String terrainWarning(Map<String, UiSpec.Element> spec, LocalPlayer player) {
        return value(spec, "terrain_warning", player, terrainWarningText(player));
    }

    private static String terrainWarningText(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return "";
        }

        UiSpec.Element element = null;

        for (UiSpec.Element candidate : UiSpec.elements()) {
            if ("terrain_warning".equals(candidate.name)) {
                element = candidate;
                break;
            }
        }

        if (element == null) {
            return "";
        }

        String text = HudReadouts.resolve(element, mc.player);
        return text == null ? "" : text;
    }

    private static String heatWarning() {
        if (HeatAlarm.active()) {
            return "OVERHEAT";
        } else {
            return FlightState.current().overdrive().charging() ? "CHARGING" : "";
        }
    }

    private static String fuelWarning(Map<String, UiSpec.Element> spec, LocalPlayer player) {
        return value(spec, "fuel_warning", player, "");
    }

    static String extraTags(LocalPlayer player, Map<String, UiSpec.Element> spec) {
        FlightState flight = FlightState.current();
        StringBuilder out = new StringBuilder();
        if (flight.speedHold().locked()) {
            out.append("S-LOCK ")
                    .append(Math.round(
                            HudSettings.displaySpeed(flight.speedHold().kmh())));
        }

        if (flight.autopilot().active()) {
            if (out.length() > 0) {
                out.append("   ");
            }

            out.append("AP ")
                    .append(Math.round(flight.autopilot().targetAltitude()))
                    .append(" M");
        }

        if (flight.borderDash().active()) {
            if (out.length() > 0) {
                out.append("   ");
            }

            String dash = value(spec, "dash_readout", player, "");
            out.append(dash.isEmpty() ? "WARP" : dash);
        }

        return out.toString();
    }

    static int blink(int colour, double time, double hz, float low) {
        float phase = (float) (time * hz % 1.0);
        float k = phase < 0.5F ? 1.0F : low;
        int alpha = Math.round(255.0F * k);
        return alpha << 24 | colour & 16777215;
    }

    private static boolean overdriveBurning() {
        return FlightState.current().overdriveBurning();
    }

    static float odProgress() {
        FlightState flight = FlightState.current();
        if (flight.overdrive().charging()) {
            int total = FlightState.Overdrive.COUNTDOWN_TICKS;
            return 1.0F - Math.min(1.0F, (float) flight.overdrive().countdownTicksLeft() / total);
        } else if (overdriveBurning()) {
            return 1.0F;
        } else if (flight.overdrive().cooldownTicks() > 0) {
            int total = Math.max(1, CountdownSettings.STAGE3_COOLDOWN.get());
            return Math.min(1.0F, (float) flight.overdrive().cooldownTicks() / total);
        } else {
            return 0.0F;
        }
    }

    static int odColour(double time) {
        FlightState flight = FlightState.current();
        if (HeatAlarm.active()) {
            return -42422;
        } else if (overdriveBurning()) {
            return blink(VanillaHudRenderer.WHITE, time, 1.4, 0.6F);
        } else if (flight.overdrive().charging()) {
            return VanillaHudRenderer.WHITE;
        } else {
            return flight.overdrive().cooldownTicks() > 0 ? -6503192 : VanillaHudRenderer.GREEN;
        }
    }

    static String odLabel() {
        FlightState flight = FlightState.current();
        if (HeatAlarm.active()) {
            return "OVERHEAT";
        }

        if (overdriveBurning()) {
            return "OVERDRIVE";
        }

        if (flight.overdrive().charging()) {
            return "CHARGING";
        }

        int cooldown = flight.overdrive().cooldownTicks();
        return cooldown > 0 ? "COOLDOWN " + Math.max(0, (cooldown + 19) / 20) + "s" : "READY";
    }

    static int odTextColour(double time) {
        if (HeatAlarm.active()) {
            return blink(-42422, time, 2.2, 0.35F);
        } else if (overdriveBurning()) {
            return blink(VanillaHudRenderer.WHITE, time, 1.4, 0.55F);
        } else {
            return FlightState.current().overdrive().charging() ? VanillaHudRenderer.WHITE : VanillaHudRenderer.GREY;
        }
    }
}
