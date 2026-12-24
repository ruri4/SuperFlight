package one.ruri.superflight.client.flight;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.audio.WindLoopSound;
import one.ruri.superflight.client.render.ClientFxHandler;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.render.OdMeteorFx;
import one.ruri.superflight.config.ConfigSpec;
import org.slf4j.Logger;

public final class Stage3Sequence {
    private static final Logger LOG = ModLog.forClass(Stage3Sequence.class);
    public static final int OFF = 0;
    public static final int COUNTDOWN = 1;
    public static final int BURNING = 2;
    public static final int COUNTDOWN_TICKS = 60;
    public static final int BOOM_TICKS = 20;
    public static final int WIND_TICKS = 445;
    public static final int STAGE2_LAYER_TICKS = 40;
    private static int state = 0;
    private static int ticks;
    private static SoundInstance countdownSound;
    private static SoundInstance crackleSound;
    private static SoundInstance chargeSound;
    private static SoundInstance windSound;
    private static boolean windStarted;
    private static WindLoopSound stage2Wind;
    private static boolean stage2WindStarted;
    public static final int MODEL_WIRE_START_TICKS = 50;
    public static final int MODEL_WIRE_END_TICKS = 60;

    private Stage3Sequence() {}

    public static int getState() {
        return state;
    }

    public static boolean isBurning() {
        return state == 2;
    }

    public static int burnTicks() {
        return state == 2 ? ticks : -1;
    }

    public static void begin() {
        stopSounds();
        state = 1;
        ticks = 0;
        windStarted = false;
        crackleSound = play(ModSounds.COUNTDOWN_CRACKLE, 1.7F, 1.0F, 0.0);
        chargeSound = play(ModSounds.COUNTDOWN_CHARGE, 1.2F, 1.0F, 0.0);
        LOG.debug("stage 3 countdown started ({} ticks)", 60);
    }

    public static int countdownSecondsLeft() {
        if (state != 1) {
            return 0;
        }

        int left = 60 - ticks;
        return Math.max(1, (int) Math.ceil(left / 20.0));
    }

    public static float modelWireProgress(float partialTick) {
        if (state != 1 || !OdMeteorFx.shown()) {
            return -1.0F;
        }

        float elapsed = ticks + partialTick;
        return !(elapsed < 50.0F) && !(elapsed >= 60.0F) ? (elapsed - 50.0F) / 10.0F : -1.0F;
    }

    public static boolean modelHidden(float partialTick) {
        return OdMeteorFx.shown() && (state == 2 || state == 1 && ticks + partialTick >= 60.0F);
    }

    public static float modelWireKeep(float partialTick) {
        if (state == OFF || !OdMeteorFx.shown()) {
            return 1.0F;
        } else if (state == BURNING) {
            return 0.0F;
        } else {
            float elapsed = ticks + partialTick;
            if (elapsed < 50.0F) {
                return 1.0F;
            } else {
                return elapsed >= 60.0F ? 0.0F : 1.0F - (elapsed - 50.0F) / 10.0F;
            }
        }
    }

    public static int countdownTicksLeft() {
        return state == 1 ? Math.max(0, 60 - ticks) : 0;
    }

    public static int totalCountdownTicks() {
        return 60;
    }

    public static void tick() {
        if (state != 0) {
            ticks++;
            if (state == 1 && ticks >= 60) {
                state = 2;
                ticks = 0;
                ignite();
            } else if (state == 2 && !windStarted && ticks >= 20) {
                startWind();
            }
        }
    }

    public static void maybeLayerStage2Wind(int stage3TicksLeft) {
        if (state == 2 && !stage2WindStarted && stage3TicksLeft <= 40) {
            startStage2WindOverTail();
        }
    }

    private static void ignite() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            double volume = cfgDouble(FxConfig.STAGE3_BOOM_VOLUME, 12.0) * cfgDouble(FxConfig.OD_IGNITION_VOLUME, 1.0);
            play(ModSounds.BOOM_STAGE3, (float) volume, 1.0F, 0.0);
            DabrBoost.kickStage3();
            ClientFxHandler.onStage3Ignition();
            LOG.debug("stage 3 ignited - boom first, wind follows in {} ticks", 20);
        } else {
            stop();
        }
    }

    private static void startWind() {
        double volume = cfgDouble(FxConfig.STAGE3_WIND_VOLUME, 1.6);
        windSound = play(ModSounds.WIND_STAGE3, (float) volume, 1.0F, 0.0);
        windStarted = true;
        LOG.debug("stage 3 wind started (volume {})", volume);
    }

    public static WindLoopSound revertToStage2() {
        state = 0;
        ticks = 0;
        windStarted = false;
        if (countdownSound != null) {
            Minecraft.getInstance().getSoundManager().stop(countdownSound);
            countdownSound = null;
        }

        if (crackleSound != null) {
            Minecraft.getInstance().getSoundManager().stop(crackleSound);
            crackleSound = null;
        }

        if (chargeSound != null) {
            Minecraft.getInstance().getSoundManager().stop(chargeSound);
            chargeSound = null;
        }

        windSound = null;
        WindLoopSound carried = stage2Wind;
        stage2Wind = null;
        stage2WindStarted = false;
        return carried;
    }

    private static void startStage2WindOverTail() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            if (FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_SOUND.get()) {
                stage2WindStarted = true;
            } else {
                stage2Wind = new WindLoopSound(ModSounds.WIND_STAGE2);
                EffectEditMode.playSound(mc.getSoundManager(), stage2Wind);
                float tailGain = (float)
                        (cfgDouble(FxConfig.MASTER_VOLUME, 1.0) * cfgDouble(FxConfig.WIND_MAX_VOLUME_MULT, 1.0));
                stage2Wind.setTarget(0.85F * tailGain, 1.0F);
                stage2WindStarted = true;
                LOG.debug("stage 2 wind layered over the stage 3 tail");
            }
        }
    }

    public static void stop() {
        state = 0;
        ticks = 0;
        windStarted = false;
        stage2WindStarted = false;
        if (stage2Wind != null) {
            stage2Wind.fadeOut();
            stage2Wind = null;
        }

        stopSounds();
    }

    private static void stopSounds() {
        Minecraft mc = Minecraft.getInstance();
        if (countdownSound != null) {
            mc.getSoundManager().stop(countdownSound);
            countdownSound = null;
        }

        if (crackleSound != null) {
            mc.getSoundManager().stop(crackleSound);
            crackleSound = null;
        }

        if (chargeSound != null) {
            mc.getSoundManager().stop(chargeSound);
            chargeSound = null;
        }

        if (windSound != null) {
            mc.getSoundManager().stop(windSound);
            windSound = null;
        }
    }

    private static SoundInstance play(SoundEvent event, float volume, float pitch, double offset) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }

        if (FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_SOUND.get()) {
            return null;
        }

        Vec3 position = mc.player == null ? Vec3.ZERO : mc.player.position();
        Identifier location = event.location();
        float gain = volume;
        if (FxConfig.SPEC.isLoaded()) {
            gain *= (float) FxConfig.MASTER_VOLUME.get().doubleValue();
        }

        SoundInstance instance = new SimpleSoundInstance(
                location,
                SoundSource.PLAYERS,
                gain,
                pitch,
                RandomSource.create(),
                false,
                0,
                Attenuation.NONE,
                position.x + offset,
                position.y,
                position.z + offset,
                true);
        mc.getSoundManager().play(instance);
        return instance;
    }

    private static double cfgDouble(ConfigSpec.DoubleValue value, double fallback) {
        return value != null && FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
