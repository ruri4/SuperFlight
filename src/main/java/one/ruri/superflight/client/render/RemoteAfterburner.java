package one.ruri.superflight.client.render;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Manages remote player afterburner pass state and rendering. */
public final class RemoteAfterburner {
    private static @Nullable GpuTextureView remoteDepthView;
    private static boolean remotePassActive;
    private static int remoteSavedProgram;
    private static int remoteSavedVao;
    private static boolean remoteSavedDepth;
    private static boolean remoteSavedBlend;
    private static boolean remoteSavedCull;
    private static boolean remoteSavedDepthMask;
    private static int remoteSavedActiveTexture;
    private static int remoteSavedTexture0;
    private static int remoteSavedTexture1;
    private static int remoteSceneDepth = -1;
    private static int remoteSceneWidth = 1;
    private static int remoteSceneHeight = 1;

    private RemoteAfterburner() {}

    public static void setRemoteSceneDepth(int texture, int width, int height) {
        remoteSceneDepth = texture;
        remoteSceneWidth = Math.max(1, width);
        remoteSceneHeight = Math.max(1, height);
    }

    public static void setRemoteSceneDepthView(@Nullable GpuTextureView view) {
        remoteDepthView = view;
    }

    public static boolean beginRemotePass() {
        if (remotePassActive) {
            return true;
        }

        if (!ThrusterMesh.ensureInitialized()) {
            return false;
        }

        remotePassActive = true;
        return true;
    }

    public static void endRemotePass() {
        if (remotePassActive) {
            remotePassActive = false;
            PlumeRenderer.remoteOverdrivePalette = false;
        }
    }

