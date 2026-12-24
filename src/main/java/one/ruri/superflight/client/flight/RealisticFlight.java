package one.ruri.superflight.client.flight;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.client.world.YsmCompat;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.engine.flight.StickFlight;
import one.ruri.superflight.engine.flight.StickResponse;
import one.ruri.superflight.engine.flight.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RealisticFlight {
    private static final Quaternionf ATTITUDE = new Quaternionf();
    private static final Quaternionf PREV_ATTITUDE = new Quaternionf();
    private static final Vector3f OMEGA = new Vector3f();
    private static final Quaternionf HOLD_ATTITUDE = new Quaternionf();
    private static boolean wasActive;
    private static int lastTravelTick = -2147483648;
    private static int travelCalls;
    private static double lastGuardX = 0.0 / 0.0;
    private static double lastGuardY;
    private static double lastGuardZ;
    private static int probeActive;
    private static int probeFlying;
    private static double probeThrust;
    private static double probeVIn;
    private static double probeVOut;
    private static float probeYawInput;
    private static float stickPitch;
    private static float stickRoll;
    private static float camYawDeg;
    private static float camPitchDeg;
    private static float camRollDeg;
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
    private static float renderYawDeg;
    private static float renderPitchDeg;
    private static float renderRollDeg;
    private static float frozenBodyYaw = 0.0F / 0.0F;
    public static final KeyMapping HIDE_HAND_KEY =
            new KeyMapping("key.superflight.hide_hand", Type.KEYBOARD, InputConstants.KEY_F9, ClientKeys.CATEGORY);
    private static boolean handHidden;
    private static int handFlipHideTicks;
    private static boolean rollOff;
    private static float lastCameraRollDeg;
    private static float previousPolePitch;
    private static boolean poleInitialised;
    private static float frontPreviousPolePitch;
    private static boolean frontPoleInitialised;
    private static final Quaternionf RENDER_ATTITUDE = new Quaternionf();
    private static boolean renderAttitudeInit;
    private static boolean renderAttitudeAdvanced;
    private static long lastCameraFrameNanos;
    private static float prevYawDeg;
    private static float prevPitchDeg;
    private static float prevRollDeg;
    private static float lastViewRollDeg;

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
                renderAttitudeInit = false;
                hasRawYaw = false;
                lastRawYaw = 0.0F;
                wasActive = false;
                FlightBinds.reset();
                OMEGA.set(0.0F, 0.0F, 0.0F);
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
        travelCalls++;
        probeActive = isActive(player) ? 1 : 0;
        probeFlying = player.isFallFlying() ? 1 : 0;
        if (realisticMode()) {
            if (!wasActive) {
                beginFromPlayer(player);
                wasActive = true;
            }

            tickAttitude(player);
            lastTravelTick = player.tickCount;
            applyThrust(player);
        }
    }

    private static void beginFromPlayer(LocalPlayer player) {
        ATTITUDE.rotationYXZ((float) Math.toRadians(-player.getYRot()), (float) Math.toRadians(player.getXRot()), 0.0F);
        OMEGA.set(0.0F, 0.0F, 0.0F);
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
        poleInitialised = false;
        frontPoleInitialised = false;
        playerYawCont = player.getYRot();
        playerPitchCont = player.getXRot();
        playerFlipped = false;
        hasPlayerAngles = false;
        handFlipHideTicks = 0;
        renderAttitudeInit = false;
        lastCameraFrameNanos = 0L;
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
                OMEGA.set(0.0F, 0.0F, 0.0F);
            } else {
                OMEGA.mul(0.35F);
            }
        }

        StickResponse.Deflection target = StickResponse.target(dx, dy, FlightTuning.stickShape());
        float stickAttack = cfgFloat(FxConfig.MANEUVER_STICK_ATTACK, 0.5F);
        float stickRelease = cfgFloat(FxConfig.MANEUVER_STICK_RELEASE, 0.22F);
        stickRoll = StickResponse.follow(stickRoll, target.roll(), stickAttack, stickRelease);
        stickPitch = StickResponse.follow(stickPitch, target.pitch(), stickAttack, stickRelease);
        probeYawInput = yawInput;
        float maxPitchRate = cfgFloat(FxConfig.MANEUVER_PITCH_RATE, 0.09F);
        float maxYawRate = cfgFloat(FxConfig.MANEUVER_YAW_RATE, 0.032F);
        float maxRollRate = cfgFloat(FxConfig.MANEUVER_ROLL_RATE, 0.15F);
        float targetPitch = stickPitch * maxPitchRate;
        float targetYaw = yawInput * maxYawRate;
        float targetRoll = stickRoll * maxRollRate;
        float rateResponse = cfgFloat(FxConfig.MANEUVER_RATE_RESPONSE, 0.32F);
        float rateDamping = cfgFloat(FxConfig.MANEUVER_RATE_DAMPING, 0.96F);
        OMEGA.x = StickResponse.rate(OMEGA.x, targetPitch, rateResponse, rateDamping);
        OMEGA.y = StickResponse.rate(OMEGA.y, targetYaw, rateResponse, rateDamping);
        OMEGA.z = StickResponse.rate(OMEGA.z, targetRoll, rateResponse, rateDamping);
        Quaternionf delta = new Quaternionf().rotationXYZ(OMEGA.x, OMEGA.y, OMEGA.z);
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
                        CoastDrag.isBraking(), DabrBoost.coastDelayActive(), DabrBoost.downshiftEnvelope()),
                FlightTuning.handling(),
                FlightTuning.surroundings(player));
        probeVIn = motion.length();
        probeThrust = step.thrust();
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
                DabrBoost.overdriveAccelPerTick(),
                DabrBoost.stage3Cap());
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
        probeVOut = velocity.length();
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

    public static Quaternionf getCameraRotation() {
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Quaternionf interpolated =
                new Quaternionf(PREV_ATTITUDE).slerp(ATTITUDE, Math.max(0.0F, Math.min(1.0F, partial)));
        return interpolated.mul(new Quaternionf().rotationY(3.1415927F));
    }

    public static Quaternionf getModelRotation() {
        Quaternionf q = new Quaternionf(ATTITUDE);
        q.mul(new Quaternionf().rotationY(3.1415927F));
        return q;
    }

    public static Quaternionf getModelRotation(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        Quaternionf q = new Quaternionf(PREV_ATTITUDE).slerp(ATTITUDE, t);
        q.mul(new Quaternionf().rotationY(3.1415927F));
        return q;
    }

    public static Quaternionf getRenderModelRotation() {
        Quaternionf q = new Quaternionf(RENDER_ATTITUDE);
        q.mul(new Quaternionf().rotationY(3.1415927F));
        return q;
    }

    public static Quaternionf getRenderAttitude() {
        return new Quaternionf(RENDER_ATTITUDE);
    }

    public static Quaternionf getYsmModelRotation(float bodyYaw) {
        Quaternionf q = new Quaternionf(RENDER_ATTITUDE);
        q.mul(new Quaternionf().rotationY((float) Math.toRadians(bodyYaw)));
        return q;
    }

    public static boolean isYsmModelHandled() {
        return ysmModelFlip() && !YsmCompat.selfModelDisabled();
    }

    public static boolean isYsmPronePose() {
        return isYsmAnimMuted() && cfgBool(FxConfig.MANEUVER_YSM_PRONE, true);
    }

    public static boolean isYsmAnimMuted() {
        return isYsmModelHandled()
                && cfgBool(FxConfig.MANEUVER_YSM_MUTE_ANIM, false)
                && isRealisticFlying(Minecraft.getInstance().player);
    }

    public static boolean isYsmGlideVarsNeutralized() {
        return isYsmModelHandled() && cfgBool(FxConfig.MANEUVER_YSM_NEUTRAL_GLIDE, true)
                ? isRealisticFlying(Minecraft.getInstance().player)
                : false;
    }

    private static boolean ysmModelFlip() {
        return !cfgBool(FxConfig.MANEUVER_YSM_MODEL_FLIP, true)
                ? false
                : FabricLoader.getInstance().isModLoaded("yes_steve_model")
                        || FabricLoader.getInstance().isModLoaded("ysm");
    }

    public static float getCamYaw(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        return prevYawDeg + wrapDegrees(camYawDeg - prevYawDeg) * t;
    }

    public static float getCamPitch(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        return prevPitchDeg + (camPitchDeg - prevPitchDeg) * t;
    }

    public static double probeThrustAccel() {
        return probeThrust;
    }

    public static double probeVelocityIn() {
        return probeVIn;
    }

    public static double probeVelocityOut() {
        return probeVOut;
    }

    public static int probeTravelRan() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.tickCount == lastTravelTick ? 1 : 0;
    }

    public static float probeYawInput() {
        return probeYawInput;
    }

    public static float probeYaw() {
        return camYawDeg;
    }

    public static float probePitch() {
        return camPitchDeg;
    }

    public static float probeRoll() {
        return camRollDeg;
    }

    public static float probeOmega(int axis) {
        return axis == 0 ? OMEGA.x : (axis == 1 ? OMEGA.y : OMEGA.z);
    }

    public static void ensureRenderAttitude() {
        if (!renderAttitudeAdvanced) {
            renderAttitudeAdvanced = true;
            advanceRenderAttitude();
        }
    }

    private static void advanceRenderAttitude() {
        long now = System.nanoTime();
        float dt = lastCameraFrameNanos == 0L ? 0.016F : (float) (now - lastCameraFrameNanos) / 1.0E9F;
        lastCameraFrameNanos = now;
        dt = Math.max(0.001F, Math.min(0.1F, dt));
        float smoothing = cfgFloat(FxConfig.MANEUVER_CAMERA_SMOOTHING, 16.0F);
        float alpha = 1.0F - (float) Math.exp(-smoothing * dt);
        float partial = Math.max(
                0.0F, Math.min(1.0F, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
        Quaternionf target = new Quaternionf(PREV_ATTITUDE).slerp(ATTITUDE, partial);
        if (!renderAttitudeInit) {
            RENDER_ATTITUDE.set(target);
            renderAttitudeInit = true;
        }

        RENDER_ATTITUDE.slerp(target, alpha);
    }

    public static void onRenderFramePre(DeltaTracker deltaTracker) {
        renderAttitudeAdvanced = false;
    }

    public static float[] smoothedCameraAngles() {
        ensureRenderAttitude();
        float[] angles = continuousAngles(RENDER_ATTITUDE, false);
        float yaw = angles[0];
        float pitch = angles[1];
        float roll = angles[2];
        renderYawDeg = yaw;
        renderPitchDeg = pitch;
        renderRollDeg = roll;
        lastCameraRollDeg = roll;
        return new float[] {yaw, pitch, roll};
    }

    public static float[] frontCameraAngles() {
        Quaternionf flipped = new Quaternionf(RENDER_ATTITUDE).mul(new Quaternionf().rotationY(3.1415927F));
        return continuousAngles(flipped, true);
    }

    private static float[] continuousAngles(Quaternionf attitude, boolean front) {
        Vector3f forward = attitude.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        Vector3f right = attitude.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        Vector3f up = attitude.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        float yaw = wrapDegrees((float) Math.toDegrees(Math.atan2(forward.x, -forward.z)) - 180.0F);
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0F, Math.min(1.0F, forward.y))));
        float roll = wrapDegrees((float) Math.toDegrees(Math.atan2(right.y, up.y)));
        boolean initialised = front ? frontPoleInitialised : poleInitialised;
        float previous = front ? frontPreviousPolePitch : previousPolePitch;
        float beyond = pitch >= 0.0F ? 180.0F - pitch : -180.0F - pitch;
        if (initialised && Math.abs(wrapDegrees(beyond - previous)) < Math.abs(wrapDegrees(pitch - previous))) {
            yaw = wrapDegrees(yaw + 180.0F);
            pitch = beyond;
            roll = wrapDegrees(roll + 180.0F);
        }

        if (front) {
            frontPreviousPolePitch = pitch;
            frontPoleInitialised = true;
        } else {
            previousPolePitch = pitch;
            poleInitialised = true;
        }

        return new float[] {yaw, pitch, roll};
    }

    public static float getAppliedCameraRoll() {
        return isRollDisabled() ? 0.0F : lastCameraRollDeg * cameraRollGain();
    }

    public static void noteViewRoll(float roll) {
        lastViewRollDeg = roll;
    }

    public static float getViewRoll() {
        return lastViewRollDeg;
    }

    public static float getRenderRoll() {
        return lastCameraRollDeg;
    }

    public static Vec3 getAircraftForward() {
        Vector3f v = RENDER_ATTITUDE.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getAircraftUp() {
        Vector3f v = RENDER_ATTITUDE.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getAircraftRight() {
        Vector3f v = RENDER_ATTITUDE.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getPhysicsForward() {
        Vector3f v = ATTITUDE.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getPhysicsUp() {
        Vector3f v = ATTITUDE.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static float getCamRoll() {
        return camRollDeg;
    }

    public static float getCamRoll(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        float delta = wrapDegrees(camRollDeg - prevRollDeg);
        return prevRollDeg + delta * t;
    }

    public static int probeTravelCalls() {
        return travelCalls;
    }

    public static int probeActiveFlag() {
        return probeActive;
    }

    public static int probeFlyingFlag() {
        return probeFlying;
    }

    public static int probeWearingFlag(LocalPlayer player) {
        return player != null && ElytraPhysics.wearingUnit(player) ? 1 : 0;
    }

    public static float getStickPitch() {
        return stickPitch;
    }

    public static float getStickRoll() {
        return stickRoll;
    }

    private static float wrapDegrees(float angle) {
        while (angle > 180.0F) {
            angle -= 360.0F;
        }

        while (angle < -180.0F) {
            angle += 360.0F;
        }

        return angle;
    }

    private static float cfgFloat(ConfigSpec.DoubleValue value, float fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get().floatValue() : fallback;
    }

    private static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    public static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    public static float cameraRollGain() {
        return cfgFloat(FxConfig.MANEUVER_CAMERA_ROLL_GAIN, 1.0F);
    }

    private static void reset() {
        ATTITUDE.identity();
        OMEGA.set(0.0F, 0.0F, 0.0F);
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
        lastCameraFrameNanos = 0L;
        poleInitialised = false;
        frontPoleInitialised = false;
        wasActive = false;
        frozenBodyYaw = 0.0F / 0.0F;
    }
}
