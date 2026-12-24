package one.ruri.superflight;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.survival.OperatorClientState;
import org.slf4j.Logger;

public final class FxConfig {
    public static final double KMH_PER_MPH = 1.609344;
    public static final ConfigSpec SPEC;
    private static final int CURRENT_CONFIG_REVISION = 26;
    public static final ConfigSpec.BooleanValue ENABLE_SOUND;
    public static final ConfigSpec.BooleanValue ENABLE_FOV;
    public static final ConfigSpec.BooleanValue FOV_IN_FIRST_PERSON;
    public static final ConfigSpec.BooleanValue ENABLE_SHAKE;
    public static final ConfigSpec.BooleanValue ENABLE_FLIGHT_FEEL;
    public static final ConfigSpec.EnumValue<FxConfig.FlightControlMode> FLIGHT_CONTROL_MODE;
    public static final ConfigSpec.DoubleValue AIM_TURN_SENSITIVITY;
    public static final ConfigSpec.BooleanValue ENABLE_POST_FX;
    public static final ConfigSpec.BooleanValue ENABLE_SONIC_BOOM;
    public static final ConfigSpec.BooleanValue ENABLE_DEBUG;
    public static final ConfigSpec.DoubleValue ABSOLUTE_SPEED_LIMIT;
    public static final ConfigSpec.DoubleValue START_SPEED;
    public static final ConfigSpec.DoubleValue FULL_SPEED;
    public static final ConfigSpec.DoubleValue PUSH_FOV;
    public static final ConfigSpec.DoubleValue PUSH_BUZZ_DEG;
    public static final ConfigSpec.DoubleValue PUSH_BUZZ_FREQ;
    public static final ConfigSpec.DoubleValue MAX_FOV;
    public static final ConfigSpec.DoubleValue MAX_BUZZ_DEG;
    public static final ConfigSpec.DoubleValue MAX_BUZZ_FREQ;
    public static final ConfigSpec.DoubleValue OVERDRIVE_FOV;
    public static final ConfigSpec.DoubleValue OVERDRIVE_BUZZ_DEG;
    public static final ConfigSpec.DoubleValue OVERDRIVE_BUZZ_FREQ;
    public static final ConfigSpec.IntValue FOV_RELEASE_TICKS;
    public static final ConfigSpec.DoubleValue HOLE_RADIUS;
    public static final ConfigSpec.DoubleValue HOLE_FEATHER;
    public static final ConfigSpec.DoubleValue HOLE_MIN;
    public static final ConfigSpec.BooleanValue HOLE_SPHERE_ENABLED;
    public static final ConfigSpec.DoubleValue HOLE_SPHERE_RADIUS;
    public static final ConfigSpec.DoubleValue HOLE_SPHERE_FEATHER;
    public static final ConfigSpec.DoubleValue HOLE_SPHERE_MIN;
    public static final ConfigSpec.DoubleValue TAIL_SHARPNESS;
    public static final ConfigSpec.BooleanValue BLUE_FLAME;
    public static final ConfigSpec.IntValue THEME_COLOR;
    public static final ConfigSpec.IntValue THEME_TEXT_COLOR;
    public static final ConfigSpec.IntValue CONFIG_REVISION;
    public static final ConfigSpec.BooleanValue TELEMETRY_LOG;
    public static final ConfigSpec.DoubleValue EFFECT_OFFSET_X;
    public static final ConfigSpec.DoubleValue EFFECT_OFFSET_Y;
    public static final ConfigSpec.DoubleValue EFFECT_OFFSET_Z;
    public static final ConfigSpec.DoubleValue AURA_SIZE;
    public static final ConfigSpec.DoubleValue AURA_DENSITY;
    public static final ConfigSpec.DoubleValue DECEL_CLOUD_SIZE;
    public static final ConfigSpec.DoubleValue DECEL_CLOUD_VOLUME;
    public static final ConfigSpec.DoubleValue TAIL_LENGTH;
    public static final ConfigSpec.DoubleValue ABERRATION;
    public static final ConfigSpec.DoubleValue GRAIN;
    public static final ConfigSpec.DoubleValue ARC_INTENSITY;
    public static final ConfigSpec.DoubleValue CHARGE_FOV_PULL;
    public static final ConfigSpec.DoubleValue CHARGE_SHAKE;
    public static final ConfigSpec.DoubleValue FOCUS_ZOOM;
    public static final ConfigSpec.DoubleValue FOCUS_BLUR;
    public static final ConfigSpec.DoubleValue FOCUS_VIGNETTE;
    public static final ConfigSpec.DoubleValue FOCUS_HALO;
    public static final ConfigSpec.DoubleValue FOCUS_STAR_SIZE;
    public static final ConfigSpec.BooleanValue FOCUS_STAR_ENABLED;
    public static final ConfigSpec.DoubleValue FOCUS_STAR_X;
    public static final ConfigSpec.DoubleValue FOCUS_STAR_Y;
    public static final ConfigSpec.DoubleValue CHARGE_ORB_RADIUS;
    public static final ConfigSpec.DoubleValue CHARGE_ORB_VARIANCE;
    public static final ConfigSpec.DoubleValue FOCUS_STAR_Z;
    public static final ConfigSpec.IntValue IMPACT_TICKS;
    public static final ConfigSpec.BooleanValue IMPACT_INVERT;
    public static final ConfigSpec.BooleanValue ENABLE_FIRE;
    public static final ConfigSpec.BooleanValue ENABLE_AURA;
    public static final ConfigSpec.BooleanValue ENABLE_VAPOUR;
    public static final ConfigSpec.BooleanValue ENABLE_SPEED_LINES;
    public static final ConfigSpec.BooleanValue ENABLE_SHOCKWAVES;
    public static final ConfigSpec.BooleanValue ENABLE_ARCS;
    public static final ConfigSpec.BooleanValue FIRST_PERSON_CLEAN;
    public static final ConfigSpec.BooleanValue JETPACK_ENABLED;
    public static final ConfigSpec.BooleanValue HIDE_HAND_FIRST_PERSON;
    public static final ConfigSpec.BooleanValue HIDE_CROSSHAIR_IN_FLIGHT;
    public static final ConfigSpec.BooleanValue ENABLE_CONTRAIL;
    public static final ConfigSpec.DoubleValue CONTRAIL_LIFETIME_SECONDS;
    public static final ConfigSpec.DoubleValue CONTRAIL_WIDTH_SCALE;
    public static final ConfigSpec.DoubleValue CONTRAIL_START_GAP;
    public static final ConfigSpec.DoubleValue CONTRAIL_MIN_ALTITUDE;
    public static final ConfigSpec.DoubleValue CONTRAIL_MAX_ALTITUDE;
    public static final ConfigSpec.IntValue STAGE3_COOLDOWN;
    public static final ConfigSpec.IntValue STAGE3_CANCEL_COOLDOWN;
    public static final ConfigSpec.DoubleValue PUNCH_STAGE1;
    public static final ConfigSpec.DoubleValue PUNCH_STAGE2;
    public static final ConfigSpec.DoubleValue PUNCH_STAGE3;
    public static final ConfigSpec.DoubleValue PUNCH_CROSSING;
    public static final ConfigSpec.DoubleValue BOOM_VOLUME_STAGE1;
    public static final ConfigSpec.DoubleValue BOOM_VOLUME_STAGE2;
    public static final ConfigSpec.DoubleValue BOOM_VOLUME_CROSSING;
    public static final ConfigSpec.DoubleValue REMOTE_BOOM_VOLUME;
    public static final ConfigSpec.DoubleValue REMOTE_MASTER_VOLUME;
    public static final ConfigSpec.DoubleValue REMOTE_OD_VOLUME;
    public static final ConfigSpec.DoubleValue REMOTE_FLIGHT_VOLUME;
    public static final ConfigSpec.DoubleValue REMOTE_AIR_VOLUME;
    public static final ConfigSpec.DoubleValue REMOTE_SUB_VOLUME;
    public static final ConfigSpec.DoubleValue REMOTE_SUPER_VOLUME;
    public static final ConfigSpec.BooleanValue SOUND_PROBE;
    public static final ConfigSpec.DoubleValue VOLUME_COOLDOWN;
    public static final ConfigSpec.DoubleValue VOICE_VOLUME;
    public static final ConfigSpec.DoubleValue WIND_MIN_VOLUME;
    public static final ConfigSpec.DoubleValue WIND_MAX_VOLUME;
    public static final ConfigSpec.DoubleValue MASTER_VOLUME;
    public static final ConfigSpec.DoubleValue WIND_PUSH_VOLUME;
    public static final ConfigSpec.DoubleValue WIND_MAX_VOLUME_MULT;
    public static final ConfigSpec.DoubleValue WIND_OD_VOLUME_MULT;
    public static final ConfigSpec.DoubleValue BOOST_BOOM_VOLUME;
    public static final ConfigSpec.DoubleValue CROSSING_BOOM_VOLUME;
    public static final ConfigSpec.DoubleValue ALARM_VOLUME;
    public static final ConfigSpec.DoubleValue CRUISE_EDGE_VOLUME;
    public static final ConfigSpec.DoubleValue OD_IGNITION_VOLUME;
    public static final ConfigSpec.DoubleValue OD_EXIT_VOLUME;
    public static final ConfigSpec.DoubleValue COOLDOWN_VOLUME;
    public static final ConfigSpec.DoubleValue PANEL_VOLUME;
    public static final ConfigSpec.DoubleValue ENGINE_VOLUME;
    public static final ConfigSpec.DoubleValue JETPACK_BUILD_VOLUME;
    public static final ConfigSpec.ConfigValue<String> BIND_PANEL;
    public static final ConfigSpec.ConfigValue<String> BIND_BOOST;
    public static final ConfigSpec.ConfigValue<String> BIND_AUTOPILOT;
    public static final ConfigSpec.ConfigValue<String> BIND_SPEED_LOCK;
    public static final ConfigSpec.ConfigValue<String> BIND_CAM_DISTANCE;
    public static final ConfigSpec.ConfigValue<String> BIND_DOWNSHIFT;
    public static final ConfigSpec.ConfigValue<String> BIND_PITCH_POS;
    public static final ConfigSpec.ConfigValue<String> BIND_PITCH_NEG;
    public static final ConfigSpec.ConfigValue<String> BIND_ROLL_POS;
    public static final ConfigSpec.ConfigValue<String> BIND_ROLL_NEG;
    public static final ConfigSpec.ConfigValue<String> BIND_YAW_POS;
    public static final ConfigSpec.ConfigValue<String> BIND_YAW_NEG;
    public static final ConfigSpec.ConfigValue<String> BIND_THROTTLE_POS;
    public static final ConfigSpec.ConfigValue<String> BIND_THROTTLE_NEG;
    public static final ConfigSpec.ConfigValue<String> BIND_PITCH_MOUSE;
    public static final ConfigSpec.ConfigValue<String> BIND_ROLL_MOUSE;
    public static final ConfigSpec.ConfigValue<String> BIND_YAW_MOUSE;
    public static final ConfigSpec.ConfigValue<String> BIND_THROTTLE_MOUSE;
    public static final ConfigSpec.DoubleValue HUD_OFFSET_X;
    public static final ConfigSpec.DoubleValue HUD_OFFSET_Y;
    public static final ConfigSpec.BooleanValue MILESTONE_SONIC_BARRIER;
    public static final ConfigSpec.BooleanValue MILESTONE_OVERDRIVE;
    public static final ConfigSpec.BooleanValue MILESTONE_BORDER_LEAP;
    public static final ConfigSpec.BooleanValue ENABLE_HUD;
    public static final ConfigSpec.EnumValue<FxConfig.HorizonGuide> HORIZON_GUIDE;
    public static final ConfigSpec.BooleanValue HORIZON_COMPASS;
    public static final ConfigSpec.BooleanValue HORIZON_AXES;
    public static final ConfigSpec.BooleanValue HORIZON_PITCH_LINES;
    public static final ConfigSpec.BooleanValue HORIZON_ARROW;
    public static final ConfigSpec.DoubleValue HORIZON_LINE_WIDTH;
    public static final ConfigSpec.DoubleValue HORIZON_LABEL_SIZE;
    public static final ConfigSpec.DoubleValue HUD_OUTLINE;
    public static final ConfigSpec.BooleanValue ATTITUDE_FILL;
    public static final ConfigSpec.BooleanValue RADAR_COORDINATES;
    public static final ConfigSpec.BooleanValue RADAR_RANGE_LABEL;
    public static final ConfigSpec.EnumValue<FxConfig.SpeedUnit> SPEED_UNIT;
    public static final ConfigSpec.BooleanValue HUD_ONLY_IN_OVERDRIVE;
    public static final ConfigSpec.IntValue HUD_X;
    public static final ConfigSpec.IntValue HUD_Y;
    public static final ConfigSpec.BooleanValue HUD_BLINK;
    public static final ConfigSpec.BooleanValue ENABLE_RADAR;
    public static final ConfigSpec.BooleanValue RADAR_ALWAYS_SHOW;
    public static final ConfigSpec.EnumValue<FxConfig.RadarCorner> RADAR_CORNER;
    public static final ConfigSpec.IntValue RADAR_SIZE;
    public static final ConfigSpec.DoubleValue RADAR_OPACITY;
    public static final ConfigSpec.DoubleValue RADAR_RANGE_SCALE;
    public static final ConfigSpec.BooleanValue RADAR_TERRAIN;
    public static final ConfigSpec.BooleanValue RADAR_BLIPS;
    public static final ConfigSpec.EnumValue<FxConfig.UiStyle> UI_STYLE;
    public static final ConfigSpec.IntValue VANILLA_ACCENT_COLOR;
    public static final ConfigSpec.IntValue VANILLA_TEXT_COLOR;
    public static final ConfigSpec.DoubleValue MANEUVER_PITCH_RATE;
    public static final ConfigSpec.DoubleValue MANEUVER_YAW_RATE;
    public static final ConfigSpec.DoubleValue MANEUVER_ROLL_RATE;
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_SENSITIVITY;
    public static final ConfigSpec.DoubleValue MANEUVER_ROLL_SENSITIVITY;
    public static final ConfigSpec.DoubleValue MANEUVER_ROLL_DEADZONE;
    public static final ConfigSpec.DoubleValue MANEUVER_PITCH_DEADZONE;
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_CURVE;
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_ATTACK;
    public static final ConfigSpec.DoubleValue MANEUVER_STICK_RELEASE;
    public static final ConfigSpec.DoubleValue MANEUVER_RATE_RESPONSE;
    public static final ConfigSpec.DoubleValue MANEUVER_RATE_DAMPING;
    public static final ConfigSpec.DoubleValue MANEUVER_CROSS_BAND;
    public static final ConfigSpec.DoubleValue MANEUVER_CROSS_MUTE;
    public static final ConfigSpec.BooleanValue MANEUVER_AXIS_EXCLUSIVE;
    public static final ConfigSpec.BooleanValue MANEUVER_HEAD_FREEZE_YAW;
    public static final ConfigSpec.DoubleValue MANEUVER_HEAD_PITCH_LIMIT;
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_MODEL_FLIP;
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_PRONE;
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_MUTE_ANIM;
    public static final ConfigSpec.BooleanValue MANEUVER_YSM_NEUTRAL_GLIDE;
    public static final ConfigSpec.DoubleValue MANEUVER_VELOCITY_ALIGN;
    public static final ConfigSpec.DoubleValue MANEUVER_BRAKE_DECAY;
    public static final ConfigSpec.DoubleValue MANEUVER_BRAKE_LINEAR;
    public static final ConfigSpec.DoubleValue MANEUVER_CAMERA_SMOOTHING;
    public static final ConfigSpec.DoubleValue MANEUVER_CAMERA_ROLL_GAIN;
    public static final ConfigSpec.IntValue MANEUVER_HOVER_DOUBLE_TAP_TICKS;
    public static final ConfigSpec.DoubleValue MASS_KG;
    public static final ConfigSpec.DoubleValue GRAVITY_MS;
    public static final ConfigSpec.DoubleValue DRAG_AREA_M2;
    public static final ConfigSpec.DoubleValue COAST_DRAG_MULTIPLIER;
    public static final ConfigSpec.DoubleValue AIR_THINNING_BLOCKS;
    public static final ConfigSpec.DoubleValue AIR_THINNING_START;
    public static final ConfigSpec.DoubleValue AIR_MIN_DENSITY;
    public static final ConfigSpec.DoubleValue THRUST_PUSH_N;
    public static final ConfigSpec.DoubleValue THRUST_MAX_N;
    public static final ConfigSpec.DoubleValue THRUST_OVERDRIVE_N;
    public static final ConfigSpec.DoubleValue ACCEL_MULTIPLIER;
    public static final ConfigSpec.DoubleValue HOVER_SPRINT_MULT;
    public static final ConfigSpec.DoubleValue DOWNSHIFT_DECEL_KMH_PER_SEC;
    public static final ConfigSpec.BooleanValue ENABLE_SAFE_LANDING;
    public static final ConfigSpec.DoubleValue SAFE_LANDING_MARGIN;
    public static final ConfigSpec.BooleanValue BLOCK_ELYTRA_ACCESSORIES;
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP;
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED;
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_OVERWORLD;
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_NETHER;
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_END;
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED_OVERWORLD;
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED_NETHER;
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED_END;
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_EXIT_SPEED;
    public static final ConfigSpec.IntValue CHUNK_SKIP_EXIT_HOLD_TICKS;
    public static final ConfigSpec.DoubleValue VOID_FLOOR_OFFSET;
    public static final ConfigSpec.IntValue SERVER_VIEW_DISTANCE;
    public static final ConfigSpec.BooleanValue ENABLE_LANDING_RITUAL;
    public static final ConfigSpec.IntValue LANDING_RITUAL_SECONDS;
    public static final ConfigSpec.BooleanValue PRELOAD_BEFORE_LANDING;
    public static final ConfigSpec.BooleanValue CATCH_CUE_SOUND;
    public static final ConfigSpec.BooleanValue CATCH_UP_WHEN_SLOW;
    public static final ConfigSpec.BooleanValue EARLY_SKIP_ON_LAG;
    public static final ConfigSpec.BooleanValue SKIP_SMART_LOD_PROBE;
    public static final ConfigSpec.IntValue PRELOAD_PATCH_RADIUS;
    public static final ConfigSpec.IntValue FLIGHT_RENDER_DISTANCE;
    public static final ConfigSpec.BooleanValue TEST_SHRINK_CLIENT_RENDER_DISTANCE;
    public static final ConfigSpec.BooleanValue TEST_SHRINK_SERVER_VIEW_DISTANCE;
    public static final ConfigSpec.BooleanValue TEST_WRITE_DH_OVERDRAW;
    public static final ConfigSpec.BooleanValue TEST_BYPASS_RENDER_DISTANCE_REBUILD;
    public static final ConfigSpec.IntValue DRAG_DELAY_TICKS;
    public static final ConfigSpec.BooleanValue BORDER_DASH;
    public static final ConfigSpec.BooleanValue WARP_CREATIVE_DEFAULTED;
    public static final ConfigSpec.DoubleValue CAMERA_SHOULDER_DISTANCE;
    public static final ConfigSpec.DoubleValue CAMERA_SHOULDER_SIDE;
    public static final ConfigSpec.DoubleValue CAMERA_SHOULDER_HEIGHT;
    public static final ConfigSpec.DoubleValue CAMERA_CHASE_DISTANCE;
    public static final ConfigSpec.DoubleValue CAMERA_CHASE_HEIGHT;
    public static final ConfigSpec.DoubleValue CAMERA_CHASE_SMOOTH;
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_DISTANCE;
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_SECONDS;
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_SIDE;
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_HEIGHT;
    public static final ConfigSpec.DoubleValue CAMERA_FLYBY_SLOW;
    public static final ConfigSpec.DoubleValue CAMERA_ORBIT_DISTANCE;
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_STEP;
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_SMOOTH_SECONDS;
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_MAX;
    public static final ConfigSpec.DoubleValue CAMERA_ZOOM_LEVEL;
    public static final ConfigSpec.DoubleValue OD_METEOR_SHAKE;
    public static final ConfigSpec.BooleanValue OD_SHAKE;
    public static final ConfigSpec.DoubleValue BURNOUT_FOV_BONUS;
    public static final ConfigSpec.BooleanValue ENABLE_PROBE;
    public static final ConfigSpec.IntValue PROBE_INTERVAL_TICKS;
    public static final ConfigSpec.IntValue PROBE_CONTEXT_TICKS;
    public static final ConfigSpec.DoubleValue STALL_SPEED;
    public static final ConfigSpec.DoubleValue STALL_SINK;
    public static final ConfigSpec.DoubleValue HOVER_SPEED;
    public static final ConfigSpec.DoubleValue CRUISE_LAUNCH_SPEED;
    public static final ConfigSpec.DoubleValue CRUISE_ACCEL;
    public static final ConfigSpec.DoubleValue CRUISE_MAX;
    public static final ConfigSpec.DoubleValue STAGE1_MIN;
    public static final ConfigSpec.DoubleValue STAGE2_MIN;
    public static final ConfigSpec.DoubleValue STAGE1_MAX;
    public static final ConfigSpec.DoubleValue STAGE2_MAX;
    public static final ConfigSpec.DoubleValue STAGE2_WIND_PITCH;
    public static final ConfigSpec.DoubleValue STAGE2_WIND_VOLUME;
    public static final ConfigSpec.DoubleValue STAGE2_WIND_CURVE;
    public static final ConfigSpec.IntValue STAGE2_WIND_DELAY;
    public static final ConfigSpec.DoubleValue BOOM_SHAKE_BONUS;
    public static final ConfigSpec.BooleanValue ENABLE_BOOM_RING;
    public static final ConfigSpec.BooleanValue ENABLE_TURN_ASSIST;
    public static final ConfigSpec.DoubleValue TURN_RATE;
    public static final ConfigSpec.DoubleValue TURN_SPEED_COST;
    public static final ConfigSpec.DoubleValue GLIDE_DAMPING_PCT;
    public static final ConfigSpec.DoubleValue STAGE3_MIN;
    public static final ConfigSpec.DoubleValue STAGE3_MAX;
    public static final ConfigSpec.DoubleValue OVERDRIVE_ARM_RATIO;
    public static final ConfigSpec.DoubleValue STAGE3_UNWIND;
    public static final ConfigSpec.DoubleValue STAGE3_ACCEL_KMH_PER_SEC;
    public static final ConfigSpec.DoubleValue STAGE3_WIND_PITCH;
    public static final ConfigSpec.DoubleValue STAGE3_WIND_VOLUME;
    public static final ConfigSpec.IntValue STAGE3_WIND_DELAY;
    public static final ConfigSpec.DoubleValue STAGE3_BOOM_VOLUME;
    public static final ConfigSpec.IntValue STAGE3_DURATION;
    public static final ConfigSpec.BooleanValue ENABLE_CAMERA_OVERRIDES;
    public static final ConfigSpec.BooleanValue ENABLE_FLIGHT_PHYSICS;
    public static final ConfigSpec.BooleanValue REQUIRE_DRIVE_UNIT;
    public static final ConfigSpec.BooleanValue ENABLE_VOICE_CALLOUTS;
    public static final ConfigSpec.BooleanValue ENABLE_CONTROL_PANEL;
    public static final ConfigSpec.BooleanValue ENABLE_ONBOARDING;
    private static final Logger LOG = ModLog.forClass(FxConfig.class);

