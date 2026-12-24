package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.FlightListener;
import one.ruri.superflight.client.render.EffectEditMode;

/** Voice lines, the refusal cue and the vanilla elytra wind. */
public final class FlightSounds implements FlightListener {
    @Override
    public void stageEntered(int stage) {
        ElytraSoundMute.silenceCurrent();
    }

    @Override
    public void boostEnded() {
        ElytraSoundMute.resume();
    }

    @Override
    public void boostRefused() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_SOUND.get()) {
            return;
        }

        float gain = FxConfig.SPEC.isLoaded() ? FxConfig.MASTER_VOLUME.get().floatValue() : 1.0F;
        EffectEditMode.playSound(
                mc.getSoundManager(), SimpleSoundInstance.forUI(Holder.direct(ModSounds.UI_DENY), 1.0F, gain));
    }

    @Override
    public void overdriveCancelled() {
        VoiceCallout.overdriveCancelled();
    }

    @Override
    public void borderDashStarted() {
        VoiceCallout.warpJump();
    }

    @Override
    public void borderReached() {
        VoiceCallout.boundaryReached();
    }

    @Override
    public void autopilotEngaged() {
        VoiceCallout.autopilotEngaged();
    }

    @Override
    public void autopilotOverridden() {
        VoiceCallout.autopilotWarning();
    }
}
