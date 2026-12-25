package one.ruri.superflight.client.render.overlay;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.render.meteor.ChargeOrbRenderer;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;

final class CountdownOrbs {
    private static final Random ORB_RANDOM = new Random();
    private static int chargeOrbCooldown;
    static float chargeLevel;
    static float chargePulse;

    private CountdownOrbs() {}

    static void tickChargeOrbs() {
        FlightState flight = FlightState.current();
        if (!flight.overdrive().charging()) {
            chargeOrbCooldown = 0;
            chargeLevel = 0.0F;
            ChargeOrbRenderer.reset();
        } else {
            int total = FlightState.Overdrive.COUNTDOWN_TICKS;
            int left = Math.max(0, flight.overdrive().countdownTicksLeft());
            float progress = 1.0F - Math.min(1.0F, (float) left / total);
            chargeLevel = progress;
            if (chargeOrbCooldown > 0) {
                chargeOrbCooldown--;
            }

            if (chargeOrbCooldown <= 0) {
                float remaining = 1.0F - progress;
                int gap = Math.max(1, Math.round(14.0F * remaining * remaining * remaining + 1.0F));
                float duration = 0.1F + 0.42F * remaining;
                float baseRadius = CountdownSettings.CHARGE_ORB_RADIUS.get().floatValue();
                float variance = CountdownSettings.CHARGE_ORB_VARIANCE.get().floatValue();
                float radius = baseRadius + ORB_RANDOM.nextFloat() * variance;
                ChargeOrbRenderer.spawn(Vec3.ZERO, duration, radius, 0.55F + 0.35F * progress);
                chargeOrbCooldown = gap;
                chargePulse = Math.max(chargePulse, 0.65F + 0.35F * progress);
                if (ORB_RANDOM.nextFloat() < 0.3F) {
                    boolean audible = GeneralSettings.ENABLE_SOUND.get();
                    float master = (float) SoundSettings.MASTER_VOLUME.get().doubleValue();
                    if (audible) {
                        EffectEditMode.playSound(
                                Minecraft.getInstance().getSoundManager(),
                                SimpleSoundInstance.forUI(
                                        Holder.direct(ModSounds.COUNTDOWN_CRACKLE),
                                        0.95F + progress * 1.25F,
                                        (0.08F + 0.12F * progress) * master));
                    }
                }
            }
        }
    }
}
