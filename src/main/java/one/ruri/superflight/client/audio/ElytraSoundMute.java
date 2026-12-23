package one.ruri.superflight.client.audio;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.ElytraOnPlayerSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.DabrBoost;
import org.slf4j.Logger;

public class ElytraSoundMute {
    private static final Logger LOG = ModLog.forClass(ElytraSoundMute.class);
    private static final List<SoundInstance> ACTIVE = new ArrayList<>();

    public static SoundInstance filterSound(SoundInstance sound) {
        if (!(sound instanceof ElytraOnPlayerSoundInstance vanillaWind)) {
            return sound;
        }

        stopAll();
        if (DabrBoost.isActive()) {
            return null;
        }

        if (FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_SOUND.get()) {
            return null;
        }

        ScaledVanillaWindSound scaled = new ScaledVanillaWindSound(vanillaWind);
        ACTIVE.add(scaled);
        return scaled;
    }

    static float windGain() {
        return !FxConfig.SPEC.isLoaded() ? 1.0F : (float) Math.max(0.0, Math.min(2.0, FxConfig.MASTER_VOLUME.get()));
    }

    public static void onClientTick() {
        prune();
        if (DabrBoost.isActive()) {
            stopAll();
        } else {
            while (ACTIVE.size() > 1) {
                stop(ACTIVE.remove(0));
            }
        }
    }

    public static void silenceCurrent() {
        stopAll();
    }

    private static void prune() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() == null) {
            ACTIVE.clear();
        } else {
            Iterator<SoundInstance> it = ACTIVE.iterator();

            while (it.hasNext()) {
                if (!mc.getSoundManager().isActive(it.next())) {
                    it.remove();
                }
            }
        }
    }

    private static void stopAll() {
        if (!ACTIVE.isEmpty()) {
            for (SoundInstance sound : ACTIVE) {
                stop(sound);
            }

            ACTIVE.clear();
        }
    }

    private static void stop(SoundInstance sound) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null && mc.getSoundManager().isActive(sound)) {
                mc.getSoundManager().stop(sound);
                LOG.debug("extra vanilla elytra wind stopped (double layer guard)");
            }
        } catch (Throwable var2) {
            LOG.debug("could not stop a duplicate vanilla elytra wind sound: {}", var2.toString());
        }
    }
}
