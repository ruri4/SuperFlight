package one.ruri.superflight.client.flight.route;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.boost.*;
import one.ruri.superflight.client.flight.elytra.ElytraFlightControl;
import one.ruri.superflight.client.flight.state.FlightEvents;
import one.ruri.superflight.client.flight.state.FlightListener;
import one.ruri.superflight.client.flight.survival.SurvivalGate;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.engine.flight.BorderRun;
import one.ruri.superflight.engine.flight.Vector;
import org.slf4j.Logger;

public final class BorderDash {
    private static final Logger LOG = ModLog.forClass(BorderDash.class);

    private static boolean active;
    private static boolean armed;
    private static float lockedYaw;
    private static double lockedY;
    private static double startX;
    private static double startZ;
    private static double dirX;
    private static double dirZ;
    private static double runLength;
    private static double accelPerTick;
    private static int leapStarts;

    public static boolean enabled() {
        return ChunkSkipSettings.BORDER_DASH.get();
    }

    public static boolean isActive() {
        return active;
    }

    public static float lockedYaw() {
        return lockedYaw;
    }

    public static double lockedY() {
        return lockedY;
    }

    public static double remainingBlocks() {
        return !active ? 0.0 : Math.max(0.0, runLength - travelledBlocks());
    }

    public static double progress01() {
        return active && !(runLength <= 1.0E-4) ? Math.max(0.0, Math.min(1.0, travelledBlocks() / runLength)) : 0.0;
    }

    public static double etaSeconds() {
        if (!active) {
            return -1.0;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return -1.0;
        }

        Vec3 motion = player.getDeltaMovement();
        double horizontalPerSecond = Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 20.0;
        return horizontalPerSecond < 1.0 ? -1.0 : remainingBlocks() / horizontalPerSecond;
    }

