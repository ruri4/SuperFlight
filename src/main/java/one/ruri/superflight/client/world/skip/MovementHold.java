package one.ruri.superflight.client.world.skip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import org.slf4j.Logger;

public final class MovementHold {
    private static final Logger LOG = ModLog.forClass(MovementHold.class);
    private static final Class<?> CARRY_ON_MANAGER = findCarryOnManager();

    private MovementHold() {}

    public static boolean suppressed() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return false;
        }

        ServerBridge bridge = ServerBridge.current(mc);
        LocalPlayer player = mc.player;
        boolean suppress =
                bridge.canReanchor() && (SkipState.positionHeld() || Handback.settling() || bridge.syncPending());
        boolean protectBody = suppress && !ElytraPhysics.isHoverActive() && !SkipState.is(SkipPhase.TELEPORTING);
        bridge.setBodyProtected(player, protectBody);
        boolean carrying = isCarryingAnything(player, bridge);
        boolean protectDamage = carrying && (SkipState.positionHeld() || ElytraPhysics.isHoverActive());
        bridge.setBodyDamageProtected(player, protectDamage);
        return suppress;
    }

    private static boolean isCarryingAnything(LocalPlayer player, ServerBridge bridge) {
        if (hasPlayerPassengerDeep(player)) {
            return true;
        }

        if (bridgeCarriesPlayer(bridge, player)) {
            return true;
        }

        return !player.getPassengers().isEmpty() || isCarryOnCarryingAnything(player);
    }

    private static boolean bridgeCarriesPlayer(ServerBridge bridge, LocalPlayer player) {
        try {
            return bridge.carriesPlayer(player);
        } catch (RuntimeException error) {
            LOG.trace("carry check failed: {}", error.toString());
            return false;
        }
    }

    private static boolean hasPlayerPassengerDeep(Entity root) {
        if (root == null) {
            return false;
        }

        for (Entity passenger : root.getPassengers()) {
            if (passenger instanceof Player || hasPlayerPassengerDeep(passenger)) {
                return true;
            }
        }

        return false;
    }

    private static Class<?> findCarryOnManager() {
        try {
            return Class.forName(
                    "tschipp.carryon.common.carry.CarryOnDataManager", false, MovementHold.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            // Optional dependency; absent when Carry On is not installed.
            return null;
        }
    }

    private static boolean isCarryOnCarryingAnything(LocalPlayer player) {
        if (CARRY_ON_MANAGER == null) {
            return false;
        }

        try {
            Object data =
                    CARRY_ON_MANAGER.getMethod("getCarryData", Player.class).invoke(null, player);
            if (data != null) {
                return Boolean.TRUE.equals(
                        data.getClass().getMethod("isCarrying").invoke(data));
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.trace("carry on state unavailable: {}", error.toString());
        }

        return false;
    }
}
