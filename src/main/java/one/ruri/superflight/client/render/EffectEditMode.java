package one.ruri.superflight.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.mixin.EntitySharedFlagInvoker;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class EffectEditMode {
    private static final double FAKE_SPEED = 1.6;
    private static boolean active;
    private static Vec3 anchor = Vec3.ZERO;
    private static Vec3 savedPos = Vec3.ZERO;
    private static Vec3 savedMotion = Vec3.ZERO;
    private static boolean savedNoGravity;
    private static CameraType savedCamera = CameraType.FIRST_PERSON;
    private static int savedMode;
    private static String effectId = "afterburner";
    private static long previewBaseNanos = System.nanoTime();
    private static boolean previewPaused;
    private static int previewOrbTicks;
    private static int previewVapourTicks;

    public static boolean isActive() {
        return active;
    }

    public static boolean isEditing(String id) {
        return active && id != null && id.equals(effectId);
    }

    public static String effectId() {
        return effectId;
    }

    public static void setEffect(String id) {
        effectId = id;
        previewBaseNanos = System.nanoTime();
        previewOrbTicks = 0;
        previewVapourTicks = 0;
        ChargeOrbRenderer.reset();
    }

    public static boolean previewActive() {
        return active && !previewPaused;
    }

    public static boolean previewPaused() {
        return previewPaused;
    }

    public static void setPreviewPaused(boolean paused) {
        previewPaused = paused;
        previewBaseNanos = System.nanoTime();
    }

    public static double previewLoopSeconds(String id) {
        return switch (id) {
            case "vapour" -> 3.0;
            case "contrail" -> 4.0;
            case "odmeteor" -> 9.0;
            case "orb" -> 2.5;
            default -> 2.0;
        };
    }

    public static float previewPhase(String id) {
        double seconds = previewLoopSeconds(id);
        double elapsed = (System.nanoTime() - previewBaseNanos) / 1.0E9;
        double phase = elapsed / seconds % 1.0;
        return (float) phase;
    }

    public static void playSound(SoundManager manager, SoundInstance instance) {
        if (manager != null && instance != null && !active) {
            manager.play(instance);
        }
    }

    public static void enter(String id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            if (active) {
                exit();
            }

            active = true;
            effectId = id;
            previewPaused = false;
            previewBaseNanos = System.nanoTime();
            previewOrbTicks = 0;
            previewVapourTicks = 0;
            LocalTrail.reset();
            savedPos = player.position();
            savedMotion = player.getDeltaMovement();
            savedNoGravity = player.isNoGravity();
            savedCamera = mc.options.getCameraType();
            savedMode = CameraController.getMode();
            anchor = savedPos.add(0.0, 2.2, 0.0);
            player.setNoGravity(true);
            player.fallDistance = 0.0F;
            ((EntitySharedFlagInvoker) player).superflight$setSharedFlag(7, true);
            CameraController.setMode(1);
            FreeLook.setEditOrbit(true, 0.0F, -12.0F);
            LocalTrail.reset();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static void exit() {
        if (active) {
            active = false;
            previewPaused = false;
            ChargeOrbRenderer.reset();
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null) {
                ((EntitySharedFlagInvoker) player).superflight$setSharedFlag(7, false);
                player.setNoGravity(savedNoGravity);
                player.setDeltaMovement(savedMotion);
                player.setPos(savedPos.x, savedPos.y, savedPos.z);
                player.fallDistance = 0.0F;
            }

            FreeLook.setEditOrbit(false, 0.0F, 0.0F);
            CameraController.setMode(savedMode);
            if (mc.options != null) {
                mc.options.setCameraType(savedCamera);
            }
        }
    }

    public static void onClientTick() {
        if (active) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && mc.level != null) {
                ((EntitySharedFlagInvoker) player).superflight$setSharedFlag(7, true);
                player.setNoGravity(true);
                player.fallDistance = 0.0F;
                player.setDeltaMovement(0.0, 0.0, 1.6);
                player.setPos(anchor.x, anchor.y, anchor.z);
                if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }

                if (previewActive() && "orb".equals(effectId)) {
                    if (previewOrbTicks <= 0) {
                        previewOrbTicks = 4;
                        float scale = (float) EffectOffsets.scale("orb");
                        ChargeOrbRenderer.spawn(Vec3.ZERO, 1.8F, 1.0F * scale, 1.0F);
                    } else {
                        previewOrbTicks--;
                    }
                }

                if (previewActive() && "contrail".equals(effectId)) {
                    double nowTicks = (mc.level.getGameTime() & 16777215L) + 1.0;
                    LocalTrail.previewTick(mc.player, nowTicks);
                }

                if (previewActive() && "vapour".equals(effectId)) {
                    if (previewVapourTicks <= 0) {
                        previewVapourTicks = (int) Math.max(1.0, previewLoopSeconds("vapour") * 20.0);
                        VapourBursts.triggerVapour(1.0F, (float) (previewLoopSeconds("vapour") * 0.82), (float)
                                EffectOffsets.scale("vapour"));
                    } else {
                        previewVapourTicks--;
                    }
                }
            } else {
                exit();
            }
        }
    }

    public static boolean hasRealVisual(String id) {
        return "afterburner".equals(id)
                || "thruster".equals(id)
                || "airflow".equals(id)
                || "vapour".equals(id)
                || "orb".equals(id);
    }

    public static void onRenderAfterEntities(LevelRenderFrame frame) {
        if (active) {
            if ("odmeteor".equals(effectId)) {
                Minecraft mc = Minecraft.getInstance();
                LocalPlayer player = mc.player;
                if (player != null && mc.level != null) {
                    Vec3 right = EffectAnchor.right(player);
                    Vec3 up = EffectAnchor.up(player);
                    Vec3 forward = EffectAnchor.axis(player, player.getDeltaMovement());
                    Vec3 back = forward.scale(-1.0);
                    float partial = frame.partialTick().getGameTimeDeltaPartialTick(false);

                    Vec3 centre = switch (effectId) {
                        case "afterburner" ->
                            EffectAnchor.origin(player, partial, 0.35)
                                    .subtract(forward.scale(0.8))
                                    .add(EffectOffsets.worldOffset(player, "afterburner"));
                        case "thruster" ->
                            EffectAnchor.origin(player, partial, 0.35)
                                    .add(EffectOffsets.worldOffset(player, "thruster"));
                        case "vapour" ->
                            EffectAnchor.origin(player, partial, 0.35)
                                    .add(forward.scale(1.2))
                                    .add(EffectOffsets.worldOffset(player, "vapour"));
                        case "contrail" ->
                            player.getPosition(partial)
                                    .add(up.scale(0.45))
                                    .add(EffectOffsets.worldOffset(player, "contrail"));
                        case "orb" -> EffectAnchor.chargeAnchor(player, partial);
                        case "airflow" ->
                            EffectAnchor.origin(player, partial, 0.35)
                                    .add(forward.scale(1.2))
                                    .add(EffectOffsets.worldOffset(player, "airflow"));
                        case "odmeteor" ->
                            EffectAnchor.origin(player, partial, 0.35)
                                    .add(forward.scale(1.2))
                                    .add(EffectOffsets.worldOffset(player, "airflow"))
                                    .add(EffectOffsets.worldOffset(player, "odmeteor"));
                        default ->
                            player.getPosition(partial)
                                    .add(up.scale(1.0))
                                    .add(EffectOffsets.worldOffset(player, effectId));
                    };
                    double size =
                            EffectOffsets.scalable(effectId) ? Math.abs(EffectOffsets.component(effectId, 3)) : 1.0;
                    double width = Math.max(0.1, size);
                    double height = Math.max(0.1, size);
                    double length = EffectOffsets.lengthAdjustable(effectId)
                            ? Math.max(0.1, size * Math.abs(EffectOffsets.component(effectId, 4)))
                            : Math.max(0.1, size);
                    Vec3 hx = right.scale(width * 0.5);
                    Vec3 hy = up.scale(height * 0.5);
                    Vec3 hz = back.scale(length * 0.5);
                    Vec3[] corners = new Vec3[] {
                        centre.add(hx).add(hy).add(hz),
                        centre.add(hx).add(hy).subtract(hz),
                        centre.add(hx).subtract(hy).add(hz),
                        centre.add(hx).subtract(hy).subtract(hz),
                        centre.subtract(hx).add(hy).add(hz),
                        centre.subtract(hx).add(hy).subtract(hz),
                        centre.subtract(hx).subtract(hy).add(hz),
                        centre.subtract(hx).subtract(hy).subtract(hz)
                    };
                    int[][] edges = new int[][] {
                        {0, 1}, {0, 2}, {0, 4}, {1, 3}, {1, 5}, {2, 3}, {2, 6}, {3, 7}, {4, 5}, {4, 6}, {5, 7}, {6, 7}
                    };
                    Vec3 crossR0 = centre.subtract(hx.scale(1.35));
                    Vec3 crossR1 = centre.add(hx.scale(1.35));
                    Vec3 crossU0 = centre.subtract(hy.scale(1.35));
                    Vec3 crossU1 = centre.add(hy.scale(1.35));
                    Vec3 crossF0 = centre.subtract(hz.scale(1.35));
                    Vec3 crossF1 = centre.add(hz.scale(1.35));
                    Vec3 cam = frame.cameraPosition();
                    Vector3f lookV = new Vector3f(mc.gameRenderer.mainCamera().forwardVector());
                    Vec3 camLook = new Vec3(lookV.x, lookV.y, lookV.z).normalize();
                    double camDist = cam.distanceTo(centre);
                    float thickness = (float) Math.max(0.02, Math.min(0.22, camDist * 0.01));
                    float r = 0.25F;
                    float g = 0.92F;
                    float bl = 1.0F;
                    float alpha = 0.95F;
                    SubmitNodeCollector collector = frame.submitNodeCollector();
                    if (collector == null) {
                        return;
                    }

                    PoseStack ps = new PoseStack();
                    ps.translate(-cam.x, -cam.y, -cam.z);
                    collector.submitCustomGeometry(ps, RenderTypes.debugQuads(), (pose, buffer) -> {
                        Matrix4f m = pose.pose();

                        for (int[] edge : edges) {
                            ribbon(buffer, m, corners[edge[0]], corners[edge[1]], camLook, thickness, r, g, bl, alpha);
                        }

                        ribbon(buffer, m, crossR0, crossR1, camLook, thickness, r, g, bl, alpha);
                        ribbon(buffer, m, crossU0, crossU1, camLook, thickness, r, g, bl, alpha);
                        ribbon(buffer, m, crossF0, crossF1, camLook, thickness, r, g, bl, alpha);
                    });
                }
            }
        }
    }

    private static void ribbon(
            VertexConsumer consumer,
            Matrix4f matrix,
            Vec3 from,
            Vec3 to,
            Vec3 camLook,
            float thickness,
            float r,
            float g,
            float b,
            float a) {
        Vec3 dir = to.subtract(from);
        if (!(dir.lengthSqr() < 1.0E-8)) {
            Vec3 side = dir.cross(camLook);
            if (!(side.lengthSqr() < 1.0E-8)) {
                side = side.normalize().scale(thickness * 0.5);
                quad(
                        consumer,
                        matrix,
                        from.subtract(side),
                        from.add(side),
                        to.add(side),
                        to.subtract(side),
                        r,
                        g,
                        b,
                        a);
            }
        }
    }

    private static void quad(
            VertexConsumer consumer,
            Matrix4f matrix,
            Vec3 p0,
            Vec3 p1,
            Vec3 p2,
            Vec3 p3,
            float r,
            float g,
            float b,
            float a) {
        vertex(consumer, matrix, p0, r, g, b, a);
        vertex(consumer, matrix, p1, r, g, b, a);
        vertex(consumer, matrix, p2, r, g, b, a);
        vertex(consumer, matrix, p3, r, g, b, a);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, float r, float g, float b, float a) {
        consumer.addVertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z).setColor(r, g, b, a);
    }
}
