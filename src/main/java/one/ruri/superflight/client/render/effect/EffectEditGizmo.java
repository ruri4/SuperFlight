package one.ruri.superflight.client.render.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.gpu.LevelRenderFrame;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class EffectEditGizmo {
    private EffectEditGizmo() {}

    public static void onRenderAfterEntities(LevelRenderFrame frame) {
        if (EffectEditMode.isActive()) {
            String effectId = EffectEditMode.effectId();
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