    public static boolean chunkSkipEnabled(Level level) {
        if (!SPEC.isLoaded()) {
            return false;
        }

        if (level != null) {
            ResourceKey<Level> dim = level.dimension();
            if (dim == Level.OVERWORLD) {
                return ENABLE_CHUNK_SKIP_OVERWORLD.get();
            }

            if (dim == Level.NETHER) {
                return ENABLE_CHUNK_SKIP_NETHER.get();
            }

            if (dim == Level.END) {
                return ENABLE_CHUNK_SKIP_END.get();
            }
        }

        return ENABLE_CHUNK_SKIP.get();
    }

    public static double chunkSkipSpeed(Level level) {
        if (!SPEC.isLoaded()) {
            return 40.0;
        }

        if (level != null) {
            ResourceKey<Level> dim = level.dimension();
            if (dim == Level.OVERWORLD) {
                return CHUNK_SKIP_SPEED_OVERWORLD.get();
            }

            if (dim == Level.NETHER) {
                return CHUNK_SKIP_SPEED_NETHER.get();
            }

            if (dim == Level.END) {
                return CHUNK_SKIP_SPEED_END.get();
            }
        }

        return CHUNK_SKIP_SPEED.get();
    }

    public static double chunkSkipExitSpeed() {
        return SPEC.isLoaded() ? CHUNK_SKIP_EXIT_SPEED.get() : 5.0;
    }

    public static int chunkSkipExitHoldTicks() {
        return SPEC.isLoaded() ? CHUNK_SKIP_EXIT_HOLD_TICKS.get() : 20;
    }

    public static double camZoomMax() {
        return SPEC.isLoaded() ? CAMERA_ZOOM_MAX.get() : 6.0;
    }

    public static double camZoomLevel() {
        return SPEC.isLoaded() ? CAMERA_ZOOM_LEVEL.get() : 1.0;
    }

    public static double voidFloorOffset() {
        return SPEC.isLoaded() ? VOID_FLOOR_OFFSET.get() : 1.0;
    }

    public static HorizonGuide horizonGuide() {
        return SPEC.isLoaded() ? HORIZON_GUIDE.get() : HorizonGuide.SUBTLE;
    }

    public static boolean horizonCompass() {
        return SPEC.isLoaded() ? HORIZON_COMPASS.get() : true;
    }

    public static boolean horizonAxes() {
        return SPEC.isLoaded() ? HORIZON_AXES.get() : true;
    }

    public static boolean horizonPitchLines() {
        return SPEC.isLoaded() ? HORIZON_PITCH_LINES.get() : true;
    }

    public static boolean horizonArrow() {
        return SPEC.isLoaded() ? HORIZON_ARROW.get() : true;
    }

    public static float horizonLineWidth() {
        return SPEC.isLoaded() ? HORIZON_LINE_WIDTH.get().floatValue() : 1.0F;
    }

    public static float horizonLabelSize() {
        return SPEC.isLoaded() ? HORIZON_LABEL_SIZE.get().floatValue() : 1.0F;
    }

    public static float hudOutline() {
        return SPEC.isLoaded() ? HUD_OUTLINE.get().floatValue() : 1.0F;
    }

    public static boolean attitudeFill() {
        return SPEC.isLoaded() ? ATTITUDE_FILL.get() : true;
    }

    public static boolean radarCoordinates() {
        return SPEC.isLoaded() ? RADAR_COORDINATES.get() : true;
    }

    public static boolean radarRangeLabel() {
        return SPEC.isLoaded() ? RADAR_RANGE_LABEL.get() : true;
    }

    public static boolean radarEnabled() {
        return SPEC.isLoaded() ? ENABLE_RADAR.get() : true;
    }

    public static boolean radarAlwaysShow() {
        return SPEC.isLoaded() ? RADAR_ALWAYS_SHOW.get() : false;
    }

    public static RadarCorner radarCorner() {
        return SPEC.isLoaded() ? RADAR_CORNER.get() : RadarCorner.TOP_RIGHT;
    }

    public static int radarSize() {
        return SPEC.isLoaded() ? RADAR_SIZE.get() : 104;
    }

    public static double radarOpacity() {
        return SPEC.isLoaded() ? RADAR_OPACITY.get() : 0.85;
    }

    public static double radarRangeScale() {
        return SPEC.isLoaded() ? RADAR_RANGE_SCALE.get() : 1.0;
    }

    public static boolean radarTerrain() {
        return SPEC.isLoaded() ? RADAR_TERRAIN.get() : true;
    }

    public static boolean radarBlips() {
        return SPEC.isLoaded() ? RADAR_BLIPS.get() : true;
    }

    public static void setChunkSkipForAll(boolean enabled) {
        setValue(ENABLE_CHUNK_SKIP, enabled);
        setValue(ENABLE_CHUNK_SKIP_OVERWORLD, enabled);
        setValue(ENABLE_CHUNK_SKIP_NETHER, enabled);
        setValue(ENABLE_CHUNK_SKIP_END, enabled);
    }

