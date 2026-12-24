package one.ruri.superflight.client.flight;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.client.world.ServerBridge;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.item.MachDriveItem;
import org.slf4j.Logger;

public final class ElytraPhysics {
    private static final Logger LOG = ModLog.forClass(ElytraPhysics.class);
    private static boolean engagedLogged;
    public static volatile boolean probeNoPhysicsBefore;
    public static volatile boolean probeNoPhysicsAtMove;
    public static volatile double probeIntendedMove;
    public static volatile double probeActualMove;
    private static boolean hoverActive;
    private static final double WATER_HOVER_SPEED = 0.5555555555555556;
    private static final double LAVA_HOVER_SPEED = 0.4166666666666667;
    private static final double HOVER_SPEED_DEFAULT = 1.04;
    private static final double HOVER_SPRINT_MULTIPLIER = 1.6;
    private static final double HOVER_INERTIA = 0.18;
    private static final double HOVER_VERTICAL_BRAKE = 0.35;
    private static final double HOVER_VERTICAL_REST = 0.005;
    private static boolean landingSneakHeld;
    private static boolean wasWearingUnit;
    private static boolean wasInWater;
    private static boolean wasInLava;
    private static int lastJumpPressTick = -1;
    private static int cruiseLaunchGrace;
    private static int cruiseLaunchReasserts;
    private static int strayGlideTicks;
    private static int glideReasserts;
    private static final int GLIDE_REASSERT_LIMIT = 200;
    private static final double REASSERT_MIN_SPEED = 1.5;

    public static boolean wearingUnit(LocalPlayer player) {
        if (player == null) {
            return false;
        }

        if (!SuperflightApi.externalFlightAllowed(player)) {
            return false;
        }

        boolean unitRequired = !FxConfig.SPEC.isLoaded() || FxConfig.REQUIRE_DRIVE_UNIT.get();
        return !unitRequired ? true : MachDriveItem.isWorn(player);
    }

