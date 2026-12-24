package one.ruri.superflight.config.client;

import one.ruri.superflight.config.ConfigSpec;

public final class EffectSettings {
    public static final ConfigSpec.Section SECTION =
            ConfigSpec.section("effects", "Per effect switches. Turn one off to isolate what the others are doing.");

    public static final ConfigSpec.BooleanValue ENABLE_FIRE = SECTION.comment(
                    "OVERDRIVE fire trail: the big flame of the overload.")
            .define("enableFire", true);
    public static final ConfigSpec.BooleanValue JETPACK_ENABLED = SECTION.comment(
                    "Drive unit on the pilot's back: builds itself when you take off, folds and fades a moment after "
                            + "landing, with its own engine sound. Turn it off to fly with the flame and the magic circle "
                            + "only - the afterburner itself keeps working, only the pack disappears.")
            .define("enableJetpack", true);
    public static final ConfigSpec.BooleanValue ENABLE_AURA = SECTION.comment(
                    "Supersonic aura: the small flame that trails the aircraft once it is past Mach 1, before the OVERDRIVE "
                            + "fireball. This is a different effect from the speed lines.")
            .define("enableSupersonicAura", true);
    public static final ConfigSpec.BooleanValue ENABLE_VAPOUR = SECTION.comment(
                    "Sonic boom condensation cloud: the funnel thrown at the Mach 1 crossing and at the OVERDRIVE ignition.")
            .define("enableVapour", true);
    public static final ConfigSpec.BooleanValue ENABLE_SPEED_LINES = SECTION.comment(
                    "Speed lines: the streaks racing past the camera at speed.")
            .define("enableSpeedLines", true);
    public static final ConfigSpec.BooleanValue ENABLE_SHOCKWAVES =
            SECTION.comment("Shockwave rings thrown by each ignition.").define("enableShockwaves", true);
    public static final ConfigSpec.BooleanValue ENABLE_ARCS =
            SECTION.comment("Blue electric arcs during the countdown.").define("enableArcs", true);
    public static final ConfigSpec.BooleanValue FIRST_PERSON_CLEAN = SECTION.comment(
                    "In first person, skip the countdown vignette and the pilot halo so the cockpit view stays clean. "
                            + "The stars and the black and white hit still play.")
            .define("cleanFirstPersonCountdown", true);
    public static final ConfigSpec.BooleanValue HIDE_HAND_FIRST_PERSON = SECTION.comment(
                    "Hide the first person hand while the aircraft is flying. Off keeps the hand visible (still "
                            + "decoupled from the view angles).")
            .define("hideHandInFirstPerson", true);
    public static final ConfigSpec.BooleanValue HIDE_CROSSHAIR_IN_FLIGHT = SECTION.comment(
                    "Hide the vanilla crosshair while the aircraft is flying or hovering.")
            .define("hideCrosshairInFlight", true);
    public static final ConfigSpec.BooleanValue ENABLE_CONTRAIL = SECTION.comment(
                    "Contrail: the long cloud of condensation the aircraft leaves hanging in the world. Our own world space geometry, so "
                            + "it stays visible no matter which chunks are loaded and no matter how close the render distance is.")
            .define("enableContrail", true);
    public static final ConfigSpec.DoubleValue CONTRAIL_LIFETIME_SECONDS = SECTION.comment(
                    "How many seconds one contrail segment hangs in the world before it dissolves. Larger = the "
                            + "trail lingers longer and stretches further behind the aircraft.")
            .defineInRange("contrailLifetimeSeconds", 90.0, 20.0, 300.0);
    public static final ConfigSpec.DoubleValue CONTRAIL_WIDTH_SCALE = SECTION.comment(
                    "Contrail cloud width multiplier. 1.0 is the tuned look; raise it for a fatter cloud, lower it for a thin vapour line.")
            .defineInRange("contrailWidthScale", 1.0, 0.3, 3.0);
    public static final ConfigSpec.DoubleValue CONTRAIL_START_GAP = SECTION.comment(
                    "How many blocks behind the aircraft the visible cloud starts. A real contrail only shows a little "
                            + "way behind the engine, so the trail should not touch the model.")
            .defineInRange("contrailStartGap", 10.0, 0.0, 80.0);
    public static final ConfigSpec.DoubleValue CONTRAIL_MIN_ALTITUDE = SECTION.comment(
                    "Contrails only condense in cold high air. No new cloud is created below this radar altitude "
                            + "(the RALT number in the HUD); a trail already in the air keeps hanging until it ages out.")
            .defineInRange("contrailMinAltitude", 2000.0, 0.0, 20000.0);
    public static final ConfigSpec.DoubleValue CONTRAIL_MAX_ALTITUDE = SECTION.comment(
                    "Contrails stop condensing above this radar altitude too: 20000 blocks (20 km) by default. Same "
                            + "rule as the lower bound - a trail already in the air keeps hanging until it ages out.")
            .defineInRange("contrailMaxAltitude", 20000.0, 0.0, 200000.0);

    private EffectSettings() {}
}
