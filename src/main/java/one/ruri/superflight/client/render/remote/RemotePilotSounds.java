package one.ruri.superflight.client.render.remote;

import java.util.*;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.audio.RemoteFlightLoop;
import one.ruri.superflight.client.render.contrail.ContrailPuffs;
import one.ruri.superflight.client.render.contrail.LocalTrail;
import one.ruri.superflight.client.render.meteor.ChargeOrbRenderer;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.SoundSettings;

/** Drives spatial flight loops and charge orbs for remote pilots. */
public final class RemotePilotSounds {
    private static final Random ORB_RANDOM = new Random();
    private static final String[] FLIGHT_BANDS_AIR = new String[] {"near", "low", "mid"};
    private static final double[] FLIGHT_BAND_METERS_AIR = new double[] {300.0, 900.0, 2000.0};
    private static final String[] FLIGHT_BANDS_SUPER = new String[] {"near", "low", "mid", "far", "vfar"};
    private static final double[] FLIGHT_BAND_METERS_SUPER = new double[] {300.0, 900.0, 2500.0, 5500.0, 10000.0};
    private static final String[] FLIGHT_BANDS_OD = new String[] {"near", "low", "mid", "far", "vfar", "vfar2"};
    private static final double[] FLIGHT_BAND_METERS_OD = new double[] {300.0, 900.0, 2500.0, 5500.0, 10000.0, 20000.0};

    public static final double THIRD_PERSON_MASTER_VOLUME = 0.5;

    private RemotePilotSounds() {}