    public static void tickHoverState(LocalPlayer player) {
        landingSneakHeld =
                landingSneakHeld && Minecraft.getInstance().options.keyShift.isDown();
        if (player == null) {
            hoverActive = false;
            wasInWater = false;
            wasInLava = false;
            lastJumpPressTick = -1;
        } else if (player.isPassenger() || player.getVehicle() != null) {
            hoverActive = false;
            wasInWater = false;
            wasInLava = false;
            lastJumpPressTick = -1;
            Autopilot.disengage("riding");
            if (player.isFallFlying()) {
                stopGlideBilateral(player);
            }
        } else if (!wearingUnit(player)) {
            hoverActive = false;
            wasInWater = false;
            wasInLava = false;
            lastJumpPressTick = -1;
            Autopilot.disengage("no unit");
        } else {
            if (player.isNoGravity() && !player.isFallFlying() && !hoverActive && !ChunkSkip.isSkipping()) {
                player.setNoGravity(false);
            }

            ShoulderAim.tick(player);
            if (player.isFallFlying()) {
                glideReasserts = 0;
            }

            if (player.isFallFlying() || hoverActive) {
                ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());
                if (bridge != null) {
                    bridge.syncRotation(player);
                }
            }

            if (player.isSpectator()) {
                hoverActive = false;
                wasInWater = false;
                wasInLava = false;
                lastJumpPressTick = -1;
                Autopilot.disengage("spectator");
                if (player.isFallFlying()) {
                    stopGlideBilateral(player);
                }
            } else if (SurvivalGate.offline()) {
                hoverActive = false;
                lastJumpPressTick = -1;
                Autopilot.disengage("core offline");
                if (player.isFallFlying()) {
                    stopGlideBilateral(player);
                }
            } else {
                boolean dry = FuelGauge.empty();
                if (dry && hoverActive) {
                    hoverActive = false;
                }

                boolean inLava = player.isInLava();
                boolean lavaEntry = inLava && !wasInLava;
                wasInLava = inLava;
                if (inLava && (lavaEntry && (player.isFallFlying() || hoverActive) || player.isFallFlying())) {
                    Autopilot.disengage("lava");
                    endFlight(player, "lava contact");
                    Vec3 motion = player.getDeltaMovement();
                    player.setDeltaMovement(motion.x * 0.3, Math.max(-0.3, motion.y * 0.3), motion.z * 0.3);
                    lastJumpPressTick = -1;
                }

                boolean inWater = player.isInWater();
                boolean waterEntry = inWater && !wasInWater;
                wasInWater = inWater;
                if (!waterEntry || !player.isFallFlying() && !hoverActive) {
                    if (inWater && player.isFallFlying()) {
                        endFlight(player, "water landing");
                        lastJumpPressTick = -1;
                    } else {
                        Autopilot.tickGesture(player);
                        Autopilot.tick(player);
                        boolean touchingDown = player.verticalCollisionBelow
                                || player.onGround() && !player.isInWater() && !player.isInLava();
                        if (touchingDown && cruiseLaunchGrace <= 0 && (player.isFallFlying() || hoverActive)) {
                            landingSneakHeld = hoverActive;
                            endFlight(player, "ground contact");
                        }

                        if (cruiseLaunchGrace > 0) {
                            cruiseLaunchGrace--;
                            if (!player.isFallFlying()
                                    && !hoverActive
                                    && cruiseLaunchReasserts > 0
                                    && !player.onGround()
                                    && !player.isInWater()
                                    && !player.isInLava()) {
                                cruiseLaunchReasserts--;
                                player.startFallFlying();

                                try {
                                    player.connection.send(
                                            new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
                                } catch (RuntimeException error) {
                                    LOG.debug("could not send the fall-flying start packet: {}", error.toString());
                                }

                                LOG.debug("cruise launch re-asserted after a flag sync");
                            }
                        }

                        if (hoverActive && player.isFallFlying()) {
                            if (++strayGlideTicks >= 2) {
                                strayGlideTicks = 0;
                                stopGlideBilateral(player);
                                LOG.debug("hover: cleared a stray glide flag (flag sync while hovering)");
                            }
                        } else {
                            strayGlideTicks = 0;
                        }

                        Minecraft mc = Minecraft.getInstance();
                        if (ClientKeys.pressed(mc.options.keyJump)) {
                            if (!BorderDash.isLocked()) {
                                int tick = player.tickCount;
                                int window = cfgInt(FxConfig.MANEUVER_HOVER_DOUBLE_TAP_TICKS, 6);
                                if (lastJumpPressTick >= 0 && tick - lastJumpPressTick <= window) {
                                    lastJumpPressTick = -1;
                                    if (player.isFallFlying()) {
                                        if (DabrBoost.getStage() < 2) {
                                            stopGlideBilateral(player);
                                            hoverActive = true;
                                            ChunkSkip.onHoverEntered(player);
                                            LOG.debug(
                                                    "hover: switched back from subsonic stage {}",
                                                    DabrBoost.getStage());
                                        } else {
                                            LOG.debug(
                                                    "hover ignored - only stages below supersonic hand back (stage {})",
                                                    DabrBoost.getStage());
                                        }
                                    } else if (hoverActive) {
                                        hoverActive = false;
                                        LOG.debug("hover: released to the ground state");
                                    } else {
                                        hoverActive = true;
                                        stopGlideBilateral(player);
                                        ChunkSkip.onHoverEntered(player);
                                        Vec3 motion = player.getDeltaMovement();
                                        player.setDeltaMovement(motion.x, 0.0, motion.z);
                                    }
                                } else {
                                    lastJumpPressTick = tick;
                                }
                            }
                        }
                    }
                } else {
                    Autopilot.disengage("water");
                    endFlight(player, "water landing");
                    Vec3 motion = player.getDeltaMovement();
                    player.setDeltaMovement(motion.x * 0.25, Math.min(0.0, motion.y * 0.25), motion.z * 0.25);
                    lastJumpPressTick = -1;
                }
            }
        }
    }

    public static boolean isHovering(LocalPlayer player) {
        return player != null
                && wearingUnit(player)
                && hoverActive
                && !FuelGauge.empty()
                && (!player.onGround() || player.isInWater() || player.isInLava())
                && !player.isFallFlying()
                && !player.getAbilities().flying;
    }

    public static boolean ownsLimbAnimation(LocalPlayer player) {
        return player != null && wearingUnit(player)
                ? isHovering(player) || player.isFallFlying() || cruiseLaunchGrace > 0 && !player.onGround()
                : false;
    }

    public static boolean isHoverActive() {
        return hoverActive;
    }

    public static boolean suppressSneak(LocalPlayer player) {
        return player != null && !player.isSpectator() && wearingUnit(player)
                ? hoverActive || landingSneakHeld || player.isFallFlying()
                : false;
    }