    private static void migrateDefaults() {
        if (SPEC.isLoaded()) {
            int revision = CONFIG_REVISION.get();
            if (revision < CURRENT_CONFIG_REVISION) {
                try {
                    if (revision < 2) {
                        applyDefault("thrustMaxN", THRUST_MAX_N, 9730.0);
                        applyDefault("dragAreaM2", DRAG_AREA_M2, 0.015);
                    }

                    if (revision < 3) {
                        applyDefault("dragAreaM2", DRAG_AREA_M2, 0.011);
                        applyDefault("thrustMaxN", THRUST_MAX_N, 7138.0);
                        applyDefault("stage3AccelKmhPerSec", STAGE3_ACCEL_KMH_PER_SEC, 2301.0);
                        applyDefault("brakeDecay", MANEUVER_BRAKE_DECAY, 0.985);
                        applyDefault("brakeLinear", MANEUVER_BRAKE_LINEAR, 0.01);
                    }

                    if (revision < 4) {
                        applyDefault("dragAreaM2", DRAG_AREA_M2, 0.011);
                        applyDefault("thrustMaxN", THRUST_MAX_N, 7138.0);
                        applyDefault("stage3AccelKmhPerSec", STAGE3_ACCEL_KMH_PER_SEC, 2301.0);
                        applyDefault("brakeDecay", MANEUVER_BRAKE_DECAY, 0.985);
                        applyDefault("brakeLinear", MANEUVER_BRAKE_LINEAR, 0.01);
                    }

                    if (revision < 5) {
                        applyDefault("stage3AccelKmhPerSec", STAGE3_ACCEL_KMH_PER_SEC, 2301.0);
                    }

                    if (revision < 6) {
                        applyDefault("stage3CooldownTicks", STAGE3_COOLDOWN, 600);
                    }

                    if (revision < 7) {
                        applyDefault("dragAreaM2", DRAG_AREA_M2, 0.003963);
                        applyDefault("thrustMaxN", THRUST_MAX_N, 7138.0);
                    }

                    if (revision < 8) {
                        applyDefault("cruiseMaxBlocksPerTick", CRUISE_MAX, 2.9167);
                        applyDefault("cruiseAccelBlocksPerTickSq", CRUISE_ACCEL, 0.007);
                        applyDefault("thrustPushN", THRUST_PUSH_N, 600.0);
                    }

                    if (revision < 9) {
                        applyDefault("cruiseMaxBlocksPerTick", CRUISE_MAX, 4.4444);
                        applyDefault("cruiseAccelBlocksPerTickSq", CRUISE_ACCEL, 0.0175);
                        applyDefault("thrustPushN", THRUST_PUSH_N, 1400.0);
                    }

                    if (revision < 10) {
                        applyDefault("testShrinkClientRenderDistance", TEST_SHRINK_CLIENT_RENDER_DISTANCE, true);
                        applyDefault("testShrinkServerViewDistance", TEST_SHRINK_SERVER_VIEW_DISTANCE, true);
                        applyDefault("testWriteDhOverdraw", TEST_WRITE_DH_OVERDRAW, true);
                        applyDefault("testBypassRenderDistanceRebuild", TEST_BYPASS_RENDER_DISTANCE_REBUILD, false);
                    }

                    if (revision < 11) {
                        applyDefault("testBypassRenderDistanceRebuild", TEST_BYPASS_RENDER_DISTANCE_REBUILD, true);
                    }

                    if (revision < 12 && SERVER_VIEW_DISTANCE.get() == 6) {
                        SERVER_VIEW_DISTANCE.set(12);
                        LOG.info("ground server radius migrated from 6 to 12 (matches the render distance)");
                    }

                    if (revision < 13 && AIM_TURN_SENSITIVITY.get() == 0.6) {
                        AIM_TURN_SENSITIVITY.set(0.4);
                        LOG.info("AIM turn sensitivity migrated from 0.6 to 0.4");
                    }

                    if (revision < 14 && CONTRAIL_LIFETIME_SECONDS.get() == 12.0) {
                        CONTRAIL_LIFETIME_SECONDS.set(90.0);
                        LOG.info("contrail lifetime migrated from 12 s to 90 s");
                    }

                    if (revision < 15) {
                        if (CONTRAIL_LIFETIME_SECONDS.get() == 20.0) {
                            CONTRAIL_LIFETIME_SECONDS.set(90.0);
                            LOG.info("contrail lifetime migrated from the clamped 20 s to 90 s");
                        }

                        if (CONTRAIL_START_GAP.get() == 20.0) {
                            CONTRAIL_START_GAP.set(10.0);
                            LOG.info("contrail start gap migrated from 20 to 10 blocks");
                        }
                    }

                    if (revision < 16 && CONTRAIL_LIFETIME_SECONDS.get() == 90.0) {
                        CONTRAIL_LIFETIME_SECONDS.set(180.0);
                        LOG.info("contrail lifetime migrated from 90 s to 180 s");
                    }

                    if (revision < 17 && CONTRAIL_LIFETIME_SECONDS.get() == 180.0) {
                        CONTRAIL_LIFETIME_SECONDS.set(45.0);
                        LOG.info("contrail lifetime migrated from 180 s to 45 s (trail style)");
                    }

                    if (revision < 18 && CONTRAIL_MIN_ALTITUDE.get() == 5000.0) {
                        CONTRAIL_MIN_ALTITUDE.set(2000.0);
                        LOG.info("contrail minimum altitude migrated from 5000 to 2000");
                    }

                    if (revision < 21) {
                        applyDefault("hoverSpeedBlocksPerTick", HOVER_SPEED, 1.04);
                    }

                    if (revision < 19) {
                        applyDefault("thrustMaxN", THRUST_MAX_N, 5853.0);
                        applyDefault("dragAreaM2", DRAG_AREA_M2, 0.0032497);
                    }

                    if (revision < 22 && Math.abs(VOICE_VOLUME.get() - 0.95) < 1.0E-6) {
                        VOICE_VOLUME.set(1.0);
                        LOG.info("voice volume migrated from 0.95 to 1.0");
                    }

                    if (revision < 23) {
                        applyDefault("stage3CooldownTicks", STAGE3_COOLDOWN, 1200);
                    }

                    if (revision < 24 && CONTRAIL_LIFETIME_SECONDS.get() == 45.0) {
                        CONTRAIL_LIFETIME_SECONDS.set(90.0);
                        LOG.info("contrail lifetime migrated from 45 s to 90 s");
                    }

                    if (revision < 25 && !SKIP_SMART_LOD_PROBE.get()) {
                        SKIP_SMART_LOD_PROBE.set(true);
                        LOG.info("LOD collision switch migrated to ON (1.1.12 default)");
                    }

                    // 200 was the old default and 2000 the old maximum, and neither held OVERDRIVE.
                    double oldLimit = ABSOLUTE_SPEED_LIMIT.get();
                    if (revision < 26 && (oldLimit == 200.0 || oldLimit == 2000.0)) {
                        setValue(ABSOLUTE_SPEED_LIMIT, 0.0);
                        LOG.info("absolute speed limit migrated from {} to off, it now caps OVERDRIVE too", oldLimit);
                    }

                    // The new cap would cut short an OVERDRIVE that was tuned to go faster.
                    if (revision < 26 && STAGE3_MAX.get() == 0.0 && stockOverdrive()) {
                        applyDefault("stage3MaxBlocksPerTick", STAGE3_MAX, STAGE3_MAX.getDefault());
                    }

                    CONFIG_REVISION.set(CURRENT_CONFIG_REVISION);
                    SPEC.save();
                    LOG.info("config migrated from revision {} to {}", revision, CURRENT_CONFIG_REVISION);
                } catch (RuntimeException error) {
                    LOG.warn("config migration failed: {}", error.toString());
                }
            }
        }
    }

    private static boolean stockOverdrive() {
        return STAGE3_ACCEL_KMH_PER_SEC.get().equals(STAGE3_ACCEL_KMH_PER_SEC.getDefault())
                && STAGE3_DURATION.get().equals(STAGE3_DURATION.getDefault())
                && ACCEL_MULTIPLIER.get().equals(ACCEL_MULTIPLIER.getDefault());
    }

    private static <T> void applyDefault(String key, ConfigSpec.ConfigValue<T> value, T target) {
        T current = value.get();
        if (!Objects.equals(current, target)) {
            setValue(value, target);
            LOG.info("config migration: {} {} -> {}", new Object[] {key, current, target});
        }
    }

    public static <T> boolean setValue(ConfigSpec.ConfigValue<T> value, T newValue) {
        try {
            value.set(newValue);
            return true;
        } catch (RuntimeException error) {
            LOG.warn("config value not persisted (the second game client may hold the file): {}", error.toString());
            return false;
        }
    }

    public static void onLoaded() {
        migrateDefaults();
    }

    public static boolean saveClient() {
        return ConfigStore.save();
    }

    public static boolean usingMph() {
        return SPEC.isLoaded() && SPEED_UNIT.get() == FxConfig.SpeedUnit.MPH;
    }

    public static boolean usingMps() {
        return SPEC.isLoaded() && SPEED_UNIT.get() == FxConfig.SpeedUnit.MPS;
    }

    public static FxConfig.UiStyle uiStyle() {
        return SPEC.isLoaded() ? UI_STYLE.get() : FxConfig.UiStyle.MACH;
    }

    public static boolean vanillaUi() {
        return uiStyle() == FxConfig.UiStyle.VANILLA;
    }

    public static void setUiStyle(FxConfig.UiStyle style) {
        if (SPEC.isLoaded() && style != null && style != UI_STYLE.get()) {
            setValue(UI_STYLE, style);
            saveClient();
        }
    }

    public static double displaySpeed(double kmh) {
        if (usingMps()) {
            return kmh / 3.6;
        } else {
            return usingMph() ? kmh / 1.609344 : kmh;
        }
    }

    public static String speedUnitLabel() {
        return usingMps() ? "m/s" : (usingMph() ? "mph" : "km/h");
    }

    public static String speedUnitChip() {
        return usingMps() ? "M/S" : (usingMph() ? "MPH" : "KPH");
    }

    private FxConfig() {}

    // Settings that change flight performance. A server can hold them at their defaults for non-operators.
    private static void lockFlightTuning() {
        for (ConfigSpec.ConfigValue<?> value : List.of(
                ACCEL_MULTIPLIER,
                CRUISE_MAX,
                CRUISE_ACCEL,
                STAGE1_MAX,
                STAGE2_MAX,
                STAGE3_MAX,
                ABSOLUTE_SPEED_LIMIT,
                DOWNSHIFT_DECEL_KMH_PER_SEC,
                OVERDRIVE_ARM_RATIO,
                THRUST_PUSH_N,
                THRUST_MAX_N,
                THRUST_OVERDRIVE_N,
                MASS_KG,
                DRAG_AREA_M2,
                COAST_DRAG_MULTIPLIER,
                AIR_THINNING_BLOCKS,
                AIR_THINNING_START,
                AIR_MIN_DENSITY,
                GRAVITY_MS,
                DRAG_DELAY_TICKS,
                GLIDE_DAMPING_PCT,
                HOVER_SPEED,
                HOVER_SPRINT_MULT,
                CRUISE_LAUNCH_SPEED,
                STALL_SPEED,
                STAGE3_ACCEL_KMH_PER_SEC,
                STAGE3_DURATION,
                STAGE3_COOLDOWN,
                STAGE3_CANCEL_COOLDOWN,
                MANEUVER_PITCH_RATE,
                MANEUVER_ROLL_RATE,
                MANEUVER_YAW_RATE,
                MANEUVER_VELOCITY_ALIGN,
                ENABLE_TURN_ASSIST,
                TURN_RATE,
                TURN_SPEED_COST,
                MANEUVER_BRAKE_DECAY,
                MANEUVER_BRAKE_LINEAR)) {
            value.lockWhen(OperatorClientState::tuningLocked);
        }
    }

