package one.ruri.superflight.client.render.gpu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public record LevelRenderFrame(
        LevelRenderer levelRenderer,
        PoseStack poseStack,
        Matrix4f projectionMatrix,
        Matrix4f viewRotationMatrix,
        Camera camera,
        @Nullable CameraRenderState cameraRenderState,
        @Nullable SubmitNodeCollector submitNodeCollector,
        DeltaTracker partialTick,
        ClientLevel level,
        boolean drivenModelsInline) {
    public Vec3 cameraPosition() {
        if (this.cameraRenderState != null) {
            return this.cameraRenderState.pos;
        }
        return this.camera == null ? Vec3.ZERO : this.camera.position();
    }
}
