package one.ruri.superflight.client.flight.elytra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.boost.DabrBoost;
import one.ruri.superflight.client.flight.input.ClientKeys;
import one.ruri.superflight.client.flight.route.Autopilot;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.client.flight.survival.FuelGauge;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.config.client.ManeuverSettings;
import org.slf4j.Logger;

/** Handles fluid contact, touchdown, launch grace, and hover toggling while flight is active. */
final class ElytraHoverTransition {
    private static final Logger LOG = ModLog.forClass(ElytraHoverTransition.class);
    static boolean wasInWater;
    static boolean wasInLava;

    static void tickActive(LocalPlayer player) {
        boolean dry = FuelGauge.empty();
        if (dry && ElytraPhysics.hoverActive) {
            ElytraPhysics.hoverActive = false;
        }

        boolean inLava = player.isInLava();
        boolean lavaEntry = inLava && !wasInLava;
        wasInLava = inLava;
        if (inLava && (lavaEntry && (player.isFallFlying() || ElytraPhysics.hoverActive) || player.isFallFlying())) {
            Autopilot.disengage("lava");
            ElytraFlightControl.endFlight(player, "lava contact");
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x * 0.3, Math.max(-0.3, motion.y * 0.3), motion.z * 0.3);
            ElytraFlightControl.lastJumpPressTick = -1;
        }

        boolean inWater = player.isInWater();
        boolean waterEntry = inWater && !wasInWater;
        wasInWater = inWater;
        if (!waterEntry || !player.isFallFlying() && !ElytraPhysics.hoverActive) {
            if (inWater && player.isFallFlying()) {
                ElytraFlightControl.endFlight(player, "water landing");
                ElytraFlightControl.lastJumpPressTick = -1;
            } else {
                Autopilot.tickGesture(player);
                Autopilot.tick(player);
                boolean touchingDown =
                        player.verticalCollisionBelow || player.onGround() && !player.isInWater() && !player.isInLava();
                if (touchingDown
                        && ElytraFlightControl.cruiseLaunchGrace <= 0
                        && (player.isFallFlying() || ElytraPhysics.hoverActive)) {
                    ElytraPhysics.landingSneakHeld = ElytraPhysics.hoverActive;
                    ElytraFlightControl.endFlight(player, "ground contact");
                }

                if (ElytraFlightControl.cruiseLaunchGrace > 0) {
                    ElytraFlightControl.cruiseLaunchGrace--;
                    if (!player.isFallFlying()
                            && !ElytraPhysics.hoverActive
                            && ElytraFlightControl.cruiseLaunchReasserts > 0
                            && !player.onGround()
                            && !player.isInWater()
                            && !player.isInLava()) {
                        ElytraFlightControl.cruiseLaunchReasserts--;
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

                if (ElytraPhysics.hoverActive && player.isFallFlying()) {
                    if (++ElytraFlightControl.strayGlideTicks >= 2) {
                        ElytraFlightControl.strayGlideTicks = 0;
                        ElytraFlightControl.stopGlideBilateral(player);
                        LOG.debug("hover: cleared a stray glide flag (flag sync while hovering)");
                    }
                } else {
                    ElytraFlightControl.strayGlideTicks = 0;
                }

                Minecraft mc = Minecraft.getInstance();
                if (ClientKeys.pressed(mc.options.keyJump)) {
                    if (!BorderDash.isLocked()) {
                        int tick = player.tickCount;
                        int window = ManeuverSettings.MANEUVER_HOVER_DOUBLE_TAP_TICKS.get();
                        if (ElytraFlightControl.lastJumpPressTick >= 0
                                && tick - ElytraFlightControl.lastJumpPressTick <= window) {
                            ElytraFlightControl.lastJumpPressTick = -1;
                            if (player.isFallFlying()) {
                                if (DabrBoost.getStage() < 2) {
                                    ElytraFlightControl.stopGlideBilateral(player);
                                    ElytraPhysics.hoverActive = true;
                                    ChunkSkip.onHoverEntered(player);
                                    LOG.debug("hover: switched back from subsonic stage {}", DabrBoost.getStage());
                                } else {
                                    LOG.debug(
                                            "hover ignored - only stages below supersonic hand back (stage {})",
                                            DabrBoost.getStage());
                                }
                            } else if (ElytraPhysics.hoverActive) {
                                ElytraPhysics.hoverActive = false;
                                LOG.debug("hover: released to the ground state");
                            } else {
                                ElytraPhysics.hoverActive = true;
                                ElytraFlightControl.stopGlideBilateral(player);
                                ChunkSkip.onHoverEntered(player);
                                Vec3 motion = player.getDeltaMovement();
                                player.setDeltaMovement(motion.x, 0.0, motion.z);
                            }
                        } else {
                            ElytraFlightControl.lastJumpPressTick = tick;
                        }
                    }
                }
            }
        } else {
            Autopilot.disengage("water");
            ElytraFlightControl.endFlight(player, "water landing");
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x * 0.25, Math.min(0.0, motion.y * 0.25), motion.z * 0.25);
            ElytraFlightControl.lastJumpPressTick = -1;
        }
    }

    private ElytraHoverTransition() {}
}
