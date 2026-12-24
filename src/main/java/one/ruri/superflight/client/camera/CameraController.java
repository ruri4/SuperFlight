package one.ruri.superflight.client.camera;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.BindInput;
import one.ruri.superflight.client.flight.ClientKeys;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightAxes;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.RenderAttitude;
import one.ruri.superflight.client.hud.HudRing;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.config.ConfigSpec;

public final class CameraController {
    private static final int FLYBY_REARM_KEY = 88;
    private static boolean flybyRearmWasDown;
    public static final int OFF = 0;
    public static final int SHOULDER = 1;
    public static final int CHASE = 2;
    public static final int FLYBY = 3;
    private static final String[] NAMES = new String[] {"OFF", "SHOULDER", "CHASE", "FLYBY"};
    static int mode = 0;
    private static Vec3 chaseSmoothPos;
    private static Vec3 chaseSmoothLook;
    private static long lastFrameNanos;
    static double lastCameraDistance;
    private static final Identifier CROSSHAIR_SPRITE = Identifier.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final float VANILLA_CHIP_TEXT_SCALE = 0.9F;

    public static int getMode() {
        return mode;
    }

    public static boolean isActive() {
        return mode != 0 && cameraOverridesEnabled();
    }

    public static boolean cameraOverridesEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_CAMERA_OVERRIDES.get();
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

    private static boolean wearingUnit() {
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

        double[] pose = computeRawCamera(camera, entity, partialTicks);
        if (pose == null) {
            return null;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Vec3 eye = player.getEyePosition(partialTicks);
            clipToLineOfSight(pose, eye);
            lastCameraDistance = eye.distanceTo(new Vec3(pose[0], pose[1], pose[2]));
        }

        return pose;
    }

