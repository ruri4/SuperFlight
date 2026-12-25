package one.ruri.superflight.client.flight.survival;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.boost.*;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.survival.network.SurvivalNetwork;

public final class SurvivalReporter {
    private static boolean wasDashing;
    private static int lastSentStage = -1;
    private static boolean lastSentThrust;
    private static boolean lastSentHover;

    public static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player != null && SurvivalClientState.survivalActive() && !player.isSpectator()) {
            SurvivalClientState.smoothTick();
            int stage = DabrBoost.getStage();
            boolean thrust = !SurvivalGate.offline()
                    && !FuelGauge.empty()
                    && (DabrBoost.isThrustHeld() || SpeedLock.isLocked() || Stage3Sequence.isBurning());
            boolean dashing = BorderDash.isActive();
            boolean jumpIgnition = dashing && !wasDashing;
            boolean hover = ElytraPhysics.isHovering(player);
            boolean urgent = stage != lastSentStage
                    || jumpIgnition
                    || DabrBoost.hasSupersonicBoost()
                    || thrust != lastSentThrust
                    || hover != lastSentHover;
            if (urgent || player.tickCount % 10 == 0) {
                boolean flying = player.isFallFlying();
                double speed = player.getDeltaMovement().length();
                boolean boostIgnition = DabrBoost.consumeSupersonicBoost();
                wasDashing = dashing;
                lastSentStage = stage;
                lastSentThrust = thrust;
                lastSentHover = hover;
                ClientNetwork.sendToServer(new SurvivalNetwork.FlightReport(
                        stage, flying, hover, speed, player.getY(), thrust, jumpIgnition, boostIgnition));
            }
        } else {
            lastSentStage = -1;
            lastSentThrust = false;
            lastSentHover = false;
            wasDashing = false;
        }
    }
}
