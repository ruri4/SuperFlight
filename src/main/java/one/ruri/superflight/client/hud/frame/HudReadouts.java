package one.ruri.superflight.client.hud.frame;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.audio.VoiceCallout;
import one.ruri.superflight.client.flight.attitude.FlightProbes;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.FlightSpeed;
import one.ruri.superflight.client.hud.element.HudIdle;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.hud.text.HudText;
import one.ruri.superflight.client.hud.text.MsdfFont;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.config.client.HudSettings;

/** HUD text resolution, numeric binding lookup, layout sizing, and editor bounding boxes. */
public final class HudReadouts {
    public static final IdentityHashMap<UiSpec.Element, float[]> EDIT_BOXES = new IdentityHashMap<>();

    private static long lastPullUpVoiceMs;

    private HudReadouts() {}

    public static float[] editBox(UiSpec.Element element) {
        return EDIT_BOXES.get(element);
    }

    public static void beginEditFrame() {
        EDIT_BOXES.clear();
    }

    public static float layoutWidth(Font font, String text, float size, String fontName) {
        float msdf = MsdfFont.width(text, size);
        return msdf > 0.0F ? msdf : HudText.measureFont(font, text, size / 8.0F, fontName);
    }

    public static float width(Font font, UiSpec.Element element, LocalPlayer player) {
        if (element.type.equals("rect")) {
            return element.width;
        }

        String text = resolve(element, player);
        if (text == null) {
            return 0.0F;
        }

        float total = layoutWidth(font, text, element.size, element.font);
        if (!element.suffix.isEmpty()) {
            total += 3.0F + layoutWidth(font, unitSuffix(element.suffix), element.suffixSize, element.font);
        }

        return total;
    }

    public static String unitSuffix(String suffix) {
        if (suffix == null || suffix.isEmpty()) {
            return suffix == null ? "" : suffix;
        } else if (HudSettings.usingMps() && suffix.contains("km/h")) {
            return suffix.replace("km/h", "m/s");
        } else {
            return HudSettings.usingMph() && suffix.contains("km/h") ? suffix.replace("km/h", "mph") : suffix;
        }
    }

    public static double numericValue(String bind) {
        return switch (bind) {
            case "speed.kmh" -> FlightSpeed.measuredKmh();
            case "speed.blocks" -> FlightSpeed.measuredKmh() / 72.0;
            case "speed.mach" -> FlightSpeed.measuredMach();
            case "altitude" ->
                Minecraft.getInstance().player != null
                        ? Minecraft.getInstance().player.getY()
                        : 0.0;
            case "altitude.relative" ->
                Minecraft.getInstance().player != null
                        ? Minecraft.getInstance().player.getY()
                                - Minecraft.getInstance().player.level().getSeaLevel()
                        : 0.0;
            case "vertical.speed" -> FlightSpeed.measuredVertical() * 20.0;
            case "border.progress" -> FlightState.current().borderDash().progress() * 100.0;
            case "attitude.yaw" -> FlightProbes.probeYaw();
            case "attitude.pitch" -> FlightProbes.probePitch();
            case "attitude.roll" -> FlightProbes.probeRoll();
            case "attitude.heading" -> FlightReadings.playerHeading();
            case "attitude.slip" -> FlightReadings.playerSlip();
            default -> 0.0;
        };
    }

    static String chargeLabel() {
        FlightState flight = FlightState.current();
        if (HeatAlarm.active()) {
            return "OVERHEAT";
        } else if (flight.overdriveBurning()) {
            return "OVERDRIVE";
        } else if (flight.overdrive().charging()) {
            return "CHARGING";
        } else {
            return flight.overdrive().cooldownTicks() > 0 ? "COOLDOWN" : "READY";
        }
    }

    public static String chunkLabel() {
        if (ChunkSkip.isSkipping()) {
            return "CHUNK SKIP";
        } else if (ChunkSkip.isTerrainLoading()) {
            int waitSeconds = ChunkSkip.surfaceTpWaitSeconds();
            return waitSeconds >= 1 ? "CHUNK LOADING " + waitSeconds + "s" : "CHUNK LOADING";
        } else {
            return "";
        }
    }

    static String verticalReadout() {
        double vertical = FlightReadings.verticalSpeed();
        if (Math.abs(vertical) < 5.0) {
            return "";
        }

        String arrow = vertical > 0.0 ? "^" : "v";
        long step = Math.round(Math.abs(vertical) / 5.0) * 5L;
        return String.format("%s %d BLK/S", arrow, step);
    }

    static String terrainWarningText(LocalPlayer player) {
        if (player != null && (player.isFallFlying() || FlightState.current().hovering())) {
            double altitude = FlightReadings.radarAltitude(player);
            double descent = -FlightReadings.verticalSpeed();
            if (!(altitude >= 2000.0) && !(descent <= 500.0)) {
                long now = System.currentTimeMillis();
                if (now - lastPullUpVoiceMs >= 2500L) {
                    lastPullUpVoiceMs = now;
                    VoiceCallout.pullUp();
                }

                return "PULL UP";
            } else {
                return "";
            }
        } else {
            return "";
        }
    }

    static String borderReadoutText() {
        FlightState flight = FlightState.current();
        if (!flight.borderDash().active()) {
            return "";
        }

        double km = flight.borderDash().remainingBlocks() / 1000.0;
        String distance = km >= 1000.0
                ? String.format("%.0fK KM", km / 1000.0)
                : (km >= 100.0 ? String.format("%.0f KM", km) : String.format("%.2f KM", Math.max(0.0, km)));
        double eta = flight.borderDash().etaSeconds();
        if (eta < 0.0) {
            return "BORDER " + distance;
        }

        long secs = Math.round(eta);
        String time = secs >= 3600L
                ? String.format("%dh%02dm", secs / 3600L, secs % 3600L / 60L)
                : (secs >= 60L ? String.format("%dm%02ds", secs / 60L, secs % 60L) : secs + "s");
        return "BORDER " + distance + "  " + time;
    }

