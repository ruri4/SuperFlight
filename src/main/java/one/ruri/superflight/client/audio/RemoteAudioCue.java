package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.render.EffectEditMode;

public final class RemoteAudioCue {
    private static final double[] RANGE = new double[] {0.0, 20000.0, 20000.0, 5000.0, 150000.0};

    private RemoteAudioCue() {}

    public static void play(int kind, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SOUND.get()) {
                if (kind >= 1 && kind < RANGE.length) {
                    double dx = x - mc.player.getX();
                    double dy = y - mc.player.getY();
                    double dz = z - mc.player.getZ();
                    double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    double range = RANGE[kind];
                    if (!(distance > range)) {
                        String band = kind == 4
                                ? (distance <= 3000.0 ? "near" : (distance <= 12000.0 ? "mid" : "far"))
                                : (distance <= 2000.0 ? "near" : (distance <= 8000.0 ? "mid" : "far"));
                        SoundEvent event = event(kind, band);
                        if (event != null) {
                            double reference = 800.0;
                            double spread = reference / Math.max(reference, distance);
                            double nearness = Math.max(0.0, 1.0 - distance / range);
                            double edge = Math.max(0.0, Math.min(1.0, nearness / 0.25));
                            edge = edge * edge * (3.0 - 2.0 * edge);
                            double gain = FxConfig.SPEC.isLoaded()
                                    ? Math.max(0.0, Math.min(4.0, FxConfig.REMOTE_BOOM_VOLUME.get()))
                                    : 1.0;
                            double kindGain = kind == 1 ? 1.8 : (kind == 2 ? 1.4 : (kind == 4 ? 1.6 : 1.0));
                            double master = FxConfig.SPEC.isLoaded()
                                    ? Math.max(0.0, Math.min(4.0, FxConfig.REMOTE_MASTER_VOLUME.get()))
                                    : 1.0;
                            double level = kind == 4 ? 1.0 : Math.sqrt(spread);
                            float volume = (float) (gain * master * kindGain * 0.5 * level * edge);
                            SimpleSoundInstance instance = new SimpleSoundInstance(
                                    event.location(),
                                    SoundSource.PLAYERS,
                                    volume,
                                    1.0F,
                                    RandomSource.create(),
                                    false,
                                    0,
                                    Attenuation.NONE,
                                    x,
                                    y,
                                    z,
                                    false);
                            EffectEditMode.playSound(mc.getSoundManager(), instance);
                        }
                    }
                }
            }
        }
    }

    public static void playOdExit(double x, double y, double z) {
        play(4, x, y, z);
    }

    private static SoundEvent event(int kind, String band) {
        if (kind == 1) {
            return switch (band) {
                case "near" -> ModSounds.CUE_BOOST1_NEAR;
                case "mid" -> ModSounds.CUE_BOOST1_MID;
                default -> ModSounds.CUE_BOOST1_FAR;
            };
        } else if (kind == 2) {
            return switch (band) {
                case "near" -> ModSounds.CUE_BOOST2_NEAR;
                case "mid" -> ModSounds.CUE_BOOST2_MID;
                default -> ModSounds.CUE_BOOST2_FAR;
            };
        } else if (kind == 4) {
            return switch (band) {
                case "near" -> ModSounds.CUE_OD_EXIT_NEAR;
                case "mid" -> ModSounds.CUE_OD_EXIT_MID;
                default -> ModSounds.CUE_OD_EXIT_FAR;
            };
        } else {
            return switch (band) {
                case "near" -> ModSounds.CUE_BOOM_NEAR;
                case "mid" -> ModSounds.CUE_BOOM_MID;
                default -> ModSounds.CUE_BOOM_FAR;
            };
        }
    }
}
