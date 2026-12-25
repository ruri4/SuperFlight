package one.ruri.superflight.client.render.gpu;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import one.ruri.superflight.client.hud.HudFx;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * HUD quad and mesh submission helpers with per-element uniform payloads.
 */
public final class HudQuads {
    private HudQuads() {}

    public static void submitHudQuad(
            GuiGraphicsExtractor graphics,
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            float x0,
            float y0,
            float x1,
            float y1,
            float u0,
            float v0,
            float u1,
            float v1,
            int color,
            byte[] uniformBytes) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle raw = new ScreenRectangle(
                        (int) Math.floor(Math.min(x0, x1)),
                        (int) Math.floor(Math.min(y0, y1)),
                        Math.max(1, (int) Math.ceil(Math.abs(x1 - x0))),
                        Math.max(1, (int) Math.ceil(Math.abs(y1 - y0))))
                .transformMaxBounds(pose);
        ScreenRectangle bounds = scissor != null ? scissor.intersection(raw) : raw;
        graphics.guiRenderState.addGuiElement(new UniformGuiQuadState(
                pipeline,
                textureSetup,
                pose,
                x0,
                y0,
                x1,
                y1,
                u0,
                v0,
                u1,
                v1,
                HudFx.fade(color),
                uniformBytes,
                scissor,
                bounds));
    }

    public static void submitHudQuad(
            GuiGraphicsExtractor graphics,
            GuiPipeline pipeline,
            float x0,
            float y0,
            float x1,
            float y1,
            int color,
            byte[] uniformBytes) {
        submitHudQuad(
                graphics,
                pipeline,
                TextureSetup.noTexture(),
                x0,
                y0,
                x1,
                y1,
                0.0F,
                0.0F,
                1.0F,
                1.0F,
                color,
                uniformBytes);
    }

    public static void submitHudMesh(
            GuiGraphicsExtractor graphics,
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            ScreenRectangle rawBounds,
            byte[] uniformBytes,
            Consumer<VertexConsumer> vertexEmitter) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle transformed = rawBounds.transformMaxBounds(pose);
        ScreenRectangle bounds = scissor != null ? scissor.intersection(transformed) : transformed;
        graphics.guiRenderState.addGuiElement(
                new UniformGuiMeshState(pipeline, textureSetup, uniformBytes, vertexEmitter, scissor, bounds));
    }

    public interface UniformGuiElementRenderState extends GuiElementRenderState {
        byte[] superflight$uniformBytes();
    }

    // The array only carries uniform bytes, and this record is never compared or used as a key.
    @SuppressWarnings("ArrayRecordComponent")
    public record UniformGuiQuadState(
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            Matrix3x2fc pose,
            float x0,
            float y0,
            float x1,
            float y1,
            float u0,
            float v0,
            float u1,
            float v1,
            int color,
            byte[] uniformBytes,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds)
            implements UniformGuiElementRenderState {
        @Override
        public byte[] superflight$uniformBytes() {
            return this.uniformBytes;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            consumer.addVertexWith2DPose(this.pose, this.x0, this.y0)
                    .setUv(this.u0, this.v0)
                    .setColor(this.color);
            consumer.addVertexWith2DPose(this.pose, this.x0, this.y1)
                    .setUv(this.u0, this.v1)
                    .setColor(this.color);
            consumer.addVertexWith2DPose(this.pose, this.x1, this.y1)
                    .setUv(this.u1, this.v1)
                    .setColor(this.color);
            consumer.addVertexWith2DPose(this.pose, this.x1, this.y0)
                    .setUv(this.u1, this.v0)
                    .setColor(this.color);
        }
    }

    // The array only carries uniform bytes, and this record is never compared or used as a key.
    @SuppressWarnings("ArrayRecordComponent")
    public record UniformGuiMeshState(
            GuiPipeline pipeline,
            TextureSetup textureSetup,
            byte[] uniformBytes,
            Consumer<VertexConsumer> vertexEmitter,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds)
            implements UniformGuiElementRenderState {
        @Override
        public byte[] superflight$uniformBytes() {
            return this.uniformBytes;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            this.vertexEmitter.accept(consumer);
        }
    }
}
