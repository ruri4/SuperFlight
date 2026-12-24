package one.ruri.superflight.client.render;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.config.ConfigSpec;

public class RingOverlay {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath("superflight", "textures/effect/shockwave_ring.png");
    private static final int TEX_SIZE = 512;
    private static final float DURATION_SECONDS = 0.55F;
    private static volatile long startTick = -1L;
    private static volatile int startStage = 0;

    public static void trigger(int stage) {
        Minecraft mc = Minecraft.getInstance();
        startTick = mc.level == null ? -1L : mc.level.getGameTime();
        startStage = stage;
    }

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (startTick >= 0L && cfgBool(FxConfig.ENABLE_BOOM_RING, true)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.gui.hud.isHidden()) {
                long now = mc.level.getGameTime();
                float ageSeconds = (float) (now - startTick) + deltaTracker.getGameTimeDeltaPartialTick(false);
                float progress = ageSeconds / 11.0F;
                if (!(progress >= 1.0F) && !(progress < 0.0F)) {
                    int screenWidth = mc.getWindow().getGuiScaledWidth();
                    int screenHeight = mc.getWindow().getGuiScaledHeight();
                    float maxSize = Math.max(screenWidth, screenHeight) * 1.9F;
                    float size = maxSize * (0.3F + 0.7F * (float) Math.sqrt(progress));
                    float alpha = (1.0F - progress) * (1.0F - progress) * 0.85F;
                    int tint = startStage >= 2 ? 16742964 : 9427199;
                    float red = (tint >> 16 & 0xFF) / 255.0F;
                    float green = (tint >> 8 & 0xFF) / 255.0F;
                    float blue = (tint & 0xFF) / 255.0F;
                    int argb = ARGB.colorFromFloat(alpha, red, green, blue);
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(screenWidth / 2.0F, screenHeight / 2.0F);
                    graphics.pose().scale(size / 512.0F, size / 512.0F);
                    graphics.blit(GuiPipeline.TEXTURED, TEXTURE, -256, -256, 0.0F, 0.0F, 512, 512, 512, 512, argb);
                    graphics.pose().popMatrix();
                } else {
                    startTick = -1L;
                }
            }
        }
    }

    private static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
