package one.ruri.superflight.client.camera;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.input.BindInput;
import one.ruri.superflight.client.flight.input.ClientKeys;
import one.ruri.superflight.config.client.CompatSettings;

public final class CameraController {
    private static boolean flybyRearmWasDown;
    public static final int OFF = 0;
    public static final int SHOULDER = 1;
    public static final int CHASE = 2;
    public static final int FLYBY = 3;
    private static final String[] NAMES = new String[] {"OFF", "SHOULDER", "CHASE", "FLYBY"};
    static int mode = 0;
    static double lastCameraDistance;

    public static int getMode() {
        return mode;
    }

    public static boolean isActive() {
        return mode != 0 && cameraOverridesEnabled();
    }

    public static boolean cameraOverridesEnabled() {
        return CompatSettings.ENABLE_CAMERA_OVERRIDES.get();
    }

    public static boolean isFlybyActive() {
        return mode == 3;
    }

    public static String modeName() {
        if (mode != 0) {
            return NAMES[Math.max(0, Math.min(NAMES.length - 1, mode))];
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) {
            return "FIRST PERSON";
        }

        return switch (mc.options.getCameraType()) {
            case FIRST_PERSON -> "FIRST PERSON";
            case THIRD_PERSON_BACK -> "THIRD PERSON BACK";
            case THIRD_PERSON_FRONT -> "THIRD PERSON FRONT";
            default -> throw new MatchException(null, null);
        };
    }

    public static String modeHint() {
        return switch (mode) {
            case 1, 2 -> "Press V to switch view · Hold Alt to free-look";
            case 3 -> "Press V to switch view · X to re-arm camera";
            default -> "Press V to switch view";
        };
    }

    static boolean wearingUnit() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && ElytraPhysics.wearingUnit(mc.player);
    }

    private static boolean cinematicAllowed() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isFallFlying();
    }

    private static void fallBackFromCinematic() {
        if (mode == 2 || mode == 3) {
            setMode(1);
        }
    }

    public static double[] computeCamera(Camera camera, Entity entity, float partialTicks) {
        if (!cameraOverridesEnabled()) {
            return null;
        }

        double[] pose = CameraPose.computeRawCamera(entity, partialTicks);
        if (pose == null) {
            return null;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Vec3 eye = player.getEyePosition(partialTicks);
            CameraPose.clipToLineOfSight(pose, eye);
            lastCameraDistance = eye.distanceTo(new Vec3(pose[0], pose[1], pose[2]));
        }

        return pose;
    }

    public static boolean farCameraActive() {
        return lastCameraDistance > 8.0 && (mode == 1 || mode == 2);
    }

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        CameraNotice.drawNoticeChip(graphics);
        CameraZoom.drawZoomChip(graphics);
        Minecraft mc = Minecraft.getInstance();
        CameraCrosshair.draw(graphics, mc);
    }

    public static void setMode(int newMode) {
        mode = newMode;
        CameraPose.chaseSmoothPos = null;
        CameraPose.chaseSmoothLook = null;
        FlybyCamera.flybyPrevPos = null;
        FlybyCamera.flybyPos = null;
        FlybyCamera.flybyTicks = 0;
        FlybyCamera.flybyPassed = false;
        FlybyCamera.flybyWasBoosting = false;
        FlybyCamera.flybyPostBoostTicks = 0;
        CameraLens.fovSmooth = 0.0F / 0.0F;
        CameraLens.fovLastNanos = 0L;
        FreeLook.freeLook = false;
        FreeLook.freeYaw = 0.0F;
        FreeLook.freePitch = 0.0F;
        CameraNotice.showNotice(mode == 0 ? "FIRST PERSON" : NAMES[mode]);
        Minecraft mc = Minecraft.getInstance();
        if (mode != 0 && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static String wheelName() {
        Minecraft mc = Minecraft.getInstance();

        return switch (mode) {
            case 1 -> "SHLD";
            case 2 -> "CHASE";
            case 3 -> "FLYBY";
            default -> mc.options != null && mc.options.getCameraType() == CameraType.FIRST_PERSON ? "1P" : "3P";
        };
    }

    public static String cycleFromWheel() {
        Minecraft mc = Minecraft.getInstance();
        if (wearingUnit() && mc.player != null && mc.level != null) {
            cycleView();
        }

        return wheelName();
    }

    private static void cycleView() {
        Minecraft mc = Minecraft.getInstance();
        if (wearingUnit()) {
            boolean cinematic = cinematicAllowed();
            if (mode == 1) {
                if (cinematic) {
                    setMode(2);
                } else {
                    setMode(0);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    CameraNotice.showNotice(modeName());
                }
            } else if (mode == 2) {
                if (cinematic) {
                    setMode(3);
                } else {
                    setMode(0);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    CameraNotice.showNotice(modeName());
                }
            } else if (mode == 3) {
                setMode(0);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                CameraNotice.showNotice(modeName());
            } else {
                switch (mc.options.getCameraType()) {
                    case FIRST_PERSON:
                        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                        CameraNotice.showNotice(modeName());
                        break;
                    case THIRD_PERSON_BACK:
                        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                        CameraNotice.showNotice(modeName());
                        break;
                    case THIRD_PERSON_FRONT:
                        setMode(1);
                }
            }
        }
    }

    public static void onClientTickPre() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null) {
            ElytraPhysics.tickUnitPresence(mc.player);
            boolean worn = wearingUnit();
            if (!worn) {
                CameraZoom.cancelHold();
                if (mode != 0) {
                    setMode(0);
                }
            } else {
                if (!cinematicAllowed()) {
                    fallBackFromCinematic();
                }

                if (ClientKeys.pressed(mc.options.keyTogglePerspective) && mc.player != null && mc.level != null) {
                    cycleView();
                }

                boolean zoomView = mode == 1 || mode == 2;
                if (!zoomView) {
                    CameraZoom.cancelHold();
                }

                if (BindInput.pressed(4)) {
                    if (zoomView) {
                        CameraZoom.pressKey(4);
                    } else {
                        CameraNotice.showNotice("CAMERA ZOOM WORKS IN THE SHOULDER / CHASE VIEWS ONLY");
                    }
                }

                CameraZoom.tickKey(4);

                boolean flybyDown = InputConstants.isKeyDown(InputConstants.KEY_X);
                if (flybyDown && !flybyRearmWasDown && mc.player != null && mc.level != null && mode == 3) {
                    FlybyCamera.flybyPos = null;
                    FlybyCamera.flybyPrevPos = null;
                    FlybyCamera.flybyTicks = 0;
                    CameraLens.fovSmooth = 0.0F / 0.0F;
                    CameraLens.fovLastNanos = 0L;
                }

                flybyRearmWasDown = flybyDown;
            }
        }
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mode != 0 && mc.player == null) {
            setMode(0);
        }

        if (CameraNotice.noticeTicks > 0) {
            CameraNotice.noticeTicks--;
        }

        CameraZoom.flushZoomLevelIfIdle(BindInput.held(4));
        if (FreeLook.freeLook && !FreeLook.altDown() && !FreeLook.editOrbit) {
            FreeLook.freeLook = false;
            FreeLook.freeYaw = 0.0F;
            FreeLook.freePitch = 0.0F;
        }

        if (mode == 3 && mc.player != null && mc.level != null) {
            CameraFlybyTick.tick(mc);
        }

        if (mode != 0 && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }
}
