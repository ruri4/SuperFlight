package one.ruri.superflight.client.render.contrail;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.network.EffectPackets;
import org.slf4j.Logger;

/** Manages vapour burst trigger state, delays, offsets, and multiplayer broadcasts. */
public final class VapourBursts {
    private static final Logger LOG = ModLog.forClass(VapourBursts.class);
    public static float vapourPeak;
    public static float vapourSize = 1.0F;
    public static float vapourAge;
    public static float vapourDuration = 0.32F;
    public static float vapourSeed;
    public static int vapourDelay;
    public static float vapourDelayPeak;
    public static float vapourDelayDuration = 0.32F;
    public static float vapourDelaySize = 0.62F;
    public static Vec3 vapourOffset = Vec3.ZERO;
    private static final Random RANDOM = new Random();

    private VapourBursts() {}

    public static void triggerVapour(float peak, float durationSeconds, float size) {
        vapourPeak = peak;
        vapourDuration = Math.max(0.05F, durationSeconds);
        vapourSize = size;
        vapourAge = 0.0F;
        vapourSeed = RANDOM.nextFloat() * 40.0F;
        vapourOffset = Vec3.ZERO;
        sendVapourToOtherPlayers(peak, durationSeconds, size);
    }

    private static void sendVapourToOtherPlayers(float peak, float durationSeconds, float size) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null
                && mc.level != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            try {
                Vec3 motion = player.getDeltaMovement();
                Vec3 axis = motion.lengthSqr() > 1.0E-4
                        ? motion.normalize()
                        : player.getLookAngle().normalize();
                ClientNetwork.sendToServer(new EffectPackets.C2SFxEvent(
                        1,
                        player.getX(),
                        player.getY() + 0.6,
                        player.getZ(),
                        (float) axis.x,
                        (float) axis.y,
                        (float) axis.z,
                        peak,
                        durationSeconds,
                        size));
            } catch (RuntimeException error) {
                LOG.debug("vapour fx broadcast failed: {}", error.toString());
            }
        }
    }

    public static void triggerVapourAround(float peak, float durationSeconds, float size, double radius) {
        triggerVapour(peak, durationSeconds, size);
        vapourOffset = new Vec3(
                (RANDOM.nextDouble() - 0.5) * 2.0 * radius,
                (RANDOM.nextDouble() - 0.5) * 2.0 * radius,
                (RANDOM.nextDouble() - 0.5) * 2.0 * radius);
    }

    public static void triggerVapourDelayed(int ticks, float peak, float durationSeconds, float size) {
        vapourDelay = Math.max(1, ticks);
        vapourDelayPeak = peak;
        vapourDelayDuration = Math.max(0.05F, durationSeconds);
        vapourDelaySize = size;
    }
}