    private static double travelledBlocks() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        return player == null ? 0.0 : Math.hypot(player.getX() - startX, player.getZ() - startZ);
    }

    public static double accelOverride() {
        return active ? accelPerTick : -1.0;
    }

    public static boolean isLocked() {
        return armed || active;
    }

    public static int leapStarts() {
        return leapStarts;
    }

    public static void arm(LocalPlayer player) {
        armed = false;
        if (enabled() && SurvivalGate.jumpAllowed() && player != null && player.isFallFlying()) {
            float yaw = player.getYRot();
            double distance = distanceToBorder(player, yaw);
            if (BorderRun.longEnough(distance)) {
                lockedYaw = yaw;
                lockedY = player.getY();
                armed = true;
                LOG.debug("[borderdash] armed during charge: yaw {} y {} border {} blocks away", new Object[] {
                    String.format("%.1f", lockedYaw), String.format("%.1f", lockedY), String.format("%.0f", distance)
                });
            } else {
                LOG.debug(
                        "[borderdash] charge is a normal overdrive: border only {} blocks away",
                        String.format("%.0f", distance));
            }
        }
    }

    private static void disarm(String reason) {
        if (armed) {
            armed = false;
            LOG.debug("[borderdash] charge lock released: {}", reason);
        }
    }

    private static double distanceToBorder(LocalPlayer player, float yaw) {
        WorldBorder border = player.level().getWorldBorder();
        return BorderRun.distance(
                player.getX(),
                player.getZ(),
                yaw,
                new BorderRun.Bounds(border.getMinX(), border.getMaxX(), border.getMinZ(), border.getMaxZ()));
    }

    public static void begin(LocalPlayer player, int burnTicksLeft) {
        if (enabled() && SurvivalGate.jumpAllowed() && player != null && burnTicksLeft > 0) {
            if (!armed) {
                lockedYaw = player.getYRot();
            }

            armed = false;
            lockedY = player.getY();
            startX = player.getX();
            startZ = player.getZ();
            Vector heading = Vector.heading(lockedYaw);
            dirX = heading.x();
            dirZ = heading.z();
            double distance = distanceToBorder(player, lockedYaw);
            if (BorderRun.longEnough(distance)) {
                runLength = distance - BorderRun.STOP_MARGIN;
                double seconds = burnTicksLeft / 20.0;
                double v0 = player.getDeltaMovement().length() * 20.0;
                double accelPerSecond = BorderRun.acceleration(runLength, v0, seconds);
                if (!(accelPerSecond > 0.0)) {
                    LOG.debug("[borderdash] not started: the burn is already long enough");
                } else {
                    accelPerTick = accelPerSecond / 400.0;
                    double finalSpeed = v0 + accelPerSecond * seconds;
                    active = true;
                    leapStarts++;
                    LOG.debug(
                            "[borderdash] start: yaw {} y {} distance {} blocks in {} s (margin x{}) -> accel {} km/h per s, final {} "
                                    + "blocks/tick",
                            new Object[] {
                                String.format("%.1f", lockedYaw),
                                String.format("%.1f", lockedY),
                                String.format("%.0f", runLength),
                                String.format("%.1f", seconds),
                                String.format("%.2f", BorderRun.LENGTH_MARGIN),
                                String.format("%.0f", accelPerSecond * 3.6),
                                String.format("%.0f", finalSpeed / 20.0)
                            });
                    FlightEvents.announce(FlightListener::borderDashStarted);
                }
            } else {
                LOG.debug("[borderdash] not started: border is only {} blocks away", String.format("%.0f", distance));
            }
        } else {
            armed = false;
        }
    }

    private static void tickChargeLock() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && player.isFallFlying() && DabrBoost.getStage() == 3 && Stage3Sequence.getState() == 1) {
            player.setYRot(lockedYaw);
            player.setXRot(0.0F);
            player.setYHeadRot(lockedYaw);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, 0.0, motion.z);
            if (Math.abs(player.getY() - lockedY) > 0.01) {
                player.setPos(player.getX(), lockedY, player.getZ());
            }
        } else {
            disarm("charge ended");
        }
    }

    private static void applyFirstCreativeDefault() {
        if (!ChunkSkipSettings.WARP_CREATIVE_DEFAULTED.get()) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc == null ? null : mc.player;
            if (player != null && mc.level != null && player.isCreative()) {
                ConfigStore.set(ChunkSkipSettings.WARP_CREATIVE_DEFAULTED, true);
                if (ChunkSkipSettings.BORDER_DASH.get()) {
                    ConfigStore.set(ChunkSkipSettings.BORDER_DASH, false);
                    LOG.debug("[borderdash] first creative session: WARP defaulted off");
                }

                ConfigStore.save();
            }
        }
    }

    public static void onClientTick() {
        applyFirstCreativeDefault();
        if (!active) {
            if (armed) {
                tickChargeLock();
            }
        } else {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && player.isFallFlying() && DabrBoost.getStage() == 3) {
                double speed = player.getDeltaMovement().length();
                if (!(speed < 0.001)) {
                    player.setYRot(lockedYaw);
                    player.setXRot(0.0F);
                    player.setYHeadRot(lockedYaw);
                    player.setDeltaMovement(dirX * speed, 0.0, dirZ * speed);
                    if (Math.abs(player.getY() - lockedY) > 0.05) {
                        player.setPos(player.getX(), lockedY, player.getZ());
                    }

                    WorldBorder border = player.level().getWorldBorder();
                    double x = player.getX();
                    double z = player.getZ();
                    boolean atBorder = x <= border.getMinX() + 64.0
                            || x >= border.getMaxX() - 64.0
                            || z <= border.getMinZ() + 64.0
                            || z >= border.getMaxZ() - 64.0;
                    if (atBorder) {
                        double cx = Math.min(border.getMaxX() - 8.0, Math.max(border.getMinX() + 8.0, x));
                        double cz = Math.min(border.getMaxZ() - 8.0, Math.max(border.getMinZ() + 8.0, z));
                        player.setPos(cx, lockedY, cz);
                        player.setDeltaMovement(Vec3.ZERO);
                        ElytraFlightControl.stopGlideBilateral(player);
                        ElytraFlightControl.requestHover();
                        finish("border reached - hover", false);
                        FlightEvents.announce(FlightListener::borderReached);
                    } else {
                        double travelled = Math.hypot(player.getX() - startX, player.getZ() - startZ);
                        if (travelled >= runLength) {
                            finish("reached " + String.format("%.0f", travelled) + " blocks", true);
                        }
                    }
                }
            } else {
                finish("stage ended", false);
            }
        }
    }

    public static void finish(String reason, boolean clampSpeed) {
        if (!active) {
            armed = false;
        } else {
            active = false;
            armed = false;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            double travelled = player == null ? 0.0 : Math.hypot(player.getX() - startX, player.getZ() - startZ);
            if (player != null) {
                // A dash cut short must not carry its speed past the OVERDRIVE cap.
                double limit = clampSpeed ? StageSpeeds.getStageCeiling(2) : StageSpeeds.stage3Cap();
                double speed = player.getDeltaMovement().length();
                if (limit > 0.0 && speed > limit) {
                    player.setDeltaMovement(player.getDeltaMovement().scale(limit / speed));
                }
            }

            LOG.debug("[borderdash] stop: {} (travelled {} blocks)", reason, String.format("%.0f", travelled));
        }
    }
}
