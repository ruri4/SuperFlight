package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class PhysicsSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "physics",
            "Flight physics in real units: a 45 kg pilot, Earth gravity and quadratic aerodynamic drag. The drag area decides the "
                    + "character: a small area gives a big dive advantage but slow acceleration, a large area climbs fast but dives flat. "
                    + "Each phase's top speed is not set here - it falls out of its thrust against that drag.");

    public static final ConfigSpec.DoubleValue MASS_KG = SECTION.comment(
                    "Pilot mass in kilograms. Everything else is a force, so this converts thrust into acceleration.")
            .defineInRange("massKg", 45.0, 10.0, 200.0);
    public static final ConfigSpec.DoubleValue GRAVITY_MS = SECTION.comment(
                    "Gravity in metres per second squared. 9.81 is Earth. This is what makes dives gain speed and climbs lose it.")
            .defineInRange("gravityMs", 9.81, 0.0, 40.0);
    public static final ConfigSpec.DoubleValue DRAG_AREA_M2 = SECTION.comment(
                    "Aerodynamic drag area (Cd x A) in square metres. Small is a needle: big dive advantage but slow acceleration. Large "
                            + "gives quick acceleration and almost no dive gain. Top speeds stay put if you scale thrust and area together. 0.0032497 "
                            + "with 5853 N settles level flight at Mach 5 (6174 km/h) with a 18% softer acceleration than the old 7138 N.")
            .defineInRange("dragAreaM2", 0.0032497, 5.0E-4, 0.2);
    public static final ConfigSpec.DoubleValue COAST_DRAG_MULTIPLIER = SECTION.comment(
                    "Drag strength while flying faster than the normal top speed, for example after OVERDRIVE ends. 1 is the real drag "
                            + "from dragAreaM2, 2 slows down twice as hard, 0 keeps the speed until you brake.")
            .defineInRange("coastDragMultiplier", 1.0, 0.0, 10.0);
    public static final ConfigSpec.DoubleValue AIR_THINNING_BLOCKS = SECTION.comment(
                    "Blocks of climb that make the air about 2.7 times thinner. Thin air only counts above the normal top speed. 8500 "
                            + "matches the real atmosphere, smaller values thin out sooner, 0 keeps sea level air at every height.")
            .defineInRange("airThinningBlocks", 8500.0, 0.0, 100000.0);
    public static final ConfigSpec.DoubleValue AIR_THINNING_START = SECTION.comment(
                    "Blocks above sea level where the air starts to thin out.")
            .defineInRange("airThinningStartBlocks", 0.0, 0.0, 100000.0);
    public static final ConfigSpec.DoubleValue AIR_MIN_DENSITY = SECTION.comment(
                    "Thinnest the air can get, as a fraction of sea level air. 0 lets it fade to nothing, so very high "
                            + "flight keeps its speed. 0.05 always leaves a little drag.")
            .defineInRange("airMinDensity", 0.0, 0.0, 1.0);
    public static final ConfigSpec.DoubleValue THRUST_PUSH_N = SECTION.comment(
                    "PUSH thrust in newtons. Top speed separates as sqrt(thrust / drag). 1400 still settles far above the "
                            + "Mach 0.99 ceiling at the default drag area, and the ramp from cruise to that ceiling is about ten "
                            + "seconds - the old 3155 N did it in five, which read as a shove, and 600 N took half a minute.")
            .defineInRange("thrustPushN", 1400.0, 20.0, 50000.0);
    public static final ConfigSpec.DoubleValue THRUST_MAX_N = SECTION.comment(
                    "MAX thrust in newtons. 5853 settles level flight at Mach 5 (6174 km/h) with the default drag area; this "
                            + "value alone is the low speed acceleration. 7138 (the old default) reached the envelope too quickly, so "
                            + "thrust and drag were scaled together by 0.82.")
            .defineInRange("thrustMaxN", 5853.0, 20.0, 200000.0);
    public static final ConfigSpec.DoubleValue THRUST_OVERDRIVE_N = SECTION.comment(
                    "OVERDRIVE thrust in newtons. 13250 settles level flight at about 3 Mach with the default drag "
                            + "area; push it higher to see how far it really goes.")
            .defineInRange("thrustOverdriveN", 45761.0, 20.0, 500000.0);
    public static final ConfigSpec.DoubleValue ACCEL_MULTIPLIER = SECTION.comment(
                    "Global acceleration multiplier applied to cruise, PUSH, MAX and OVERDRIVE acceleration without "
                            + "changing top speeds. 1.0 is the default curve.")
            .defineInRange("accelMultiplier", 1.0, 0.1, 10.0);
    public static final ConfigSpec.DoubleValue HOVER_SPRINT_MULT = SECTION.comment(
                    "Sprint speed multiplier while hovering. 1.6 turns 75 km/h hover into 120 km/h.")
            .defineInRange("hoverSprintMultiplier", 1.6, 1.0, 5.0);
    public static final ConfigSpec.DoubleValue DOWNSHIFT_DECEL_KMH_PER_SEC = SECTION.comment(
                    "Smooth deceleration rate in km/h per second when downshifting from a higher stage to a lower one.")
            .defineInRange("downshiftDecelKmhPerSec", 900.0, 50.0, 8000.0);
    public static final ConfigSpec.BooleanValue ENABLE_SAFE_LANDING = SECTION.comment(
                    "Safe landing (single player): force generate the chunk under the player when it is missing and "
                            + "lift them back above the surface. Off by default.")
            .define("enableSafeLanding", false);
    public static final ConfigSpec.DoubleValue SAFE_LANDING_MARGIN = SECTION.comment(
                    "How far above the surface safe landing places the player, in blocks.")
            .defineInRange("safeLandingMargin", 1.0, 0.0, 8.0);
    public static final ConfigSpec.BooleanValue BLOCK_ELYTRA_ACCESSORIES = SECTION.comment(
                    "Block the propulsion unit while an elytra type accessory (wings, glider, anything answering the elytra hooks) is "
                            + "worn in an accessory slot. The two are two complete flight systems and there is no reason to use them together: "
                            + "they fight over the player velocity every tick, which was the reported MAX stage capped around Mach 1.5 with W "
                            + "held. On by default; the switch only exists for packs that know better.")
            .define("blockElytraAccessories", true);
    public static final ConfigSpec.DoubleValue HOVER_SPEED = SECTION.comment(
                    "Hover flight speed in blocks per tick: plain creative flight behaviour with the yaw-only stick. 1.04 is "
                            + "75 km/h; holding sprint goes to 120 km/h.")
            .defineInRange("hoverSpeedBlocksPerTick", 1.04, 0.05, 15.0);
    public static final ConfigSpec.DoubleValue CRUISE_LAUNCH_SPEED = SECTION.comment(
                    "Forward speed the aircraft launches with when the hover state turns into cruise, blocks per tick. 1.04 is 75 km/h, "
                            + "exactly the hover speed: cruise starts where hover left off and lets its own engine accelerate from there, "
                            + "instead of snapping straight to 216 km/h the way the old 3.0 launch did.")
            .defineInRange("cruiseLaunchSpeedBlocksPerTick", 1.04, 0.1, 30.0);

    private PhysicsSettings() {}
}
