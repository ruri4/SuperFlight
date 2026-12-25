package one.ruri.superflight.client.flight.elytra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.flight.ShoulderAim;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.client.flight.route.Autopilot;
import one.ruri.superflight.client.flight.survival.FuelGauge;
import one.ruri.superflight.client.flight.survival.SurvivalGate;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import one.ruri.superflight.config.client.CompatSettings;
import one.ruri.superflight.item.MachDriveItem;
import org.slf4j.Logger;

public final class ElytraPhysics {
    private static final Logger LOG = ModLog.forClass(ElytraPhysics.class);
    private static boolean engagedLogged;
    public static volatile boolean probeNoPhysicsBefore;
    public static volatile boolean probeNoPhysicsAtMove;
    public static volatile double probeIntendedMove;
    public static volatile double probeActualMove;
    static boolean hoverActive;
    static boolean landingSneakHeld;
    private static boolean wasWearingUnit;

    public static boolean wearingUnit(LocalPlayer player) {
        if (player == null) {
            return false;
        }

        if (!SuperflightApi.externalFlightAllowed(player)) {
            return false;
        }

        boolean unitRequired = CompatSettings.REQUIRE_DRIVE_UNIT.get();
        return !unitRequired ? true : MachDriveItem.isWorn(player);
    }

    public static void tickHoverState(LocalPlayer player) {
        landingSneakHeld =
                landingSneakHeld && Minecraft.getInstance().options.keyShift.isDown();
        if (player == null) {
            hoverActive = false;
            ElytraHoverTransition.wasInWater = false;
            ElytraHoverTransition.wasInLava = false;
            ElytraFlightControl.lastJumpPressTick = -1;
        } else if (player.isPassenger() || player.getVehicle() != null) {
            hoverActive = false;
            ElytraHoverTransition.wasInWater = false;
            ElytraHoverTransition.wasInLava = false;
            ElytraFlightControl.lastJumpPressTick = -1;
            Autopilot.disengage("riding");
            if (player.isFallFlying()) {
                ElytraFlightControl.stopGlideBilateral(player);
            }
        } else if (!wearingUnit(player)) {
            hoverActive = false;
            ElytraHoverTransition.wasInWater = false;
            ElytraHoverTransition.wasInLava = false;
            ElytraFlightControl.lastJumpPressTick = -1;
            Autopilot.disengage("no unit");
        } else {
            if (player.isNoGravity() && !player.isFallFlying() && !hoverActive && !ChunkSkip.isSkipping()) {
                player.setNoGravity(false);
            }

            ShoulderAim.tick(player);
            if (player.isFallFlying()) {
                ElytraFlightControl.glideReasserts = 0;
            }

            if (player.isFallFlying() || hoverActive) {
                ServerBridge bridge = ServerBridge.current(Minecraft.getInstance());
                if (bridge != null) {
                    bridge.syncRotation(player);
                }
            }

            if (player.isSpectator()) {
                hoverActive = false;
                ElytraHoverTransition.wasInWater = false;
                ElytraHoverTransition.wasInLava = false;
                ElytraFlightControl.lastJumpPressTick = -1;
                Autopilot.disengage("spectator");
                if (player.isFallFlying()) {
                    ElytraFlightControl.stopGlideBilateral(player);
                }
            } else if (SurvivalGate.offline()) {
                hoverActive = false;
                ElytraFlightControl.lastJumpPressTick = -1;
                Autopilot.disengage("core offline");
                if (player.isFallFlying()) {
                    ElytraFlightControl.stopGlideBilateral(player);
                }
            } else {
                ElytraHoverTransition.tickActive(player);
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
                ? isHovering(player)
                        || player.isFallFlying()
                        || ElytraFlightControl.cruiseLaunchGrace > 0 && !player.onGround()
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
                ElytraFlightControl.stopGlideBilateral(player);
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
        if (!CompatSettings.ENABLE_FLIGHT_PHYSICS.get()) {
            return;
        }

        if (player.isFallFlying()) {
            RealisticFlight.travel(player);
        } else {
            ElytraFlightControl.travelHover(player);
        }
    }

    private ElytraPhysics() {}
}
