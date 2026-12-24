package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;

public final class RemoteSonicBoom {
    private static final double SOUND_SPEED = 2500.0;
    private static final double MAX_DISTANCE = 30000.0;
    private static final double MAX_DELAY_SECONDS = 4.0;
    private static final double EDGE_VOLUME = 0.1;
    private static long lastBoomMs;

    public static boolean recentlyScheduled(long windowMs) {
        return System.currentTimeMillis() - lastBoomMs < windowMs;
    }

    public static void accept(int senderId, double x, double y, double z, float speed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            if (GeneralSettings.ENABLE_SOUND.get() && GeneralSettings.ENABLE_SONIC_BOOM.get()) {
                Vec3 origin = new Vec3(x, y, z);
                double distance = mc.player.position().distanceTo(origin);
                if (!(distance > 30000.0)) {
                    double delaySeconds = Math.min(4.0, distance / 2500.0);
                    int delayTicks = (int) Math.min(6000L, Math.round(delaySeconds * 20.0));
                    float base =
                            (float) SoundSettings.BOOM_VOLUME_CROSSING.get().doubleValue();
                    double reference = 800.0;
                    double spread = reference / Math.max(reference, distance);
                    double nearness = Math.max(0.0, 1.0 - distance / 30000.0);
                    double edge = Math.max(0.0, Math.min(1.0, nearness / 0.1));
                    edge = edge * edge * (3.0 - 2.0 * edge);
                    float volume = (float) (base * Math.sqrt(spread) * edge);
                    float pitch = (float) (1.0 - 0.3 * Math.min(1.0, distance / 30000.0));
                    RandomSource random = RandomSource.create();
                    pitch *= 1.0F + (random.nextFloat() - 0.5F) * 0.03F;
                    SimpleSoundInstance instance = new SimpleSoundInstance(
                            ModSounds.BOOM_CROSSING.location(),
                            SoundSource.PLAYERS,
                            volume,
                            pitch,
                            random,
                            false,
                            delayTicks,
                            Attenuation.NONE,
                            x,
                            y,
                            z,
                            false);
                    EffectEditMode.playSound(mc.getSoundManager(), instance);
                    lastBoomMs = System.currentTimeMillis();
                }
            }
        }
    }

    private RemoteSonicBoom() {}
}
