package one.ruri.superflight.client.camera;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.BorderDash;
import one.ruri.superflight.client.flight.ClientKeys;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.MachBinds;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.hud.HudRing;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.render.ClientFxHandler;
import one.ruri.superflight.client.render.EffectClock;
import one.ruri.superflight.client.render.LevelRenderFrame;
import one.ruri.superflight.client.render.RawMeteorRenderer;
import one.ruri.superflight.config.ConfigSpec;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class CameraController {
    private static final int FLYBY_REARM_KEY = 88;
    private static boolean flybyRearmWasDown;
    public static final int OFF = 0;
    public static final int SHOULDER = 1;
    public static final int CHASE = 2;
    public static final int FLYBY = 3;
    private static final String[] NAMES = new String[] {"OFF", "SHOULDER", "CHASE", "FLYBY"};
    private static int mode = 0;
    private static boolean freeLook;
    private static float freeYaw;
    private static float freePitch;
    private static Vec3 flybyPrevPos;
    private static Vec3 flybyPos;
    private static Vec3 flybyAxis = new Vec3(0.0, 0.0, 1.0);
    private static int flybyTicks;
    private static int flybyMaxTicks = 400;
    private static boolean flybyPassed;
    private static boolean flybyWasBoosting;
    private static int flybyPostBoostTicks;
    private static Vec3 chaseSmoothPos;
    private static Vec3 chaseSmoothLook;
    private static long lastFrameNanos;
    private static float fovSmooth = 0.0F / 0.0F;
    private static float fovLastApplied = 0.0F / 0.0F;
    private static long fovLastNanos;
    private static double distanceZoom = 1.0;
    private static double distanceZoomTarget = 1.0;
    private static long zoomSmoothLastNanos;
    private static double lastFov = 70.0;
    private static final Matrix4f CROSSHAIR_VIEW = new Matrix4f();
    private static final Matrix4f CROSSHAIR_PROJ = new Matrix4f();
    private static boolean crosshairMatricesReady;
    private static Vec3 aimPointCur;
    private static Vec3 aimPointPrev;
    private static boolean aimPointValid;
    private static long zoomHudLastChangeMs;
    private static final long ZOOM_HUD_LINGER_MS = 3000L;
    private static boolean zoomLevelLoaded;
    private static boolean zoomLevelDirty;
    private static int zoomLevelIdleTicks;
    private static final double ZOOM_DEFAULT = 1.0;
    private static final double AIM_REACH = 5.0;
    private static final double AIM_FAR = 64.0;
    private static final double ZOOM_HARD_MAX = 12.0;
    private static int noticeTicks;
    private static String noticeText = "";
    private static boolean editOrbit;
    private static volatile boolean altHeldFromEvent;
    private static double lastCameraDistance;
    private static final Identifier CROSSHAIR_SPRITE = Identifier.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final float VANILLA_CHIP_TEXT_SCALE = 0.9F;
    private static double buzzPhaseA;
    private static double buzzPhaseB;
    private static double buzzPhaseC;
    private static long buzzLastNanos;

    public static double distanceZoom() {
        return distanceZoom;
    }

    public static double zoomTarget() {
        return distanceZoomTarget;
    }

    public static boolean zoomIsDefault() {
        return Math.abs(distanceZoomTarget - 1.0) <= 0.001;
    }

    public static boolean zoomHudVisible() {
        return System.currentTimeMillis() - zoomHudLastChangeMs < 3000L;
    }

    private static double zoomStep() {
        return Math.max(0.1, config(FxConfig.CAMERA_ZOOM_STEP, 0.5));
    }

    private static double zoomMax() {
        return Math.min(12.0, Math.max(1.0, config(FxConfig.CAMERA_ZOOM_MAX, 6.0)));
    }

    private static double clampZoom(double value) {
        return Math.max(1.0, Math.min(zoomMax(), value));
    }

    private static void ensureZoomLevel() {
        if (!zoomLevelLoaded) {
            zoomLevelLoaded = true;
            if (FxConfig.SPEC.isLoaded() && Math.abs(zoomStep() - 1.12) < 0.001) {
                FxConfig.setValue(FxConfig.CAMERA_ZOOM_STEP, 0.5);
                FxConfig.saveClient();
            }

            distanceZoomTarget = clampZoom(FxConfig.SPEC.isLoaded() ? FxConfig.camZoomLevel() : 1.0);
            distanceZoom = distanceZoomTarget;
        }
    }

    private static void cycleDistance() {
        ensureZoomLevel();
        double next = distanceZoomTarget + zoomStep();
        if (next > zoomMax() + 1.0E-4) {
            next = 1.0;
        }

        distanceZoomTarget = clampZoom(next);
        zoomHudLastChangeMs = System.currentTimeMillis();
        zoomLevelDirty = true;
        zoomLevelIdleTicks = 0;
    }

    private static void resetZoom() {
        ensureZoomLevel();
        distanceZoomTarget = 1.0;
        zoomHudLastChangeMs = System.currentTimeMillis();
        zoomLevelDirty = true;
        zoomLevelIdleTicks = 0;
        showNotice("CAMERA ×1.00 DEFAULT");
    }

    private static void flushZoomLevelIfIdle(boolean anyHeld) {
        if (zoomLevelDirty) {
            if (anyHeld) {
                zoomLevelIdleTicks = 0;
            } else {
                zoomLevelIdleTicks++;
                if (zoomLevelIdleTicks >= 20) {
                    zoomLevelDirty = false;
                    zoomLevelIdleTicks = 0;
                    if (FxConfig.SPEC.isLoaded()) {
                        FxConfig.setValue(FxConfig.CAMERA_ZOOM_LEVEL, distanceZoomTarget);
                        FxConfig.saveClient();
                    }
                }
            }
        }
    }

    private static void tickZoomSmoothing() {
        ensureZoomLevel();
        long now = System.nanoTime();
        double dt = zoomSmoothLastNanos == 0L ? 0.016 : (now - zoomSmoothLastNanos) / 1.0E9;
        zoomSmoothLastNanos = now;
        dt = Math.max(0.001, Math.min(0.25, dt));
        double seconds = config(FxConfig.CAMERA_ZOOM_SMOOTH_SECONDS, 0.22);
        if (seconds <= 0.001) {
            distanceZoom = distanceZoomTarget;
        } else {
            double alpha = 1.0 - Math.exp(-dt / (seconds / 3.0));
            distanceZoom = distanceZoom + (distanceZoomTarget - distanceZoom) * alpha;
            if (Math.abs(distanceZoomTarget - distanceZoom) < 5.0E-4) {
                distanceZoom = distanceZoomTarget;
            }
        }
    }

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

    public static boolean captureTurn(Entity entity, double yawDelta, double pitchDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mode != 1 && mode != 2) {
            return false;
        } else if (BorderDash.isLocked()) {
            return false;
        } else if (entity == mc.player && altDown()) {
            freeLook = true;
            freeYaw += (float) (yawDelta * 0.15);
            freePitch = (float) Math.max(-89.0, Math.min(89.0, freePitch + (float) (pitchDelta * 0.15)));
            return true;
        } else {
            return false;
        }
    }

    public static boolean isOrbitActive() {
        boolean orbit = editOrbit || (mode == 1 || mode == 2) && freeLook && altDown() && !BorderDash.isLocked();
        return orbit;
    }

    public static void setEditOrbit(boolean on, float yaw, float pitch) {
        editOrbit = on;
        freeLook = on;
        freeYaw = yaw;
        freePitch = pitch;
    }

    public static void nudgeEditOrbit(float dYaw, float dPitch) {
        freeYaw += dYaw;
        freePitch = (float) Math.max(-89.0, Math.min(89.0, freePitch + dPitch));
    }

    public static boolean isFreeLooking() {
        return isOrbitActive();
    }

    public static void onKeyInput(int key, int scanCode, int action, int modifiers) {
        if (key == 342 || key == 346) {
            altHeldFromEvent = action != 0;
        }
    }

    private static boolean altDown() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) {
            return altHeldFromEvent;
        }

        return altHeldFromEvent
                || InputConstants.isKeyDown(InputConstants.KEY_LALT)
                || InputConstants.isKeyDown(InputConstants.KEY_RALT);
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
                RealisticFlight.ensureRenderAttitude();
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
            Vec3 viewBasis = realistic ? RealisticFlight.getAircraftForward() : viewDirection(player, framePitch);
            Vec3 rightBasis = realistic ? RealisticFlight.getAircraftRight() : right;
            double zoomScale = mode != 1 && mode != 2 ? 1.0 : distanceZoom;
            switch (mode) {
                case 0:
                    if (!realistic) {
                        return null;
                    }

                    boolean frontView = mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
                    Vec3 offsetPos = frontView
                            ? eye.add(RealisticFlight.getAircraftForward().scale(4.0))
                            : eye.subtract(RealisticFlight.getAircraftForward().scale(4.0));
                    return lookAngles(offsetPos, eye);
                case 1:
                    double distance = config(FxConfig.CAMERA_SHOULDER_DISTANCE, 4.0) * distanceZoom;
                    double side = config(FxConfig.CAMERA_SHOULDER_SIDE, 1.1) * distanceZoom;
                    double height = config(FxConfig.CAMERA_SHOULDER_HEIGHT, 0.7) * distanceZoom;
                    if (isOrbitActive()) {
                        Vec3 dir = freeDirection(player.getYRot(), player.getXRot(), freeYaw, freePitch);
                        Vec3 pos = eye.subtract(dir.scale(distance)).add(up.scale(height));
                        return lookAngles(pos, eye);
                    }

                    Vec3 view = viewBasis;
                    Vec3 shoulderPos = eye.subtract(view.scale(distance))
                            .add(rightBasis.scale(side))
                            .add(up.scale(height));
                    return buzz(new double[] {shoulderPos.x, shoulderPos.y, shoulderPos.z, frameYaw, framePitch});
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
                        if (isOrbitActive()) {
                            Vec3 freeDir = freeDirection(player.getYRot(), player.getXRot(), freeYaw, freePitch);
                            Vec3 pos =
                                    eye.subtract(freeDir.scale(chaseDistance)).add(up.scale(chaseHeight));
                            return lookAngles(pos, eye);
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

                            return lookAngles(eye.add(chaseSmoothPos), eye.add(chaseSmoothLook));
                        }
                    }
                case 3:
                    if (onFoot(player)) {
                        flybyPos = null;
                        flybyPrevPos = null;
                        double walkDistance = Math.max(2.0, 4.2 * zoomScale);
                        return groundCamera(mc, eye, viewBasis, walkDistance, 0.9 * zoomScale, rightBasis);
                    }

                    if (flybyPos == null) {
                        beginFlybyFollow(eye, player.getDeltaMovement(), viewDirection(player), right, up);
                    }

                    Vec3 cameraPos = flybyPrevPos == null
                            ? flybyPos
                            : flybyPrevPos.add(flybyPos.subtract(flybyPrevPos).scale(partialTicks));
                    return lookAngles(flybyTerrainSafe(mc, cameraPos), eye);
                default:
                    return null;
            }
        } else {
            return null;
        }
    }

    private static Vec3 freeDirection(float playerYaw, float basePitch, float yawOffset, float pitchOffset) {
        float yaw = (float) Math.toRadians(playerYaw + yawOffset);
        float pitchRad = (float) Math.toRadians(Math.max(-88.0F, Math.min(88.0F, basePitch + pitchOffset)));
        return new Vec3(-Math.sin(yaw) * Math.cos(pitchRad), -Math.sin(pitchRad), Math.cos(yaw) * Math.cos(pitchRad));
    }

    private static Vec3 viewDirection(LocalPlayer player) {
        return viewDirection(player, player.getXRot());
    }

    private static Vec3 viewDirection(LocalPlayer player, float pitchDeg) {
        float yaw = (float) Math.toRadians(player.getYRot());
        float pitch = (float) Math.toRadians(pitchDeg);
        return new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }

    private static Vec3 flightAxis(Vec3 velocity, Vec3 fallbackForward) {
        return velocity.lengthSqr() > 0.25 ? velocity.normalize() : fallbackForward;
    }

    private static Vec3 flybyTerrainSafe(Minecraft mc, Vec3 cameraPos) {
        if (mc.level == null) {
            return cameraPos;
        }

        int bx = Mth.floor(cameraPos.x);
        int bz = Mth.floor(cameraPos.z);
        BlockPos column = new BlockPos(bx, 0, bz);
        if (!mc.level.hasChunkAt(column)) {
            return cameraPos;
        }

        double surface = isNether(mc)
                ? netherColumnTop(mc, bx, bz, cameraPos.y)
                : mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (Double.isNaN(surface)) {
            return cameraPos;
        }

        double y = cameraPos.y;
        double minY = surface + 1.25;
        if (y < minY) {
            y = minY;
        }

        for (int i = 0; i < 8; i++) {
            BlockPos probe = new BlockPos(bx, Mth.floor(y + 0.2), bz);
            if (mc.level.getBlockState(probe).getCollisionShape(mc.level, probe).isEmpty()) {
                break;
            }

            y += 0.5;
        }

        return new Vec3(cameraPos.x, y, cameraPos.z);
    }

    private static boolean isNether(Minecraft mc) {
        return mc.level != null && mc.level.dimension() == Level.NETHER;
    }

    private static double netherColumnTop(Minecraft mc, int bx, int bz, double fromY) {
        if (mc.level == null) {
            return 0.0 / 0.0;
        }

        int minY = mc.level.getMinY();
        int maxY = mc.level.getMaxY();
        int start = Math.max(minY, Math.min(maxY, Mth.floor(fromY)));

        for (int y = start; y >= minY; y--) {
            BlockPos pos = new BlockPos(bx, y, bz);
            if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                return y + 1.0;
            }
        }

        return 0.0 / 0.0;
    }

    private static boolean onFoot(LocalPlayer player) {
        return player.onGround() && !player.isFallFlying();
    }

    private static double[] groundCamera(Minecraft mc, Vec3 eye, Vec3 view, double distance, double side, Vec3 right) {
        Vec3 pos = eye.subtract(view.scale(distance));
        if (side != 0.0) {
            pos = pos.add(right.scale(side));
        }

        return lookAngles(flybyTerrainSafe(mc, pos), eye.add(view.scale(8.0)));
    }

    private static void beginFlybyFollow(Vec3 eye, Vec3 velocity, Vec3 forward, Vec3 right, Vec3 up) {
        Vec3 axis = forward;
        Vec3 sideAxis = axis.cross(up);
        if (sideAxis.lengthSqr() < 1.0E-4) {
            sideAxis = right;
        } else {
            sideAxis = sideAxis.normalize();
        }

        double distance = Math.max(16.0, config(FxConfig.CAMERA_FLYBY_DISTANCE, 40.0));
        double side = Math.max(6.0, distance * 0.18);
        double height = Math.max(3.0, distance * 0.1);
        flybyAxis = axis;
        flybyPrevPos = eye.add(axis.scale(distance)).add(sideAxis.scale(side)).add(up.scale(height));
        flybyPos = flybyPrevPos;
        flybyTicks = 0;
        flybyPassed = false;
        flybyWasBoosting = false;
        flybyPostBoostTicks = 0;
        fovSmooth = 0.0F / 0.0F;
        fovLastNanos = 0L;
        double slow = Math.max(0.5, Math.min(0.999, config(FxConfig.CAMERA_FLYBY_SLOW, 0.97)));
        computeFlybyLifetime(distance, slow);
    }

    private static void computeFlybyLifetime(double distance, double slow) {
        double speed = playerSpeed();
        double relativeSpeed = Math.max(0.4, speed * (1.0 - slow));
        double seconds = (distance + 160.0) / (relativeSpeed * 20.0);
        seconds = Math.max(6.0, Math.min(12.0, seconds));
        flybyMaxTicks = (int) (seconds * 20.0);
    }

    private static double playerSpeed() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 0.0 : player.getDeltaMovement().length();
    }

    public static void onCaptureCrosshairMatrices(LevelRenderFrame frame) {
        CROSSHAIR_VIEW.set(frame.poseStack().last().pose());
        CROSSHAIR_PROJ.set(frame.projectionMatrix());
        crosshairMatricesReady = true;
    }

    public static void adjustFog(Camera camera, float partialTick, FogData fog) {
        if (mode != 0) {
            double distance = lastCameraDistance;
            if (!(distance < 16.0)) {
                float near = fog.environmentalStart;
                float far = fog.environmentalEnd;
                float wantedNear = (float) Math.max(near, distance - 8.0);
                float wantedFar = (float) Math.max(far, distance + 48.0);
                if (wantedNear > near) {
                    near = wantedNear;
                    fog.environmentalStart = near;
                    fog.renderDistanceStart = Math.max(fog.renderDistanceStart, near);
                }

                if (wantedFar > far) {
                    far = wantedFar;
                    fog.environmentalEnd = far;
                    fog.renderDistanceEnd = Math.max(fog.renderDistanceEnd, far);
                    fog.skyEnd = Math.max(fog.skyEnd, far);
                }
            }
        }
    }

    public static double computeFov(Camera camera, float partialTick, double fov) {
        tickZoomSmoothing();
        lastFov = fov;
        if (mode == 3) {
            Minecraft pausedCheck = Minecraft.getInstance();
            if (!pausedCheck.isPaused() && pausedCheck.gui.screen() == null) {
                LocalPlayer player = pausedCheck.player;
                if (player != null) {
                    Vec3 cameraPos = camera.position();
                    Vec3 eye = player.getEyePosition(partialTick);
                    double distance = cameraPos.distanceTo(eye);
                    if (!(distance < 0.5)) {
                        if (!player.onGround() || player.isFallFlying()) {
                            Vec3 velocity = player.getDeltaMovement();
                            Vec3 axis = flightAxis(velocity, flybyAxis);
                            double axial = axis.dot(cameraPos.subtract(eye));
                            boolean zoomPhase = axial < 18.0;
                            double base = fov;
                            double target = base;
                            if (zoomPhase) {
                                double fraction = 0.22;
                                double telephoto = Math.toDegrees(2.0 * Math.atan(1.8 / (2.0 * distance * fraction)));
                                target = Math.max(12.0, Math.min(base, telephoto));
                            }

                            long now = System.nanoTime();
                            double dt = fovLastNanos == 0L ? 0.05 : (now - fovLastNanos) / 1.0E9;
                            fovLastNanos = now;
                            dt = Math.max(0.001, Math.min(0.2, dt));
                            if (Float.isNaN(fovSmooth)) {
                                fovSmooth = (float) target;
                            } else {
                                double alpha = 1.0 - Math.exp(-dt / 0.45);
                                fovSmooth = fovSmooth + (float) ((target - fovSmooth) * alpha);
                            }

                            float applied = (float) Math.max(12.0, Math.min(base, fovSmooth));
                            fovLastApplied = applied;
                            return applied;
                        }
                    }
                }
            } else {
                if (!Float.isNaN(fovLastApplied)) {
                    return fovLastApplied;
                }
            }
        }

        return fov;
    }

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        drawNoticeChip(graphics);
        drawZoomChip(graphics);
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
                double[] aim = aimScreenPoint(mc, width, height);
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
                    drawAimCircle(hud, Math.round(stageX), Math.round(stageY), 3);
                }

                UiScale.popHud(hud);
            }
        }
    }

    private static void drawAimCircle(GuiGraphicsExtractor hud, int cx, int cy, int radius) {
        int segments = 20;

        for (int i = 0; i < segments; i++) {
            double angle = 6.283185307179586 * i / segments;
            int x = (int) Math.round(cx + Math.cos(angle) * radius);
            int y = (int) Math.round(cy + Math.sin(angle) * radius);
            hud.fill(x, y, x + 1, y + 1, -1);
        }
    }

    private static void drawAimCross(GuiGraphicsExtractor hud, int cx, int cy, int radius) {
        for (int i = -radius; i <= radius; i++) {
            hud.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, -1);
            hud.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, -1);
        }
    }

    private static double[] aimScreenPoint(Minecraft mc, int guiWidth, int guiHeight) {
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

            double fov = Math.toRadians(Math.max(25.0, Math.min(120.0, lastFov)));
            double tanY = Math.tan(fov / 2.0);
            double tanX = tanY * ((double) guiWidth / guiHeight);
            double sx = cx + xCam / depth / tanX * (guiWidth / 2.0);
            double sy = cy - yCam / depth / tanY * (guiHeight / 2.0);
            return new double[] {sx, sy, 1.0};
        } else {
            return new double[] {cx, cy, 1.0};
        }
    }

    private static void updateAimPoint(Minecraft mc) {
        aimPointPrev = aimPointCur;
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null && mode == 1) {
            Vec3 eye = player.getEyePosition(1.0F);
            Vec3 look = player.getViewVector(1.0F);
            if (look.lengthSqr() < 1.0E-6) {
                aimPointValid = false;
            } else {
                look = look.normalize();
                Vec3 traceEnd = eye.add(look.scale(64.0));
                BlockHitResult blockHit =
                        mc.level.clip(new ClipContext(eye, traceEnd, Block.OUTLINE, Fluid.NONE, player));
                aimPointCur = blockHit == null ? traceEnd : blockHit.getLocation();
                if (aimPointPrev == null) {
                    aimPointPrev = aimPointCur;
                }

                aimPointValid = true;
            }
        } else {
            aimPointCur = null;
            aimPointPrev = null;
            aimPointValid = false;
        }
    }

    private static void drawNoticeChip(GuiGraphicsExtractor hud) {
        String notice = noticeText();
        Minecraft mc = Minecraft.getInstance();
        if (notice != null
                && mc.gui != null
                && mc.player != null
                && mc.gui.screen() == null
                && !mc.gui.hud.isHidden()) {
            boolean vanilla = UiSkin.vanilla();
            int guiWidth = mc.getWindow().getGuiScaledWidth();
            int guiHeight = mc.getWindow().getGuiScaledHeight();
            UiScale.pushHud(hud, guiWidth, guiHeight);
            float size = 8.0F;
            float textWidth = vanilla ? mc.font.width(notice) * 0.9F : MsdfFont.width(notice, size);
            int x = (int) ((854.0F - textWidth) / 2.0F);
            int y = 273;
            hud.fill(x - 4, y - 2, (int) (x + textWidth + 4.0F), y + 10, -1879048192);
            if (vanilla) {
                hud.pose().pushMatrix();
                hud.pose().translate(x, y);
                hud.pose().scale(0.9F, 0.9F);
                hud.text(mc.font, notice, 0, 0, -1, true);
                hud.pose().popMatrix();
            } else {
                MsdfFont.drawPlain(hud, notice, x, y + 7.0F, size, -1);
            }

            UiScale.popHud(hud);
        }
    }

    private static void drawZoomChip(GuiGraphicsExtractor hud) {
        Minecraft mc = Minecraft.getInstance();
        if (mode == 1 || mode == 2) {
            if (mc.gui != null && mc.player != null && mc.gui.screen() == null && !mc.gui.hud.isHidden()) {
                if (zoomHudVisible() && !zoomIsDefault()) {
                    boolean vanilla = UiSkin.vanilla();
                    String value = String.format(Locale.ROOT, "×%.2f", distanceZoomTarget);
                    String label = "CAMERA " + value;
                    int guiWidth = mc.getWindow().getGuiScaledWidth();
                    int guiHeight = mc.getWindow().getGuiScaledHeight();
                    UiScale.pushHud(hud, guiWidth, guiHeight);
                    float size = 8.0F;
                    float textWidth = vanilla ? mc.font.width(label) * 0.9F : MsdfFont.width(label, size);
                    int x = (int) ((854.0F - textWidth) / 2.0F);
                    int y = 251;
                    int color = -1;
                    hud.fill(x - 4, y - 2, (int) (x + textWidth + 4.0F), y + 10, -1879048192);
                    if (vanilla) {
                        hud.pose().pushMatrix();
                        hud.pose().translate(x, y);
                        hud.pose().scale(0.9F, 0.9F);
                        hud.text(mc.font, label, 0, 0, color, true);
                        hud.pose().popMatrix();
                    } else {
                        MsdfFont.drawPlain(hud, label, x, y + 7.0F, size, color);
                    }

                    UiScale.popHud(hud);
                }
            }
        }
    }

    private static double[] lookAngles(Vec3 pos, Vec3 look) {
        double dx = look.x - pos.x;
        double dy = look.y - pos.y;
        double dz = look.z - pos.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
        return buzz(new double[] {pos.x, pos.y, pos.z, yaw, pitch});
    }

    private static double[] buzz(double[] angles) {
        float amplitude = ClientFxHandler.getShakeAmplitude();
        if (amplitude <= 0.01F) {
            return angles;
        }

        long now = EffectClock.nanos();
        double dt = buzzLastNanos == 0L ? 0.016 : Math.min(0.1, (now - buzzLastNanos) / 1.0E9);
        buzzLastNanos = now;
        double tau = 6.283185307179586 * dt;
        buzzPhaseA += tau * 23.0;
        buzzPhaseB += tau * 37.0;
        buzzPhaseC += tau * 51.0;
        angles[3] +=
                (Math.sin(buzzPhaseA) * 0.55 + Math.sin(buzzPhaseB) * 0.3 + Math.sin(buzzPhaseC) * 0.15) * amplitude;
        angles[4] += (Math.cos(buzzPhaseB) * 0.55 + Math.cos(buzzPhaseC) * 0.3 + Math.cos(buzzPhaseA * 1.3) * 0.15)
                * amplitude;
        return angles;
    }

    private static double frameDelta() {
        long now = System.nanoTime();
        double dt = lastFrameNanos == 0L ? 0.05 : (now - lastFrameNanos) / 1.0E9;
        lastFrameNanos = now;
        return Math.max(0.001, Math.min(0.2, dt));
    }

    private static double config(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static void showNotice(String text) {
        noticeTicks = 60;
        noticeText = text;
    }

    public static void setMode(int newMode) {
        mode = newMode;
        chaseSmoothPos = null;
        chaseSmoothLook = null;
        flybyPrevPos = null;
        flybyPos = null;
        flybyTicks = 0;
        flybyPassed = false;
        flybyWasBoosting = false;
        flybyPostBoostTicks = 0;
        fovSmooth = 0.0F / 0.0F;
        fovLastNanos = 0L;
        freeLook = false;
        freeYaw = 0.0F;
        freePitch = 0.0F;
        showNotice(mode == 0 ? "FIRST PERSON" : NAMES[mode]);
        Minecraft mc = Minecraft.getInstance();
        if (mode != 0 && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static String noticeText() {
        return noticeTicks > 0 ? noticeText : null;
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
                    showNotice(modeName());
                }
            } else if (mode == 2) {
                if (cinematic) {
                    setMode(3);
                } else {
                    setMode(0);
                    mc.options.setCameraType(CameraType.FIRST_PERSON);
                    showNotice(modeName());
                }
            } else if (mode == 3) {
                setMode(0);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                showNotice(modeName());
            } else {
                switch (mc.options.getCameraType()) {
                    case FIRST_PERSON:
                        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                        showNotice(modeName());
                        break;
                    case THIRD_PERSON_BACK:
                        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                        showNotice(modeName());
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

                if (MachBinds.pressed(4)) {
                    if (mode != 1 && mode != 2) {
                        showNotice("CAMERA ZOOM WORKS IN THE SHOULDER / CHASE VIEWS ONLY");
                    } else {
                        cycleDistance();
                    }
                }

                boolean flybyDown = InputConstants.isKeyDown(InputConstants.KEY_X);
                if (flybyDown && !flybyRearmWasDown && mc.player != null && mc.level != null && mode == 3) {
                    flybyPos = null;
                    flybyPrevPos = null;
                    flybyTicks = 0;
                    fovSmooth = 0.0F / 0.0F;
                    fovLastNanos = 0L;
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

        if (noticeTicks > 0) {
            noticeTicks--;
        }

        flushZoomLevelIfIdle(MachBinds.held(4));
        if (freeLook && !altDown() && !editOrbit) {
            freeLook = false;
            freeYaw = 0.0F;
            freePitch = 0.0F;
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
                flybyPos = null;
                flybyPrevPos = null;
            } else if (flybyPos == null) {
                beginFlybyFollow(eye, player.getDeltaMovement(), viewDirection(player), right, up);
            } else {
                flybyPrevPos = flybyPos;
                Vec3 velocity = player.getDeltaMovement();
                double speed = velocity.length();
                double slow = Math.max(0.5, Math.min(0.999, config(FxConfig.CAMERA_FLYBY_SLOW, 0.97)));
                double relative = speed * (1.0 - slow);
                double cruise = !(relative >= 0.4) && !(speed <= 0.4) ? 1.0 - 0.4 / speed : slow;
                boolean boosting = FlightState.current().ignitePulseTicks() > 0;
                if (flybyWasBoosting && !boosting) {
                    flybyPostBoostTicks = 20;
                }

                flybyWasBoosting = boosting;
                double distanceBefore = flybyPos.distanceTo(eye);
                double cameraFactor;
                if (boosting) {
                    cameraFactor = distanceBefore > 80.0 ? 1.0 : 0.5;
                } else {
                    cameraFactor = cruise;
                }

                flybyPos = flybyPos.add(velocity.scale(cameraFactor));
                Vec3 safePos = flybyTerrainSafe(mc, flybyPos);
                flybyPos = flybyPos.add(safePos.subtract(flybyPos).scale(0.6));
                flybyTicks++;
                double flybyDistance = flybyPos.distanceTo(eye);
                Vec3 axis = flightAxis(velocity, flybyAxis);
                flybyPassed = axis.dot(eye.subtract(flybyPos)) > 0.0;
                boolean expired = flybyTicks >= flybyMaxTicks;
                boolean receded = !boosting && flybyDistance > 70.0 && flybyTicks > 30;
                boolean emergency = flybyDistance > 400.0;
                if (flybyPostBoostTicks > 0 && !boosting) {
                    flybyPostBoostTicks--;
                } else if (!boosting && (expired || receded || emergency)) {
                    beginFlybyFollow(eye, velocity, viewDirection(player), right, up);
                }
            }
        }

        if (mode != 0 && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }
}
