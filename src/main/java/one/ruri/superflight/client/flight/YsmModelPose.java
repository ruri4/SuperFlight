package one.ruri.superflight.client.flight;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.client.world.YsmCompat;
import one.ruri.superflight.config.client.ManeuverSettings;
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
        return isYsmAnimMuted() && ManeuverSettings.MANEUVER_YSM_PRONE.get();
    }

    public static boolean isYsmAnimMuted() {
        return isYsmModelHandled()
                && ManeuverSettings.MANEUVER_YSM_MUTE_ANIM.get()
                && RealisticFlight.isRealisticFlying(Minecraft.getInstance().player);
    }

    public static boolean isYsmGlideVarsNeutralized() {
        return isYsmModelHandled() && ManeuverSettings.MANEUVER_YSM_NEUTRAL_GLIDE.get()
                ? RealisticFlight.isRealisticFlying(Minecraft.getInstance().player)
                : false;
    }

    private static boolean ysmModelFlip() {
        return !ManeuverSettings.MANEUVER_YSM_MODEL_FLIP.get()
                ? false
                : FabricLoader.getInstance().isModLoaded("yes_steve_model")
                        || FabricLoader.getInstance().isModLoaded("ysm");
    }
}
