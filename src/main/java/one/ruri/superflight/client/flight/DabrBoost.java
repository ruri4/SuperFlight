package one.ruri.superflight.client.flight;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.ElytraOnPlayerSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.api.SuperflightApi;
import one.ruri.superflight.client.audio.ElytraSoundMute;
import one.ruri.superflight.client.audio.VoiceCallout;
import one.ruri.superflight.client.audio.WindLoopSound;
import one.ruri.superflight.client.render.AfterburnerFx;
import one.ruri.superflight.client.render.ClientFxHandler;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.survival.SurvivalClientState;
import org.slf4j.Logger;

public class DabrBoost {
    private static final Logger LOG = ModLog.forClass(DabrBoost.class);
    public static final int OFF = 0;
    public static final int STAGE1 = 1;
    public static final int STAGE2 = 2;
    public static final int STAGE3 = 3;
    private static volatile int stage = 0;
    private static volatile int ignitePulseTicks;
    private static final long DOUBLE_PRESS_MS = 300L;
    private static long lastBoostPressMs;
    private static long lastThrottleTick = -2305843009213693952L;
    private static double stageTarget;
    private static int stage3TicksLeft;
    private static final int BURNOUT_FADE_TICKS = 100;
    private static int burnoutFadeTicks;
    private static double downshiftCeiling = -1.0;
    private static final double FADE_FLOOR_OF_PUSH = 0.7;
    private static int cooldownTicks;
    private static boolean brakeWasDown;
    private static boolean supersonicBoostPending;
    public static final int DENY_NONE = 0;
    public static final int DENY_FUEL = 1;
    public static final int DENY_HEAT = 2;
    private static final int DENY_PULSE_TICKS = 24;
    private static volatile int denyPulseTicks;
    private static volatile int denyReason;
    private static int readyFlashTicks;
    private static final int COOLDOWN_TICKS = 400;
    private static final double MACH1_SPEED = 17.15;
    private static final double STAGE2_FALLBACK_SPEED = 16.292499999999997;
    private static final int CANCEL_COOLDOWN_TICKS = 100;
    private static final int DEFAULT_COOLDOWN_TICKS = 1200;
    private static final double STAGE3_ARM_MACH = 4.75;
    private static final double SUBSONIC_CEILING = 16.9785;
    private static final double AIR_DENSITY = 1.225;

