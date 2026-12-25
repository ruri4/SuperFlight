package one.ruri.superflight.client.render.meteor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.effect.EffectClock;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import org.slf4j.Logger;

public final class RawShockwaveRenderer {
    private static final Logger LOG = one.ruri.superflight.ModLog.forClass(RawShockwaveRenderer.class);
    private static final int MAX_SHOCKS = 16;
    private static final int ORIGIN_OFFSET = 16;
    private static final int AXIS_OFFSET = ORIGIN_OFFSET + MAX_SHOCKS * 4;
    private static final int PARAM_FLOATS = AXIS_OFFSET + MAX_SHOCKS * 4;
    private static final String UBO_NAME = "ShockwaveParams";
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout(UBO_NAME);
    private static final RenderPipeline PIPELINE = MachPipelines.createFullscreenOverlayPipeline(
            "shockwave", "core/mach_shockwave", UBO_LAYOUT, MachPipelines.BLEND_ONE_ONE);
    private static boolean failed;
    private static final List<RawShockwaveRenderer.Shock> SHOCKS = new ArrayList<>();

    public static void warmUp() {}

    public static boolean available() {
        return !failed;
    }

    public static void trigger(Vec3 origin, Vec3 axis, double speed, double maxRadius, float strength) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            SHOCKS.add(new RawShockwaveRenderer.Shock(origin, axis, EffectClock.nanos(), speed, maxRadius, strength));

            while (SHOCKS.size() > MAX_SHOCKS) {
                SHOCKS.remove(0);
            }
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (ControlPanelScreen.isOpen() || failed) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        long nowNanos = EffectClock.nanos();
        SHOCKS.removeIf(shock -> {
            double age = (nowNanos - shock.bornNanos) / 1.0E9;
            double lifex = shock.maxRadius / shock.speed;
            return age > lifex || age > 5.5;
        });

        if (SHOCKS.isEmpty()) {
            return;
        }

        RenderSystem.assertOnRenderThread();
        try {
            render(mc, nowNanos / 1.0E9);
        } catch (Throwable error) {
            // Render failures must not abort frame rendering, and failed skips later passes.
            failed = true;
            LOG.error("mach ring shader failed", error);
        }
    }

    private static void render(Minecraft mc, double now) {
        Vec3 camPos = mc.gameRenderer.mainCamera().position();
        int count = Math.min(SHOCKS.size(), MAX_SHOCKS);

        MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);
        float[] buf = new float[PARAM_FLOATS];
        // Origins are camera-relative, so the camera position stays zero.
        buf[3] = count;
        buf[4] = basis.right().x;
        buf[5] = basis.right().y;
        buf[6] = basis.right().z;
        buf[7] = basis.tanHalfFov();
        buf[8] = basis.up().x;
        buf[9] = basis.up().y;
        buf[10] = basis.up().z;
        buf[11] = basis.aspect();
        buf[12] = basis.forward().x;
        buf[13] = basis.forward().y;
        buf[14] = basis.forward().z;

        for (int i = 0; i < count; i++) {
            RawShockwaveRenderer.Shock shock = SHOCKS.get(SHOCKS.size() - count + i);
            double ageSeconds = now - shock.bornNanos / 1.0E9;
            float radius = (float) Math.min(shock.maxRadius, ageSeconds * shock.speed);
            float life = (float) Math.min(1.0, ageSeconds / (shock.maxRadius / shock.speed));
            float alpha = shock.strength * (1.0F - life) * (1.0F - life);
            int originAt = ORIGIN_OFFSET + i * 4;
            buf[originAt] = (float) (shock.origin.x - camPos.x);
            buf[originAt + 1] = (float) (shock.origin.y - camPos.y);
            buf[originAt + 2] = (float) (shock.origin.z - camPos.z);
            buf[originAt + 3] = radius;
            int axisAt = AXIS_OFFSET + i * 4;
            buf[axisAt] = (float) shock.axis.x;
            buf[axisAt + 1] = (float) shock.axis.y;
            buf[axisAt + 2] = (float) shock.axis.z;
            buf[axisAt + 3] = alpha;
        }

        MachRender.drawFullscreenOverlay("Superflight Shockwave", PIPELINE, UBO_NAME, GpuUploads.packFloats(buf));
    }

    private static final class Shock {
        final Vec3 origin;
        final Vec3 axis;
        final long bornNanos;
        final double speed;
        final double maxRadius;
        final float strength;

        Shock(Vec3 origin, Vec3 axis, long bornNanos, double speed, double maxRadius, float strength) {
            this.origin = origin;
            this.axis = axis;
            this.bornNanos = bornNanos;
            this.speed = speed;
            this.maxRadius = maxRadius;
            this.strength = strength;
        }
    }
}
