package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.world.ClientNetwork;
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

                if (FxSettings.cfgBool(FxConfig.ENABLE_SONIC_BOOM, true)
                        && FxSettings.cfgBool(FxConfig.ENABLE_SOUND, true)) {
                    float master = (float) FxSettings.cfgDouble(FxConfig.MASTER_VOLUME, 1.0);
                    if (stage >= 3) {
                        playBoom(
                                ModSounds.BOOM_STAGE3,
                                (float) FxSettings.cfgDouble(FxConfig.STAGE3_BOOM_VOLUME, 8.0) * master,
                                0.85F);
                    } else if (stage >= 2) {
                        playBoom(
                                ModSounds.BOOM_STAGE2,
                                (float) FxSettings.cfgDouble(FxConfig.BOOM_VOLUME_STAGE2, 6.0)
                                        * master
                                        * (float) FxSettings.cfgDouble(FxConfig.BOOST_BOOM_VOLUME, 1.0),
                                1.0F);
                        sendObserverCue(2);
                    } else {
                        playBoom(
                                ModSounds.BOOM_STAGE1,
                                (float) FxSettings.cfgDouble(FxConfig.BOOM_VOLUME_STAGE1, 2.0)
                                        * master
                                        * (float) FxSettings.cfgDouble(FxConfig.BOOST_BOOM_VOLUME, 1.0),
                                1.0F);
                        sendObserverCue(1);
                    }
                }

                boomTick = mc.level == null ? -1L : mc.level.getGameTime();
                if (stage >= 3) {
                    FlightShake.shakePunch = FlightShake.odShakeEnabled()
                            ? (float) FxSettings.cfgDouble(FxConfig.PUNCH_STAGE3, 12.0)
                            : 0.0F;
                } else if (stage >= 2) {
                    FlightShake.shakePunch = (float) FxSettings.cfgDouble(FxConfig.PUNCH_STAGE2, 5.0);
                } else {
                    FlightShake.shakePunch = (float) FxSettings.cfgDouble(FxConfig.PUNCH_STAGE1, 2.5);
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
                            ? FxSettings.cfgInt(FxConfig.STAGE3_WIND_DELAY, 45)
                            : FxSettings.cfgInt(FxConfig.STAGE2_WIND_DELAY, 40);
                }
            }
        }
    }

    public static void onStage3Ignition() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            double bonus = FlightShake.odShakeEnabled() ? FxSettings.cfgDouble(FxConfig.BOOM_SHAKE_BONUS, 5.0) : 0.0;
            FlightShake.shakePunch = (float) (bonus * 2.4);
            FlightShake.odReleaseShakeTicks = 60;
            boomTick = mc.level == null ? -1L : mc.level.getGameTime();
        }
    }

    public static void playCooldownReady() {
        playBoom(
                ModSounds.COOLDOWN_READY,
                (float) FxSettings.cfgDouble(FxConfig.VOLUME_COOLDOWN, 0.95)
                        * (float) FxSettings.cfgDouble(FxConfig.COOLDOWN_VOLUME, 1.0),
                1.0F);
    }

    private static void sendSonicBoomToOthers(LocalPlayer player, double speed) {
        Minecraft mc = Minecraft.getInstance();
        if (player != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            if (FxSettings.cfgBool(FxConfig.ENABLE_SOUND, true)) {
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
            if (FxSettings.cfgBool(FxConfig.ENABLE_SOUND, true)) {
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
            if (FxSettings.cfgBool(FxConfig.ENABLE_SOUND, true)) {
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