    private static Path telemetryPath() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("logs").resolve("elytra-telemetry.csv");
    }

    public static double mach1Speed() {
        return 17.15;
    }

    public static double overdriveArmSpeed() {
        double ratio = FxConfig.SPEC.isLoaded() ? FxConfig.OVERDRIVE_ARM_RATIO.get() : 0.95;
        return getStageCeiling(2) * ratio;
    }

    public static boolean consumeSupersonicBoost() {
        boolean pending = supersonicBoostPending;
        supersonicBoostPending = false;
        return pending;
    }

    public static boolean hasSupersonicBoost() {
        return supersonicBoostPending;
    }

    public static int getDenyPulseTicks() {
        return denyPulseTicks;
    }

    public static int getDenyReason() {
        return denyReason;
    }

    public static int denyPulseLength() {
        return 24;
    }

    public static boolean affordable(double fuelCost, double heatCost) {
        if (!SurvivalClientState.survivalActive() || !SurvivalClientState.hasCore()) {
            return true;
        }

        if (SurvivalClientState.offline()) {
            return false;
        }

        double margin = 1.0;
        return SurvivalClientState.fuel() < fuelCost + margin
                ? false
                : SurvivalClientState.heat() + heatCost + margin < SurvivalClientState.cap();
    }

    public static boolean canAffordOverdrive() {
        return affordable(30.0, 30.0);
    }

    public static boolean overdriveAvailable() {
        return SurvivalGate.stageAllowed(3) && cooldownTicks <= 0 && canAffordOverdrive();
    }

    public static boolean canAffordBurst(double fuelCost, double heatCost) {
        if (affordable(fuelCost, heatCost)) {
            return true;
        } else if (SurvivalClientState.survivalActive()
                && SurvivalClientState.hasCore()
                && !SurvivalClientState.offline()) {
            boolean fuelShort = SurvivalClientState.fuel() < fuelCost + 1.0;
            refuse(fuelShort ? 1 : 2);
            return false;
        } else {
            return false;
        }
    }

    private static void refuse(int reason) {
        denyReason = reason;
        denyPulseTicks = 24;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SOUND.get())) {
            float gain = FxConfig.SPEC.isLoaded()
                    ? (float) FxConfig.MASTER_VOLUME.get().doubleValue()
                    : 1.0F;
            EffectEditMode.playSound(
                    mc.getSoundManager(), SimpleSoundInstance.forUI(Holder.direct(ModSounds.UI_DENY), 1.0F, gain));
        }

        LOG.debug("supersonic boost refused ({}): fuel {} / tank {}, heat {} / cap {}", new Object[] {
            reason == 1 ? "fuel" : "heat",
            String.format("%.1f", SurvivalClientState.fuel()),
            String.format("%.0f", SurvivalClientState.tank()),
            String.format("%.1f", SurvivalClientState.heat()),
            String.format("%.0f", SurvivalClientState.cap())
        });
    }

    public static boolean isActive() {
        return stage != 0;
    }

    public static int getCooldownTicks() {
        return cooldownTicks;
    }

    public static int getReadyFlashTicks() {
        return readyFlashTicks;
    }

    public static boolean isOverdriveReady() {
        return cooldownTicks <= 0;
    }

    public static int getStage() {
        return stage;
    }

    public static int getIgnitePulseTicks() {
        return ignitePulseTicks;
    }

    public static void onClientTick() {
        if (ignitePulseTicks > 0) {
            ignitePulseTicks--;
        }

        if (readyFlashTicks > 0) {
            readyFlashTicks--;
        }

        if (denyPulseTicks > 0) {
            denyPulseTicks--;
        }

        if (cooldownTicks > 0) {
            cooldownTicks--;
            if (cooldownTicks == 0) {
                readyFlashTicks = 60;
                ClientFxHandler.playCooldownReady();
                LOG.debug("overdrive cooldown finished");
            }
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        FuelGauge.tick();
        if (player != null && player.isSpectator()) {
            if (stage != 0) {
                leave("spectator");
            }

            ElytraPhysics.clearHover();
        } else {
            if (player != null && FuelGauge.empty() && stage != 0) {
                leave("out of fuel");
            }

            boolean brakeNow = FlightBinds.throttleDown() && Throttle.atZero();
            if (brakeNow && !brakeWasDown && player != null && stage == 3) {
                cancelStage3(player);
            }

            brakeWasDown = brakeNow;
            ElytraPhysics.tickHoverState(player);
            if (MachBinds.pressed(1)) {
                if (player == null || !player.isPassenger() && player.getVehicle() == null) {
                    if (!ElytraPhysics.wearingUnit(player)) {
                        LOG.debug("overdrive ignored - no Mach Drive Unit equipped");
                    } else if (player.onGround() && !player.isFallFlying()) {
                        LOG.debug("boost ignored on the ground - double jump to hover first");
                    } else if (!player.isFallFlying()) {
                        launchIntoCruise(player);
                    } else if (stage == 0) {
                        enter(1, player);
                    } else if (stage == 1) {
                        if (!SurvivalGate.supersonicAllowed()) {
                            LOG.debug("supersonic boost ignored - SUPERSONIC stage not licensed");
                        } else if (canAffordBurst(3.0, 3.0)) {
                            enter(2, player);
                        }
                    } else if (stage == 2) {
                        double speed = player.getDeltaMovement().length();
                        double armSpeed = overdriveArmSpeed();
                        if (speed < armSpeed) {
                            LOG.debug(
                                    "overdrive needs the red band to arm (speed {} < {})",
                                    String.format("%.2f", speed),
                                    String.format("%.2f", armSpeed));
                        } else if (cooldownTicks > 0) {
                            LOG.debug("overdrive cooling down ({} ticks left)", cooldownTicks);
                        } else if (!overdriveAvailable()) {
                            LOG.debug(
                                    "overdrive not ready - fuel or heat headroom short (fuel {}, heat {} / cap {})",
                                    new Object[] {
                                        String.format("%.1f", SurvivalClientState.fuel()),
                                        String.format("%.1f", SurvivalClientState.heat()),
                                        String.format("%.0f", SurvivalClientState.cap())
                                    });
                        } else if (System.currentTimeMillis() - lastBoostPressMs <= 300L) {
                            lastBoostPressMs = 0L;
                            enter(3, player);
                        } else {
                            lastBoostPressMs = System.currentTimeMillis();
                            LOG.debug("overdrive armed - double tap the boost key to fire");
                        }
                    } else if (stage == 3) {
                        LOG.debug("overdrive is irreversible - the burn cannot be cancelled");
                    } else {
                        LOG.debug("overdrive already at max stage");
                    }
                } else {
                    LOG.debug("boost ignored while riding a seat/vehicle");
                }
            }

            if (MachBinds.pressed(MachBinds.DOWNSHIFT)) {
                onDownshiftPressed(player);
            }

            tickDownshiftEnvelope(player);
            if (stage != 0) {
                tickActive(player);
            }

            clampAbsoluteSpeed(player);
            if (player != null && mc.level != null) {
                double ceiling = stage == 0 ? cruiseMax() : getStageCeiling(stage);
                recordTelemetry(mc.level.getGameTime(), stage, player.getDeltaMovement(), ceiling);
            }
        }
    }

    private static void onDownshiftPressed(LocalPlayer player) {
        if (player == null || player.isPassenger() || player.getVehicle() != null) {
            return;
        }

        if (!ElytraPhysics.wearingUnit(player) || !player.isFallFlying()) {
            return;
        }

        if (stage <= 0) {
            LOG.debug("downshift ignored - already in cruise");
            return;
        }

        if (SpeedLock.isLocked()) {
            SpeedLock.reset();
        }

        double currentSpeed = player.getDeltaMovement().length();
        lastBoostPressMs = 0L;
        burnoutFadeTicks = 0;
        if (stage == 3) {
            BorderDash.finish("overdrive downshifted", false);
            Stage3Sequence.stop();
            stage = 2;
            stage3TicksLeft = 0;
            cooldownTicks = configuredCancelCooldown();
            VoiceCallout.overdriveCancelled();
            double target = effectiveStageLimit(2);
            stageTarget = Math.min(stageTarget, currentSpeed);
            LOG.debug(
                    "downshifted from OVERDRIVE to MAX (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        } else if (stage == 2) {
            stage = 1;
            double target = effectiveStageLimit(1);
            beginDownshiftEnvelope(currentSpeed, target);
            stageTarget = Math.min(stageTarget, currentSpeed);
            LOG.debug(
                    "downshifted from MAX to PUSH (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        } else {
            stage = 0;
            double target = effectiveStageLimit(0);
            beginDownshiftEnvelope(currentSpeed, target);
            stageTarget = 0.0;
            playVanillaElytraSound();
            LOG.debug(
                    "downshifted from PUSH to CRUISE (speed {} -> ceiling {})",
                    String.format("%.2f", currentSpeed),
                    String.format("%.2f", target));
        }
    }

    private static void beginDownshiftEnvelope(double fromSpeed, double targetCeiling) {
        if (fromSpeed > targetCeiling + 1.0E-4) {
            downshiftCeiling = fromSpeed;
        } else {
            downshiftCeiling = -1.0;
        }
    }

    public static void clearDownshiftEnvelope() {
        downshiftCeiling = -1.0;
    }

    public static boolean isDownshifting() {
        return downshiftCeiling > 0.0;
    }

    public static double downshiftDecelPerTick() {
        double kmhPerSecond = FxConfig.SPEC.isLoaded() ? FxConfig.DOWNSHIFT_DECEL_KMH_PER_SEC.get() : 900.0;
        return kmhPerSecond / 20.0 / 72.0;
    }

    /** Speed nothing may exceed, OVERDRIVE included. Infinite when the limit is off. */
    public static double absoluteSpeedLimit() {
        double limit = FxConfig.SPEC.isLoaded() ? FxConfig.ABSOLUTE_SPEED_LIMIT.get() : 0.0;
        return limit > 0.0 ? limit : Double.POSITIVE_INFINITY;
    }

    public static double effectiveStageLimit(int currentStage) {
        double base = currentStage == 0 ? cruiseMax() : getStageCeiling(currentStage);
        return Math.min(absoluteSpeedLimit(), base);
    }

    public static double activeEnvelopeCeiling(int currentStage) {
        double base = currentStage == 0 ? cruiseMax() : getStageCeiling(currentStage);
        return Math.max(downshiftCeiling, base);
    }

    private static void tickDownshiftEnvelope(LocalPlayer player) {
        if (player == null || !player.isFallFlying() || stage == 3) {
            downshiftCeiling = -1.0;
            return;
        }
        double speed = player.getDeltaMovement().length();
        // Above the normal top speed only drag slows the flight.
        if (CoastDrag.isActive(speed)) {
            downshiftCeiling = -1.0;
            return;
        }
        double targetCeiling = effectiveStageLimit(stage);
        if (downshiftCeiling <= 0.0) {
            if (speed > targetCeiling + 1.0E-4) {
                downshiftCeiling = speed;
            } else {
                return;
            }
        }
        downshiftCeiling = Math.max(targetCeiling, downshiftCeiling - downshiftDecelPerTick());
        if (speed < downshiftCeiling) {
            downshiftCeiling = Math.max(targetCeiling, speed);
        }
        if (downshiftCeiling <= targetCeiling + 1.0E-4) {
            downshiftCeiling = -1.0;
        }
    }

    public static double effectiveHardLimit(double stageCap) {
        return Math.min(absoluteSpeedLimit(), stageCap);
    }

    private static void clampAbsoluteSpeed(LocalPlayer player) {
        if (player != null && player.isFallFlying()) {
            Vec3 motion = player.getDeltaMovement();
            double speed = motion.length();
            if (!Double.isFinite(speed)) {
                player.setDeltaMovement(Vec3.ZERO);
            } else if (stage == 3) {
                double odCap = stage3Cap();
                if (odCap > 0.0 && speed > odCap && speed > 0.05) {
                    player.setDeltaMovement(motion.scale(odCap / speed));
                }
            } else {
                double limit = CoastDrag.isActive(speed)
                        ? absoluteSpeedLimit()
                        : effectiveHardLimit(activeEnvelopeCeiling(stage));
                if (speed > limit && speed > 0.05) {
                    player.setDeltaMovement(motion.scale(limit / speed));
                }
            }
        }
    }

    public static double accelMultiplier() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.ACCEL_MULTIPLIER.get() : 1.0;
    }

    public static double cruiseAccel() {
        double base = FxConfig.SPEC.isLoaded() ? FxConfig.CRUISE_ACCEL.get() : 0.0175;
        return base * accelMultiplier();
    }

    public static double cruiseMax() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.CRUISE_MAX.get() : 4.4444;
    }

    public static boolean isThrustHeld() {
        return Throttle.engaged();
    }

    private static void recordTelemetry(long tick, int stage, Vec3 motion, double ceiling) {
        if (FxConfig.SPEC.isLoaded() && FxConfig.TELEMETRY_LOG.get()) {
            try {
                Path path = telemetryPath();
                boolean fresh = !Files.exists(path);
                StringBuilder sb = new StringBuilder();
                if (fresh) {
                    sb.append("tick,stage,speed,thrust,ceiling,vx,vy,vz\n");
                }

                sb.append(String.format(
                        Locale.ROOT,
                        "%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f,%.4f%n",
                        tick,
                        stage,
                        motion.length(),
                        Throttle.value(),
                        ceiling,
                        motion.x,
                        motion.y,
                        motion.z));
                Files.writeString(path, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException error) {
                LOG.debug("could not append the flight telemetry row: {}", error.toString());
            }
        }
    }

    private static void launchIntoCruise(LocalPlayer player) {
        if (player == null || !player.isPassenger() && player.getVehicle() == null) {
            if (player == null || player.onGround() || player.isSpectator()) {
                LOG.debug("launch ignored - jump and press jump again to hover first");
            } else if (player.isInWater() || player.isInLava()) {
                LOG.debug("cruise launch ignored - in fluid ({})", player.isInWater() ? "water" : "lava");
            } else if (!FuelGauge.canEngage()) {
                LOG.debug("cruise launch ignored - not enough fuel ({})", FuelGauge.percentText());
            } else if (!SurvivalGate.canCruise()) {
                LOG.debug("cruise launch ignored - survival licence (needs MK-II)");
            } else {
                double launch = FxConfig.SPEC.isLoaded() ? FxConfig.CRUISE_LAUNCH_SPEED.get() : 3.0;
                player.setDeltaMovement(player.getLookAngle().scale(launch));
                player.startFallFlying();

                try {
                    player.connection.send(new ServerboundPlayerCommandPacket(player, Action.START_FALL_FLYING));
                } catch (RuntimeException error) {
                    LOG.debug("could not send the fall-flying start packet: {}", error.toString());
                }

                ElytraPhysics.clearHover();
                ElytraPhysics.noteCruiseLaunch();
                LOG.debug("launched into cruise at {} blocks/tick", String.format("%.2f", launch));
            }
        } else {
            LOG.debug("cruise launch ignored - riding a seat/vehicle");
        }
    }

    private static void tickActive(LocalPlayer player) {
        if (player == null) {
            leave("stopped gliding");
        } else if (!player.isFallFlying()) {
            if (!ElytraPhysics.reassertFlight(player)) {
                leave("stopped gliding");
            }
        } else if (!ElytraPhysics.wearingUnit(player)) {
            leave("Mach Drive Unit removed");
        } else if (SurvivalGate.offline()) {
            dropToLicenceStage(player);
        } else if (!SurvivalGate.stageAllowed(stage)) {
            dropToLicenceStage(player);
        } else if (stage == 0 && player.isFallFlying() && !SurvivalGate.canCruise()) {
            dropToLicenceStage(player);
        } else {
            if (stage == 3) {
                Stage3Sequence.tick();
                Stage3Sequence.maybeLayerStage2Wind(stage3TicksLeft);
                if (stage3TicksLeft <= 0) {
                    revertToStage2();
                } else {
                    stage3TicksLeft--;
                }
            }

            double min = stageMin(stage);
            double max = stageMax(stage);
            double speed = player.getDeltaMovement().length();
            double throttle = Throttle.value();
            boolean thrusting = throttle > 0.005;
            boolean countingDown = stage == 3 && Stage3Sequence.getState() == 1;
            if (stageTarget > max) {
                stageTarget = Math.max(max, stageTarget - stage3Unwind());
            } else if (thrusting && !countingDown) {
                stageTarget = Math.min(max, Math.max(stageTarget, min) + thrustAccelPerTickSq(stage) * throttle);
            }

            if (!thrusting && !countingDown) {
                stageTarget = Math.min(stageTarget, speed);
            }
        }
    }

    private static void enter(int newStage, LocalPlayer player) {
        int apiCap = SuperflightApi.externalTierCap(player);
        if (apiCap < 0 || newStage <= apiCap) {
            enter(newStage, player, false);
        }
    }

    private static void enter(int newStage, LocalPlayer player, boolean silent) {
        if (!FuelGauge.canEngage()) {
            LOG.debug("boost unavailable - not enough fuel ({})", FuelGauge.percentText());
        } else if (!SurvivalGate.stageAllowed(newStage)) {
            LOG.debug("stage {} blocked by survival licence", newStage);
        } else {
            int previousStage = stage;
            stage = newStage;
            burnoutFadeTicks = 0;
            clearDownshiftEnvelope();
            if (!silent && newStage == 2 && previousStage == 1) {
                supersonicBoostPending = true;
            }

            stage3TicksLeft = newStage == 3 ? stage3Duration() : 0;
            double min = stageMin(newStage);
            double max = stageMax(newStage);
            double speed = player.getDeltaMovement().length();
            if (silent) {
                stageTarget = speed;
            } else if (newStage == 3) {
                stageTarget = speed;
            } else if (newStage == 2) {
                double kick = Math.min(max, 18.865);
                stageTarget = Math.max(speed, kick);
                if (stageTarget > speed) {
                    push(player, stageTarget - speed);
                }
            } else if (newStage == 1) {
                stageTarget = Math.max(speed, Math.min(max, 6.9444));
                if (stageTarget > speed) {
                    push(player, stageTarget - speed);
                }
            } else {
                stageTarget = Math.max(speed, min);
            }

            if (newStage != 3) {
                double postSpeed = player.getDeltaMovement().length();
                double gearLimit = effectiveStageLimit(newStage);
                if (postSpeed > gearLimit + 1.0E-4) {
                    beginDownshiftEnvelope(postSpeed, gearLimit);
                }
            }

            if (!silent) {
                if (newStage != 3) {
                    ignitePulseTicks = 15;
                }

                if (newStage == 2) {
                    if (AfterburnerFx.jetpackVisualsEnabled()) {
                        AfterburnerFx.onBoostKeyPress();
                        ClientFxHandler.suppressMachCrossing(50);
                    } else {
                        ClientFxHandler.triggerBoom(newStage);
                    }
                } else {
                    ClientFxHandler.triggerBoom(newStage);
                }

                if (newStage == 3) {
                    BorderDash.arm(player);
                    Stage3Sequence.begin();
                }

                ElytraSoundMute.silenceCurrent();
            }

            LOG.debug("overdrive stage {}{} (speed {} -> {}, ceiling {})", new Object[] {
                newStage,
                silent ? " (silent hand over)" : "",
                String.format("%.2f", speed),
                String.format("%.2f", stageTarget),
                String.format("%.1f", max)
            });
        }
    }

    static void kickStage3() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && stage == 3) {
            double min = stageMin(3);
            double max = stageMax(3);
            double speed = player.getDeltaMovement().length();
            double ignition = Math.min(max, 35.15749999999999);
            stageTarget = Math.max(speed, ignition);
            if (stageTarget > speed) {
                push(player, stageTarget - speed);
            }

            ignitePulseTicks = 15;
            LOG.debug("stage 3 kick: {} -> {}", String.format("%.2f", speed), String.format("%.2f", stageTarget));
            BorderDash.begin(player, stage3TicksLeft);
        }
    }

    private static void clampToStageSpeed(int targetStage) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null) {
            Vec3 motion = player.getDeltaMovement();
            double speed = motion.length();
            double ceiling = stageMax(targetStage);
            if (speed > ceiling) {
                stageTarget = ceiling;
            }
        }
    }

    private static void cancelStage3(LocalPlayer player) {
        if (stage == 3) {
            LOG.debug(
                    "stage 3 cancelled by the pilot at {}/t",
                    String.format("%.2f", player.getDeltaMovement().length()));
            BorderDash.finish("overdrive cancelled", false);
            stage = 2;
            stage3TicksLeft = 0;
            Stage3Sequence.stop();
            cooldownTicks = configuredCancelCooldown();
            VoiceCallout.overdriveCancelled();
        }
    }

    public static boolean burnoutFadeActive() {
        if (burnoutFadeTicks > 0) {
            burnoutFadeTicks--;
        }

        return burnoutFadeTicks > 0;
    }

    public static float burnoutFadeProgress() {
        return 1.0F - (float) Math.max(0, burnoutFadeTicks) / BURNOUT_FADE_TICKS;
    }

    private static void revertToStage2() {
        burnoutFadeTicks = BURNOUT_FADE_TICKS;
        stage = 2;
        cooldownTicks = configuredCooldown();
        stage3TicksLeft = 0;
        WindLoopSound carried = Stage3Sequence.revertToStage2();
        if (carried != null) {
            ClientFxHandler.adoptWindLoop(carried);
        }

        LocalPlayer burnedOut = Minecraft.getInstance().player;
        BorderDash.finish("overdrive burned out", false);
        LOG.debug("stage 3 burned out at speed {} - back to stage 2, unwinding target {} to {}", new Object[] {
            burnedOut == null
                    ? "?"
                    : String.format("%.2f", burnedOut.getDeltaMovement().length()),
            String.format("%.2f", stageTarget),
            String.format("%.2f", stageMax(2))
        });
    }

    private static int configuredCooldown() {
        return FxConfig.SPEC.isLoaded() ? Math.max(0, FxConfig.STAGE3_COOLDOWN.get()) : 1200;
    }

    private static int configuredCancelCooldown() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_CANCEL_COOLDOWN.get() : 100;
    }

    public static int stage3TicksLeftNow() {
        return stage3TicksLeft;
    }

    public static int stage3WindowTicks() {
        return stage3Duration();
    }

    private static int stage3Duration() {
        int fallback = 525;
        return FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_DURATION.get() : fallback;
    }

    private static void dropToLicenceStage(LocalPlayer player) {
        if (SurvivalGate.offline()) {
            leave("core offline");
            ElytraPhysics.endFlight(player, "core offline");
        } else {
            int allowed = SurvivalGate.maxAllowedStage();
            if (allowed >= 1) {
                if (stage > allowed) {
                    enter(allowed, player, true);
                    LOG.debug("flight clamped to stage {} by survival licence", allowed);
                }
            } else if (SurvivalGate.canCruise()) {
                leave("survival licence");
            } else {
                leave("survival licence");
                ElytraPhysics.stopGlideBilateral(player);
                ElytraPhysics.requestHover();
                LOG.debug("licence fallback: gliding ended, back to hover");
            }
        }
    }

    private static void leave(String reason) {
        int previous = stage;
        if (previous == 3) {
            cooldownTicks = configuredCooldown();
            clampToStageSpeed(1);
        }

        stage = 0;
        stage3TicksLeft = 0;
        burnoutFadeTicks = 0;
        clearDownshiftEnvelope();
        Stage3Sequence.stop();
        BorderDash.finish("overdrive off", false);
        LOG.debug("overdrive OFF from stage {} ({})", previous, reason);
        playVanillaElytraSound();
    }

    private static void playVanillaElytraSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.isFallFlying() && stage == 0 && !ElytraSoundMute.isPlaying()) {
            try {
                mc.getSoundManager().play(new ElytraOnPlayerSoundInstance(mc.player));
            } catch (RuntimeException error) {
                LOG.debug("could not restore the vanilla elytra wind sound: {}", error.toString());
            }
        }
    }

    private static void push(LocalPlayer player, double add) {
        Vec3 velocity = player.getDeltaMovement();
        double speed = velocity.length();
        Vec3 direction = speed > 0.05 ? player.getDeltaMovement().scale(1.0 / speed) : player.getLookAngle();
        player.setDeltaMovement(velocity.add(direction.scale(add)));
    }

    private static double stageMin(int s) {
        boolean loaded = FxConfig.SPEC.isLoaded();
        if (s == 3) {
            return loaded ? FxConfig.STAGE3_MIN.get() : 18.0;
        } else if (s == 2) {
            return loaded ? FxConfig.STAGE2_MIN.get() : 10.0;
        } else {
            return loaded ? FxConfig.STAGE1_MIN.get() : 5.0;
        }
    }

    public static double gearFade(int s, double speed) {
        double minimum = stageMin(2);
        if (s != 2 || minimum <= 0.0 || speed >= minimum) {
            return 1.0;
        }

        // The floor is relative to PUSH thrust so PUSH always accelerates harder at low speed.
        double floor = Math.min(1.0, FADE_FLOOR_OF_PUSH * thrustForStage(1) / thrustForStage(2));
        return Math.max(floor, Math.pow(speed / minimum, 4.0));
    }

    public static boolean belowGearMinimum(double speed) {
        return (stage == 1 || stage == 2) && speed < stageMin(stage);
    }

    public static double getStageCeiling(int s) {
        double ceiling = stageMax(s);
        if (s == 1 && !SurvivalGate.supersonicAllowed()) {
            ceiling = Math.min(ceiling, 16.9785);
        }

        return ceiling;
    }

    private static double mass() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.MASS_KG.get() : 45.0;
    }

    public static double dragCoefficient() {
        double cda = FxConfig.SPEC.isLoaded() ? FxConfig.DRAG_AREA_M2.get() : 0.006;
        return 0.6125 * cda / mass();
    }

    public static double thrustForStage(int s) {
        if (!FxConfig.SPEC.isLoaded()) {
            return s == 3 ? 3974.0 : (s == 2 ? 972.0 : 508.0);
        } else if (s == 3) {
            return FxConfig.THRUST_OVERDRIVE_N.get();
        } else {
            return s == 2 ? FxConfig.THRUST_MAX_N.get() : FxConfig.THRUST_PUSH_N.get();
        }
    }

    private static double rawThrustAccelPerTickSq(int s) {
        return thrustForStage(s) / mass() * 0.0025;
    }

    public static double thrustAccelPerTickSq(int s) {
        return rawThrustAccelPerTickSq(s) * accelMultiplier();
    }

    public static double effectiveDragCoefficient(int currentStage, boolean thrusting) {
        double base = dragCoefficient();
        if (!thrusting || currentStage == 0 || currentStage == 3) {
            return base;
        }

        double ceiling = getStageCeiling(currentStage);
        if (ceiling <= 0.1) {
            return base;
        }

        double targetDrag = thrustAccelPerTickSq(currentStage) / (ceiling * ceiling);
        return Math.min(base, targetDrag);
    }

    /** OVERDRIVE speed cap with the absolute limit applied, 0 when neither is set. A border dash only has the absolute limit. */
    public static double stage3Cap() {
        double configured = FxConfig.SPEC.isLoaded() && !BorderDash.isActive() ? FxConfig.STAGE3_MAX.get() : 0.0;
        double cap = Math.min(configured > 0.0 ? configured : Double.POSITIVE_INFINITY, absoluteSpeedLimit());
        return Double.isFinite(cap) ? cap : 0.0;
    }

    private static double stageMax(int s) {
        double k = dragCoefficient();
        double derived = k < 1.0E-9 ? 60.0 : Math.sqrt(rawThrustAccelPerTickSq(s) / k);
        if (s == 1) {
            double configured = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE1_MAX.get() : 17.5;
            return configured > 0.0 ? configured : Math.min(derived, 17.5);
        } else if (s == 2) {
            double configured = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE2_MAX.get() : 0.0;
            return configured > 0.0 ? configured : derived;
        } else if (s == 3) {
            double configured = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_MAX.get() : 0.0;
            // Effects scale to this value, so a high cap must not weaken them.
            return configured > 0.0 ? Math.min(configured, derived) : derived;
        }

        return derived;
    }

    public static void noteThrottleHeld() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            lastThrottleTick = mc.level.getGameTime();
        }
    }

    public static boolean coastDelayActive() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        }

        int delay = FxConfig.SPEC.isLoaded() ? FxConfig.DRAG_DELAY_TICKS.get() : 40;
        return mc.level.getGameTime() - lastThrottleTick <= delay;
    }

    private static double stage3Unwind() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_UNWIND.get() : 0.22;
    }

    public static double overdriveAccelPerTick() {
        double dash = BorderDash.accelOverride();
        if (dash > 0.0) {
            return dash;
        }

        double kmhPerSecond = FxConfig.SPEC.isLoaded() ? FxConfig.STAGE3_ACCEL_KMH_PER_SEC.get() : 500.0;
        return kmhPerSecond / 20.0 / 72.0 * accelMultiplier();
    }

    public static boolean isOverdriveBurning() {
        return stage == 3 && Stage3Sequence.getState() == 2;
    }
}
