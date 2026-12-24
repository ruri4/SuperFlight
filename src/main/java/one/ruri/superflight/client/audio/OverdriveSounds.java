package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.FlightListener;
import one.ruri.superflight.client.render.ClientFxHandler;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.config.ConfigSpec;
import org.slf4j.Logger;

/** Countdown, ignition boom and wind of OVERDRIVE. */
public final class OverdriveSounds implements FlightListener {
    private static final Logger LOG = ModLog.forClass(OverdriveSounds.class);
    private static final int WIND_DELAY_TICKS = 20;
    private static final int STAGE2_LAYER_TICKS = 40;
    private SoundInstance crackle;
    private SoundInstance charge;
    private SoundInstance wind;
    private boolean windStarted;
    private WindLoopSound stage2Wind;
    private boolean stage2WindStarted;

    @Override
    public void overdriveCharging() {
        stopSounds();
        windStarted = false;
        crackle = play(ModSounds.COUNTDOWN_CRACKLE, 1.7F);
        charge = play(ModSounds.COUNTDOWN_CHARGE, 1.2F);
    }

    @Override
    public void overdriveIgnited() {
        double volume = setting(FxConfig.STAGE3_BOOM_VOLUME, 12.0) * setting(FxConfig.OD_IGNITION_VOLUME, 1.0);
        play(ModSounds.BOOM_STAGE3, (float) volume);
    }

    @Override
    public void overdriveBurning(int burnTicks, int ticksLeft) {
        if (!windStarted && burnTicks >= WIND_DELAY_TICKS) {
            wind = play(ModSounds.WIND_STAGE3, (float) setting(FxConfig.STAGE3_WIND_VOLUME, 1.6));
            windStarted = true;
        }

        if (!stage2WindStarted && ticksLeft <= STAGE2_LAYER_TICKS) {
            layerStage2Wind();
        }
    }

    @Override
    public void overdriveBurnedOut() {
        // The burn wind rings out on its own, and the stage 2 wind carries on as the regular wind loop.
        wind = null;
        windStarted = false;
        stopSounds();
        if (stage2Wind != null) {
            ClientFxHandler.adoptWindLoop(stage2Wind);
            stage2Wind = null;
        }

        stage2WindStarted = false;
    }

    @Override
    public void overdriveStopped() {
        windStarted = false;
        stage2WindStarted = false;
        if (stage2Wind != null) {
            stage2Wind.fadeOut();
            stage2Wind = null;
        }

        stopSounds();
    }

    private void layerStage2Wind() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        stage2WindStarted = true;
        if (!soundEnabled()) {
            return;
        }

        stage2Wind = new WindLoopSound(ModSounds.WIND_STAGE2);
        EffectEditMode.playSound(mc.getSoundManager(), stage2Wind);
        float gain = (float) (setting(FxConfig.MASTER_VOLUME, 1.0) * setting(FxConfig.WIND_MAX_VOLUME_MULT, 1.0));
        stage2Wind.setTarget(0.85F * gain, 1.0F);
        LOG.debug("stage 2 wind layered over the stage 3 tail");
    }

    private void stopSounds() {
        stop(crackle);
        stop(charge);
        stop(wind);
        crackle = null;
        charge = null;
        wind = null;
    }

    private static void stop(SoundInstance sound) {
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().stop(sound);
        }
    }

    /** Null when there is no level or sound is off. */
    private static SoundInstance play(SoundEvent event, float volume) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !soundEnabled()) {
            return null;
        }

        Vec3 position = mc.player == null ? Vec3.ZERO : mc.player.position();
        SoundInstance instance = new SimpleSoundInstance(
                event.location(),
                SoundSource.PLAYERS,
                volume * (float) setting(FxConfig.MASTER_VOLUME, 1.0),
                1.0F,
                RandomSource.create(),
                false,
                0,
                Attenuation.NONE,
                position.x,
                position.y,
                position.z,
                true);
        mc.getSoundManager().play(instance);
        return instance;
    }

    private static boolean soundEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SOUND.get();
    }

    private static double setting(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
