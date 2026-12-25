package one.ruri.superflight.client.hud.frame;

import net.minecraft.client.Minecraft;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.flight.boost.*;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.input.FlightBinds;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.hud.FlightSpeed;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.client.hud.text.MsdfEffects;
import one.ruri.superflight.client.survival.SurvivalClientState;
import org.slf4j.Logger;

/** Per-frame HUD effect state, overdrive phases, and stage transitions. */
public final class HudFrame {
    private static final Logger LOG = ModLog.forClass(HudFrame.class);

    public static float stickProgress;
    private static float flowPhase;
    private static float flowSpeedSmooth = 1.15F;
    public static float frameDelta = 0.016F;
    public static float frameFlow;
    public static float frameRed;
    public static float frameGlitch;
    public static float warpGrade;

    public static float frameHeat;
    public static float frameHeatAlpha = 1.0F;

    public static float frameShakeX;
    public static float frameShakeY;
    public static float idlePulseT;
    private static boolean idleHoverLast;
    public static float stageLevelSmooth;
    public static float gearDim = 1.0F;
    public static float stagePulse;
    public static int stageTargetLast = -1;
    private static int stagePendingTarget = -1;
    private static long stagePendingSince;
    private static long stageFxLastNanos;
    private static long lastFxDiagMs;
    static float hudPush;
    private static float hudVel;

    public static boolean brakeHeld;

    private HudFrame() {}

    public static float brakeAlpha() {
        if (stageTargetLast >= 1 && brakeHeld) {
            if (FlightSpeed.measuredKmh() < 100.0) {
                return 1.0F;
            } else {
                return HudEase.seconds() * 5.0F % 1.0F < 0.55F ? 1.0F : 0.0F;
            }
        } else {
            return 0.0F;
        }
    }

