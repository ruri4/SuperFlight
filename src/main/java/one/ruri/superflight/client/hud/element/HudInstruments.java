package one.ruri.superflight.client.hud.element;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.flight.attitude.FlightAttitude;
import one.ruri.superflight.client.flight.attitude.FlightProbes;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.FlightSpeed;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.shape.*;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.theme.Theme;
import one.ruri.superflight.config.client.HudSettings;

/** Stick, attitude, and fuel ring instrument rendering and layout gathering. */
public final class HudInstruments {
    static float stickPhase;
    static float stickSpeedSmooth;
    private static final int ATTITUDE_SKY = 0xFF7FC9FF;

    static final float IDLE_RING_HALF = 21.6F;

    private HudInstruments() {}

    public static void renderStick(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        float progress = FlightState.current().borderDash().active() ? 1.0F : HudFrame.stickProgress;
        if (!(progress <= 0.002F) && HudStick.available()) {
            float halfW = Math.max(2.0F, (element.width > 0.0F ? element.width : 34.0F) * 0.5F);
            float halfH = Math.max(2.0F, (element.size > 0.0F ? element.size : 28.0F) * 0.5F);
            float scale = 0.55F + 0.45F * Math.min(1.0F, progress);

            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float dolly = HudDepth.hudDolly();
            float centerX = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F);
            float centerY = HudDepth.dollyPos(anchorY + element.marginY, h / 2.0F);
            float stickX = FlightAttitude.getStickRoll();
            float stickY = -FlightAttitude.getStickPitch();
            float baseSpeed = element.ringSpeed > 0.0F ? element.ringSpeed : 0.5F;
            float targetSpeed = baseSpeed + (float) (FlightSpeed.measuredKmh() / 500.0);
            stickSpeedSmooth =
                    stickSpeedSmooth + (targetSpeed - stickSpeedSmooth) * Math.min(1.0F, HudFrame.frameDelta * 6.0F);
            stickPhase = (stickPhase + stickSpeedSmooth * HudFrame.frameDelta) % 1024.0F;
            boolean round = "circle".equalsIgnoreCase(element.shape);
            int ringColor = Theme.remap(element.ringColor != 0 ? element.ringColor : -1);
            HudStick.draw(
                    graphics,
                    centerX,
                    centerY,
                    halfW * scale * dolly,
                    halfH * scale * dolly,
                    HudDepth.withDepthAlpha(Theme.remap(element.color), HudDepth.hudBootFade()),
                    HudDepth.withDepthAlpha(ringColor, HudDepth.hudBootFade()),
                    Math.max(0.6F, element.ringThickness) * dolly,
                    stickPhase,
                    round,
                    element.dashCount > 0.0F ? element.dashCount : 2.0F,
                    progress,
                    stickX,
                    stickY,
                    2.4F * dolly,
                    HudFrame.frameShakeX,
                    HudFrame.frameShakeY,
                    HudFrame.frameFlow,
                    HudFrame.frameRed,
                    HudFrame.frameGlitch,
                    HudFrame.warpGrade,
                    HudFrame.frameHeat,
                    HudFrame.frameHeatAlpha,
                    HudEase.seconds());
        }
    }

    public static void renderAttitude(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        if (HudAttitude.available()) {
            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float entrance = HudDepth.instrumentEntrance();
            if (!(entrance <= 0.002F)) {
                float entranceScale = 0.55F + 0.45F * Math.min(1.0F, entrance);
                float fade = HudDepth.instrumentFade();
                float dolly = HudDepth.hudDolly();
                float size = element.size > 0.0F ? element.size : 40.0F;
                float halfW =
                        Math.max(4.0F, (element.width > 0.0F ? element.width : 40.0F) * 0.5F * dolly * entranceScale);
                float halfH = Math.max(4.0F, size * 0.5F * dolly * entranceScale);
                float centerX = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F);
                float centerY = HudDepth.dollyPos(anchorY + element.marginY, h / 2.0F);
                float roll = FlightProbes.probeRoll();
                float pitch = -FlightProbes.probePitch();
                float pxPerDeg = 0.42F * (size / 40.0F) * dolly;
                HudAttitude.draw(
                        graphics,
                        centerX,
                        centerY,
                        halfW,
                        halfH,
                        HudDepth.withDepthAlpha(Theme.remap(element.color), fade),
                        HudDepth.withDepthAlpha(
                                Theme.remap(element.ringColor != 0 ? element.ringColor : -1378561), fade),
                        HudSettings.ATTITUDE_FILL.get() ? HudDepth.withDepthAlpha(Theme.remap(ATTITUDE_SKY), fade) : 0,
                        Math.max(0.6F, element.ringThickness > 0.0F ? element.ringThickness : 1.2F) * dolly,
                        roll,
                        pitch,
                        pxPerDeg,
                        FlightReadings.playerHeading(),
                        FlightReadings.playerSlip(),
                        HudFrame.frameShakeX,
                        HudFrame.frameShakeY,
                        HudFrame.frameFlow,
                        HudFrame.frameRed,
                        HudFrame.frameGlitch,
                        HudFrame.warpGrade,
                        HudFrame.frameHeat,
                        HudFrame.frameHeatAlpha,
                        HudEase.seconds());
            }
        }
    }

    /** Picks which readouts tuck in behind the fuel ring from which side. Only the compact layout puts them around it. */
    public static HudGather.Side gatherSide(UiSpec.Element element) {
        if (element.type.equals("fuel") || "fuel_pct".equals(element.name)) {
            return HudGather.Side.CIRCLE;
        }

        if (HudDepth.hudPower > 0.002F) {
            return HudGather.Side.OPEN;
        }

        return switch (element.name) {
            case "speed" -> HudGather.Side.LEFT;
            case "altitude_real" -> HudGather.Side.RIGHT;
            case "chunk" -> HudGather.Side.BELOW;
            default -> HudGather.Side.OPEN;
        };
    }

    public static void frameGather(float presence, int w, int h) {
        for (UiSpec.Element element : UiSpec.elements()) {
            if (element.visible && element.type.equals("fuel")) {
                FuelRing ring = fuelRing(element, w, h);
                HudGather.frame(presence, ring.x(), ring.y(), Math.min(ring.halfW(), ring.halfH()));
                return;
            }
        }

        HudGather.frame(presence, w / 2.0F, HudIdle.idleCenterY(h), 0.0F);
    }

    static FuelRing fuelRing(UiSpec.Element element, int w, int h) {
        int anchorX = switch (element.anchor) {
            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
            default -> w / 2;
        };

        int anchorY = switch (element.anchor) {
            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
            default -> h / 2;
        };
        float travel = HudDepth.hudTravel();
        float flightScale =
                0.5F * HudDepth.hudDolly() * (0.55F + 0.45F * Math.min(1.0F, HudDepth.instrumentEntrance()));
        float flightHalfW = Math.max(4.0F, (element.width > 0.0F ? element.width : 40.0F) * flightScale);
        float flightHalfH = Math.max(4.0F, (element.size > 0.0F ? element.size : 40.0F) * flightScale);
        float flightX = HudDepth.dollyPos(anchorX + element.marginX, w / 2.0F);
        float flightY = HudDepth.dollyPos(anchorY + element.marginY, h / 2.0F);
        float idleY = HudIdle.idleCenterY(h);
        return new FuelRing(
                w / 2.0F + (flightX - w / 2.0F) * travel,
                idleY + (flightY - idleY) * travel,
                IDLE_RING_HALF + (flightHalfW - IDLE_RING_HALF) * travel,
                IDLE_RING_HALF + (flightHalfH - IDLE_RING_HALF) * travel);
    }

    public static void renderFuel(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        FlightState flight = FlightState.current();
        if (HudFuel.available()) {
            float formM = HudDepth.hudBootFade();
            float alpha = 1.0F - (1.0F - HudDepth.instrumentFade()) * formM;
            float dolly = HudDepth.hudDolly();
            FuelRing ring = fuelRing(element, w, h);
            float centerX = ring.x();
            float centerY = ring.y();
            float halfW = ring.halfW();
            float halfH = ring.halfH();
            float fill = (float) Math.max(0.0, Math.min(1.0, flight.tank().percent() / 100.0));
            int level = HudColors.fuelLevelRgb();
            boolean low = flight.tank().percent() < 10.0;
            float lowBlink = low ? (HudEase.seconds() * 2.0F % 1.0F < 0.5F ? 1.0F : 0.25F) : 1.0F;
            int ringBase = level != 0 ? element.color & 0xFF000000 | level : Theme.remap(element.color);
            int ringColor = HudDepth.withDepthAlphaKeep(ringBase, alpha);
            int arcRgb = level != 0
                    ? 0xFF000000 | level
                    : Theme.remap(element.ringColor != 0 ? element.ringColor : -1378561);
            int liquidColor = HudDepth.withDepthAlphaKeep(arcRgb, alpha * lowBlink);
            double heatPercent = flight.tank().heatPercent();
            float heatFill = (float) Math.max(0.0, Math.min(1.0, heatPercent / 100.0));
            boolean heatAlert = flight.tank().heatCritical();
            boolean heatWarnNow = flight.tank().heatWarn();
            float heatBlink = heatAlert ? (HudEase.seconds() * 2.0F % 1.0F < 0.5F ? 1.0F : 0.35F) : 1.0F;
            int heatRgb = heatAlert ? -29681 : (heatWarnNow ? -29681 : (heatPercent >= 60.0 ? -1544132 : -2531536));
            int heatColor = HudDepth.withDepthAlphaKeep(0xFF000000 | heatRgb, alpha * heatBlink);
            float thickness = 1.2F
                    + (Math.max(0.6F, element.ringThickness > 0.0F ? element.ringThickness : 1.2F) * dolly - 1.2F)
                            * formM;
            float arcThickness = 2.6F
                    + (Math.max(1.0F, element.borderWidth > 0.0F ? element.borderWidth : 2.6F) * dolly - 2.6F) * formM;
            HudFuel.draw(
                    graphics,
                    centerX,
                    centerY,
                    halfW,
                    halfH,
                    ringColor,
                    liquidColor,
                    thickness,
                    arcThickness,
                    fill,
                    heatFill,
                    heatColor,
                    HudFrame.frameShakeX,
                    HudFrame.frameShakeY,
                    HudFrame.frameFlow,
                    HudFrame.frameRed,
                    HudFrame.frameGlitch,
                    HudFrame.warpGrade,
                    HudFrame.frameHeat,
                    HudFrame.frameHeatAlpha,
                    HudEase.seconds());
            if (formM < 0.5F && HudFrame.idlePulseT > 0.0F) {
                float p = Math.min(1.0F, HudFrame.idlePulseT / 1.1F);
                float ghost = IDLE_RING_HALF * (1.0F + 0.75F * p);
                int ghostAlpha = Math.round(255.0F * (1.0F - p) * 0.65F);
                HudFuel.draw(
                        graphics,
                        centerX,
                        centerY,
                        ghost,
                        ghost,
                        ghostAlpha << 24 | arcRgb & 16777215,
                        0,
                        thickness,
                        arcThickness,
                        0.0F,
                        0.0F,
                        0,
                        HudFrame.frameShakeX,
                        HudFrame.frameShakeY,
                        HudFrame.frameFlow,
                        HudFrame.frameRed,
                        HudFrame.frameGlitch,
                        HudFrame.warpGrade,
                        HudFrame.frameHeat,
                        HudFrame.frameHeatAlpha,
                        HudEase.seconds());
            }
        }
    }

    record FuelRing(float x, float y, float halfW, float halfH) {}
}