    public static boolean drawRemoteFx(
            Minecraft mc,
            Vec3 camPos,
            double px,
            double py,
            double pz,
            Quaternionf attitude,
            float plumeStrength,
            float revealStrength,
            float mach,
            boolean overdrive,
            Vector3f worldForward,
            Vector3f worldUp,
            Vector3f worldRight,
            double time) {
        if (mc.level == null || attitude == null) {
            return false;
        }

        if (plumeStrength < 0.01F && revealStrength < 0.01F) {
            return false;
        }

        if (!ThrusterMesh.ensureInitialized()) {
            return false;
        }

        Quaternionf rot = new Quaternionf(attitude)
                .mul(new Quaternionf().rotationY(3.1415927F))
                .mul(new Quaternionf().rotationX((float) Math.toRadians(-90.0)));
        Quaternionf inv = new Quaternionf(rot).conjugate();
        Vec3 camRel = new Vec3(camPos.x - px, camPos.y - py, camPos.z - pz);
        Vec3 frameCamPos = AfterburnerPass.rotateVec(camRel, inv);
        Vec3 frameOrigin = Vec3.ZERO;
        Vec3 frameNormal = new Vec3(0.0, 1.0, 0.0);
        Vec3 frameRight = new Vec3(1.0, 0.0, 0.0);
        Vec3 frameUp = new Vec3(0.0, 0.0, 1.0);
        Vector3f camForward = AfterburnerPass.toVector(
                AfterburnerPass.rotateVec(new Vec3(worldForward.x, worldForward.y, worldForward.z), inv));
        Vector3f camUp =
                AfterburnerPass.toVector(AfterburnerPass.rotateVec(new Vec3(worldUp.x, worldUp.y, worldUp.z), inv));
        Vector3f camRight = AfterburnerPass.toVector(
                AfterburnerPass.rotateVec(new Vec3(worldRight.x, worldRight.y, worldRight.z), inv));
        Vec3 afterburnerOffset = EffectOffsets.raw("afterburner");
        Vec3 plumeOrigin = frameOrigin
                .add(frameRight.scale(afterburnerOffset.x))
                .add(frameNormal.scale(afterburnerOffset.y))
                .add(frameUp.scale(afterburnerOffset.z));
        Vec3 packOffset = EffectOffsets.raw("thruster");
        Vec3 thrusterOrigin = frameOrigin
                .add(frameRight.scale(packOffset.x))
                .add(frameNormal.scale(packOffset.y))
                .add(frameUp.scale(packOffset.z));
        Vec3 bodySpine = frameOrigin
                .add(frameRight.scale(packOffset.x))
                .add(frameNormal.scale(packOffset.y))
                .add(frameUp.scale(packOffset.z - 0.16));
        Vec3 bodyHip = bodySpine.add(frameNormal.scale(-0.2));
        Vec3 bodyChest = bodySpine.add(frameNormal.scale(0.55));
        Vec3 legFoot = bodySpine.add(frameNormal.scale(-1.1));
        Vec3 legKnee = bodySpine.add(frameNormal.scale(-0.2));
        float light = 0.92F;
        float partialTick = (float) (time - mc.level.getGameTime());
        double sunAngle =
                (((mc.level.getDefaultClockTime() + partialTick) % 24000.0) / 24000.0) * 3.141592653589793 * 2.0;
        Vec3 sunWorld = new Vec3(Math.sin(sunAngle), Math.max(Math.cos(sunAngle), 0.22), 0.0).normalize();
        double savedPlume = AfterburnerFx.plume;
        double savedReveal = AfterburnerFx.reveal;
        double savedScale = AfterburnerFx.thrusterScale;
        GpuTextureView savedDepthView = PlumeRenderer.passDepthView;
        int savedScreenW = PilotDepth.bodyDepthScreenW;
        int savedScreenH = PilotDepth.bodyDepthScreenH;
        double savedMach = ThrusterRenderer.passMach;
        Vec3 savedLightDir = ThrusterRenderer.passLightDir;
        Vec3 savedSkyDir = ThrusterRenderer.passSkyDir;
        boolean savedPalette = PlumeRenderer.remoteOverdrivePalette;

        try {
            AfterburnerFx.plume = plumeStrength;
            AfterburnerFx.reveal = overdrive ? 0.0 : revealStrength;
            AfterburnerFx.thrusterScale = EffectOffsets.scale("thruster");
            PlumeRenderer.passDepthView = remoteDepthView;
            if (remoteDepthView != null) {
                PilotDepth.bodyDepthScreenW = remoteSceneWidth;
                PilotDepth.bodyDepthScreenH = remoteSceneHeight;
            }

            ThrusterRenderer.passMach = mach;
            ThrusterRenderer.passLightDir = AfterburnerPass.rotateVec(sunWorld, inv);
            ThrusterRenderer.passSkyDir = AfterburnerPass.rotateVec(new Vec3(0.0, 1.0, 0.0), inv);
            PlumeRenderer.remoteOverdrivePalette = overdrive;
            if (AfterburnerFx.reveal > 0.01 && ThrusterMesh.thrusterSolidVerts > 0) {
                ThrusterRenderer.drawThruster(
                        frameCamPos,
                        thrusterOrigin,
                        frameNormal.scale(-1.0),
                        frameRight,
                        frameUp,
                        camForward,
                        camUp,
                        camRight,
                        time,
                        light,
                        bodyHip,
                        bodyChest,
                        legFoot,
                        legKnee);
            }

            double effectivePlume = overdrive ? 1.0 : AfterburnerFx.plume;
            AfterburnerFx.plume = effectivePlume;
            if (effectivePlume > 0.01) {
                double halfSpacing = EffectOffsets.spacing("afterburner") * 0.5;
                Vec3 sideOffset = frameRight.scale(halfSpacing);
                PlumeRenderer.drawPlume(
                        frameCamPos,
                        plumeOrigin.subtract(sideOffset),
                        frameNormal.scale(-1.0),
                        frameRight,
                        frameUp,
                        camForward,
                        camUp,
                        camRight,
                        time,
                        bodyHip,
                        bodyChest,
                        legFoot,
                        legKnee,
                        effectivePlume);
                PlumeRenderer.drawPlume(
                        frameCamPos,
                        plumeOrigin.add(sideOffset),
                        frameNormal.scale(-1.0),
                        frameRight,
                        frameUp,
                        camForward,
                        camUp,
                        camRight,
                        time,
                        bodyHip,
                        bodyChest,
                        legFoot,
                        legKnee,
                        effectivePlume);
            }

            return true;
        } finally {
            AfterburnerFx.plume = savedPlume;
            AfterburnerFx.reveal = savedReveal;
            AfterburnerFx.thrusterScale = savedScale;
            PlumeRenderer.passDepthView = savedDepthView;
            PilotDepth.bodyDepthScreenW = savedScreenW;
            PilotDepth.bodyDepthScreenH = savedScreenH;
            ThrusterRenderer.passMach = savedMach;
            ThrusterRenderer.passLightDir = savedLightDir;
            ThrusterRenderer.passSkyDir = savedSkyDir;
            PlumeRenderer.remoteOverdrivePalette = savedPalette;
        }
    }
}
