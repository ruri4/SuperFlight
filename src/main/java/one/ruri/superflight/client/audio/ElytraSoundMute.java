package one.ruri.superflight.client.audio;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.ElytraOnPlayerSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.FlightState;
import org.slf4j.Logger;

public class ElytraSoundMute {
    private static final Logger LOG = ModLog.forClass(ElytraSoundMute.class);
    private static final List<SoundInstance> ACTIVE = new ArrayList<>();
    private static final double RESUME_MARGIN = 0.5;
    private static boolean slowInGear;

    public static SoundInstance filterSound(SoundInstance sound) {
        if (!(sound instanceof ElytraOnPlayerSoundInstance vanillaWind)) {
            return sound;
        }

        stopAll();
        // Reads the live stage: leaving a stage plays the vanilla wind before the next snapshot is published.
        if (DabrBoost.isActive() && !slowInGear) {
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
        boolean wasSlow = slowInGear;
        slowInGear = isSlowInGear();
        if (FlightState.current().stage() != 0 && !slowInGear) {
            stopAll();
            return;
        }

        while (ACTIVE.size() > 1) {
            stop(ACTIVE.remove(0));
        }

        if (slowInGear && !wasSlow && ACTIVE.isEmpty()) {
            startVanillaWind();
        }
    }

    /** Restores the vanilla wind once no stage is active. */
    static void resume() {
        LocalPlayer player = Minecraft.getInstance().player;
        prune();
        if (player != null && player.isFallFlying() && ACTIVE.isEmpty()) {
            startVanillaWind();
        }
    }

    // The boost wind loop is silent below this speed, so the vanilla elytra wind covers it.
    private static boolean isSlowInGear() {
        LocalPlayer player = Minecraft.getInstance().player;
        int stage = DabrBoost.getStage();
        if (player == null || !player.isFallFlying() || stage < 1 || stage > 2) {
            return false;
        }

        double start = FxConfig.SPEC.isLoaded() ? FxConfig.START_SPEED.get() : 5.0;
        double limit = slowInGear ? start + RESUME_MARGIN : start;
        return player.getDeltaMovement().length() < limit;
    }

    private static void startVanillaWind() {
        Minecraft mc = Minecraft.getInstance();
        try {
            mc.getSoundManager().play(new ElytraOnPlayerSoundInstance(mc.player));
        } catch (RuntimeException error) {
            LOG.debug("could not start the vanilla elytra wind sound: {}", error.toString());
        }
    }

    static void silenceCurrent() {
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
        } catch (RuntimeException error) {
            LOG.debug("could not stop a duplicate vanilla elytra wind sound: {}", error.toString());
        }
    }
}
