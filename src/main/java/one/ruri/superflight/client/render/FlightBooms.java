package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.ImpactSettings;
import one.ruri.superflight.config.client.OverdriveSettings;
import one.ruri.superflight.config.client.SoundSettings;
import one.ruri.superflight.config.client.Stage3Settings;
import one.ruri.superflight.network.SoundPackets;
import org.slf4j.Logger;

/** Triggers sonic booms, cooldown chimes, and observer audio cue broadcasts. */
public final class FlightBooms {
    private static final Logger LOG = ModLog.forClass(FlightBooms.class);
    private static volatile long boomTick = -1L;

    private FlightBooms() {}

    public static float getSecondsSinceBoom() {
        if (boomTick < 0L) {
            return -1.0F;
        }

        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? -1.0F : (float) (mc.level.getGameTime() - boomTick) / 20.0F;
    }

    public static void triggerBoom(int stage) {
        doBoom(stage);
    }

    public static void triggerBoostBoom() {
        doBoom(2);
    }

    private static void doBoom(int stage) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            if (stage < 3) {
                if (stage == 2) {
                    VapourBursts.triggerVapour(0.85F, 0.22F, 1.0F);
                }

                if (GeneralSettings.ENABLE_SONIC_BOOM.get() && GeneralSettings.ENABLE_SOUND.get()) {
                    float master = SoundSettings.MASTER_VOLUME.get().floatValue();
                    if (stage >= 3) {
                        playBoom(
                                ModSounds.BOOM_STAGE3,
                                Stage3Settings.STAGE3_BOOM_VOLUME.get().floatValue() * master,
                                0.85F);
                    } else if (stage >= 2) {
                        playBoom(
                                ModSounds.BOOM_STAGE2,
                                SoundSettings.BOOM_VOLUME_STAGE2.get().floatValue()
                                        * master
                                        * SoundSettings.BOOST_BOOM_VOLUME.get().floatValue(),
                                1.0F);
                        sendObserverCue(2);
                    } else {
                        playBoom(
                                ModSounds.BOOM_STAGE1,
                                SoundSettings.BOOM_VOLUME_STAGE1.get().floatValue()
                                        * master
                                        * SoundSettings.BOOST_BOOM_VOLUME.get().floatValue(),
                                1.0F);
                        sendObserverCue(1);
                    }
                }

                boomTick = mc.level == null ? -1L : mc.level.getGameTime();
                if (stage >= 3) {
                    FlightShake.shakePunch = FlightShake.odShakeEnabled()
                            ? ImpactSettings.PUNCH_STAGE3.get().floatValue()
                            : 0.0F;
                } else if (stage >= 2) {
                    FlightShake.shakePunch = ImpactSettings.PUNCH_STAGE2.get().floatValue();
                } else {
                    FlightShake.shakePunch = ImpactSettings.PUNCH_STAGE1.get().floatValue();
                }

                if (stage == 1) {
                    VapourBursts.triggerVapour(0.75F, 0.2F, 0.75F);
                }

                if (stage >= 2) {
                    if (FlightWind.windSound != null) {
                        FlightWind.windSound.fadeOutQuick();
                        FlightWind.windSound = null;
                    }

                    FlightWind.windDelayTicks = stage >= 3
                            ? Stage3Settings.STAGE3_WIND_DELAY.get()
                            : OverdriveSettings.STAGE2_WIND_DELAY.get();
                }
            }
        }
    }

    public static void onStage3Ignition() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            double bonus = FlightShake.odShakeEnabled() ? OverdriveSettings.BOOM_SHAKE_BONUS.get() : 0.0;
            FlightShake.shakePunch = (float) (bonus * 2.4);
            FlightShake.odReleaseShakeTicks = 60;
            boomTick = mc.level == null ? -1L : mc.level.getGameTime();
        }
    }

    public static void playCooldownReady() {
        playBoom(
                ModSounds.COOLDOWN_READY,
                SoundSettings.VOLUME_COOLDOWN.get().floatValue()
                        * SoundSettings.COOLDOWN_VOLUME.get().floatValue(),
                1.0F);
    }

    private static void sendSonicBoomToOthers(LocalPlayer player, double speed) {
        Minecraft mc = Minecraft.getInstance();
        if (player != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            if (GeneralSettings.ENABLE_SOUND.get()) {
                try {
                    ClientNetwork.sendToServer(new SoundPackets.C2SSonicBoom(
                            player.getX(), player.getY() + 0.35, player.getZ(), (float) speed));
                } catch (RuntimeException error) {
                    LOG.debug("sonic boom broadcast failed: {}", error.toString());
                }
            }
        }
    }

    static void sendObserverCue(int kind) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            if (GeneralSettings.ENABLE_SOUND.get()) {
                try {
                    ClientNetwork.sendToServer(new SoundPackets.C2SAudioCue(
                            kind, mc.player.getX(), mc.player.getY() + 0.35, mc.player.getZ()));
                } catch (RuntimeException error) {
                    LOG.debug("observer cue broadcast failed: {}", error.toString());
                }
            }
        }
    }

    static void playBoom(SoundEvent event, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            if (GeneralSettings.ENABLE_SOUND.get()) {
                SimpleSoundInstance instance = new SimpleSoundInstance(
                        event.location(),
                        SoundSource.PLAYERS,
                        volume,
                        pitch,
                        RandomSource.create(),
                        false,
                        0,
                        Attenuation.NONE,
                        0.0,
                        0.0,
                        0.0,
                        true);
                mc.getSoundManager().play(instance);
            }
        }
    }
}
