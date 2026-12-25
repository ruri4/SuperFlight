package one.ruri.superflight.client.camera;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.gpu.LevelRenderFrame;
import one.ruri.superflight.client.render.meteor.RawMeteorRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Projects and draws the shoulder-camera aim reticle from captured matrices. */
public final class AimReticle {
    private static final Matrix4f CROSSHAIR_VIEW = new Matrix4f();
    private static final Matrix4f CROSSHAIR_PROJ = new Matrix4f();
    private static boolean crosshairMatricesReady;

    private AimReticle() {}

    public static void onCaptureCrosshairMatrices(LevelRenderFrame frame) {
        CROSSHAIR_VIEW.set(frame.poseStack().last().pose());
        CROSSHAIR_PROJ.set(frame.projectionMatrix());
        crosshairMatricesReady = true;
    }

    static void drawAimCircle(GuiGraphicsExtractor hud, int cx, int cy, int radius) {
        int segments = 20;

        for (int i = 0; i < segments; i++) {
            double angle = 6.283185307179586 * i / segments;
            int x = (int) Math.round(cx + Math.cos(angle) * radius);
            int y = (int) Math.round(cy + Math.sin(angle) * radius);
            hud.fill(x, y, x + 1, y + 1, -1);
        }
    }

    static double[] aimScreenPoint(Minecraft mc, int guiWidth, int guiHeight) {
        double cx = guiWidth / 2.0;
        double cy = guiHeight / 2.0;
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 eye = player.getEyePosition(partial);
            Vec3 look = player.getViewVector(partial);
            if (look.lengthSqr() < 1.0E-6) {
                return new double[] {cx, cy, 1.0};
            }

            look = look.normalize();
            Vec3 traceEnd = eye.add(look.scale(64.0));
            BlockHitResult blockHit = mc.level.clip(new ClipContext(eye, traceEnd, Block.OUTLINE, Fluid.NONE, player));
            Vec3 target = blockHit == null ? traceEnd : blockHit.getLocation();
            Camera camera = mc.gameRenderer.mainCamera();
            Vec3 camPos = camera.position();
            Vector3f lookVector = new Vector3f();
            Vector3f upVector = new Vector3f();
            Vector3f rightVector = new Vector3f();
            RawMeteorRenderer.stageCameraBasis(lookVector, upVector, rightVector);
            Vec3 forward = new Vec3(lookVector.x, lookVector.y, lookVector.z);
            Vec3 up = new Vec3(upVector.x, upVector.y, upVector.z);
            Vec3 right = new Vec3(rightVector.x, rightVector.y, rightVector.z);
            Vec3 rel = target.subtract(camPos);
            double depth = rel.dot(forward);
            if (depth <= 0.05) {
                return new double[] {cx, cy, 1.0};
            }

            double xCam = rel.dot(right);
            double yCam = rel.dot(up);
            if (crosshairMatricesReady) {
                Vector4f clip = new Vector4f((float) xCam, (float) yCam, (float) (-depth), 1.0F);
                CROSSHAIR_PROJ.transform(clip);
                if (clip.w > 1.0E-4F) {
                    return new double[] {
                        (clip.x / clip.w * 0.5 + 0.5) * guiWidth, (1.0 - (clip.y / clip.w * 0.5 + 0.5)) * guiHeight, 1.0
                    };
                }
            }

            double fov = Math.toRadians(Math.max(25.0, Math.min(120.0, CameraLens.lastFov)));
            double tanY = Math.tan(fov / 2.0);
            double tanX = tanY * ((double) guiWidth / guiHeight);
            double sx = cx + xCam / depth / tanX * (guiWidth / 2.0);
            double sy = cy - yCam / depth / tanY * (guiHeight / 2.0);
            return new double[] {sx, sy, 1.0};
        } else {
            return new double[] {cx, cy, 1.0};
        }
    }
}
