package one.ruri.superflight.client.render.effect;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.render.contrail.LocalTrail;
import one.ruri.superflight.client.render.contrail.VapourBursts;
import one.ruri.superflight.client.render.meteor.ChargeOrbRenderer;
import one.ruri.superflight.mixin.EntitySharedFlagInvoker;

public final class EffectEditMode {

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
}