    private static void clipToLineOfSight(double[] pose, Vec3 eye) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            Vec3 target = new Vec3(pose[0], pose[1], pose[2]);
            Vec3 delta = target.subtract(eye);
            double length = delta.length();
            if (!(length < 1.0)) {
                BlockHitResult hit = mc.level.clip(new ClipContext(eye, target, Block.COLLIDER, Fluid.NONE, mc.player));
                if (hit.getType() != Type.MISS) {
                    Vec3 safe = hit.getLocation().subtract(delta.scale(0.15 / length));
                    if (!(safe.subtract(eye).length() < 0.4)) {
                        pose[0] = safe.x;
                        pose[1] = safe.y;
                        pose[2] = safe.z;
                    }
                }
            }
        }
    }

    public static boolean farCameraActive() {
        return lastCameraDistance > 8.0 && (mode == 1 || mode == 2);
    }

    private static double[] computeRawCamera(Camera camera, Entity entity, float partialTicks) {
        if (entity instanceof LocalPlayer player && player == Minecraft.getInstance().player) {
            boolean realistic = RealisticFlight.isRealisticFlying(player);
            if (mode == 0 && !realistic) {
                return null;
            }

            if (realistic) {
                RenderAttitude.ensureRenderAttitude();
            }

            if (!wearingUnit()) {
                return null;
            }

            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return null;
            }

            if (mc.options.getCameraType().isFirstPerson()) {
                return null;
            }

            Vec3 eye = player.getEyePosition(partialTicks);
            float frameYaw = player.getViewYRot(partialTicks);
            float framePitch = player.getViewXRot(partialTicks);
            Vec3 forward = new Vec3(-Math.sin(Math.toRadians(frameYaw)), 0.0, Math.cos(Math.toRadians(frameYaw)));
            Vec3 right = new Vec3(Math.cos(Math.toRadians(frameYaw)), 0.0, Math.sin(Math.toRadians(frameYaw)));
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            Vec3 viewBasis = realistic ? FlightAxes.getAircraftForward() : viewDirection(player, framePitch);
            Vec3 rightBasis = realistic ? FlightAxes.getAircraftRight() : right;
            double zoomScale = mode != 1 && mode != 2 ? 1.0 : CameraZoom.distanceZoom;
            switch (mode) {
                case 0:
                    if (!realistic) {
                        return null;
                    }

                    boolean frontView = mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
                    Vec3 offsetPos = frontView
                            ? eye.add(FlightAxes.getAircraftForward().scale(4.0))
                            : eye.subtract(FlightAxes.getAircraftForward().scale(4.0));
                    return CameraShake.lookAngles(offsetPos, eye);
                case 1:
                    double distance = config(FxConfig.CAMERA_SHOULDER_DISTANCE, 4.0) * CameraZoom.distanceZoom;
                    double side = config(FxConfig.CAMERA_SHOULDER_SIDE, 1.1) * CameraZoom.distanceZoom;
                    double height = config(FxConfig.CAMERA_SHOULDER_HEIGHT, 0.7) * CameraZoom.distanceZoom;
                    if (FreeLook.isOrbitActive()) {
                        Vec3 dir = FreeLook.freeDirection(
                                player.getYRot(), player.getXRot(), FreeLook.freeYaw, FreeLook.freePitch);
                        Vec3 pos = eye.subtract(dir.scale(distance)).add(up.scale(height));
                        return CameraShake.lookAngles(pos, eye);
                    }

                    Vec3 view = viewBasis;
                    Vec3 shoulderPos = eye.subtract(view.scale(distance))
                            .add(rightBasis.scale(side))
                            .add(up.scale(height));
                    return CameraShake.buzz(
                            new double[] {shoulderPos.x, shoulderPos.y, shoulderPos.z, frameYaw, framePitch});
                case 2:
                    if (onFoot(player)) {
                        chaseSmoothPos = null;
                        chaseSmoothLook = null;
                        double walkDistance = Math.max(2.0, config(FxConfig.CAMERA_CHASE_DISTANCE, 4.0) * zoomScale);
                        return groundCamera(mc, eye, viewBasis, walkDistance, 0.0, rightBasis);
                    } else {
                        Vec3 velocity = player.getDeltaMovement();
                        Vec3 dir = velocity.lengthSqr() > 0.01 ? velocity.normalize() : forward;
                        double chaseDistance = (Math.min(config(FxConfig.CAMERA_CHASE_DISTANCE, 4.0), 4.5)
                                        + Math.min(1.5, velocity.length() * 0.25))
                                * zoomScale;
                        double chaseHeight = Math.min(config(FxConfig.CAMERA_CHASE_HEIGHT, 1.2), 1.6) * zoomScale;
                        if (FreeLook.isOrbitActive()) {
                            Vec3 freeDir = FreeLook.freeDirection(
                                    player.getYRot(), player.getXRot(), FreeLook.freeYaw, FreeLook.freePitch);
                            Vec3 pos =
                                    eye.subtract(freeDir.scale(chaseDistance)).add(up.scale(chaseHeight));
                            return CameraShake.lookAngles(pos, eye);
                        } else {
                            Vec3 targetPos =
                                    eye.subtract(dir.scale(chaseDistance)).add(up.scale(chaseHeight));
                            Vec3 targetLook = eye.add(dir.scale(6.0)).add(up.scale(0.8));
                            double smooth = Math.max(0.0, Math.min(1.0, config(FxConfig.CAMERA_CHASE_SMOOTH, 0.45)));
                            double dt = frameDelta();
                            double tau = 0.04 + smooth * 0.12;
                            double alpha = smooth >= 0.999 ? 1.0 : 1.0 - Math.exp(-dt / Math.max(0.01, tau));
                            Vec3 targetOffset = targetPos.subtract(eye);
                            Vec3 targetLookOffset = targetLook.subtract(eye);
                            if (chaseSmoothPos != null && chaseSmoothLook != null) {
                                chaseSmoothPos = chaseSmoothPos.add(
                                        targetOffset.subtract(chaseSmoothPos).scale(alpha));
                                chaseSmoothLook = chaseSmoothLook.add(targetLookOffset
                                        .subtract(chaseSmoothLook)
                                        .scale(alpha));
                            } else {
                                chaseSmoothPos = targetOffset;
                                chaseSmoothLook = targetLookOffset;
                            }

                            return CameraShake.lookAngles(eye.add(chaseSmoothPos), eye.add(chaseSmoothLook));
                        }
                    }
                case 3:
                    if (onFoot(player)) {
                        FlybyCamera.flybyPos = null;
                        FlybyCamera.flybyPrevPos = null;
                        double walkDistance = Math.max(2.0, 4.2 * zoomScale);
                        return groundCamera(mc, eye, viewBasis, walkDistance, 0.9 * zoomScale, rightBasis);
                    }

                    if (FlybyCamera.flybyPos == null) {
                        FlybyCamera.beginFlybyFollow(eye, player.getDeltaMovement(), viewDirection(player), right, up);
                    }

                    Vec3 cameraPos = FlybyCamera.flybyPrevPos == null
                            ? FlybyCamera.flybyPos
                            : FlybyCamera.flybyPrevPos.add(FlybyCamera.flybyPos
                                    .subtract(FlybyCamera.flybyPrevPos)
                                    .scale(partialTicks));
                    return CameraShake.lookAngles(FlybyCamera.flybyTerrainSafe(mc, cameraPos), eye);
                default:
                    return null;
            }
        } else {
            return null;
        }
    }

    private static Vec3 viewDirection(LocalPlayer player) {
        return viewDirection(player, player.getXRot());
    }

    private static Vec3 viewDirection(LocalPlayer player, float pitchDeg) {
        float yaw = (float) Math.toRadians(player.getYRot());
        float pitch = (float) Math.toRadians(pitchDeg);
        return new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    static Vec3 flightAxis(Vec3 velocity, Vec3 fallbackForward) {
        return velocity.lengthSqr() > 0.25 ? velocity.normalize() : fallbackForward;
    }

    private static boolean onFoot(LocalPlayer player) {
        return player.onGround() && !player.isFallFlying();
    }

    private static double[] groundCamera(Minecraft mc, Vec3 eye, Vec3 view, double distance, double side, Vec3 right) {
        Vec3 pos = eye.subtract(view.scale(distance));
        if (side != 0.0) {
            pos = pos.add(right.scale(side));
        }

        return CameraShake.lookAngles(FlybyCamera.flybyTerrainSafe(mc, pos), eye.add(view.scale(8.0)));
    }

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        CameraNotice.drawNoticeChip(graphics);
        CameraZoom.drawZoomChip(graphics);
        Minecraft mc = Minecraft.getInstance();
        if (mode == 1) {
            if (mc.player != null && mc.gui != null && !mc.gui.hud.isHidden() && mc.gui.screen() == null) {
                if (mc.player.isFallFlying()) {
                    boolean hideInFlight = !FxConfig.SPEC.isLoaded() || FxConfig.HIDE_CROSSHAIR_IN_FLIGHT.get();
                    if (hideInFlight) {
                        return;
                    }
                }

                GuiGraphicsExtractor hud = graphics;
                int width = mc.getWindow().getGuiScaledWidth();
                int height = mc.getWindow().getGuiScaledHeight();
                double[] aim = AimReticle.aimScreenPoint(mc, width, height);
                int aimX = (int) Math.round(Math.max(8.0, Math.min(width - 9.0, aim[0])));
                int aimY = (int) Math.round(Math.max(8.0, Math.min(height - 9.0, aim[1])));
                float hudScale = UiScale.hud(width, height);
                float originX = (width - 854.0F * hudScale) * 0.5F;
                float originY = height - 480.0F * hudScale;
                float stageX = (aimX - originX) / hudScale;
                float stageY = (aimY - originY) / hudScale;
                UiScale.pushHud(hud, width, height);
                if (UiSkin.vanilla()) {
                    hud.blitSprite(
                            GuiPipeline.CROSSHAIR,
                            CROSSHAIR_SPRITE,
                            Math.round(stageX) - 7,
                            Math.round(stageY) - 7,
                            15,
                            15);
                } else if (HudRing.available()) {
                    int color = 0xFF000000 | UiSkin.textRgb() & 16777215;
                    HudRing.draw(
                            hud, stageX - 3.5F, stageY - 3.5F, 7.0F, 7.0F, 3.0F, 0.9F, color, 1.0F, 0.0F, 0.0F, 0.0F);
                } else {
                    AimReticle.drawAimCircle(hud, Math.round(stageX), Math.round(stageY), 3);
                }

                UiScale.popHud(hud);
            }
        }
    }

    private static double frameDelta() {
        long now = System.nanoTime();
        double dt = lastFrameNanos == 0L ? 0.05 : (now - lastFrameNanos) / 1.0E9;
        lastFrameNanos = now;
        return Math.max(0.001, Math.min(0.2, dt));
    }

    static double config(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    public static void setMode(int newMode) {
        mode = newMode;
        chaseSmoothPos = null;
        chaseSmoothLook = null;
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

                if (BindInput.pressed(4)) {
                    if (mode != 1 && mode != 2) {
                        CameraNotice.showNotice("CAMERA ZOOM WORKS IN THE SHOULDER / CHASE VIEWS ONLY");
                    } else {
                        CameraZoom.cycleDistance();
                    }
                }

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
            LocalPlayer player = mc.player;
            Vec3 eye = player.getEyePosition(1.0F);
            new Vec3(-Math.sin(Math.toRadians(player.getYRot())), 0.0, Math.cos(Math.toRadians(player.getYRot())));
            Vec3 right = new Vec3(
                    Math.cos(Math.toRadians(player.getYRot())), 0.0, Math.sin(Math.toRadians(player.getYRot())));
            Vec3 up = new Vec3(0.0, 1.0, 0.0);
            boolean walking = player.onGround() && !player.isFallFlying();
            if (walking) {
                FlybyCamera.flybyPos = null;
                FlybyCamera.flybyPrevPos = null;
            } else if (FlybyCamera.flybyPos == null) {
                FlybyCamera.beginFlybyFollow(eye, player.getDeltaMovement(), viewDirection(player), right, up);
            } else {
                FlybyCamera.flybyPrevPos = FlybyCamera.flybyPos;
                Vec3 velocity = player.getDeltaMovement();
                double speed = velocity.length();
                double slow = Math.max(0.5, Math.min(0.999, config(FxConfig.CAMERA_FLYBY_SLOW, 0.97)));
                double relative = speed * (1.0 - slow);
                double cruise = !(relative >= 0.4) && !(speed <= 0.4) ? 1.0 - 0.4 / speed : slow;
                boolean boosting = FlightState.current().ignitePulseTicks() > 0;
                if (FlybyCamera.flybyWasBoosting && !boosting) {
                    FlybyCamera.flybyPostBoostTicks = 20;
                }

                FlybyCamera.flybyWasBoosting = boosting;
                double distanceBefore = FlybyCamera.flybyPos.distanceTo(eye);
                double cameraFactor;
                if (boosting) {
                    cameraFactor = distanceBefore > 80.0 ? 1.0 : 0.5;
                } else {
                    cameraFactor = cruise;
                }

                FlybyCamera.flybyPos = FlybyCamera.flybyPos.add(velocity.scale(cameraFactor));
                Vec3 safePos = FlybyCamera.flybyTerrainSafe(mc, FlybyCamera.flybyPos);
                FlybyCamera.flybyPos = FlybyCamera.flybyPos.add(
                        safePos.subtract(FlybyCamera.flybyPos).scale(0.6));
                FlybyCamera.flybyTicks++;
                double flybyDistance = FlybyCamera.flybyPos.distanceTo(eye);
                Vec3 axis = flightAxis(velocity, FlybyCamera.flybyAxis);
                FlybyCamera.flybyPassed = axis.dot(eye.subtract(FlybyCamera.flybyPos)) > 0.0;
                boolean expired = FlybyCamera.flybyTicks >= FlybyCamera.flybyMaxTicks;
                boolean receded = !boosting && flybyDistance > 70.0 && FlybyCamera.flybyTicks > 30;
                boolean emergency = flybyDistance > 400.0;
                if (FlybyCamera.flybyPostBoostTicks > 0 && !boosting) {
                    FlybyCamera.flybyPostBoostTicks--;
                } else if (!boosting && (expired || receded || emergency)) {
                    FlybyCamera.beginFlybyFollow(eye, velocity, viewDirection(player), right, up);
                }
            }
        }

        if (mode != 0 && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }
}
