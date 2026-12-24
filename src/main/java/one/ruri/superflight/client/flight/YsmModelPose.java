package one.ruri.superflight.client.flight;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.world.YsmCompat;
import org.joml.Quaternionf;

/** Evaluates Yes Steve Model orientation, animation muting, and glide-variable overrides. */
public final class YsmModelPose {
    private YsmModelPose() {}

    public static Quaternionf getYsmModelRotation(float bodyYaw) {
        Quaternionf q = new Quaternionf(RenderAttitude.RENDER_ATTITUDE);
        q.mul(new Quaternionf().rotationY((float) Math.toRadians(bodyYaw)));
        return q;
    }

    public static boolean isYsmModelHandled() {
        return ysmModelFlip() && !YsmCompat.selfModelDisabled();
    }

    public static boolean isYsmPronePose() {
        return isYsmAnimMuted() && RealisticFlight.cfgBool(FxConfig.MANEUVER_YSM_PRONE, true);
    }

    public static boolean isYsmAnimMuted() {
        return isYsmModelHandled()
                && RealisticFlight.cfgBool(FxConfig.MANEUVER_YSM_MUTE_ANIM, false)
                && RealisticFlight.isRealisticFlying(Minecraft.getInstance().player);
    }

    public static boolean isYsmGlideVarsNeutralized() {
        return isYsmModelHandled() && RealisticFlight.cfgBool(FxConfig.MANEUVER_YSM_NEUTRAL_GLIDE, true)
                ? RealisticFlight.isRealisticFlying(Minecraft.getInstance().player)
                : false;
    }

    private static boolean ysmModelFlip() {
        return !RealisticFlight.cfgBool(FxConfig.MANEUVER_YSM_MODEL_FLIP, true)
                ? false
                : FabricLoader.getInstance().isModLoaded("yes_steve_model")
                        || FabricLoader.getInstance().isModLoaded("ysm");
    }
}