    public static void tickRemoteFlightSounds() {
        if (RemotePilots.DRIVEN.isEmpty()) {
            RemoteFlightLoop.stopAll();
        } else {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                double globalVolume = cfgVolume(SoundSettings.REMOTE_FLIGHT_VOLUME)
                        * cfgVolume(SoundSettings.REMOTE_MASTER_VOLUME)
                        * 0.5;
                double airVolume = cfgVolume(SoundSettings.REMOTE_AIR_VOLUME);
                double superVolume = cfgVolume(SoundSettings.REMOTE_SUPER_VOLUME);
                double odVolume = cfgVolume(SoundSettings.REMOTE_OD_VOLUME);
                long nowMs = System.currentTimeMillis();
                Set<Integer> live = new HashSet<>();
                StringBuilder probe = new StringBuilder();

                for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
                    live.add(driven.id);
                    double[] pose = driven.renderPose(nowMs);
                    double distance = -1.0;
                    double mach = 0.0;
                    boolean overdrive = false;
                    Map<String, Float> targets = new HashMap<>();
                    double doppler = 1.0;
                    boolean fallFlying = (driven.flags & 2) != 0;
                    boolean hovering = (driven.flags & 4) != 0;
                    if (RemoteHeadSync.isFresh(driven.id)
                            && mc.player != null
                            && nowMs - driven.lastMs <= 500L
                            && fallFlying) {
                        double dx = pose[0] - mc.player.getX();
                        double dy = pose[1] - mc.player.getY();
                        double dz = pose[2] - mc.player.getZ();
                        distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        double speed = Math.sqrt(driven.fxVelX * driven.fxVelX
                                + driven.fxVelY * driven.fxVelY
                                + driven.fxVelZ * driven.fxVelZ);
                        mach = speed / 343.0;
                        overdrive = (driven.fxFlags & 4) != 0;
                        double closing = distance > 0.001
                                ? -(driven.fxVelX * dx + driven.fxVelY * dy + driven.fxVelZ * dz) / distance
                                : 0.0;
                        doppler = Math.max(0.92, Math.min(1.08, 1.0 + closing / 343.0 * 0.12));
                        if (distance <= 50000.0) {
                            int stage = Math.max(0, driven.fxStage);
                            boolean odClass = stage >= 3 && driven.fxOdElapsed >= 4.0;
                            double stageGain = odClass ? 1.0 : (stage >= 2 ? 1.0 : (stage == 1 ? 0.6 : 0.4));
                            String cls = odClass ? "od" : (stage >= 1 ? "super" : "air");
                            double classRange;
                            String[] bands;
                            double[] centres;
                            double classUserVolume;
                            switch (cls) {
                                case "air":
                                    classRange = 150.0;
                                    bands = FLIGHT_BANDS_AIR;
                                    centres = FLIGHT_BAND_METERS_AIR;
                                    classUserVolume = airVolume;
                                    break;
                                case "super":
                                    classRange = 10000.0;
                                    bands = FLIGHT_BANDS_SUPER;
                                    centres = FLIGHT_BAND_METERS_SUPER;
                                    classUserVolume = superVolume;
                                    break;
                                default:
                                    classRange = 20000.0;
                                    bands = FLIGHT_BANDS_OD;
                                    centres = FLIGHT_BAND_METERS_OD;
                                    classUserVolume = odVolume;
                            }

                            if (distance <= classRange * 1.25) {
                                double reference = "air".equals(cls) ? 20.0 : 800.0;
                                double falloff = physicalFalloff(distance, reference, classRange, odClass ? 0.65 : 1.0);
                                if (odClass) {
                                    falloff *= 4.0;
                                }

                                double level = globalVolume * classUserVolume * stageGain * falloff;
                                double[] bandWeights = weights(centres, distance);

                                for (int b = 0; b < bands.length; b++) {
                                    if (!(bandWeights[b] <= 0.02)) {
                                        double gain = level * bandWeights[b];
                                        targets.put(cls + ":" + bands[b], (float) gain);
                                    }
                                }
                            }

                            targets = keepLoudest(targets, 2);
                        }
                    }

                    RemoteFlightLoop.apply(driven.id, targets, pose[0], pose[1], pose[2], (float) doppler);

                    if (probe.length() < 220) {
                        probe.append(" id=")
                                .append(driven.id)
                                .append(" d=")
                                .append(String.format(Locale.ROOT, "%.0f", distance))
                                .append(" m=")
                                .append(String.format(Locale.ROOT, "%.2f", mach))
                                .append(overdrive ? " od" : "")
                                .append(fallFlying ? " fly" : (hovering ? " hov" : " gnd"))
                                .append(" t=")
                                .append(targets.keySet());
                    }
                }

                RemoteFlightLoop.prune(live);
                if (SoundSettings.SOUND_PROBE.get() && LocalTrail.tick % 20L == 0L) {
                    RemoteSyncLog.syncLog("sound_probe driven=" + RemotePilots.DRIVEN.size() + " "
                            + RemoteFlightLoop.debugSummary() + probe);
                }
            }
        }
    }

    private static double cfgVolume(ConfigSpec.DoubleValue value) {
        return Math.max(0.0, Math.min(4.0, value.get()));
    }

    private static Map<String, Float> keepLoudest(Map<String, Float> targets, int keep) {
        if (targets.size() <= keep) {
            return targets;
        }

        List<Entry<String, Float>> list = new ArrayList<>(targets.entrySet());
        list.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
        Map<String, Float> out = new HashMap<>();

        for (int i = 0; i < keep; i++) {
            out.put(list.get(i).getKey(), list.get(i).getValue());
        }

        return out;
    }

    private static double[] weights(double[] centres, double value) {
        double[] out = new double[centres.length];
        if (value <= centres[0]) {
            out[0] = 1.0;
            return out;
        }

        for (int i = 0; i < centres.length - 1; i++) {
            if (value <= centres[i + 1]) {
                double t = (value - centres[i]) / (centres[i + 1] - centres[i]);
                out[i] = 1.0 - t;
                out[i + 1] = t;
                return out;
            }
        }

        out[centres.length - 1] = 1.0;
        return out;
    }

    public static void tickRemoteChargeOrbs() {
        if (!RemotePilots.DRIVEN.isEmpty()) {
            for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
                float progress = driven.fxCountdownProgress;
                if (!(progress < 0.0F) && !(progress >= 1.0F) && RemoteHeadSync.isFresh(driven.id)) {
                    if (driven.chargeOrbCooldown > 0) {
                        driven.chargeOrbCooldown--;
                    }

                    if (driven.chargeOrbCooldown <= 0) {
                        float remaining = 1.0F - progress;
                        int gap = Math.max(1, Math.round(14.0F * remaining * remaining * remaining + 1.0F));
                        float duration = 0.1F + 0.42F * remaining;
                        float baseRadius =
                                CountdownSettings.CHARGE_ORB_RADIUS.get().floatValue();
                        float variance =
                                CountdownSettings.CHARGE_ORB_VARIANCE.get().floatValue();
                        float radius = baseRadius + ORB_RANDOM.nextFloat() * variance;
                        ChargeOrbRenderer.spawnRemote(driven.id, duration, radius, 0.55F + 0.35F * progress);
                        driven.chargeOrbCooldown = gap;
                    }
                } else {
                    driven.chargeOrbCooldown = 0;
                    ChargeOrbRenderer.resetRemote(driven.id);
                }
            }
        }
    }

    private static double physicalFalloff(double distance, double reference, double range, double exponent) {
        if (distance <= reference) {
            return 1.0;
        }

        double spread = reference / distance;
        double nearness = Math.max(0.0, Math.min(1.0, 1.0 - distance / range));
        double edge = ContrailPuffs.smoothstep(0.0, 0.25, nearness);
        return Math.pow(spread, exponent) * edge;
    }
}