    public static int stageTarget() {
        FlightState flight = FlightState.current();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && ElytraPhysics.wearingUnit(mc.player)
                && (mc.player.isFallFlying() || flight.stage() > 0)) {
            int stage = flight.stage();
            if (stage >= 3) {
                return 4;
            } else if (stage >= 2) {
                return 3;
            } else {
                return stage >= 1 ? 2 : 1;
            }
        } else {
            return -1;
        }
    }

    public static void applyFrameFx() {
        FlightState flight = FlightState.current();
        HudTuning.tick();
        long now = System.nanoTime();
        float delta = stageFxLastNanos == 0L ? 0.016F : Math.min(0.1F, (float) (now - stageFxLastNanos) / 1.0E9F);
        stageFxLastNanos = now;
        frameDelta = delta;
        int target = stageTarget();
        long nowMillis = System.currentTimeMillis();
        if (target != stageTargetLast) {
            if (target != stagePendingTarget) {
                stagePendingTarget = target;
                stagePendingSince = nowMillis;
            } else if (nowMillis - stagePendingSince >= 220L) {
                if (stageTargetLast >= 0 && target > stageTargetLast && target >= 4) {
                    stagePulse = 1.0F;
                }

                stageTargetLast = target;
                stagePendingTarget = -1;
            }
        } else {
            stagePendingTarget = -1;
        }

        stageLevelSmooth = stageLevelSmooth + (Math.max(0, target) - stageLevelSmooth) * Math.min(1.0F, delta * 9.0F);
        stagePulse = Math.max(0.0F, stagePulse - delta * 1.7F);
        float secs = HudEase.seconds();
        float kmh = (float) FlightSpeed.measuredKmh();
        float dimTarget = StageSpeeds.belowGearMinimum(kmh / 72.0) ? 0.45F : 1.0F;
        gearDim += (dimTarget - gearDim) * Math.min(1.0F, delta * 7.0F);
        float mach = kmh / 1111.0F;
        float flow = 0.0F;
        double ceilingKmh = Math.max(1.0, HudTuning.kmh(StageSpeeds.getStageCeiling(2)));
        float redStart = (float) (ceilingKmh * 0.93);
        float redRamp = Math.max(40.0F, (float) ((ceilingKmh - redStart) * 0.3));
        float red = HudEase.smoothstep(redStart, redStart + redRamp, kmh);
        float over = Math.max(0.0F, 1.0F - Math.abs(stageLevelSmooth - 4.0F));
        float limit = Math.max(0.0F, 1.0F - Math.abs(stageLevelSmooth - 3.0F));
        float limitAmp = 1.05F * limit * red;
        float shakeX =
                (float) (Math.sin(secs * 71.0F) * 0.6800000071525574 + Math.sin(secs * 43.0F) * 0.41999998688697815)
                                * 1.2F
                                * over
                        + (float) Math.sin(secs * 38.0F) * limitAmp;
        float shakeY =
                (float) (Math.sin(secs * 57.0F) * 0.5 + Math.sin(secs * 31.0F) * 0.3499999940395355) * 1.2F * over
                        + (float) Math.sin(secs * 31.0F) * 0.7F * limitAmp;
        Minecraft mc = Minecraft.getInstance();
        brakeHeld = FlightBinds.throttleDown() && Throttle.atZero();
        boolean hovering = flight.hovering();
        if (hovering) {
            if (!idleHoverLast) {
                idlePulseT = 1.0E-4F;
            }

            idleHoverLast = true;
            idlePulseT += delta;
            if (idlePulseT >= 2.6F) {
                idlePulseT = 1.0E-4F;
            }
        } else if (idleHoverLast) {
            idleHoverLast = false;
            idlePulseT = 1.0E-4F;
        } else if (idlePulseT > 0.0F) {
            idlePulseT += delta;
            if (idlePulseT >= 2.6F) {
                idlePulseT = 0.0F;
            }
        }

        float throttle = 0.0F;
        if (stageTargetLast >= 1) {
            if (FlightBinds.throttleUp()) {
                throttle++;
            }

            if (FlightBinds.throttleDown()) {
                throttle--;
            }
        }

        hudVel = hudVel + ((throttle - hudPush) * 46.0F * delta - hudVel * 7.2F * delta);
        hudPush = Math.max(-1.25F, Math.min(1.45F, hudPush + hudVel * delta));
        float stickTarget = stageTargetLast < 1 && !flight.borderDash().active() ? 0.0F : 1.0F;
        stickProgress = stickProgress + (stickTarget - stickProgress) * Math.min(1.0F, delta * 7.0F);
        if (flight.borderDash().active()) {
            stickProgress = 1.0F;
        }

        HudOverdriveState.update(mc.player, flight, delta, secs);

        float flowTarget = (float) (1.15 * (1.0 + FlightSpeed.measuredKmh() / 1500.0));
        flowSpeedSmooth = flowSpeedSmooth + (flowTarget - flowSpeedSmooth) * Math.min(1.0F, delta * 4.0F);
        flowPhase = (flowPhase + flowSpeedSmooth * delta) % 1024.0F;
        MsdfEffects.setFlowPhase(flowPhase);
        warpGrade =
                warpGrade + ((flight.borderDash().active() ? 1.0F : 0.0F) - warpGrade) * Math.min(1.0F, delta * 6.0F);
        MsdfEffects.setWarp(warpGrade);
        if (flight.borderDash().active()) {
            flow = 1.0F;
            over = 1.0F;
        }

        boolean heatCritical = HeatAlarm.critical();
        boolean heatWarmNow = HeatAlarm.warm();
        boolean coreOffline = SurvivalClientState.offline() && SurvivalClientState.survivalActive();
        float offlineBlink = 0.5F + 0.5F * (float) Math.sin(secs * 6.2831855F / 1.0F);
        offlineBlink = offlineBlink * offlineBlink * (3.0F - 2.0F * offlineBlink);
        float offlineWeight = coreOffline ? 0.004F + 0.996F * offlineBlink : 0.0F;
        HudFx.setOffline(offlineWeight);
        int denyTicks = flight.refusal().pulseTicks();
        float denyLevel = denyTicks <= 0
                ? 0.0F
                : Math.min(1.0F, (float) denyTicks / Math.max(1, BoostFuelGate.denyPulseLength()));
        float flowOut = !heatCritical && !heatWarmNow && !coreOffline ? flow : 0.0F;
        float redOut = !heatCritical && !heatWarmNow && !coreOffline ? Math.max(red, denyLevel * 0.95F) : 0.0F;
        float alarmShake = coreOffline
                ? 0.0F
                : Math.max(
                        Math.max(over, flight.borderDash().active() ? 1.0F : 0.0F),
                        Math.max(heatCritical ? 0.55F : 0.0F, denyLevel * 0.8F));
        if (alarmShake > 0.001F) {
            float bx = (float)
                    (Math.sin(secs * 71.0F) * 0.6800000071525574 + Math.sin(secs * 43.0F) * 0.41999998688697815);
            float by = (float) (Math.sin(secs * 57.0F) * 0.5 + Math.sin(secs * 31.0F) * 0.3499999940395355);
            float k = 1.75F * alarmShake;
            shakeX = bx / 1.1F * k;
            shakeY = by / 0.85F * k;
        }

        frameHeat = heatCritical ? 1.0F : (heatWarmNow ? 1.0F : 0.0F);
        float heatStrobe = HudEase.fract(secs * 9.0F) < 0.45F ? 1.0F : 0.0F;
        frameHeatAlpha = heatCritical ? heatStrobe : 1.0F;
        if (coreOffline) {
            frameHeat = 0.0F;
            frameHeatAlpha = 1.0F;
        }

        MsdfEffects.setFrameFx(flowOut, over, redOut, shakeX, shakeY, secs);
        MsdfEffects.setHeat(frameHeat, frameHeatAlpha);
        MsdfEffects.setOffline(offlineWeight);
        frameFlow = flowOut;
        frameRed = redOut;
        frameGlitch = over;
        frameShakeX = shakeX;
        frameShakeY = shakeY;
        MsdfEffects.resetWipe();
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastFxDiagMs > 1000L) {
            lastFxDiagMs = nowMs;
            LOG.debug("[hudfx] kmh={} mach={} flow={} red={} stage={} throttle={} push={} dolly={}", new Object[] {
                Math.round(kmh),
                Math.round(mach * 100.0F) / 100.0F,
                Math.round(flow * 100.0F) / 100.0F,
                Math.round(red * 100.0F) / 100.0F,
                Math.round(stageLevelSmooth * 100.0F) / 100.0F,
                throttle,
                Math.round(hudPush * 100.0F) / 100.0F,
                Math.round(HudDepth.hudDolly() * 1000.0F) / 1000.0F
            });
        }
    }
}
