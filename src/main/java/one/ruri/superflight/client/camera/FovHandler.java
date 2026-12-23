package one.ruri.superflight.client.camera;

import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.render.ClientFxHandler;
import org.slf4j.Logger;

public class FovHandler {
    private static final double MAX_PROJECTED_FOV = 150.0;
    private static final double REFERENCE_FOV = 70.0;
    private static final double FOV_SMOOTH_SECONDS = 0.09;
    private static float displayed = 1.0F;
    private static long lastNanos;
    private static final double BASE_SMOOTH_SECONDS = 0.18;
    private static float baseDisplayed = 0.0F / 0.0F;
    private static float lastAppliedFov = 0.0F / 0.0F;
    private static long lastFovJumpNanos;
    private static final Logger LOG = ModLog.forClass(FovHandler.class);

    public static double computeFov(Camera camera, float partialTick, double fov) {
        double result = fov;
        Minecraft mc = Minecraft.getInstance();
        if (FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_FOV.get() && !CameraController.isFlybyActive() && mc.player != null
            && (FxConfig.FOV_IN_FIRST_PERSON.get() || !mc.options.getCameraType().isFirstPerson())) {
            if (!mc.isPaused() && mc.gui.screen() == null) {
                float target = ClientFxHandler.getFovMultiplier();
                long now = System.nanoTime();
                double dt = lastNanos == 0L ? 0.0 : (now - lastNanos) / 1.0E9;
                lastNanos = now;
                if (!(dt <= 0.0) && !(dt > 0.25)) {
                    double alpha = 1.0 - Math.exp(-dt / 0.09);
                    displayed = displayed + (target - displayed) * (float) alpha;
                    if (Math.abs(target - displayed) < 5.0E-4F) {
                        displayed = target;
                    }
                } else {
                    displayed = target;
                }

                double rawBase = fov;
                if (!(dt <= 0.0) && !(dt > 0.25) && !Float.isNaN(baseDisplayed)) {
                    double baseAlpha = 1.0 - Math.exp(-dt / 0.18);
                    baseDisplayed = baseDisplayed + (float) ((rawBase - baseDisplayed) * baseAlpha);
                    if (Math.abs(rawBase - baseDisplayed) < 0.009999999776482582) {
                        baseDisplayed = (float) rawBase;
                    }
                } else {
                    baseDisplayed = (float) rawBase;
                }

                float multiplier = displayed;
                if (!(multiplier <= 1.0001F)) {
                    double base = baseDisplayed;
                    double allowed = 150.0 / base;
                    if (multiplier > allowed) {
                        multiplier = Math.max(1.0F, (float) allowed);
                    }

                    if (multiplier > 1.0001F) {
                        result = base * multiplier;
                    }

                    float applied = (float) (base * multiplier);
                    if (FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_DEBUG.get() && !Float.isNaN(lastAppliedFov)
                        && Math.abs(applied - lastAppliedFov) > 3.0F && System.nanoTime() - lastFovJumpNanos > 30000000L) {
                        lastFovJumpNanos = System.nanoTime();
                        LOG.debug("fov_jump applied={} prev={} base={} mult={} target={} dt={}ms stage={}",
                            new Object[] {String.format(Locale.ROOT, "%.2f", applied), String.format(Locale.ROOT, "%.2f", lastAppliedFov),
                                String.format(Locale.ROOT, "%.2f", base), String.format(Locale.ROOT, "%.3f", multiplier),
                                String.format(Locale.ROOT, "%.3f", target), String.format(Locale.ROOT, "%.1f", dt * 1000.0),
                                DabrBoost.getStage()});
                    }

                    lastAppliedFov = applied;
                }
            } else {
                lastNanos = 0L;
            }
        } else {
            lastNanos = 0L;
        }

        return result;
    }
}
