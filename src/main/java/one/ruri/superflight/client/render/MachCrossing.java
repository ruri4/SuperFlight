package one.ruri.superflight.client.render;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.SurvivalGate;
import one.ruri.superflight.config.client.EffectSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.ImpactSettings;
import one.ruri.superflight.config.client.SoundSettings;
import one.ruri.superflight.config.client.TrailSettings;
import org.slf4j.Logger;

/** Detects Mach crossings and sequences transonic, deceleration, and countdown vapour effects. */
public final class MachCrossing {
    private static final Logger LOG = ModLog.forClass(MachCrossing.class);
    static int decelVapourDelay = -1;
    static int decelVapourStep = -1;
    private static int transonicDelay = -1;
    private static int transonicStep = -1;
    private static final Random CLOUD_RANDOM = new Random();
    private static int crossingSuppressTicks;
    private static double lastSpeed;
    private static boolean machArmed = true;
    private static long lastMachBoomTick = -9223372036854775808L;
    private static long lastPreFlashTick = -9223372036854775808L;
    private static final float IGNITION_CROSSING_GUARD = 0.5F;

    private MachCrossing() {}

    public static void suppressMachCrossing(int ticks) {
        crossingSuppressTicks = Math.max(crossingSuppressTicks, ticks);
    }

    private static float crossingBoomGain() {
        return SoundSettings.CROSSING_BOOM_VOLUME.get().floatValue()
                * SoundSettings.MASTER_VOLUME.get().floatValue();
    }

    static void detectMachCrossing(Minecraft mc, LocalPlayer player) {
        if (player != null && mc.level != null && player.isFallFlying()) {
            double speed = player.getDeltaMovement().length();
            double previous = lastSpeed;
            lastSpeed = speed;
            int stage = FlightState.current().stage();
            boolean inScope = stage == 1 || stage == 2;
            if (!SurvivalGate.supersonicAllowed()) {
                machArmed = true;
            } else {
                double machOne = 17.15;
                double releaseBelow = 15.5;
                if (speed < 15.5) {
                    machArmed = true;
                }

                long now = mc.level.getGameTime();
                if (crossingSuppressTicks > 0) {
                    crossingSuppressTicks--;
                    machArmed = false;
                    lastMachBoomTick = now;
                } else {
                    double machPre = 16.978499999999997;
                    if (inScope && machArmed && previous < 16.978499999999997 && speed >= 16.978499999999997) {
                        float sinceIgnition = FlightBooms.getSecondsSinceBoom();
                        boolean quiet = sinceIgnition < 0.0F || sinceIgnition >= 0.5F;
                        boolean ready = lastPreFlashTick == -9223372036854775808L || now - lastPreFlashTick >= 60L;
                        if (quiet && ready) {
                            lastPreFlashTick = now;
                            machArmed = false;
                            lastMachBoomTick = now;
                            transonicStep = 1;
                            transonicDelay = 1;
                            VapourBursts.triggerVapour(0.4F, 0.15F, 0.52F);
                            FlightShake.crossingPunch = Math.max(
                                    FlightShake.crossingPunch, (float) (ImpactSettings.PUNCH_CROSSING.get() * 0.25));
                            LOG.debug("mach 0.99 pre-flash at {}", String.format("%.2f", speed));
                        }
                    }

                    if (inScope && machArmed && !(previous >= 17.15) && !(speed < 17.15)) {
                        float sinceBoom = FlightBooms.getSecondsSinceBoom();
                        if (!(sinceBoom >= 0.0F) || !(sinceBoom < 0.5F)) {
                            if (lastMachBoomTick == -9223372036854775808L || now - lastMachBoomTick >= 60L) {
                                machArmed = false;
                                lastMachBoomTick = now;
                                Vec3 look = player.getLookAngle();
                                Vec3 origin =
                                        player.position().add(0.0, 0.35, 0.0).add(look.scale(2.5));
                                VapourBursts.triggerVapour(1.0F, 0.22F, 1.0F);
                                if (GeneralSettings.ENABLE_SOUND.get()) {
                                    FlightBooms.playBoom(
                                            ModSounds.BOOM_CROSSING,
                                            SoundSettings.BOOM_VOLUME_CROSSING
                                                            .get()
                                                            .floatValue()
                                                    * crossingBoomGain(),
                                            1.0F);
                                }

                                FlightBooms.sendObserverCue(3);
                                FlightShake.crossingPunch = Math.max(
                                        FlightShake.crossingPunch,
                                        ImpactSettings.PUNCH_CROSSING.get().floatValue());
                                LOG.debug("cruise mach 1 crossing - boom cloud + camera hit");
                            }
                        }
                    }
                }
            }
        } else {
            machArmed = true;
        }
    }

    static void tickTransonic(Minecraft mc, LocalPlayer player) {
        if (transonicDelay >= 0) {
            if (transonicDelay > 0) {
                transonicDelay--;
            } else if (transonicStep == 1) {
                VapourBursts.triggerVapour(0.4F, 0.15F, 0.52F);
                FlightShake.shakePunch =
                        Math.max(FlightShake.shakePunch, (float) (ImpactSettings.PUNCH_CROSSING.get() * 0.25));
                transonicStep = 2;
                transonicDelay = 2;
            } else {
                VapourBursts.triggerVapour(1.0F, 0.22F, 1.0F);
                FlightBooms.playBoom(
                        ModSounds.BOOM_CROSSING,
                        SoundSettings.BOOM_VOLUME_CROSSING.get().floatValue(),
                        1.0F);
                FlightBooms.sendObserverCue(3);
                FlightShake.crossingPunch = Math.max(
                        FlightShake.crossingPunch,
                        ImpactSettings.PUNCH_CROSSING.get().floatValue());
                transonicStep = -1;
                transonicDelay = -1;
                LOG.debug("transonic sequence finished");
            }
        }
    }

    static void tickDecelVapour(LocalPlayer player) {
        if (decelVapourDelay >= 0) {
            if (decelVapourDelay == 0) {
                float sizeMul = TrailSettings.DECEL_CLOUD_SIZE.get().floatValue();
                float volMul = TrailSettings.DECEL_CLOUD_VOLUME.get().floatValue();
                float base = SoundSettings.BOOM_VOLUME_CROSSING.get().floatValue();
                if (decelVapourStep == 0) {
                    VapourBursts.triggerVapour(0.55F, 0.45F, 0.5F * sizeMul);
                    FlightBooms.playBoom(ModSounds.BOOM_CROSSING, base * 0.3F * volMul, 0.78F);
                    decelVapourStep = 1;
                    decelVapourDelay = 2;
                } else {
                    VapourBursts.triggerVapour(0.4F, 0.35F, 0.3F * sizeMul);
                    FlightBooms.playBoom(ModSounds.BOOM_CROSSING, base * 0.2F * volMul, 0.64F);
                    decelVapourDelay = -1;
                    decelVapourStep = -1;
                }
            } else {
                decelVapourDelay--;
            }
        }
    }

    static void tickCountdownClouds(Minecraft mc, LocalPlayer player) {
        FlightState flight = FlightState.current();
        if (player != null && mc.level != null) {
            if (flight.overdrive().charging()) {
                if (flight.overdrive().countdownTicksLeft() <= 20) {
                    if (EffectSettings.ENABLE_VAPOUR.get()) {
                        if (!(CLOUD_RANDOM.nextFloat() > 0.45F)) {
                            float size = 0.14F + CLOUD_RANDOM.nextFloat() * 0.2F;
                            VapourBursts.triggerVapourAround(0.55F, 0.26F, size, 1.7);
                        }
                    }
                }
            }
        }
    }
}