    public static void tickUnitPresence(LocalPlayer player) {
        if (player == null) {
            wasWearingUnit = false;
            hoverActive = false;
        } else {
            boolean worn = wearingUnit(player);
            if (wasWearingUnit && !worn && player.isFallFlying()) {
                hoverActive = false;
                stopGlideBilateral(player);
                player.setDeltaMovement(player.getDeltaMovement().scale(0.5));
            }

            wasWearingUnit = worn;
        }
    }

    public static void suppressCreativeFlight(LocalPlayer player) {
        if (player != null && !player.isSpectator() && wearingUnit(player)) {
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    public static boolean hoverAvailable() {
        return !SurvivalGate.offline() && !FuelGauge.empty();
    }

    public static void requestHover() {
        if (hoverAvailable()) {
            hoverActive = true;
        }
    }

    public static void noteCruiseLaunch() {
        cruiseLaunchGrace = 12;
        cruiseLaunchReasserts = 2;
        strayGlideTicks = 0;
    }

    public static void stopGlideBilateral(LocalPlayer player) {
        player.stopFallFlying();
        ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());
        if (bridge != null) {
            bridge.clearServerGlide(player);
        }
    }

    public static boolean flyingForEffects(LocalPlayer player) {
        if (player == null || player.isSpectator() || player.onGround() || player.isInWater() || player.isInLava()) {
            return false;
        } else {
            return wearingUnit(player) && !hoverActive && !SurvivalGate.offline()
                    ? player.isFallFlying() || player.getDeltaMovement().length() >= 1.5
                    : false;
        }
    }

    public static boolean reassertFlight(LocalPlayer player) {
        if (player == null
                || !wearingUnit(player)
                || player.isSpectator()
                || player.onGround()
                || player.isInWater()
                || player.isInLava()
                || SurvivalGate.offline()
                || hoverActive
                || player.getDeltaMovement().length() < 1.5) {
            glideReasserts = 0;
            return false;
        }

        if (glideReasserts >= 200) {
            glideReasserts = 0;
            return false;
        }

        boolean first = glideReasserts++ == 0;
        player.startFallFlying();

        try {
            player.connection.send(new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
        } catch (RuntimeException error) {
            LOG.debug("could not send the fall-flying start packet: {}", error.toString());
        }

        if (first) {
            LOG.debug("glide re-asserted after a stale flag sync (stage {})", DabrBoost.getStage());
        }

        return true;
    }

    public static void clearHover() {
        hoverActive = false;
        lastJumpPressTick = -1;
    }

    public static void endFlight(LocalPlayer player, String reason) {
        if (player != null) {
            boolean wasFlying = player.isFallFlying();
            hoverActive = false;
            lastJumpPressTick = -1;
            Autopilot.disengage("flight end");
            if (wasFlying) {
                stopGlideBilateral(player);
            }
        }
    }

    public static boolean enabled(LocalPlayer player) {
        if (player == null || !wearingUnit(player) || player.isSpectator()) {
            return false;
        }

        if (SurvivalGate.offline()) {
            return false;
        }

        if (!player.isFallFlying() && FuelGauge.empty()) {
            return false;
        }

        if ((player.isInWater() || player.isInLava()) && !hoverActive) {
            return false;
        }

        if (!player.isFallFlying()) {
            boolean grounded = player.onGround() && !player.isInWater() && !player.isInLava();
            if (player.getAbilities().flying || !hoverActive || grounded) {
                return false;
            }
        }

        if (!engagedLogged) {
            engagedLogged = true;
            LOG.debug("own flight physics engaged (vanilla elytra branch replaced)");
        }

        return true;
    }

    public static void travel(LocalPlayer player) {
        if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_FLIGHT_PHYSICS.get()) {
            if (player.isFallFlying() && RealisticFlight.isActive(player)) {
                RealisticFlight.travel(player);
            } else if (!player.isFallFlying()) {
                travelHover(player);
            } else {
                Vec3 motion = player.getDeltaMovement();
                double speed = motion.length();
                if (!Double.isFinite(speed)) {
                    player.setDeltaMovement(Vec3.ZERO);
                    motion = Vec3.ZERO;
                    speed = 0.0;
                }

                double rawSpeed = speed;
                Vec3 heading = rawSpeed > 0.05 ? motion.scale(1.0 / rawSpeed) : player.getLookAngle();
                if (speed < 0.05) {
                    speed = 0.05;
                }

                int stage = DabrBoost.getStage();
                boolean coasting = CoastDrag.isActive(speed);
                double ceiling = stage == 0 ? DabrBoost.cruiseMax() : DabrBoost.getStageCeiling(stage);
                double gravity = cfg(FxConfig.GRAVITY_MS, 9.81) * 0.0025;
                double pitchUp = -Math.sin(Math.toRadians(player.getXRot()));
                boolean countingDown = stage == 3 && Stage3Sequence.getState() == 1;
                double throttle = Throttle.value();
                boolean throttled = !FuelGauge.empty() && !countingDown && throttle > 0.005;
                double k = DabrBoost.effectiveDragCoefficient(stage, throttled);
                double gravityAlong = -gravity * pitchUp;
                if (DabrBoost.isOverdriveBurning()) {
                    speed += DabrBoost.overdriveAccelPerTick();
                    double odCap = DabrBoost.stage3Cap();
                    if (odCap > 0.0 && speed > odCap) {
                        speed = odCap;
                    }
                } else if (coasting) {
                    speed = CoastDrag.slowedSpeed(player, speed + gravityAlong);
                    if (CoastDrag.isBraking()) {
                        speed = Math.max(CoastDrag.normalTopSpeed(), CoastDrag.brakedSpeed(speed));
                    }
                } else if (stage != 3 && speed > ceiling + 1.0E-4) {
                    speed = Math.max(0.0, Math.min(DabrBoost.activeEnvelopeCeiling(stage), speed + gravityAlong));
                } else {
                    double gearAccel = stage == 0
                            ? DabrBoost.cruiseAccel()
                            : DabrBoost.thrustAccelPerTickSq(stage) * DabrBoost.gearFade(stage, speed);
                    double thrustAccel = throttled ? gearAccel * throttle : 0.0;
                    double drag = k * speed * speed;

                    if (throttled) {
                        DabrBoost.noteThrottleHeld();
                    } else if (DabrBoost.coastDelayActive()) {
                        drag = 0.0;
                    }

                    speed = Math.max(0.0, speed + thrustAccel - drag + gravityAlong);
                }

                if (stage != 3 && !coasting) {
                    double stageCap = DabrBoost.activeEnvelopeCeiling(stage);
                    speed = Math.min(speed, DabrBoost.effectiveHardLimit(stageCap));
                }

                Vec3 look = player.getLookAngle();
                double dot = Math.max(-1.0, Math.min(1.0, heading.dot(look)));
                double turned = Math.acos(dot);
                if (cfgBool(FxConfig.ENABLE_TURN_ASSIST, true)) {
                    double cost = cfg(FxConfig.TURN_SPEED_COST, 0.18) * (turned / 3.141592653589793);
                    speed *= 1.0 - Math.max(0.0, Math.min(0.9, cost));
                }

                if (FlightFeel.isManeuverMode()) {
                    double maxTurn = 0.05;
                    if (turned > maxTurn) {
                        Vec3 axis = heading.cross(look);
                        heading = axis.lengthSqr() < 1.0E-8
                                ? look
                                : rotateAround(heading, axis.normalize(), maxTurn)
                                        .normalize();
                    } else {
                        heading = look;
                    }
                } else {
                    heading = look;
                }

                probe(player, stage, speed, heading, look, turned);
                Vec3 next = heading.scale(speed);
                double glideSpeed = cfg(FxConfig.STALL_SPEED, 0.5);
                if (speed < glideSpeed) {
                    double deficit = (glideSpeed - speed) / glideSpeed;
                    double sink = Math.max(0.0, Math.min(1.0, deficit)) * cfg(FxConfig.STALL_SINK, 0.2);
                    next = next.add(0.0, -sink, 0.0);
                }

                next = ChunkSkip.guardLowSpeedTerrain(player, next);
                double horizontalSpeed = Math.sqrt(next.x * next.x + next.z * next.z);
                probeNoPhysicsBefore = player.noPhysics;
                boolean skipCollision = ChunkSkip.shouldSkipCollision(player, horizontalSpeed);
                if (!skipCollision) {
                    next = ChunkSkip.landingFlare(player, next);
                }

                next = Autopilot.apply(player, next);
                player.noPhysics = skipCollision;
                probeNoPhysicsAtMove = player.noPhysics;
                probeIntendedMove = next.length();
                player.setDeltaMovement(next);
                player.move(MoverType.SELF, next);
                probeActualMove = player.getDeltaMovement().length();
                if (player.onGround()) {
                    stopGlideBilateral(player);
                }
            }
        }
    }

    private static Vec3 rotateAround(Vec3 vector, Vec3 axis, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        return vector.scale(cos).add(axis.cross(vector).scale(sin)).add(axis.scale(axis.dot(vector) * (1.0 - cos)));
    }

    private static void travelHover(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        double speed = cfg(FxConfig.HOVER_SPEED, 1.04);
        if (!player.isInWater() && !player.isInLava() && mc.options != null && mc.options.keySprint.isDown()) {
            speed *= cfg(FxConfig.HOVER_SPRINT_MULT, 1.6);
        }

        if (player.isInWater()) {
            speed = Math.min(speed, 0.5555555555555556);
        }

        if (player.isInLava()) {
            speed = Math.min(speed, 0.4166666666666667);
        }

        double forward = (mc.options.keyUp.isDown() ? 1.0 : 0.0) - (mc.options.keyDown.isDown() ? 1.0 : 0.0);
        double strafe = (mc.options.keyLeft.isDown() ? 1.0 : 0.0) - (mc.options.keyRight.isDown() ? 1.0 : 0.0);
        boolean jumpDown = mc.options.keyJump.isDown();
        boolean sneakDown = mc.options.keyShift.isDown();
        double vertical = (jumpDown ? 1.0 : 0.0) - (sneakDown ? 1.0 : 0.0);
        double yaw = Math.toRadians(player.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        Vec3 target = new Vec3(
                (strafe * cos - forward * sin) * speed, vertical * speed, (forward * cos + strafe * sin) * speed);
        if (target.lengthSqr() > speed * speed) {
            target = target.normalize().scale(speed);
        }

        Vec3 current = player.getDeltaMovement();
        Vec3 velocity = current.lerp(target, 0.18);
        if (vertical == 0.0) {
            velocity = new Vec3(velocity.x, coastVertical(current.y, speed), velocity.z);
        }

        if (current.length() <= speed && velocity.lengthSqr() > speed * speed) {
            velocity = velocity.normalize().scale(speed);
        }

        if (velocity.lengthSqr() < 1.0E-6) {
            velocity = Vec3.ZERO;
        }

        player.setDeltaMovement(velocity);

        try {
            Minecraft hoverMc = Minecraft.getInstance();
            MinecraftServer hoverServer = hoverMc.getSingleplayerServer();
            if (hoverServer != null) {
                ServerPlayer serverPlayer = hoverServer.getPlayerList().getPlayer(player.getUUID());
                if (serverPlayer != null && serverPlayer.isFallFlying()) {
                    serverPlayer.stopFallFlying();
                }
            }
        } catch (RuntimeException error) {
            LOG.debug("could not clear the server-side fall-flying flag while hovering: {}", error.toString());
        }

        probeNoPhysicsBefore = player.noPhysics;
        player.noPhysics = false;
        probeNoPhysicsAtMove = false;
        probeIntendedMove = velocity.length();
        player.move(MoverType.SELF, velocity);
        probeActualMove = player.getDeltaMovement().length();
    }

    /** Capped at hover speed so entering hover from a steep dive still stops short. */
    private static double coastVertical(double current, double speed) {
        double next = Math.clamp(current, -speed, speed) * (1.0 - HOVER_VERTICAL_BRAKE);
        return Math.abs(next) < HOVER_VERTICAL_REST ? 0.0 : next;
    }

    private static void probe(LocalPlayer player, int stage, double speed, Vec3 heading, Vec3 look, double angle) {
        if (FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_DEBUG.get()) {
            if (player.tickCount % 10 == 0) {
                LOG.debug(
                        "flight: stage={} speed={}/t mach={} pitch={} heading=({},{},{}) look=({},{},{}) angle={}",
                        new Object[] {
                            stage,
                            f(speed),
                            f(speed / 17.15),
                            f(player.getXRot()),
                            f(heading.x),
                            f(heading.y),
                            f(heading.z),
                            f(look.x),
                            f(look.y),
                            f(look.z),
                            f(Math.toDegrees(angle))
                        });
            }
        }
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    private static boolean thrustHeld() {
        return Throttle.engaged();
    }

    private static double cfg(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private ElytraPhysics() {}
}
