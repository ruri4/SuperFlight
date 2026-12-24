package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.audio.ThrusterEngineAudio;
import one.ruri.superflight.client.flight.FlightBinds;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.StageSpeeds;

public final class AfterburnerFx {
    private static final double CIRCLE_DRAW_UP = 0.09090909090909091;
    private static final double CIRCLE_DRAW_DOWN = 0.11904761904761904;
    private static final double PLUME_RISE = 0.3;
    private static final double PLUME_FALL = 0.05;
    private static final double THRUSTER_MACH_ON = 0.75;
    private static final double THRUSTER_BUILD_SECONDS = 0.5;
    private static final double THRUSTER_BOOST_SECONDS = 0.18;
    private static final double THRUSTER_FOLD_SECONDS = 0.45;
    private static final double THRUSTER_RISE = 0.1;
    private static final double THRUSTER_RISE_BOOST = 0.2777777777777778;
    private static final double THRUSTER_FALL = 0.1111111111111111;
    private static final double THRUSTER_FLAME_RISE = 0.075;
    static double thrusterScale = 0.85;
    private static boolean thrusterBuildSounded;
    private static boolean thrusterStowSounded;
    private static boolean boostSequence;
    private static boolean boostFired;
    private static int boostSequenceTicks;
    private static int boostBurstDelayTicks;
    private static final int BOOST_BURST_DELAY_TICKS = 3;
    private static int boostFlameTicks;
    static double reveal;
    static double draw;
    static double plume;

    public static void onClientTick() {
        FlightState flight = FlightState.current();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null && !mc.isPaused()) {
            int stage = flight.stage();
            boolean powered = stage >= 1 || EffectEditMode.isActive();
            boolean countingDown = stage == 3 && flight.overdrive().charging();

            draw = Math.max(0.0, draw - 0.11904761904761904);
            double target = 0.0;
            boolean speedLocked = flight.speedHold().locked();
            if (powered && !countingDown && (player.isFallFlying() || RealisticFlight.isRealisticFlying(player))) {
                target = flight.throttle();
                if (speedLocked) {
                    target = 1.0;
                }

                if (flight.overdriveBurning()) {
                    target = Math.max(target, 0.92);
                }
            }

            boolean editing = EffectEditMode.isActive()
                    && (EffectEditMode.isEditing("afterburner") || EffectEditMode.isEditing("thruster"));
            boolean placing = false;
            if (editing) {
                reveal = 1.0;
                plume = Math.max(plume, 0.9);
            }

            thrusterScale = EffectOffsets.scale("thruster");
            boolean flyingNow =
                    player.isFallFlying() || RealisticFlight.isRealisticFlying(player) || EffectEditMode.isActive();
            double mach = player.getDeltaMovement().length() / StageSpeeds.mach1Speed();
            ThrusterRenderer.passMach = mach;
            boolean burningOverdrive = flight.overdriveBurning();
            boolean leverOpen = flight.throttle() > 0.05;
            boolean thrustOn = leverOpen || speedLocked;
            boolean boostBuilding = boostSequence && !boostFired;
            boolean jetpackOn = jetpackVisualsEnabled();
            boolean canCarryThruster = powered && flyingNow && jetpackOn;
            boolean wantThruster = canCarryThruster && (boostBuilding || thrustOn && mach >= 0.75);
            if (!placing) {
                if (!wantThruster) {
                    if (plume <= 0.05 || !canCarryThruster) {
                        if (reveal > 0.02 && !thrusterStowSounded) {
                            thrusterStowSounded = true;
                            ThrusterSounds.playThrusterSound(
                                    ModSounds.THRUSTER_STOW, 0.9F * ThrusterSounds.thrusterGain(), 1.0F);
                        }

                        reveal = Math.max(0.0, reveal - 0.1111111111111111);
                    }
                } else {
                    boolean fast = boostBuilding || burningOverdrive;
                    reveal = Math.min(1.0, reveal + (fast ? 0.2777777777777778 : 0.1));
                    if (!thrusterBuildSounded) {
                        thrusterBuildSounded = true;
                        thrusterStowSounded = false;
                        if (fast) {
                            ThrusterSounds.playThrusterSound(
                                    ModSounds.THRUSTER_DEPLOY_FAST, 1.0F * ThrusterSounds.thrusterGain(), 1.0F);
                        } else {
                            ThrusterSounds.playBuildSound();
                        }
                    }

                    if (boostBuilding && reveal >= 0.999 && ++boostBurstDelayTicks >= 3) {
                        fireBoostBurst();
                    }
                }

                if (reveal < 0.999) {
                    target *= smoothStep(0.85, 1.0, reveal);
                }

                if (boostBuilding && reveal >= 0.999) {
                    target = 0.0;
                }

                if (reveal <= 0.02) {
                    thrusterBuildSounded = false;
                    thrusterStowSounded = false;
                    boostSequence = false;
                    boostFired = false;
                    boostSequenceTicks = 0;
                    boostBurstDelayTicks = 0;
                }

                if (boostSequence && !boostFired && ++boostSequenceTicks > 30) {
                    fireBoostBurst();
                }

                if (boostFlameTicks > 0) {
                    boostFlameTicks--;
                    target = 1.0;
                }
            }

            if (!placing && !jetpackOn) {
                reveal = 0.0;
                plume = 0.0;
                target = 0.0;
            } else if (!placing && (countingDown || flight.overdrive().burning())) {
                double keep = ModelDissolve.remaining(0.0F);
                reveal = Math.min(reveal, keep);
                plume = Math.min(plume, keep);
                target = Math.min(target, keep);
            }

            double flameRise = burningOverdrive ? 0.55 : 0.075;
            boolean braking = FlightBinds.throttleDown();
            double flameFall = flyingNow && !braking ? 0.05 : 0.3;
            plume = plume + (target - plume) * (target > plume ? flameRise : flameFall);
            ThrusterEngineAudio.tick(!placing && reveal > 0.05, plume, target > plume + 0.01, braking);
        }
    }

    static double smoothStep(double edge0, double edge1, double value) {
        double t = Math.max(0.0, Math.min(1.0, (value - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    public static boolean jetpackVisualsEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.JETPACK_ENABLED.get();
    }

    static boolean plumesEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SHOCKWAVES.get();
    }

    public static float plumeStrength() {
        return (float) plume;
    }

    public static float revealStrength() {
        return (float) reveal;
    }

    public static void onBoostKeyPress() {
        boostSequence = true;
        boostFired = false;
        boostSequenceTicks = 0;
        boostBurstDelayTicks = 0;
        boostFlameTicks = 0;
    }

    private static void fireBoostBurst() {
        if (!boostFired) {
            boostFired = true;
            boostSequenceTicks = 0;
            reveal = 1.0;
            plume = 1.0;
            boostFlameTicks = 14;
            FlightBooms.triggerBoostBoom();
            ThrusterEngineAudio.boostBurst();
        }
    }
}
