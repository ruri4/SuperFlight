package one.ruri.superflight.client.flight;

import net.minecraft.client.KeyMapping;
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
import one.ruri.superflight.engine.flight.HoverFlight;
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
        if (FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_FLIGHT_PHYSICS.get()) {
            return;
        }

        if (player.isFallFlying()) {
            RealisticFlight.travel(player);
        } else {
            travelHover(player);
        }
    }

    private static void travelHover(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        double speed = HoverFlight.speed(
                cfg(FxConfig.HOVER_SPEED, 1.04),
                cfg(FxConfig.HOVER_SPRINT_MULT, 1.6),
                mc.options.keySprint.isDown(),
                player.isInWater(),
                player.isInLava());
        HoverFlight.Keys keys = new HoverFlight.Keys(
                axis(mc.options.keyUp, mc.options.keyDown),
                axis(mc.options.keyLeft, mc.options.keyRight),
                axis(mc.options.keyJump, mc.options.keyShift));
        Vec3 velocity = FlightTuning.vec3(
                HoverFlight.advance(FlightTuning.vector(player.getDeltaMovement()), keys, player.getYRot(), speed));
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

    private static double axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1.0 : 0.0) - (negative.isDown() ? 1.0 : 0.0);
    }

    private static boolean thrustHeld() {
        return Throttle.engaged();
    }

    private static double cfg(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static int cfgInt(ConfigSpec.IntValue value, int fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private ElytraPhysics() {}
}