    static {
        ConfigSpec.Builder b = new ConfigSpec.Builder();
        b.comment("Elytra Flight FX - client side effects").push("general");
        ENABLE_SOUND = b.comment("Play the wind loop sound while an overdrive stage is burning.")
                .define("enableSound", true);
        ENABLE_FOV = b.comment("Stretch the FOV with speed.").define("enableFov", true);
        FOV_IN_FIRST_PERSON = b.comment("Also stretch the FOV in first person. Off keeps the cockpit view flat.")
                .define("fovInFirstPerson", false);
        FLIGHT_CONTROL_MODE = b.comment(
                        "Flight controls: AIM aims the flight vector with the mouse (old feel); MANEUVER is aircraft "
                                + "style, mouse pitch + roll, A/D yaw.")
                .defineEnum("flightControlMode", FxConfig.FlightControlMode.REALISTIC);
        ENABLE_FLIGHT_FEEL = b.comment(
                        "Aircraft style control feel: limited turn rate with inertia and an automatic visual bank into turns.")
                .define("enableFlightFeel", true);
        AIM_TURN_SENSITIVITY = b.comment(
                        "AIM mode mouse look multiplier. 1.0 is the normal Minecraft camera sensitivity; 0.4 is the tuned "
                                + "default: the nose turns calmly enough that the hull model and the effects follow.")
                .defineInRange("aimTurnSensitivity", 0.4, 0.1, 2.0);
        ENABLE_SHAKE = b.comment("Camera buzz that grows with speed.").define("enableCameraShake", true);
        ENABLE_POST_FX = b.comment("Our own sonic_boom post chain (chromatic aberration + screen buzz).")
                .define("enablePostFx", true);
        ENABLE_SONIC_BOOM =
                b.comment("Play a sonic boom on every overdrive ignition.").define("enableSonicBoom", true);
        ENABLE_DEBUG = b.comment("Log speed / stage changes (for debugging).").define("enableDebugLog", false);
        ABSOLUTE_SPEED_LIMIT = b.comment(
                        "Speed nothing can exceed, in blocks per tick, on top of every stage ceiling. It also holds "
                                + "OVERDRIVE, however often it is chained, and the coast after it. A border dash cannot reach "
                                + "the border with a limit set. 171.5 blocks per tick is 10 Mach. 0 turns the limit off.")
                .defineInRange("absoluteSpeedLimitBlocksPerTick", 0.0, 0.0, 20000.0);
        b.pop();
        b.comment("Speed window used by PUSH, also the default ramp for MAX.").push("speed");
        START_SPEED = b.comment("Speed where PUSH effects start.").defineInRange("startSpeed", 5.0, 0.1, 60.0);
        FULL_SPEED =
                b.comment("Speed where PUSH effects reach full strength.").defineInRange("fullSpeed", 15.0, 0.2, 80.0);
        b.pop();
        b.comment(
                        "Flight physics in real units: a 45 kg pilot, Earth gravity and quadratic aerodynamic drag. The drag area decides the "
                                + "character: a small area gives a big dive advantage but slow acceleration, a large area climbs fast but dives flat. "
                                + "Each phase's top speed is not set here - it falls out of its thrust against that drag.")
                .push("physics");
        MASS_KG = b.comment(
                        "Pilot mass in kilograms. Everything else is a force, so this converts thrust into acceleration.")
                .defineInRange("massKg", 45.0, 10.0, 200.0);
        GRAVITY_MS = b.comment(
                        "Gravity in metres per second squared. 9.81 is Earth. This is what makes dives gain speed and climbs lose it.")
                .defineInRange("gravityMs", 9.81, 0.0, 40.0);
        DRAG_AREA_M2 = b.comment(
                        "Aerodynamic drag area (Cd x A) in square metres. Small is a needle: big dive advantage but slow acceleration. Large "
                                + "gives quick acceleration and almost no dive gain. Top speeds stay put if you scale thrust and area together. 0.0032497 "
                                + "with 5853 N settles level flight at Mach 5 (6174 km/h) with a 18% softer acceleration than the old 7138 N.")
                .defineInRange("dragAreaM2", 0.0032497, 5.0E-4, 0.2);
        COAST_DRAG_MULTIPLIER = b.comment(
                        "Drag strength while flying faster than the normal top speed, for example after OVERDRIVE ends. 1 is the real drag "
                                + "from dragAreaM2, 2 slows down twice as hard, 0 keeps the speed until you brake.")
                .defineInRange("coastDragMultiplier", 1.0, 0.0, 10.0);
        AIR_THINNING_BLOCKS = b.comment(
                        "Blocks of climb that make the air about 2.7 times thinner. Thin air only counts above the normal top speed. 8500 "
                                + "matches the real atmosphere, smaller values thin out sooner, 0 keeps sea level air at every height.")
                .defineInRange("airThinningBlocks", 8500.0, 0.0, 100000.0);
        AIR_THINNING_START = b.comment("Blocks above sea level where the air starts to thin out.")
                .defineInRange("airThinningStartBlocks", 0.0, 0.0, 100000.0);
        AIR_MIN_DENSITY = b.comment(
                        "Thinnest the air can get, as a fraction of sea level air. 0 lets it fade to nothing, so very high "
                                + "flight keeps its speed. 0.05 always leaves a little drag.")
                .defineInRange("airMinDensity", 0.0, 0.0, 1.0);
        THRUST_PUSH_N = b.comment(
                        "PUSH thrust in newtons. Top speed separates as sqrt(thrust / drag). 1400 still settles far above the "
                                + "Mach 0.99 ceiling at the default drag area, and the ramp from cruise to that ceiling is about ten "
                                + "seconds - the old 3155 N did it in five, which read as a shove, and 600 N took half a minute.")
                .defineInRange("thrustPushN", 1400.0, 20.0, 50000.0);
        THRUST_MAX_N = b.comment(
                        "MAX thrust in newtons. 5853 settles level flight at Mach 5 (6174 km/h) with the default drag area; this "
                                + "value alone is the low speed acceleration. 7138 (the old default) reached the envelope too quickly, so "
                                + "thrust and drag were scaled together by 0.82.")
                .defineInRange("thrustMaxN", 5853.0, 20.0, 200000.0);
        THRUST_OVERDRIVE_N = b.comment(
                        "OVERDRIVE thrust in newtons. 13250 settles level flight at about 3 Mach with the default drag "
                                + "area; push it higher to see how far it really goes.")
                .defineInRange("thrustOverdriveN", 45761.0, 20.0, 500000.0);
        ACCEL_MULTIPLIER = b.comment(
                        "Global acceleration multiplier applied to cruise, PUSH, MAX and OVERDRIVE acceleration without "
                                + "changing top speeds. 1.0 is the default curve.")
                .defineInRange("accelMultiplier", 1.0, 0.1, 10.0);
        HOVER_SPRINT_MULT = b.comment("Sprint speed multiplier while hovering. 1.6 turns 75 km/h hover into 120 km/h.")
                .defineInRange("hoverSprintMultiplier", 1.6, 1.0, 5.0);
        DOWNSHIFT_DECEL_KMH_PER_SEC = b.comment(
                        "Smooth deceleration rate in km/h per second when downshifting from a higher stage to a lower one.")
                .defineInRange("downshiftDecelKmhPerSec", 900.0, 50.0, 8000.0);
        ENABLE_SAFE_LANDING = b.comment(
                        "Safe landing (single player): force generate the chunk under the player when it is missing and "
                                + "lift them back above the surface. Off by default.")
                .define("enableSafeLanding", false);
        SAFE_LANDING_MARGIN = b.comment("How far above the surface safe landing places the player, in blocks.")
                .defineInRange("safeLandingMargin", 1.0, 0.0, 8.0);
        BLOCK_ELYTRA_ACCESSORIES = b.comment(
                        "Block the propulsion unit while an elytra type accessory (wings, glider, anything answering the elytra hooks) is "
                                + "worn in an accessory slot. The two are two complete flight systems and there is no reason to use them together: "
                                + "they fight over the player velocity every tick, which was the reported MAX stage capped around Mach 1.5 with W "
                                + "held. On by default; the switch only exists for packs that know better.")
                .define("blockElytraAccessories", true);
        STALL_SPEED = b.comment(
                        "Glide speed in blocks per tick. Above it the wings carry the aircraft and level flight holds altitude; "
                                + "below it the aircraft sinks, gently, the way vanilla elytra does. 0.5 is 36 km/h.")
                .defineInRange("stallSpeedBlocksPerTick", 0.5, 0.1, 10.0);
        STALL_SINK = b.comment(
                        "Sink rate at a standstill, blocks per tick. 0.2 is 4 blocks per second (about 14 km/h), close to a slow "
                                + "vanilla elytra descent. It ramps in as the speed falls.")
                .defineInRange("stallSinkBlocksPerTick", 0.2, 0.0, 1.0);
        HOVER_SPEED = b.comment(
                        "Hover flight speed in blocks per tick: plain creative flight behaviour with the yaw-only stick. 1.04 is "
                                + "75 km/h; holding sprint goes to 120 km/h.")
                .defineInRange("hoverSpeedBlocksPerTick", 1.04, 0.05, 15.0);
        CRUISE_LAUNCH_SPEED = b.comment(
                        "Forward speed the aircraft launches with when the hover state turns into cruise, blocks per tick. 1.04 is 75 km/h, "
                                + "exactly the hover speed: cruise starts where hover left off and lets its own engine accelerate from there, "
                                + "instead of snapping straight to 216 km/h the way the old 3.0 launch did.")
                .defineInRange("cruiseLaunchSpeedBlocksPerTick", 1.04, 0.1, 30.0);
        b.pop();
        b.comment(
                        "Chunk streaming cannot follow the aircraft at MAX and above: several chunks are crossed per tick, and a chunk that has "
                                + "not arrived yet has no collision, so the flight drops through the terrain. The terrain that does arrive late can also "
                                + "arrive around the aircraft and trap it.")
                .push("chunkSkip");
        ENABLE_CHUNK_SKIP = b.comment(
                        "High speed chunk skip. Above the threshold speed the aircraft ignores terrain collision entirely, so a missing chunk and "
                                + "late terrain can neither drop it through the world nor stop it dead. Below the threshold the chunk under the player is "
                                + "generated and the aircraft is lifted onto the surface if it ended up inside terrain. Generation uses the integrated "
                                + "server, so it is single player only; in multiplayer only the collision part applies.")
                .define("enableChunkSkip", true);
        CHUNK_SKIP_SPEED = b.comment(
                        "Ceiling of the adaptive chunk skip threshold, in blocks per tick of HORIZONTAL speed: vertical motion does not "
                                + "cross chunks, so a vertical dive keeps normal collision and is caught by the ground. The real threshold starts at "
                                + "12 and learns: it drops just under the horizontal speed where the server started to struggle and climbs back "
                                + "while the server comfortably keeps up. This value only caps that learning. The threshold never limits the "
                                + "aircraft speed; it only decides when terrain collision is dropped.")
                .defineInRange("chunkSkipSpeedBlocksPerTick", 40.0, 7.0, 100.0);
        ENABLE_CHUNK_SKIP_OVERWORLD = b.comment(
                        "Chunk skip in the overworld. Auto selected by dimension: the overworld, nether and end "
                                + "each read their own switch and speed ceiling.")
                .define("enableChunkSkipOverworld", true);
        ENABLE_CHUNK_SKIP_NETHER =
                b.comment("Chunk skip in the nether (the roof travel route).").define("enableChunkSkipNether", true);
        ENABLE_CHUNK_SKIP_END = b.comment("Chunk skip in the end.").define("enableChunkSkipEnd", true);
        CHUNK_SKIP_SPEED_OVERWORLD = b.comment(
                        "Overworld chunk skip threshold ceiling, blocks per tick of horizontal speed (7 to 100). Lower = drop collision earlier.")
                .defineInRange("chunkSkipSpeedOverworld", 40.0, 7.0, 100.0);
        CHUNK_SKIP_SPEED_NETHER = b.comment(
                        "Nether chunk skip threshold ceiling, blocks per tick of horizontal speed (7 to 100).")
                .defineInRange("chunkSkipSpeedNether", 40.0, 7.0, 100.0);
        CHUNK_SKIP_SPEED_END = b.comment(
                        "End chunk skip threshold ceiling, blocks per tick of horizontal speed (7 to 100).")
                .defineInRange("chunkSkipSpeedEnd", 40.0, 7.0, 100.0);
        CHUNK_SKIP_EXIT_SPEED = b.comment(
                        "Speed in blocks per tick at or below which chunk skip automatically disengages mid-flight so normal chunks reload around you (0 disables auto-exit and keeps skip on until flight ends). Kept below the 7.0 b/t packet-margin engage line for clean hysteresis. Default 5.0 (~360 km/h).")
                .defineInRange("chunkSkipExitSpeedBlocksPerTick", 5.0, 0.0, 6.5);
        CHUNK_SKIP_EXIT_HOLD_TICKS = b.comment(
                        "Ticks speed must remain at or below chunkSkipExitSpeedBlocksPerTick before chunk skip automatically turns off mid-flight. 20 ticks = 1 s.")
                .defineInRange("chunkSkipExitHoldTicks", 20, 0, 200);
        VOID_FLOOR_OFFSET = b.comment(
                        "Void fallback catch height, in blocks ABOVE the bedrock layer (minBuildHeight). 1 = one block above "
                                + "the bedrock, the default and the same rule in normal and superflat worlds. 0 catches exactly at "
                                + "the bottom block. No terrain height is sampled.")
                .defineInRange("voidFloorOffsetBlocks", 1.0, 0.0, 16.0);
        SERVER_VIEW_DISTANCE = b.comment(
                        "Fixed server chunk tracking radius for the whole session, 2 to 32. The mod used to resize the server view distance "
                                + "around every landing to keep the re-anchor cheap, but every runtime resize re-checks all loaded chunks and "
                                + "unloads thousands of them - that was the landing hitch. A fixed radius avoids that. Default: 12, the vanilla "
                                + "render distance, so the ground chunk coverage always matches what the client renders and wearing the unit cannot "
                                + "change the player's visible render distance. Lowering it cuts the chunks the server has to track (6 is 169 "
                                + "chunks, 12 is 625), but the mod then also lowers the client render distance to the same value - otherwise the "
                                + "shaders leave a see-through band between the last vanilla chunk and the first LOD. The stored value is only used "
                                + "when Distant Horizons is present: without DH the mod always uses the vanilla 12. Applied on the next world join.")
                .defineInRange("serverViewDistance", 12, 2, 32);
        ENABLE_LANDING_RITUAL = b.comment(
                        "Landing load ritual. During a descent the mod computes the predicted landing point and pre-generates exactly one "
                                + "chunk there, just enough to catch the aircraft before it reaches missing terrain. The rest of the terrain is not "
                                + "touched until the aircraft is down; after touchdown a countdown is shown and only then the load starts, so the "
                                + "hitch is expected instead of surprising. Off: the old behaviour that starts prefetching during the descent and "
                                + "loads right after landing without a countdown.")
                .define("enableLandingRitual", true);
        LANDING_RITUAL_SECONDS = b.comment(
                        "Seconds the landing load waits after being caught. 0 (default) loads immediately, which makes an already generated "
                                + "area appear almost instantly; 1 to 10 shows a countdown in the HUD first so the hitch is expected.")
                .defineInRange("landingRitualDelaySeconds", 0, 0, 10);
        PRELOAD_BEFORE_LANDING = b.comment(
                        "Option B, off by default. On: pull the landing terrain in during the descent so the real ground is visible before "
                                + "the touchdown, at the cost of a 0.5 to 1.2 second client stall per chunk delivery in this mod pack (Distant "
                                + "Horizons + shaders). Off: the flight is completely smooth, the aircraft is caught by a temporary floor and the "
                                + "terrain loads right after the catch.")
                .define("preloadTerrainBeforeLanding", false);
        CATCH_CUE_SOUND = b.comment(
                        "Play a soft chime when the temporary landing floor catches the aircraft, so the short terrain load "
                                + "reads as intended instead of as falling into nothing.")
                .define("catchCueSound", true);
        CATCH_UP_WHEN_SLOW = b.comment(
                        "Once the horizontal speed stays below the skip threshold for about two seconds, re-anchor the server player and "
                                + "restore the configured view distance so chunk loading catches up while still in the air. That one re-anchor is a "
                                + "chunk tracking update (a short hitch). Off keeps the gate closed until landing.")
                .define("catchUpWhenSlow", true);
        EARLY_SKIP_ON_LAG = b.comment(
                        "Enter the chunk skip as soon as the integrated server is measurably behind (the last server tick took over ~70 ms) "
                                + "or the terrain under/ahead of the aircraft is missing, instead of waiting for the 8 blocks/tick speed gate. This "
                                + "is what stops the server from chasing the aircraft and generating chunks along the whole path on heavy terrain "
                                + "(JJT). The early entry needs the aircraft at least 20 blocks above the client heightmap (unknown height counts as "
                                + "safe) and is suppressed during a descending landing approach. Trade-off: collision is dropped from roughly 2 "
                                + "blocks/tick upward while the server cannot keep up.")
                .define("earlySkipWhenServerBehind", true);
        SKIP_SMART_LOD_PROBE = b.comment(
                        "Chunk-skip LOD collision master switch (default ON; greyed out when neither Distant Horizons "
                                + "nor Voxy is installed). ON: distant terrain stops the aircraft while chunks are skipped. "
                                + "OFF: no LOD collision at all; chunk skip still uses the real-terrain guard and void fallback. "
                                + "Existing configs are migrated to ON once in 1.1.12; a later manual OFF is kept.")
                .define("skipSmartLodProbe", true);
        PRELOAD_PATCH_RADIUS = b.comment(
                        "Radius of the landing patch the manual preload key prepares, in chunks: 1 is 3x3, 2 is 5x5, 3 is "
                                + "7x7. A bigger patch catches more reliably but takes longer to prepare.")
                .defineInRange("preloadPatchRadius", 2, 1, 4);
        BORDER_DASH = b.comment(
                        "Border dash (experiment): an overdrive locks the current heading and altitude and solves its own "
                                + "acceleration so the burn ends at the world border. Real flight, no teleport - the coordinates fly past. "
                                + "Off by default: the normal overdrive envelope is used instead.")
                .define("borderDash", false);
        WARP_CREATIVE_DEFAULTED = b.comment(
                        "Internal: the first creative session has already applied the WARP default (off), so a later explicit switch-on is kept.")
                .define("warpCreativeDefaulted", false);
        DRAG_DELAY_TICKS = b.comment(
                        "How many ticks the natural drag stays off after the forward key is released. 40 = 2 s: letting go of "
                                + "W keeps the current speed for two seconds before drag eats it again. 20 ticks = 1 s.")
                .defineInRange("dragDelayTicks", 40, 0, 400);
        FLIGHT_RENDER_DISTANCE = b.comment(
                        "Client render distance used while flying in chunk skip mode. Shader packs compose Distant Horizons only beyond the "
                                + "vanilla render distance, so this also sets how close the DH terrain starts. 2 removes the player centred "
                                + "see-through bubble completely; raise it if the view looks too foggy, but the bubble can come back.")
                .defineInRange("flightRenderDistance", 2, 1, 8);
        TEST_SHRINK_CLIENT_RENDER_DISTANCE = b.comment(
                        "TEMPORARY bisect switch for the chunk skip entry hitch. False: the client render distance is not shrunk to "
                                + "flightRenderDistance while the flight chunk gate is closed, which also skips the LevelRenderer.allChanged() "
                                + "rebuild. Default true is the current behaviour; turn it off, fly once and compare the hitch, then turn it back "
                                + "on. The camera near field may show the DH see-through bubble while it is off.")
                .define("testShrinkClientRenderDistance", true);
        TEST_SHRINK_SERVER_VIEW_DISTANCE = b.comment(
                        "TEMPORARY bisect switch for the chunk skip entry hitch. False: starting a chunk skip does not shrink the server "
                                + "chunk tracking radius to 2; it stays at serverViewDistance, so the landing re-anchor has to stream that radius. "
                                + "Default true is the current behaviour.")
                .define("testShrinkServerViewDistance", true);
        TEST_WRITE_DH_OVERDRAW = b.comment(
                        "TEMPORARY bisect switch for the chunk skip entry hitch. False: the mod stops rewriting Distant "
                                + "Horizons' overdrawPrevention and restores the player's own DH value. Default true is the "
                                + "current behaviour (DH LODs are pulled right up to the camera while the gate is closed).")
                .define("testWriteDhOverdraw", true);
        TEST_BYPASS_RENDER_DISTANCE_REBUILD = b.comment(
                        "TEMPORARY test switch for the chunk skip entry hitch. True: the client render distance is changed by writing the "
                                + "option value and LevelRenderer.lastViewDistance directly, which skips LevelRenderer.allChanged() and its full "
                                + "chunk renderer rebuild. Off is vanilla behaviour. Side effect: far chunks are not unloaded or recycled "
                                + "immediately and the picture can flicker; test only.")
                .define("testBypassRenderDistanceRebuild", true);
        b.comment("Camera feature: the cycle key (default C) switches between off, shoulder, chase, flyby and orbit.")
                .push("camera");
        CAMERA_SHOULDER_DISTANCE = b.defineInRange("camShoulderDistance", 4.0, 1.0, 12.0);
        CAMERA_SHOULDER_SIDE = b.defineInRange("camShoulderSide", 1.1, -4.0, 4.0);
        CAMERA_SHOULDER_HEIGHT = b.defineInRange("camShoulderHeight", 0.7, -3.0, 3.0);
        CAMERA_CHASE_DISTANCE = b.defineInRange("camChaseDistance", 7.0, 2.0, 20.0);
        CAMERA_CHASE_HEIGHT = b.defineInRange("camChaseHeight", 2.0, 0.0, 10.0);
        CAMERA_CHASE_SMOOTH = b.defineInRange("camChaseSmooth", 0.35, 0.0, 1.0);
        CAMERA_FLYBY_DISTANCE = b.defineInRange("camFlybyDistance", 40.0, 10.0, 160.0);
        CAMERA_FLYBY_SECONDS = b.defineInRange("camFlybySecondsV2", 5.0, 0.5, 12.0);
        CAMERA_FLYBY_SIDE = b.defineInRange("camFlybySide", 24.0, -80.0, 80.0);
        CAMERA_FLYBY_HEIGHT = b.defineInRange("camFlybyHeight", 6.0, 0.0, 40.0);
        CAMERA_FLYBY_SLOW = b.defineInRange("camFlybySlow", 0.97, 0.5, 0.999);
        CAMERA_ORBIT_DISTANCE = b.defineInRange("camOrbitDistance", 6.0, 2.0, 24.0);
        CAMERA_ZOOM_STEP = b.comment(
                        "Zoom step per press of the zoom keys, in zoom multiplier units: 0.5 walks 1.00 -> 1.50 -> 2.00 ... "
                                + "up to camZoomMax. The old multiplicative step was replaced by this.")
                .defineInRange("camZoomStep", 0.5, 0.1, 2.0);
        CAMERA_ZOOM_SMOOTH_SECONDS = b.comment(
                        "Seconds the camera distance takes to glide to a new zoom value, so a press reads as a "
                                + "smooth pull instead of a jump. 0 snaps instantly (old behaviour).")
                .defineInRange("camZoomSmoothSeconds", 0.22, 0.0, 2.0);
        CAMERA_ZOOM_MAX = b.comment(
                        "Highest zoom multiplier the shoulder and chase views can reach. 12 pulled the camera too far (the "
                                + "model left the frame); 6 keeps the whole aircraft and its effects in shot.")
                .defineInRange("camZoomMax", 6.0, 1.0, 12.0);
        CAMERA_ZOOM_LEVEL = b.comment(
                        "Saved zoom multiplier, 1.0 = default. Written by the zoom keys and kept across restarts and config "
                                + "resets, exactly like the key bindings.")
                .defineInRange("camZoomLevel", 1.0, 1.0, 12.0);
        OD_METEOR_SHAKE = b.comment(
                        "OVERDRIVE meteor shake: how many blocks the meteor head and its cross star jitter at high frequency "
                                + "while the burn runs. 0 turns it off. This is the effect itself shaking, on top of the camera buzz.")
                .defineInRange("odMeteorShake", 0.6, 0.0, 5.0);
        OD_SHAKE = b.comment(
                        "OVERDRIVE shake master switch: camera buzz, ignition punch and the meteor's own shaking. Off since 1.0.0; "
                                + "the individual values are kept so it can be switched back on.")
                .define("odShake", false);
        BURNOUT_FOV_BONUS = b.comment("Extra FOV multiplier halfway through the five second view change "
                        + "after OVERDRIVE burns out. 0.06 is a slight widening; 0 keeps the old curve.")
                .defineInRange("burnoutFovBonus", 0.06, 0.0, 1.0);
        b.pop();
        b.pop();
        b.comment(
                        "Data probe: a JSONL flight recorder under logs/mach-probe, one file per launch. It is diagnostics only and never "
                                + "changes a value the game reads back. Samples carry the flight state, the client and server chunk state, the collision "
                                + "chain and the integrated server timings; events cover stage changes, chunk skip transitions and the sonic boom; marks "
                                + "(automatic rules plus the probe key, default F8) add a full snapshot with the recent samples.")
                .push("probe");
        ENABLE_PROBE = b.comment(
                        "Write the probe file. On by default while the mod is under development; turn it off for normal play once "
                                + "the diagnostics are not needed.")
                .define("enableProbe", true);
        PROBE_INTERVAL_TICKS = b.comment(
                        "Ticks between two sample rows. 4 is 0.2 s, fine grained enough to see a single collision or "
                                + "chunk gap, and a few MB per hour.")
                .defineInRange("probeIntervalTicks", 4, 1, 40);
        PROBE_CONTEXT_TICKS = b.comment(
                        "How many ticks of samples a mark carries as context. 100 is 5 s. Marks are written by the "
                                + "automatic rules and by the probe key.")
                .defineInRange("probeContextTicks", 100, 20, 600);
        b.pop();
        b.comment("Cruise engine: the weak extra push available before PUSH is lit.")
                .push("cruise");
        CRUISE_ACCEL = b.comment(
                        "Cruise thrust in blocks per tick squared. The weak push available before PUSH is lit: linear "
                                + "acceleration up to cruiseMax. 0.0175 is the only place cruise thrust is applied now, so it walks from "
                                + "a hover launch to the 320 km/h ceiling in about ten seconds.")
                .defineInRange("cruiseAccelBlocksPerTickSq", 0.0175, 0.0, 2.0);
        CRUISE_MAX = b.comment(
                        "Cruise speed cap in blocks per tick. 4.4444 is 320 km/h, a relaxed but usable cruise. The cruise engine "
                                + "never pushes past it, and cruise never lights PUSH on its own.")
                .defineInRange("cruiseMaxBlocksPerTick", 4.4444, 0.5, 100.0);
        b.pop();
        b.comment(
                        "Maneuver flight: the aircraft style control feel of the REALISTIC control mode. Every value is read on the tick it is "
                                + "used, so moving a slider changes the feel immediately; the config screen shows pilot units (deg/s, deg, %, 1/s) while "
                                + "this file stores tick units.")
                .push("maneuver");
        MANEUVER_PITCH_RATE = b.comment("Max body pitch rate in radians per tick. 0.09 is about 103 deg/s.")
                .defineInRange("maxPitchRate", 0.09, 0.01, 0.3);
        MANEUVER_YAW_RATE = b.comment("Max body yaw rate in radians per tick. 0.032 is about 37 deg/s.")
                .defineInRange("maxYawRate", 0.032, 0.003, 0.15);
        MANEUVER_ROLL_RATE = b.comment("Max body roll rate in radians per tick. 0.15 is about 172 deg/s.")
                .defineInRange("maxRollRate", 0.15, 0.02, 0.4);
        MANEUVER_STICK_SENSITIVITY = b.comment(
                        "Mouse travel (degrees per tick) that counts as one unit of stick deflection. 0.22 means "
                                + "about 4.5 degrees of travel reaches full stick.")
                .defineInRange("stickSensitivity", 0.22, 0.03, 1.0);
        MANEUVER_ROLL_SENSITIVITY = b.comment(
                        "Extra multiplier on the roll stick only, so roll can be made heavier or lighter than pitch "
                                + "without touching the rate limits.")
                .defineInRange("rollSensitivity", 1.0, 0.1, 3.0);
        MANEUVER_ROLL_DEADZONE = b.comment("Roll input deadzone in degrees of mouse travel per tick.")
                .defineInRange("rollDeadzoneDegrees", 0.45, 0.0, 3.0);
        MANEUVER_PITCH_DEADZONE = b.comment("Pitch input deadzone in degrees of mouse travel per tick.")
                .defineInRange("pitchDeadzoneDegrees", 0.4, 0.0, 3.0);
        MANEUVER_STICK_CURVE = b.comment(
                        "Stick response exponent. 1.0 is linear; higher values make small movements gentler and the middle of the range finer.")
                .defineInRange("stickCurve", 1.35, 1.0, 3.0);
        MANEUVER_STICK_ATTACK = b.comment(
                        "Fraction of the target stick position reached per tick while pushing away from centre. 1.0 is instant.")
                .defineInRange("stickAttack", 0.5, 0.05, 1.0);
        MANEUVER_STICK_RELEASE = b.comment(
                        "Fraction of the target stick position reached per tick while returning to centre.")
                .defineInRange("stickRelease", 0.22, 0.05, 1.0);
        MANEUVER_RATE_RESPONSE = b.comment(
                        "How quickly the body rate chases the commanded rate, per tick. Higher is snappier, lower is heavier.")
                .defineInRange("rateResponse", 0.32, 0.05, 1.0);
        MANEUVER_RATE_DAMPING = b.comment(
                        "Body rate damping multiplier applied per tick on an axis with no input. 1.0 keeps the rate, lower values settle faster.")
                .defineInRange("rateDamping", 0.96, 0.8, 1.0);
        MANEUVER_CROSS_BAND = b.comment(
                        "Half width of the cross axis gating band. Inside the band both axes pass through; towards the "
                                + "edges the smaller axis is muted.")
                .defineInRange("crossDeadzoneBand", 0.1, 0.0, 0.5);
        MANEUVER_CROSS_MUTE = b.comment("How strongly the smaller axis is muted at the edge of the gating band.")
                .defineInRange("crossDeadzoneMute", 0.96, 0.0, 1.0);
        MANEUVER_AXIS_EXCLUSIVE = b.comment(
                        "Axis mutual exclusion: with this on only the stronger of pitch and roll is passed through, so "
                                + "the two axes can never fight each other. Off keeps the softer gating band above (both axes "
                                + "pass near the cross, the weaker one is muted towards the edges).")
                .define("axisExclusive", false);
        MANEUVER_HEAD_FREEZE_YAW = b.comment(
                        "With this on the rendered head keeps looking along the body in the realistic takeover: the "
                                + "yaw/pitch steering no longer turns the head left and right.")
                .define("maneuverHeadFreezeYaw", true);
        MANEUVER_HEAD_PITCH_LIMIT = b.comment(
                        "Maximum head pitch in degrees while flying realistically. The head animation used to slam "
                                + "into the up/down stops; 90 disables the limit.")
                .defineInRange("maneuverHeadPitchLimit", 25.0, 0.0, 90.0);
        MANEUVER_YSM_MODEL_FLIP = b.comment(
                        "Flip the third person model orientation by 180 degrees when Yes Steve Model is installed. YSM "
                                + "custom models are modelled facing the opposite way from the vanilla player model, so "
                                + "without this the pilot's face points at the camera in the back view.")
                .define("ysmModelFlip", true);
        MANEUVER_YSM_PRONE = b.comment(
                        "With the YSM glide animations muted the model keeps its idle standing pose. This tips it 90 degrees forward so the "
                                + "pilot lies prone along the flight direction instead of standing in mid air.")
                .define("ysmPronePose", true);
        MANEUVER_YSM_MUTE_ANIM = b.comment(
                        "Mute Yes Steve Model's glide / jump animation conditions while the unit is flying. Off keeps "
                                + "the model's own elytra flight pose (the reactive lean/turn animations are part of that "
                                + "pose); on replaces it with the idle pose plus the prone tip above.")
                .define("ysmMuteGlideAnim", false);
        MANEUVER_YSM_NEUTRAL_GLIDE = b.comment(
                        "Pin YSM's glide pose variables (head yaw, head pitch, elytra_rot_z) to neutral while the unit is flying. Keeps the "
                                + "elytra flight pose but removes the extra side lean and the climb/dive pitch built out of those variables.")
                .define("ysmNeutralGlideVars", true);
        MANEUVER_VELOCITY_ALIGN = b.comment(
                        "Fraction per tick the velocity vector is pulled towards the nose. 0 keeps the momentum, 1 "
                                + "makes the aircraft fly exactly where it points.")
                .defineInRange("velocityAlign", 0.2, 0.0, 1.0);
        MANEUVER_BRAKE_DECAY =
                b.comment("Air brake (S) exponential decay per tick.").defineInRange("brakeDecay", 0.985, 0.5, 1.0);
        MANEUVER_BRAKE_LINEAR = b.comment("Air brake (S) constant speed loss per tick, on top of the decay.")
                .defineInRange("brakeLinear", 0.01, 0.0, 0.5);
        MANEUVER_CAMERA_SMOOTHING = b.comment(
                        "Camera attitude smoothing in 1/s. 16 is the tuned baseline; lower is floatier, higher locks "
                                + "the camera to the attitude more directly.")
                .defineInRange("cameraSmoothing", 16.0, 2.0, 60.0);
        MANEUVER_CAMERA_ROLL_GAIN = b.comment(
                        "How much of the aircraft roll the camera takes. 1.0 is the full roll, 0 keeps the horizon flat.")
                .defineInRange("cameraRollGain", 1.0, 0.0, 1.5);
        MANEUVER_HOVER_DOUBLE_TAP_TICKS = b.comment(
                        "Max ticks between the two jump presses that make the hover gesture. 6 ticks is 0.3 s.")
                .defineInRange("hoverDoubleTapTicks", 6, 2, 20);
        b.pop();
        b.comment(
                        "Per stage visual response. Each phase owns its FOV stretch and camera buzz, and both ramp across that phase's own speed "
                                + "envelope, so custom speed ceilings keep working without the old Mach-anchored keyframes.")
                .push("stagefx");
        PUSH_FOV = b.comment("PUSH FOV multiplier at the top of its envelope. 1.0 leaves the view alone.")
                .defineInRange("pushFov", 1.45, 1.0, 4.0);
        PUSH_BUZZ_DEG = b.comment("PUSH camera buzz amplitude in degrees at the top of its envelope.")
                .defineInRange("pushBuzzDegrees", 0.5, 0.0, 20.0);
        PUSH_BUZZ_FREQ = b.comment(
                        "PUSH buzz frequency multiplier. Do not take this far below 1.5: a slow buzz reads as a stutter or "
                                + "dropped frames rather than as a shake.")
                .defineInRange("pushBuzzFrequency", 1.7, 0.1, 10.0);
        MAX_FOV = b.comment("MAX FOV multiplier at the top of its envelope.").defineInRange("maxFov", 1.75, 1.0, 4.0);
        MAX_BUZZ_DEG = b.comment("MAX camera buzz amplitude in degrees at the top of its envelope.")
                .defineInRange("maxBuzzDegrees", 0.83, 0.0, 20.0);
        MAX_BUZZ_FREQ = b.comment("MAX buzz frequency multiplier.").defineInRange("maxBuzzFrequency", 1.7, 0.1, 10.0);
        OVERDRIVE_FOV = b.comment(
                        "OVERDRIVE FOV multiplier at the top of its envelope. Past roughly 2.4 the projected view approaches 180 "
                                + "degrees and starts to fold, so the handler clips it just below.")
                .defineInRange("overdriveFov", 2.1, 1.0, 4.0);
        OVERDRIVE_BUZZ_DEG = b.comment("OVERDRIVE camera buzz amplitude in degrees at the top of its envelope.")
                .defineInRange("overdriveBuzzDegrees", 1.6, 0.0, 20.0);
        OVERDRIVE_BUZZ_FREQ = b.comment("OVERDRIVE buzz frequency multiplier.")
                .defineInRange("overdriveBuzzFrequency", 2.22, 0.1, 10.0);
        FOV_RELEASE_TICKS = b.comment(
                        "How long the FOV takes to ease back after OVERDRIVE ends, in ticks. The move starts on the first "
                                + "tick and is front loaded, so 24 means about a second and a bit end to end. 0 snaps instantly.")
                .defineInRange("fovReleaseTicks", 24, 0, 400);
        b.pop();
        b.comment(
                        "Cockpit window. In first person the fire and the condensation wrap around the camera, and the middle of the screen is "
                                + "exactly where they are densest. These carve one feathered hole out of the centre instead of thinning the whole "
                                + "effect, so the plume still frames the view but stops covering it. The hole is only applied in first person.")
                .push("cockpit");
        HOLE_RADIUS = b.comment(
                        "Radius of the clear window, in half screen heights. 0.34 is roughly the middle third of the screen. 0 "
                                + "turns the window off.")
                .defineInRange("holeRadius", 0.34, 0.0, 3.0);
        HOLE_FEATHER = b.comment("Width of the soft edge around the window. Bigger is a gentler transition.")
                .defineInRange("holeFeather", 0.36, 0.01, 3.0);
        HOLE_MIN = b.comment(
                        "How much of the effect survives in the very centre. 0.15 keeps a faint haze so the middle is clear but not "
                                + "empty; 0 is a fully clean window; 1 disables the cut.")
                .defineInRange("holeMinDensity", 0.15, 0.0, 1.0);
        HOLE_SPHERE_ENABLED = b.comment(
                        "Carve a spherical window through the OVERDRIVE fireball around the pilot, so the model shows through the flame in "
                                + "third person. The flame still wraps the body, it is just thinner inside that ball. Only the OVERDRIVE fireball "
                                + "gets it: the transonic clouds and the MAX aura are left alone.")
                .define("sphereWindow", true);
        HOLE_SPHERE_RADIUS = b.comment(
                        "Radius of that ball, in blocks. A Steve is 1.8 tall and 0.6 wide, so 0.90 only just covers the "
                                + "body; 1.45 opens a visible window around it with room to spare.")
                .defineInRange("sphereRadius", 1.45, 0.1, 6.0);
        HOLE_SPHERE_FEATHER = b.comment(
                        "Thickness of the soft rim around the ball. Bigger blends the window into the fire more gently.")
                .defineInRange("sphereFeather", 0.25, 0.01, 4.0);
        HOLE_SPHERE_MIN = b.comment(
                        "How much fire survives inside the ball. 0.30 is a see through haze, 0.45 keeps more heat, 1.0 disables the cut.")
                .defineInRange("sphereMinDensity", 0.3, 0.0, 1.0);
        b.pop();
        b.comment("OVERDRIVE meteor look: how the trail tapers.").push("trail");
        TAIL_SHARPNESS = b.comment(
                        "Exponent of the tail taper. The old 2.35 left a blunt stub behind the aircraft; 4.2 keeps the body fat "
                                + "and then collapses into a needle point. Higher is sharper and effectively shorter.")
                .defineInRange("tailSharpness", 4.2, 0.5, 24.0);
        BLUE_FLAME = b.comment(
                        "Blue variant of the OVERDRIVE flame. The heat ramp is the same, only the colours shade towards a cold "
                                + "plasma, and the head glow turns cold with it.")
                .define("blueFlame", false);
        TELEMETRY_LOG = b.comment(
                        "Write one line per tick to logs/elytra-telemetry.csv: speed, throttle key, stage, ceiling and the "
                                + "velocity vector. Used to measure the boost response; off in normal play.")
                .define("telemetryLog", false);
        THEME_COLOR = b.comment(
                        "Theme colour as a packed 0xRRGGBB integer. This is the main colour: the flame, the lightning, the glare, "
                                + "the darkening overlay and the blue family of the HUD are all derived from it. Default 0x5AA0FF is the "
                                + "blue the effects were tuned against; 0xFF8A2A is the orange set.")
                .defineInRange("themeColor", 5939455, 0, 16777215);
        THEME_TEXT_COLOR = b.comment(
                        "Text colour as a packed 0xRRGGBB integer. The HUD palette has two base colours: the main theme colour above drives the "
                                + "blue accents and every effect, while this one drives the white / near neutral readouts (speed, altitude and friends). "
                                + "It does not touch the flame or the other effects. Default 0xFFFFFF is the white the HUD was authored with.")
                .defineInRange("themeTextColor", 16777215, 0, 16777215);
        TAIL_LENGTH = b.comment("Length multiplier for the fire trail, so the sharper tail can still reach back.")
                .defineInRange("tailLength", 1.15, 0.1, 6.0);
        ABERRATION = b.comment("Radial chromatic aberration strength in OVERDRIVE. 0 disables it.")
                .defineInRange("aberrationStrength", 1.0, 0.0, 8.0);
        GRAIN = b.comment(
                        "Film grain over the OVERDRIVE picture, applied in the same pass as the aberration. 0 disables it, 0.05 is a "
                                + "light print texture, higher gets noisy.")
                .defineInRange("grainStrength", 0.05, 0.0, 1.0);
        AURA_SIZE = b.comment(
                        "Size multiplier for the subsonic and PUSH/MAX airflow flame around the aircraft. 1.0 is the tuned default.")
                .defineInRange("auraSize", 1.0, 0.1, 6.0);
        EFFECT_OFFSET_X = b.comment(
                        "Horizontal offset of the supersonic airflow and the thermal barrier heat flow, in blocks. Shared by both effects.")
                .defineInRange("effectOffsetX", 0.0, -4.0, 4.0);
        EFFECT_OFFSET_Y = b.comment(
                        "Vertical offset of the supersonic airflow and the thermal barrier heat flow, in blocks. Shared by both effects.")
                .defineInRange("effectOffsetY", 0.0, -4.0, 4.0);
        EFFECT_OFFSET_Z = b.comment(
                        "Depth offset of the supersonic airflow and the thermal barrier heat flow, in blocks. Shared by both effects.")
                .defineInRange("effectOffsetZ", 0.0, -4.0, 4.0);
        AURA_DENSITY = b.comment("Opacity multiplier for that airflow flame. Higher is a thicker sheet of air.")
                .defineInRange("auraDensity", 1.0, 0.0, 8.0);
        DECEL_CLOUD_SIZE = b.comment(
                        "Size multiplier for the two condensation puffs thrown while OVERDRIVE decelerates. 1.0 is the tuned "
                                + "default (0.50 then 0.30 of a standard crossing cloud).")
                .defineInRange("decelCloudSize", 1.0, 0.05, 6.0);
        DECEL_CLOUD_VOLUME = b.comment(
                        "Volume multiplier for the two low pitched boom sounds that go with those puffs. 0 silences the deceleration puffs only.")
                .defineInRange("decelPuffVolume", 1.0, 0.0, 8.0);
        b.pop();
        b.comment("OVERDRIVE countdown: the three seconds of charge before the burst.")
                .push("countdown");
        ARC_INTENSITY = b.comment("Brightness of the blue electric arcs crawling around the pilot. 0 turns them off.")
                .defineInRange("arcIntensity", 1.0, 0.0, 6.0);
        CHARGE_FOV_PULL = b.comment(
                        "How much the FOV is pulled in by the end of the countdown. 0.45 is a strong inhale; 0 disables it.")
                .defineInRange("fovPullDuringCharge", 0.45, 0.0, 0.95);
        CHARGE_SHAKE = b.comment(
                        "How hard the screen buzzes during the countdown. The buzz climbs with the square of the charge progress, "
                                + "so the last second tears hardest. 1.0 is the tuned default; 0 keeps the countdown completely steady.")
                .defineInRange("chargeShakeStrength", 1.0, 0.0, 8.0);
        FOCUS_ZOOM = b.comment(
                        "Zoom of the countdown close up. 1.12 pulls the view in by 12 percent on top of the FOV pull, which is what "
                                + "makes it read as a shot of the pilot.")
                .defineInRange("focusZoom", 1.12, 1.0, 3.0);
        FOCUS_BLUR = b.comment("Edge defocus during the countdown. Sharp in the middle, soft at the edges.")
                .defineInRange("focusBlur", 1.0, 0.0, 8.0);
        FOCUS_VIGNETTE = b.comment(
                        "Vignette darkness during the countdown, centred on the pilot rather than the screen centre. 0 disables it.")
                .defineInRange("focusVignette", 0.62, 0.0, 1.0);
        FOCUS_HALO = b.comment(
                        "Soft glow hugging the pilot during the countdown, so the eye is pulled to the character instead of the "
                                + "middle of the frame.")
                .defineInRange("focusHalo", 0.55, 0.0, 6.0);
        FOCUS_STAR_SIZE = b.comment("Size of the charge star. Smaller values make it bigger.")
                .defineInRange("focusStarSize", 0.63, 0.05, 8.0);
        FOCUS_STAR_ENABLED =
                b.comment("Draw the star burst during the countdown.").define("focusStarEnabled", true);
        FOCUS_STAR_X = b.comment(
                        "Star burst sideways offset in blocks. Positive is the pilot's right. The offsets are body relative, so "
                                + "they follow the pilot as they turn; use them to line the star up with a custom skin.")
                .defineInRange("focusStarOffsetX", 0.0, -6.0, 6.0);
        FOCUS_STAR_Y = b.comment(
                        "Charge star height offset in blocks from the pilot's position. 0.90 is the centre of the body; lower "
                                + "values drop it towards the feet.")
                .defineInRange("focusStarOffsetY", 0.9, -6.0, 6.0);
        FOCUS_STAR_Z = b.comment(
                        "Star burst forward offset in blocks along the facing direction. Negative pushes it behind the pilot.")
                .defineInRange("focusStarOffsetZ", 0.0, -6.0, 6.0);
        CHARGE_ORB_RADIUS = b.comment(
                        "Starting radius of the charge orbs, in blocks. They have to start well outside the view, so 9 is "
                                + "the smallest that reads as the whole screen closing in.")
                .defineInRange("chargeOrbRadius", 9.0, 1.0, 64.0);
        CHARGE_ORB_VARIANCE = b.comment(
                        "How much the starting radius varies between orbs, in blocks. 0 makes every orb identical.")
                .defineInRange("chargeOrbVariance", 4.5, 0.0, 32.0);
        IMPACT_TICKS = b.comment("How long the black and white frame stays up, in ticks (20 = 1 second).")
                .defineInRange("impactTicks", 22, 1, 120);
        IMPACT_INVERT = b.comment(
                        "Alternate the polarity of the impact frame every other frame: black lines on white, then white lines on "
                                + "black. This is what the manga flash does, and it is what makes it read as a blinding flash. Turn it "
                                + "off if the strobe is uncomfortable.")
                .define("impactInvert", true);
        STAGE3_COOLDOWN = b.comment(
                        "Cooldown of the overload after it burns out, in ticks. 1200 is 60 s; 20 ticks = 1 s, 0 removes the wait entirely.")
                .defineInRange("stage3CooldownTicks", 1200, 0, 6000);
        STAGE3_CANCEL_COOLDOWN = b.comment(
                        "Shortened cooldown when OVERDRIVE is aborted by hand instead of running its timer out. 100 is 5 s.")
                .defineInRange("stage3CancelCooldownTicks", 100, 0, 6000);
        b.pop();
        b.comment("One shot camera punch on every ignition, in degrees of buzz amplitude.")
                .push("impact");
        PUNCH_STAGE1 = b.comment("Punch when PUSH ignites.").defineInRange("punchDegreesStage1", 2.5, 0.0, 40.0);
        PUNCH_STAGE2 = b.comment("Punch when MAX ignites (the manual boost).")
                .defineInRange("punchDegreesStage2", 5.0, 0.0, 40.0);
        PUNCH_STAGE3 = b.comment("Punch at the OVERDRIVE ignition, after the countdown ends.")
                .defineInRange("punchDegreesStage3", 12.0, 0.0, 60.0);
        PUNCH_CROSSING = b.comment("Punch when the aircraft breaks Mach 1 on its own, without a boost.")
                .defineInRange("punchDegreesMach1Crossing", 2.25, 0.0, 40.0);
        b.pop();
        b.comment("Sound volumes. Values above 1 are allowed and are the point.")
                .push("sound");
        WIND_MIN_VOLUME = b.comment("Wind volume at the stage floor (just after ignition).")
                .defineInRange("windMinVolume", 0.75, 0.0, 8.0);
        WIND_MAX_VOLUME = b.comment("Wind volume at the stage ceiling. Interpolated linearly between the two.")
                .defineInRange("windMaxVolume", 1.8, 0.0, 8.0);
        BOOM_VOLUME_STAGE1 =
                b.comment("Volume of the PUSH ignition boom.").defineInRange("boomVolumeStage1", 2.0, 0.0, 40.0);
        BOOM_VOLUME_STAGE2 =
                b.comment("Volume of the MAX ignition boom.").defineInRange("boomVolumeStage2", 6.0, 0.0, 40.0);
        BOOM_VOLUME_CROSSING = b.comment("Volume of the plain Mach 1 sonic boom.")
                .defineInRange("boomVolumeMach1Crossing", 2.2, 0.0, 40.0);
        REMOTE_BOOM_VOLUME = b.comment("Volume of another player's supersonic fly-by boom.")
                .defineInRange("remoteBoomVolume", 1.0, 0.0, 4.0);
        REMOTE_MASTER_VOLUME = b.comment(
                        "Master volume of all third person (observer side) sounds of other players: their flight loops and the boost / boom "
                                + "cues. The individual third person sliders and this master multiply each other.")
                .defineInRange("remoteMasterVolume", 1.0, 0.0, 4.0);
        REMOTE_OD_VOLUME = b.comment("Volume of another player's OVERDRIVE pass (audible to 50 km).")
                .defineInRange("remoteOdVolume", 1.0, 0.0, 4.0);
        REMOTE_FLIGHT_VOLUME = b.comment("Volume of the continuous flight loop of other players.")
                .defineInRange("remoteFlightVolume", 1.0, 0.0, 4.0);
        REMOTE_AIR_VOLUME = b.comment("Third person airflow (cruise) volume multiplier.")
                .defineInRange("remoteAirVolume", 1.0, 0.0, 4.0);
        REMOTE_SUB_VOLUME = b.comment("Third person subsonic flight volume multiplier.")
                .defineInRange("remoteSubVolume", 1.0, 0.0, 4.0);
        REMOTE_SUPER_VOLUME = b.comment("Third person supersonic flight volume multiplier.")
                .defineInRange("remoteSuperVolume", 1.0, 0.0, 4.0);
        SOUND_PROBE = b.comment("Log a sound probe line every second (sound diagnostics).")
                .define("soundProbe", true);
        VOLUME_COOLDOWN = b.comment("Volume of the chime played when the OVERDRIVE cooldown finishes.")
                .defineInRange("volumeCooldownReady", 0.95, 0.0, 8.0);
        MASTER_VOLUME = b.comment("Master volume for the mod's effects and cockpit sounds. 1.0 keeps the tuned levels.")
                .defineInRange("masterVolume", 1.0, 0.0, 4.0);
        WIND_PUSH_VOLUME =
                b.comment("Wind loop volume multiplier in PUSH.").defineInRange("windPushVolume", 1.0, 0.0, 4.0);
        WIND_MAX_VOLUME_MULT = b.comment("Wind loop volume multiplier in SUPERSONIC.")
                .defineInRange("windMaxVolumeMult", 1.0, 0.0, 4.0);
        WIND_OD_VOLUME_MULT = b.comment("Wind loop volume multiplier in OVERDRIVE.")
                .defineInRange("windOverdriveVolume", 1.0, 0.0, 4.0);
        BOOST_BOOM_VOLUME =
                b.comment("Volume of the PUSH to MAX boost boom.").defineInRange("boostBoomVolume", 1.0, 0.0, 4.0);
        CROSSING_BOOM_VOLUME =
                b.comment("Volume of the plain Mach 1 sonic boom.").defineInRange("crossingBoomVolume", 1.0, 0.0, 4.0);
        ALARM_VOLUME = b.comment("Volume of the warning beeps (overheat alarm and friends).")
                .defineInRange("alarmVolume", 1.0, 0.0, 4.0);
        CRUISE_EDGE_VOLUME = b.comment("Volume of the two-beep cue played entering / leaving the powered band.")
                .defineInRange("cruiseEdgeVolume", 1.0, 0.0, 4.0);
        OD_IGNITION_VOLUME = b.comment("Volume of the OVERDRIVE ignition boom.")
                .defineInRange("overdriveIgnitionVolume", 1.0, 0.0, 4.0);
        OD_EXIT_VOLUME = b.comment(
                        "Volume of the OVERDRIVE exit flash explosion (the bright flash that ends the burn).")
                .defineInRange("overdriveExitVolume", 1.0, 0.0, 4.0);
        COOLDOWN_VOLUME = b.comment("Volume of the overdrive cooldown-finished chime.")
                .defineInRange("cooldownReadyVolume", 1.0, 0.0, 4.0);
        PANEL_VOLUME =
                b.comment("Volume of the control panel UI sounds.").defineInRange("panelUiVolume", 1.0, 0.0, 4.0);
        ENGINE_VOLUME = b.comment(
                        "Volume of the thruster jet engine: the cruise bed, the spool up/down transition piece and the boost burst.")
                .defineInRange("engineVolume", 1.0, 0.0, 4.0);
        JETPACK_BUILD_VOLUME = b.comment(
                        "Volume of the thruster shell build / stow servo sounds: the noise the backpack makes when it "
                                + "materialises and when it folds away.")
                .defineInRange("jetpackBuildVolume", 1.0, 0.0, 4.0);
        VOICE_VOLUME = b.comment(
                        "Playback volume of the cockpit voice callouts. 1.0 is the baked asset level; values above 1 push the "
                                + "voices further forward.")
                .defineInRange("voiceVolume", 1.0, 0.0, 6.0);
        b.pop();
        b.comment(
                        "Custom hotkeys. Format: S:k21 single key, C:k224+k21 combination held together, M:k21x3@250 three presses inside 250 "
                                + "ms; empty means unbound. k<code> is an SDL scancode (k21 is R), m<button> a mouse button.")
                .push("hotkeys");
        BIND_PANEL = b.comment("Control panel key (default R).").define("bindPanel", "S:k21");
        BIND_BOOST = b.comment("Thruster BOOST key (default V).").define("bindBoost", "S:k25");
        BIND_AUTOPILOT = b.comment("Autopilot toggle. Unbound by default.").define("bindAutopilot", "");
        BIND_SPEED_LOCK = b.comment("Speed lock toggle. Unbound by default.").define("bindSpeedLock", "");
        BIND_CAM_DISTANCE = b.comment(
                        "Camera distance adjust: one key cycles the shoulder/chase zoom 1.00 -> 1.50 -> ... -> 6.00 -> 1.00 (default B).")
                .define("bindCameraDistance", "S:k5");
        BIND_DOWNSHIFT = b.comment(
                        "Thruster DOWNSHIFT key: steps down one stage smoothly without dropping into hover (default X).")
                .define("bindDownshift", "S:k27");
        BIND_PITCH_POS = b.comment("Flight pitch + (nose down). Empty: mouse axis only (default Y).")
                .define("bindPitchPos", "");
        BIND_PITCH_NEG = b.comment("Flight pitch - (nose up).").define("bindPitchNeg", "");
        BIND_ROLL_POS = b.comment("Flight roll + (roll right). Empty: mouse axis only (default X).")
                .define("bindRollPos", "");
        BIND_ROLL_NEG = b.comment("Flight roll - (roll left).").define("bindRollNeg", "");
        BIND_YAW_POS = b.comment("Flight yaw + (left). Default A.").define("bindYawPos", "S:k4");
        BIND_YAW_NEG = b.comment("Flight yaw - (right). Default D.").define("bindYawNeg", "S:k7");
        BIND_THROTTLE_POS = b.comment("Throttle up. Default W.").define("bindThrottlePos", "S:k26");
        BIND_THROTTLE_NEG = b.comment("Throttle down / air brake / OVERDRIVE cancel at idle. Default S.")
                .define("bindThrottleNeg", "S:k22");
        BIND_PITCH_MOUSE = b.comment("Mouse axis feeding pitch: empty, X, Y, -X or -Y. Default Y.")
                .define("mousePitch", "Y");
        BIND_ROLL_MOUSE = b.comment("Mouse axis feeding roll: empty, X, Y, -X or -Y. Default X.")
                .define("mouseRoll", "X");
        BIND_YAW_MOUSE = b.comment("Mouse axis feeding yaw: empty, X, Y, -X or -Y. Default none.")
                .define("mouseYaw", "");
        BIND_THROTTLE_MOUSE = b.comment("Mouse axis feeding the throttle lever: empty, X, Y, -X or -Y. Default none.")
                .define("mouseThrottle", "");
        b.pop();
        b.comment("Stage floors, wind and turn behaviour for the powered phases.")
                .push("overdrive");
        STAGE1_MIN = b.comment("Speed below which the PUSH label dims.").defineInRange("stage1Min", 5.0, 0.0, 60.0);
        STAGE2_MIN = b.comment("Speed below which MAX loses thrust and its label dims.")
                .defineInRange("stage2Min", 10.0, 0.0, 80.0);
        STAGE1_MAX = b.comment(
                        "Direct PUSH stage top speed in blocks per tick. Default 17.5 (~1260 km/h, just above Mach 1).")
                .defineInRange("stage1MaxBlocksPerTick", 17.5, 2.0, 120.0);
        STAGE2_MAX = b.comment(
                        "Direct MAX stage top speed in blocks per tick. 0 derives the ceiling from thrustMaxN and dragAreaM2 "
                                + "(~85.75 b/t = Mach 5 by default); any positive value overrides the ceiling directly.")
                .defineInRange("stage2MaxBlocksPerTick", 0.0, 0.0, 500.0);
        STAGE2_WIND_PITCH = b.comment("Extra wind pitch in MAX.").defineInRange("stage2WindPitchBonus", 0.35, 0.0, 4.0);
        STAGE2_WIND_VOLUME =
                b.comment("Wind volume multiplier in MAX.").defineInRange("stage2WindVolumeMultiplier", 0.75, 0.0, 8.0);
        STAGE2_WIND_CURVE = b.comment(
                        "Loudness curve of the supersonic airflow: the wind at Mach 1 stays exactly where it is now (that is "
                                + "the floor) and this adds up to the given factor at the top of the envelope, so the faster you fly "
                                + "the louder the air gets. 0 = flat, 1 = twice as loud at the ceiling, 2 = three times.")
                .defineInRange("stage2WindSpeedCurve", 1.0, 0.0, 4.0);
        STAGE2_WIND_DELAY = b.comment(
                        "Ticks to wait after the MAX boom before the wind fades in. 20 ticks = 1 s. Gives the boom an empty pocket to land in.")
                .defineInRange("stage2WindDelayTicks", 36, 0, 400);
        BOOM_SHAKE_BONUS = b.comment(
                        "Extra camera buzz in degrees right at the boom, decaying over about half a second. MAX uses the full "
                                + "value, PUSH half of it.")
                .defineInRange("boomShakeBonus", 5.0, 0.0, 40.0);
        ENABLE_BOOM_RING = b.comment("Draw the expanding shockwave ring on screen when a boom fires.")
                .define("enableBoomRing", true);
        ENABLE_TURN_ASSIST = b.comment("While a stage is burning, steer the velocity towards where you are looking.")
                .define("enableTurnAssist", true);
        TURN_RATE = b.comment(
                        "Steering speed in degrees per tick while a stage is burning. 180 would be instant; 12 is a hard jet turn.")
                .defineInRange("turnRatePerTick", 12.0, 1.0, 180.0);
        TURN_SPEED_COST = b.comment("Fraction of speed lost when turning a full 180 degrees. 0 disables the cost.")
                .defineInRange("turnSpeedCost", 0.18, 0.0, 1.0);
        GLIDE_DAMPING_PCT = b.comment(
                        "Global glide damping: percent of speed lost per second while a stage burns with the throttle "
                                + "released. Vanilla elytra physics already bleeds speed on its own. 0 adds nothing; negative values "
                                + "are glide assist and let the aircraft hang onto its speed.")
                .defineInRange("glideDampingPercentPerSecond", 0.0, -20.0, 40.0);
        b.push("stage3");
        STAGE3_MIN = b.comment("OVERDRIVE ignition kick / speed floor.").defineInRange("stage3Min", 30.0, 0.0, 160.0);
        STAGE3_MAX = b.comment(
                        "Optional OVERDRIVE speed cap in blocks per tick, however often OVERDRIVE is chained. 0 leaves it uncapped. "
                                + "A border dash ignores this cap, and drops to it when cut short. The default 857.5 is 50 Mach, which "
                                + "a single OVERDRIVE at default settings never reaches.")
                .defineInRange("stage3MaxBlocksPerTick", 857.5, 0.0, 20000.0);
        OVERDRIVE_ARM_RATIO = b.comment(
                        "Fraction of the MAX stage ceiling required to arm OVERDRIVE. 0.95 matches the default Mach 4.75 arm threshold.")
                .defineInRange("overdriveArmRatio", 0.95, 0.1, 1.0);
        STAGE3_UNWIND = b.comment(
                        "How much the envelope target falls per tick after OVERDRIVE burns out. 0.22 is about 6 s from Mach 3 "
                                + "down to the MAX cruise ceiling.")
                .defineInRange("stage3UnwindPerTick", 0.22, 0.01, 4.0);
        STAGE3_ACCEL_KMH_PER_SEC = b.comment(
                        "OVERDRIVE boost in km/h per second of boost. The burnout speed is the ignition speed (2.05 Mach) plus this value "
                                + "times the burn time (15 s with the default 360 tick duration minus the 3 s charge). Handy stops: 325 = 6 Mach, "
                                + "2301 = 30 Mach (default), 8063 = 100 Mach. Raise it and the burnout speed rises linearly.")
                .defineInRange("stage3AccelKmhPerSec", 2301.0, 50.0, 25000.0);
        STAGE3_BOOM_VOLUME = b.comment("Volume of the OVERDRIVE boom. Values above 1 are allowed and are the point.")
                .defineInRange("stage3BoomVolume", 12.0, 0.0, 40.0);
        STAGE3_DURATION = b.comment(
                        "How long OVERDRIVE lasts before it falls back to MAX, in ticks. Default 360 = 3 s countdown + 10 s of "
                                + "wind (until the alarm ends), then it drops to MAX. 20 ticks = 1 s.")
                .defineInRange("stage3DurationTicks", 360, 20, 4800);
        STAGE3_WIND_PITCH =
                b.comment("Extra wind pitch in OVERDRIVE.").defineInRange("stage3WindPitchBonus", 0.6, 0.0, 6.0);
        STAGE3_WIND_VOLUME = b.comment("Volume of the OVERDRIVE wind track (absolute, values above 1 are allowed).")
                .defineInRange("stage3WindVolume", 40.0, 0.0, 160.0);
        STAGE3_WIND_DELAY = b.comment("Ticks to wait after the OVERDRIVE boom before the wind fades in.")
                .defineInRange("stage3WindDelayTicks", 45, 0, 600);
        b.pop();
        b.pop();
        b.push("hud");
        ENABLE_HUD = b.comment("Show the speed / Mach / altitude readout.").define("enableHud", true);
        HORIZON_GUIDE = b.comment(
                        "Horizon line, compass marks and pitch lines shown while flying: OFF, FAINT, SUBTLE or STRONG. They "
                                + "get stronger in steep climbs, dives and banks.")
                .defineEnum("horizonGuide", FxConfig.HorizonGuide.SUBTLE);
        HORIZON_COMPASS =
                b.comment("Show compass marks and names on the horizon line.").define("horizonCompass", true);
        HORIZON_AXES = b.comment("Show the X/Z direction next to N, E, S and W on the horizon line.")
                .define("horizonAxes", true);
        HORIZON_PITCH_LINES = b.comment("Show pitch lines while climbing, diving or banking steeply.")
                .define("horizonPitchLines", true);
        HORIZON_ARROW = b.comment("Show an arrow towards the horizon while it is off screen.")
                .define("horizonArrow", true);
        HORIZON_LINE_WIDTH =
                b.comment("Thickness of the horizon guide lines.").defineInRange("horizonLineWidth", 1.0, 0.5, 3.0);
        HORIZON_LABEL_SIZE =
                b.comment("Size of the horizon guide labels.").defineInRange("horizonLabelSize", 1.0, 0.5, 2.0);
        HUD_OUTLINE = b.comment(
                        "Width of the dark edge around the Mach HUD text and gauges and the horizon lines. 0 turns it off.")
                .defineInRange("hudOutline", 1.0, 0.0, 2.0);
        ATTITUDE_FILL = b.comment("Fill the attitude ball with sky and ground.").define("attitudeFill", true);
        HUD_OFFSET_X = b.comment("Whole HUD horizontal offset in GUI pixels (positive moves it right).")
                .defineInRange("hudOffsetX", 0.0, -300.0, 300.0);
        HUD_OFFSET_Y = b.comment("Whole HUD vertical offset in GUI pixels (positive moves it down).")
                .defineInRange("hudOffsetY", 0.0, -300.0, 300.0);
        MILESTONE_SONIC_BARRIER = b.comment("Internal: the sound barrier milestone has already been granted.")
                .define("milestoneSonicBarrier", false);
        MILESTONE_OVERDRIVE = b.comment("Internal: the overdrive milestone has already been granted.")
                .define("milestoneOverdrive", false);
        MILESTONE_BORDER_LEAP = b.comment("Internal: the border leap milestone has already been granted.")
                .define("milestoneBorderLeap", false);
        HUD_ONLY_IN_OVERDRIVE = b.comment("Only show the readout while an overdrive stage is burning.")
                .define("hudOnlyInOverdrive", false);
        SPEED_UNIT = b.comment("Speed unit for the HUD and the flight log: KPH (km/h), MPH or MPS (m/s).")
                .defineEnum("speedUnit", FxConfig.SpeedUnit.KPH);
        HUD_X = b.comment("Readout X offset in pixels.").defineInRange("hudX", 6, 0, 4000);
        HUD_Y = b.comment("Readout Y offset in pixels (positive = lower).").defineInRange("hudY", 0, -400, 4000);
        HUD_BLINK = b.comment("Blink the readout when the speed approaches the stage ceiling.")
                .define("blinkNearTopSpeed", true);
        UI_STYLE = b.comment(
                        "Skin of the in-game interfaces: MACH is the authored white panel and HUD design; MACH_DARK is the same "
                                + "design with dark panels; VANILLA is a Minecraft style skin (flat grey container, square beveled frames, "
                                + "no glow, shorter fades) with exactly the same pages, buttons, values and HUD readouts. The control panel "
                                + "also carries a style switch in its top right corner and the first run setup asks once, so this value can "
                                + "be changed in game.")
                .defineEnum("uiStyle", FxConfig.UiStyle.MACH);
        VANILLA_ACCENT_COLOR = b.comment(
                        "Vanilla skin accent colour as a packed 0xRRGGBB integer: gauge fills, the stick dot, active "
                                + "states and the panel accents. Edited by the control panel colour row while the vanilla skin is "
                                + "selected. It does not affect the MACH skin or any world effect.")
                .defineInRange("vanillaAccentColor", 8191100, 0, 16777215);
        VANILLA_TEXT_COLOR = b.comment(
                        "Vanilla skin text colour as a packed 0xRRGGBB integer: the HUD readouts and the panel text. Edited "
                                + "by the control panel colour row while the vanilla skin is selected.")
                .defineInRange("vanillaTextColor", 16777215, 0, 16777215);
        b.pop();
        b.push("radar");
        ENABLE_RADAR = b.comment("Show the tactical radar HSD widget.").define("enableRadar", true);
        RADAR_ALWAYS_SHOW =
                b.comment("Keep the radar visible even when not flying.").define("radarAlwaysShow", false);
        RADAR_CORNER = b.comment("Screen corner the radar anchors to.")
                .defineEnum("radarCorner", FxConfig.RadarCorner.TOP_RIGHT);
        RADAR_SIZE = b.comment("Radar diameter in GUI pixels.").defineInRange("radarSize", 104, 64, 180);
        RADAR_OPACITY = b.comment("Radar widget opacity.").defineInRange("radarOpacity", 0.85, 0.25, 1.0);
        RADAR_RANGE_SCALE = b.comment("Radar range scale multiplier.").defineInRange("radarRangeScale", 1.0, 0.4, 2.5);
        RADAR_TERRAIN =
                b.comment("Render terrain and contours inside the radar.").define("radarTerrain", true);
        RADAR_BLIPS = b.comment("Render pilot blips on the radar.").define("radarBlips", true);
        RADAR_COORDINATES =
                b.comment("Show the player coordinates under the radar.").define("radarCoordinates", true);
        RADAR_RANGE_LABEL = b.comment("Show the radar range under the radar.").define("radarRangeLabel", true);
        b.pop();
        b.comment("Per effect switches. Turn one off to isolate what the others are doing.")
                .push("effects");
        ENABLE_FIRE = b.comment("OVERDRIVE fire trail: the big flame of the overload.")
                .define("enableFire", true);
        JETPACK_ENABLED = b.comment(
                        "Drive unit on the pilot's back: builds itself when you take off, folds and fades a moment after "
                                + "landing, with its own engine sound. Turn it off to fly with the flame and the magic circle "
                                + "only - the afterburner itself keeps working, only the pack disappears.")
                .define("enableJetpack", true);
        ENABLE_AURA = b.comment(
                        "Supersonic aura: the small flame that trails the aircraft once it is past Mach 1, before the OVERDRIVE "
                                + "fireball. This is a different effect from the speed lines.")
                .define("enableSupersonicAura", true);
        ENABLE_VAPOUR = b.comment(
                        "Sonic boom condensation cloud: the funnel thrown at the Mach 1 crossing and at the OVERDRIVE ignition.")
                .define("enableVapour", true);
        ENABLE_SPEED_LINES = b.comment("Speed lines: the streaks racing past the camera at speed.")
                .define("enableSpeedLines", true);
        ENABLE_SHOCKWAVES =
                b.comment("Shockwave rings thrown by each ignition.").define("enableShockwaves", true);
        ENABLE_ARCS = b.comment("Blue electric arcs during the countdown.").define("enableArcs", true);
        FIRST_PERSON_CLEAN = b.comment(
                        "In first person, skip the countdown vignette and the pilot halo so the cockpit view stays clean. "
                                + "The stars and the black and white hit still play.")
                .define("cleanFirstPersonCountdown", true);
        HIDE_HAND_FIRST_PERSON = b.comment(
                        "Hide the first person hand while the aircraft is flying. Off keeps the hand visible (still "
                                + "decoupled from the view angles).")
                .define("hideHandInFirstPerson", true);
        HIDE_CROSSHAIR_IN_FLIGHT = b.comment("Hide the vanilla crosshair while the aircraft is flying or hovering.")
                .define("hideCrosshairInFlight", true);
        ENABLE_CONTRAIL = b.comment(
                        "Contrail: the long cloud of condensation the aircraft leaves hanging in the world. Our own world space geometry, so "
                                + "it stays visible no matter which chunks are loaded and no matter how close the render distance is.")
                .define("enableContrail", true);
        CONTRAIL_LIFETIME_SECONDS = b.comment(
                        "How many seconds one contrail segment hangs in the world before it dissolves. Larger = the "
                                + "trail lingers longer and stretches further behind the aircraft.")
                .defineInRange("contrailLifetimeSeconds", 90.0, 20.0, 300.0);
        CONTRAIL_WIDTH_SCALE = b.comment(
                        "Contrail cloud width multiplier. 1.0 is the tuned look; raise it for a fatter cloud, lower it for a thin vapour line.")
                .defineInRange("contrailWidthScale", 1.0, 0.3, 3.0);
        CONTRAIL_START_GAP = b.comment(
                        "How many blocks behind the aircraft the visible cloud starts. A real contrail only shows a little "
                                + "way behind the engine, so the trail should not touch the model.")
                .defineInRange("contrailStartGap", 10.0, 0.0, 80.0);
        CONTRAIL_MIN_ALTITUDE = b.comment(
                        "Contrails only condense in cold high air. No new cloud is created below this radar altitude "
                                + "(the RALT number in the HUD); a trail already in the air keeps hanging until it ages out.")
                .defineInRange("contrailMinAltitude", 2000.0, 0.0, 20000.0);
        CONTRAIL_MAX_ALTITUDE = b.comment(
                        "Contrails stop condensing above this radar altitude too: 20000 blocks (20 km) by default. Same "
                                + "rule as the lower bound - a trail already in the air keeps hanging until it ages out.")
                .defineInRange("contrailMaxAltitude", 20000.0, 0.0, 200000.0);
        b.pop();
        b.comment(
                        "Modpack / compatibility switches. Every default keeps the mod exactly as it ships; a pack turns a layer off only when "
                                + "another mod already owns that job (e.g. Do a Barrel Roll owns the flight physics, CMDCam owns the camera). See "
                                + "docs/MODPACK_API.md.")
                .push("compat");
        ENABLE_CAMERA_OVERRIDES = b.comment(
                        "Let Superflight own the camera (chase / shoulder / orbit / camera distance / camera roll / "
                                + "hand bob). Off hands the camera back to vanilla and other camera mods.")
                .define("enableCameraOverrides", true);
        ENABLE_FLIGHT_PHYSICS = b.comment(
                        "EXPERIMENTAL: drive the flight with Superflight's own physics. Off leaves the movement to vanilla or another "
                                + "flight mod and only keeps the visual + HUD layers, which then read the ordinary fall-flying state that the other "
                                + "mod provides. Hover / cruise / the stage buttons are not driven in this mode. See docs/MODPACK_API.md.")
                .define("enableFlightPhysics", true);
        REQUIRE_DRIVE_UNIT = b.comment(
                        "EXPERIMENTAL: require the Mach Drive Unit to be worn for the flight systems. Off lets a modpack grant the flight "
                                + "through its own progression gear (the visuals and HUD then work without the unit).")
                .define("requireDriveUnit", true);
        ENABLE_VOICE_CALLOUTS = b.comment(
                        "Play the spoken cockpit voice callouts (autopilot, pull up, bingo fuel, ...).")
                .define("enableVoiceCallouts", true);
        ENABLE_CONTROL_PANEL = b.comment(
                        "Allow opening the control panel / HUD editor / effect editor with their keys.")
                .define("enableControlPanel", true);
        ENABLE_ONBOARDING =
                b.comment("Show the first launch onboarding / setup screen.").define("enableOnboarding", true);
        b.pop();
        b.comment(
                        "Internal: bumped whenever the mod migrates defaults, so an old config file follows the new envelope without the player "
                                + "deleting it.")
                .push("internal");
        CONFIG_REVISION = b.comment(
                        "Configuration revision. On start the mod rewrites only the defaults it changed in a newer revision "
                                + "(logged), and leaves every other key - including your own edits - untouched. Do not edit by hand.")
                .defineInRange("configRevision", CURRENT_CONFIG_REVISION, 0, 100000);
        b.pop();
        SPEC = b.build();
        lockFlightTuning();
    }

    public enum FlightControlMode {
        POINT,
        REALISTIC;
    }

    public enum SpeedUnit {
        KPH,
        MPH,
        MPS;
    }

    public enum UiStyle {
        MACH("MACH"),
        MACH_DARK("DARK"),
        VANILLA("VANILLA");

        private final String label;

        UiStyle(String label) {
            this.label = label;
        }

        public String label() {
            return this.label;
        }
    }

    public enum HorizonGuide {
        OFF(0.0F),
        FAINT(0.6F),
        SUBTLE(1.0F),
        STRONG(1.6F);

        private final float strength;

        HorizonGuide(float strength) {
            this.strength = strength;
        }

        public float strength() {
            return this.strength;
        }
    }

    public enum RadarCorner {
        TOP_RIGHT,
        TOP_LEFT,
        BOTTOM_RIGHT,
        BOTTOM_LEFT;
    }
}