    public static String resolve(UiSpec.Element element, LocalPlayer player) {
        FlightState flight = FlightState.current();
        return switch (element.bind) {
            case "speed.kmh" -> String.format("%.0f", HudSettings.displaySpeed(FlightSpeed.measuredKmh()));
            case "speed.mach" -> String.format("M %.2f", FlightSpeed.measuredMach());
            case "speed.mach.value" -> String.format("%.2f", FlightSpeed.measuredMach());
            case "altitude" -> String.format("%.0f", player.getY());
            case "vertical" ->
                FlightSpeed.measuredVertical() > 0.02 ? "^" : (FlightSpeed.measuredVertical() < -0.02 ? "v" : "-");
            case "stage.en", "stage" -> {
                if (SurvivalClientState.offline() && SurvivalClientState.survivalActive()) {
                    yield "OFFLINE";
                } else if (HeatAlarm.warm()) {
                    yield "OVERHEAT";
                } else if (flight.borderDash().active()) {
                    yield "WARP";
                } else if (Minecraft.getInstance().player == null
                        || !Minecraft.getInstance().player.isFallFlying() && flight.stage() <= 0) {
                    yield HudIdle.idleHovering(player) ? "HOVER" : "GROUND";
                } else {
                    int stage = flight.stage();
                    switch (stage) {
                        case 1:
                            yield "PUSH";
                        case 2:
                            yield "SUPERSONIC";
                        case 3:
                            yield "OVERDRIVE";
                        default:
                            yield player.isFallFlying() ? "CRUISE" : "HOVER";
                    }
                }
            }
            case "speed.blocks" -> String.format("%.1f", FlightSpeed.measuredKmh() / 72.0);
            case "altitude.relative" ->
                String.format("%.0f", player.getY() - player.level().getSeaLevel());
            case "altitude.radar" -> String.format("%.0f", FlightReadings.radarAltitude(player));
            case "altitude.real" -> String.format("%.0f", player.getY());
            case "vertical.speed" -> String.format("%.1f", FlightSpeed.measuredVertical() * 20.0);
            case "attitude.yaw" -> String.format("%.0f", FlightProbes.probeYaw());
            case "attitude.pitch" -> String.format("%.0f", FlightProbes.probePitch());
            case "attitude.roll" -> String.format("%.0f", FlightProbes.probeRoll());
            case "attitude.vector" ->
                String.format(
                        "%.0f/%.0f/%.0f", FlightProbes.probeYaw(), FlightProbes.probePitch(), FlightProbes.probeRoll());
            case "attitude.heading" ->
                player.isFallFlying()
                        ? String.format("HDG %03d", Math.round(FlightReadings.playerHeading()) % 360)
                        : "";
            case "attitude.slip" ->
                !player.isFallFlying()
                        ? ""
                        : String.format(Locale.ROOT, "AOA %d", Math.round(FlightReadings.angleOfAttack(player)));
            case "charge" -> chargeLabel();
            case "chunk" -> chunkLabel();
            case "fuel.percent" -> flight.tank().percentText();
            case "fuel.warning" -> fuelWarningText();
            case "fuel.time" -> player.isFallFlying() ? flight.tank().timeText() : "";
            case "fuel.distance" -> player.isFallFlying() ? flight.tank().distanceText() : "";
            case "fuel.temperature" -> player.isFallFlying() ? flight.tank().heatText() : "";
            case "border.readout" -> borderReadoutText();
            case "terrain.warning" -> terrainWarningText(player);
            case "vertical.readout" -> verticalReadout();
            case "speed.lock" ->
                flight.speedHold().locked()
                        ? String.format(
                                "LOCK %.0f",
                                HudSettings.displaySpeed(flight.speedHold().kmh()))
                        : "";
            case "speed.lock.label" -> flight.speedHold().locked() ? "S-LOCK" : "";
            case "od.state" -> {
                switch (HudOverdriveState.odState) {
                    case 1:
                        yield "OD READY";
                    case 2:
                        yield "CHARGE";
                    case 3:
                        yield "RELEASE";
                    case 4:
                        yield "OVERHEAT";
                    case 5:
                        yield "COOLDOWN " + Math.max(0, (flight.overdrive().cooldownTicks() + 19) / 20) + "s";
                    default:
                        yield "";
                }
            }
            case "speed.lock.value" ->
                flight.speedHold().locked()
                        ? String.format(
                                "(%.0f %s)",
                                HudSettings.displaySpeed(flight.speedHold().kmh()), HudSettings.speedUnitChip())
                        : "";
            default -> element.text;
        };
    }

    static String fuelWarningText() {
        FlightState flight = FlightState.current();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isFallFlying()) {
            return "";
        }

        if (flight.tank().empty()) {
            return "FUEL OUT";
        }

        if (HeatAlarm.warm()) {
            return "OVERHEAT " + Math.round(flight.tank().heatPercent()) + "%";
        }

        if (flight.tank().percent() > 10.0) {
            return "";
        }

        long secs = Math.max(1L, Math.round(flight.tank().remainingSeconds()));
        String time = secs >= 60L ? String.format("%dm%02ds", secs / 60L, secs % 60L) : secs + "s";
        return "LOW FUEL " + time;
    }
}
