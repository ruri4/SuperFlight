package one.ruri.superflight.client.flight;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.engine.flight.StickFlight;
import one.ruri.superflight.engine.flight.StickResponse;
import one.ruri.superflight.engine.flight.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RealisticFlight {
    static final Quaternionf ATTITUDE = new Quaternionf();
    static final Quaternionf PREV_ATTITUDE = new Quaternionf();
    private static final Quaternionf HOLD_ATTITUDE = new Quaternionf();
    private static boolean wasActive;
    private static double lastGuardX = 0.0 / 0.0;
    private static double lastGuardY;
    private static double lastGuardZ;
    private static float stickPitch;
    private static float stickRoll;
    static float camYawDeg;
    static float camPitchDeg;
    static float camRollDeg;
    private static float rollContinuous;
    private static float lastRawRoll;
    private static float playerYawCont;
    private static float playerPitchCont;
    private static float lastFlipRawYaw;
    private static boolean playerFlipped;
    private static boolean hasPlayerAngles;
    private static float prevTickYaw;
    private static float prevTickPitch;
    private static boolean flippedEuler;
    private static boolean hasRawYaw;
    private static float lastRawYaw;
    static float renderYawDeg;
    static float renderPitchDeg;
    static float renderRollDeg;
    private static float frozenBodyYaw = 0.0F / 0.0F;
    public static final KeyMapping HIDE_HAND_KEY =
            new KeyMapping("key.superflight.hide_hand", Type.KEYBOARD, InputConstants.KEY_F9, ClientKeys.CATEGORY);
    private static boolean handHidden;
    private static int handFlipHideTicks;
    private static boolean rollOff;
    private static float prevYawDeg;
    private static float prevPitchDeg;
    private static float prevRollDeg;

    public static void toggleControlMode(LocalPlayer player) {
        showOverlayMessage("AIM mode removed; maneuver flight only");
    }

    private static void showOverlayMessage(String msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.literal(msg));
        }
    }

    public static boolean isRollDisabled() {
        return rollOff;
    }

    public static boolean isHandFlipHidden() {
        return handFlipHideTicks > 0;
    }

    public static boolean isHandHidden() {
        if (!isRealisticFlying(Minecraft.getInstance().player)) {
            return false;
        }

        boolean configHide = !FxConfig.SPEC.isLoaded() || FxConfig.HIDE_HAND_FIRST_PERSON.get();
        return configHide != handHidden;
    }

    private static boolean realisticMode() {
        return true;
    }

    public static boolean isActive(LocalPlayer player) {
        return player != null && FxConfig.SPEC.isLoaded()
                ? ElytraPhysics.wearingUnit(player) && player.isFallFlying()
                : false;
    }

    public static boolean isRealisticFlying(Entity entity) {
        LocalPlayer player;
        return entity instanceof LocalPlayer && isActive(player = (LocalPlayer) entity);
    }

    public static boolean captureTurn(Entity entity, double yawDelta, double pitchDelta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player;
        if (!(entity instanceof LocalPlayer) || (player = (LocalPlayer) entity) != mc.player || !isActive(player)) {
            return false;
        }

        if (BorderDash.isLocked()) {
            return true;
        }

        if (Autopilot.isActive()) {
            Autopilot.notePilotInput(Math.abs(yawDelta) + Math.abs(pitchDelta) > 0.35);
        }

        FlightBinds.routeMouse(yawDelta, pitchDelta);
        return true;
    }

    public static void onClientTickPre() {
        prevYawDeg = camYawDeg;
        prevPitchDeg = camPitchDeg;
        prevRollDeg = camRollDeg;
        PREV_ATTITUDE.set(ATTITUDE);
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            reset();
        } else {
            if (FxConfig.SPEC.isLoaded()
                    && FxConfig.FLIGHT_CONTROL_MODE.get() != FxConfig.FlightControlMode.REALISTIC) {
                FxConfig.setValue(FxConfig.FLIGHT_CONTROL_MODE, FxConfig.FlightControlMode.REALISTIC);
                FxConfig.saveClient();
            }

            ElytraPhysics.suppressCreativeFlight(player);
            if (ClientKeys.pressed(HIDE_HAND_KEY)) {
                handHidden = !handHidden;
                showOverlayMessage(isHandHidden() ? "F9 Hand Hidden: ON" : "F9 Hand Hidden: OFF");
            }

            boolean active = isActive(player);
            if (handFlipHideTicks > 0) {
                handFlipHideTicks--;
            }

            if (!active) {
                flippedEuler = false;
                RenderAttitude.renderAttitudeInit = false;
                hasRawYaw = false;
                lastRawYaw = 0.0F;
                wasActive = false;
                FlightBinds.reset();
                FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
                if (!Float.isNaN(frozenBodyYaw)) {
                    frozenBodyYaw = 0.0F / 0.0F;
                    player.yBodyRot = player.getYRot();
                    player.yBodyRotO = player.yBodyRot;
                }
            } else {
                if (!wasActive) {
                    beginFromPlayer(player);
                    wasActive = true;
                }

                if (Float.isNaN(frozenBodyYaw)) {
                    frozenBodyYaw = player.yBodyRot;
                }

                player.yBodyRot = frozenBodyYaw;
                player.yBodyRotO = frozenBodyYaw;
            }
        }
    }

    public static void travel(LocalPlayer player) {
        FlightProbes.travelCalls++;
        FlightProbes.probeActive = isActive(player) ? 1 : 0;
        FlightProbes.probeFlying = player.isFallFlying() ? 1 : 0;
        if (realisticMode()) {
            if (!wasActive) {
                beginFromPlayer(player);
                wasActive = true;
            }

            tickAttitude(player);
            FlightProbes.lastTravelTick = player.tickCount;
            applyThrust(player);
        }
    }

    private static void beginFromPlayer(LocalPlayer player) {
        ATTITUDE.rotationYXZ((float) Math.toRadians(-player.getYRot()), (float) Math.toRadians(player.getXRot()), 0.0F);
        FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
        stickPitch = 0.0F;
        stickRoll = 0.0F;
        camYawDeg = player.getYRot();
        camPitchDeg = player.getXRot();
        camRollDeg = 0.0F;
        renderYawDeg = camYawDeg;
        renderPitchDeg = camPitchDeg;
        renderRollDeg = 0.0F;
        prevYawDeg = camYawDeg;
        prevPitchDeg = camPitchDeg;
        prevRollDeg = camRollDeg;
        PREV_ATTITUDE.set(ATTITUDE);
        RenderAttitude.poleInitialised = false;
        RenderAttitude.frontPoleInitialised = false;
        playerYawCont = player.getYRot();
        playerPitchCont = player.getXRot();
        playerFlipped = false;
        hasPlayerAngles = false;
        handFlipHideTicks = 0;
        RenderAttitude.renderAttitudeInit = false;
        RenderAttitude.lastCameraFrameNanos = 0L;
        lastGuardX = 0.0 / 0.0;
    }

    private static void tickAttitude(LocalPlayer player) {
        float yawInput = FlightBinds.takeYaw();
        float dx = FlightBinds.takeRoll();
        float dy = FlightBinds.takePitch();
        boolean warpLock = BorderDash.isLocked();
        boolean apLock = !warpLock && Autopilot.isActive();
        if (warpLock || apLock) {
            yawInput = 0.0F;
            dx = 0.0F;
            dy = 0.0F;
            if (warpLock) {
                FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
            } else {
                FlightProbes.OMEGA.mul(0.35F);
            }
        }

        StickResponse.Deflection target = StickResponse.target(dx, dy, FlightTuning.stickShape());
        float stickAttack = cfgFloat(FxConfig.MANEUVER_STICK_ATTACK, 0.5F);
        float stickRelease = cfgFloat(FxConfig.MANEUVER_STICK_RELEASE, 0.22F);
        stickRoll = StickResponse.follow(stickRoll, target.roll(), stickAttack, stickRelease);
        stickPitch = StickResponse.follow(stickPitch, target.pitch(), stickAttack, stickRelease);
        FlightProbes.probeYawInput = yawInput;
        float maxPitchRate = cfgFloat(FxConfig.MANEUVER_PITCH_RATE, 0.09F);
        float maxYawRate = cfgFloat(FxConfig.MANEUVER_YAW_RATE, 0.032F);
        float maxRollRate = cfgFloat(FxConfig.MANEUVER_ROLL_RATE, 0.15F);
        float targetPitch = stickPitch * maxPitchRate;
        float targetYaw = yawInput * maxYawRate;
        float targetRoll = stickRoll * maxRollRate;
        float rateResponse = cfgFloat(FxConfig.MANEUVER_RATE_RESPONSE, 0.32F);
        float rateDamping = cfgFloat(FxConfig.MANEUVER_RATE_DAMPING, 0.96F);
        FlightProbes.OMEGA.x = StickResponse.rate(FlightProbes.OMEGA.x, targetPitch, rateResponse, rateDamping);
        FlightProbes.OMEGA.y = StickResponse.rate(FlightProbes.OMEGA.y, targetYaw, rateResponse, rateDamping);
        FlightProbes.OMEGA.z = StickResponse.rate(FlightProbes.OMEGA.z, targetRoll, rateResponse, rateDamping);
        Quaternionf delta =
                new Quaternionf().rotationXYZ(FlightProbes.OMEGA.x, FlightProbes.OMEGA.y, FlightProbes.OMEGA.z);
        ATTITUDE.mul(delta).normalize();
        if (warpLock) {
            ATTITUDE.rotationYXZ((float) Math.toRadians(-BorderDash.lockedYaw()), 0.0F, 0.0F);
        } else if (apLock) {
            HOLD_ATTITUDE.rotationYXZ((float) Math.toRadians(-Autopilot.targetYaw()), 0.0F, 0.0F);
            ATTITUDE.slerp(HOLD_ATTITUDE, 0.35F).normalize();
        }

        Vector3f forward = ATTITUDE.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        Vector3f right = ATTITUDE.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        Vector3f up = ATTITUDE.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        float rawYaw = wrapDegrees((float) Math.toDegrees(Math.atan2(forward.x, -forward.z)) - 180.0F);
        float rawPitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0F, Math.min(1.0F, forward.y))));
        float rawRoll = (float) Math.toDegrees(Math.atan2(right.y, up.y));
        camYawDeg = rawYaw;
        camPitchDeg = rawPitch;
        camRollDeg = rawRoll;
        float newPitch = Math.max(-89.9F, Math.min(89.9F, rawPitch));
        if (!hasPlayerAngles) {
            prevTickYaw = rawYaw;
            prevTickPitch = newPitch;
        }

        hasPlayerAngles = true;
        player.setYRot(rawYaw);
        player.setXRot(newPitch);
        player.yRotO = prevTickYaw;
        player.xRotO = prevTickPitch;
        prevTickYaw = rawYaw;
        prevTickPitch = newPitch;
    }

    private static void applyThrust(LocalPlayer player) {
        Vector3f forward = ATTITUDE.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        Vec3 motion = player.getDeltaMovement();
        StickFlight.Step step = StickFlight.advance(
                FlightTuning.vector(motion),
                new Vector(forward.x, forward.y, forward.z),
                FlightTuning.airframe(),
                engine(),
                new StickFlight.Controls(
                        CoastDrag.isBraking(), DabrBoost.coastDelayActive(), DownshiftCeiling.downshiftEnvelope()),
                FlightTuning.handling(),
                FlightTuning.surroundings(player));
        FlightProbes.probeVIn = motion.length();
        FlightProbes.probeThrust = step.thrust();
        if (step.stopped()) {
            ElytraPhysics.stopGlideBilateral(player);
            ElytraPhysics.requestHover();
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }

        if (step.powered()) {
            DabrBoost.noteThrottleHeld();
        }

        move(player, FlightTuning.vec3(step.velocity()));
    }

    private static StickFlight.Engine engine() {
        int stage = DabrBoost.getStage();
        return new StickFlight.Engine(
                stage,
                Throttle.value(),
                !FuelGauge.empty() && Throttle.engaged(),
                stage == 3 && Stage3Sequence.getState() == 1,
                DabrBoost.isOverdriveBurning(),
                StageSpeeds.overdriveAccelPerTick(),
                StageSpeeds.stage3Cap());
    }

    private static void move(LocalPlayer player, Vec3 steered) {
        Vec3 velocity = ChunkSkip.guardLowSpeedTerrain(player, steered);
        boolean skipCollision;
        if (!(skipCollision =
                ChunkSkip.shouldSkipCollision(player, Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z)))) {
            velocity = ChunkSkip.landingFlare(player, velocity);
        }

        velocity = Autopilot.apply(player, velocity);
        player.noPhysics = skipCollision;
        FlightProbes.probeVOut = velocity.length();
        player.setDeltaMovement(velocity);
        player.move(MoverType.SELF, velocity);
        double gx = player.getX();
        double gy = player.getY();
        double gz = player.getZ();
        double step;
        if (!Double.isNaN(lastGuardX)
                && (step = Math.sqrt((gx - lastGuardX) * (gx - lastGuardX)
                                + (gy - lastGuardY) * (gy - lastGuardY)
                                + (gz - lastGuardZ) * (gz - lastGuardZ)))
                        > Math.max(6.0, velocity.length() * 3.0 + 2.0)) {
            player.xo = gx;
            player.yo = gy;
            player.zo = gz;
        }

        lastGuardX = gx;
        lastGuardY = gy;
        lastGuardZ = gz;
        if (player.onGround()) {
            ElytraPhysics.stopGlideBilateral(player);
        }
    }

    public static float getCamYaw(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        return prevYawDeg + wrapDegrees(camYawDeg - prevYawDeg) * t;
    }

    public static float getCamPitch(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        return prevPitchDeg + (camPitchDeg - prevPitchDeg) * t;
    }

    public static float getCamRoll() {
        return camRollDeg;
    }

    public static float getCamRoll(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        float delta = wrapDegrees(camRollDeg - prevRollDeg);
        return prevRollDeg + delta * t;
    }

    public static float getStickPitch() {
        return stickPitch;
    }

    public static float getStickRoll() {
        return stickRoll;
    }

    static float wrapDegrees(float angle) {
        while (angle > 180.0F) {
            angle -= 360.0F;
        }

        while (angle < -180.0F) {
            angle += 360.0F;
        }

        return angle;
    }

    static float cfgFloat(ConfigSpec.DoubleValue value, float fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get().floatValue() : fallback;
    }

    private static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    public static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static void reset() {
        ATTITUDE.identity();
        FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
        FlightBinds.reset();
        camYawDeg = 0.0F;
        camPitchDeg = 0.0F;
        camRollDeg = 0.0F;
        prevYawDeg = 0.0F;
        prevPitchDeg = 0.0F;
        prevRollDeg = 0.0F;
        renderYawDeg = 0.0F;
        renderPitchDeg = 0.0F;
        renderRollDeg = 0.0F;
        RenderAttitude.lastCameraFrameNanos = 0L;
        RenderAttitude.poleInitialised = false;
        RenderAttitude.frontPoleInitialised = false;
        wasActive = false;
        frozenBodyYaw = 0.0F / 0.0F;
    }
}
