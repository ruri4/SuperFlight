package one.ruri.superflight.survival;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

public final class MachPlayerData {
    private static final String ROOT = "SuperflightPilot";
    private static final String MK = "Mk";
    private static final String TRACKS = "Tracks";
    private static final String MILEAGE = "MileageKm";
    private static final String LAST_X = "LastX";
    private static final String LAST_Z = "LastZ";
    private static final String LAST_DIM = "LastDim";
    private static final String FLIGHT_TICKS = "FlightTicks";
    private static final String DISTANCE = "DistanceKm";
    private static final String MAX_SPEED = "MaxSpeedKmh";
    private static final String MAX_ALTITUDE = "MaxAltitude";
    private static final String OVERDRIVE_BURNS = "OverdriveBurns";
    private static final String BORDER_JUMPS = "BorderJumps";
    private static final String OVERHEATS = "Overheats";
    private static final String CRASHES = "Crashes";
    private static final String CHARGES = "Charges";
    private static final String UPGRADES = "Upgrades";
    private static final String CORES_LOST = "CoresLost";
    private static final String FUEL_CHARGED = "FuelCharged";
    private static final String FIRST_FLIGHT_DAY = "FirstFlightDay";
    private static final String STAGE_TICKS = "StageTicks";
    private static final String SESSION_TICKS = "SessionTicks";
    private static final String MAX_SESSION_TICKS = "MaxSessionTicks";
    private static final String FUEL_BURNED = "FuelBurned";
    private static final double PLAUSIBLE_TOP_KMH = 15120.0;

    private MachPlayerData() {}

    private static CompoundTag root(Player player) {
        CompoundTag persistent = PlayerDataStore.get(player);
        if (persistent.get("SuperflightPilot") instanceof CompoundTag existing) {
            return existing;
        }

        CompoundTag created = new CompoundTag();
        persistent.put("SuperflightPilot", created);
        return created;
    }

    public static void copy(Player from, Player to) {
        CompoundTag source = PlayerDataStore.get(from);
        if (source.contains("SuperflightPilot") && source.get("SuperflightPilot") instanceof CompoundTag) {
            PlayerDataStore.copy(from, to, "SuperflightPilot");
        }
    }

    public static boolean logEnabled(Player player) {
        return player instanceof ServerPlayer server
                ? server.gameMode.getGameModeForPlayer() == GameType.SURVIVAL
                : false;
    }

    public static CompoundTag snapshot(Player player) {
        CompoundTag persistent = PlayerDataStore.get(player);
        return persistent.get("SuperflightPilot") instanceof CompoundTag tag ? tag.copy() : new CompoundTag();
    }

    public static void restore(Player player, CompoundTag root) {
        if (root != null && !root.isEmpty()) {
            PlayerDataStore.set(player, root);
        }
    }

    public static boolean hasLog(Player player) {
        return !(PlayerDataStore.get(player).get("SuperflightPilot") instanceof CompoundTag tag)
                ? false
                : tag.contains("FlightTicks") || tag.contains("DistanceKm");
    }

    public static int mk(Player player) {
        CompoundTag tag = root(player);
        return !tag.contains("Mk") ? 1 : Math.max(1, Math.min(6, tag.getIntOr("Mk", 0)));
    }

    public static void setMk(Player player, int level) {
        root(player).putInt("Mk", Math.max(1, Math.min(6, level)));
    }

    public static int track(Player player, int track) {
        CompoundTag tracks = trackTag(root(player), false);
        return tracks == null ? 0 : Math.max(0, Math.min(10, tracks.getIntOr(key(track), 0)));
    }

    public static void setTrack(Player player, int track, int level) {
        CompoundTag tracks = trackTag(root(player), true);
        tracks.putInt(key(track), Math.max(0, Math.min(10, level)));
    }

    private static String key(int track) {
        return "t" + Math.max(0, Math.min(3, track));
    }

    private static CompoundTag trackTag(CompoundTag root, boolean create) {
        if (root.get("Tracks") instanceof CompoundTag existing) {
            return existing;
        } else {
            if (!create) {
                return null;
            }

            CompoundTag created = new CompoundTag();
            root.put("Tracks", created);
            return created;
        }
    }

    public static double mileageKm(Player player) {
        return root(player).getDoubleOr("MileageKm", 0.0);
    }

    public static void setMileageKm(Player player, double km) {
        root(player).putDouble("MileageKm", Math.max(0.0, km));
    }

    public static void addMileageKm(Player player, double km) {
        if (!(km <= 0.0)) {
            CompoundTag tag = root(player);
            tag.putDouble("MileageKm", tag.getDoubleOr("MileageKm", 0.0) + km);
            tag.putDouble("DistanceKm", tag.getDoubleOr("DistanceKm", 0.0) + km);
            if (!tag.contains("FirstFlightDay")) {
                tag.putLong("FirstFlightDay", player.level().getGameTime());
            }
        }
    }

    public static long flightTicks(Player player) {
        return root(player).getLongOr("FlightTicks", 0L);
    }

    public static void addFlightTick(Player player) {
        CompoundTag tag = root(player);
        tag.putLong("FlightTicks", tag.getLongOr("FlightTicks", 0L) + 1L);
    }

    public static double distanceKm(Player player) {
        return root(player).getDoubleOr("DistanceKm", 0.0);
    }

    public static double maxSpeedKmh(Player player) {
        CompoundTag tag = root(player);
        double stored = tag.getDoubleOr("MaxSpeedKmh", 0.0);
        if (stored > 15120.0) {
            tag.putDouble("MaxSpeedKmh", 0.0);
            return 0.0;
        } else {
            return stored;
        }
    }

    public static void recordSpeed(Player player, double kmh) {
        if (!(kmh <= 0.0) && !(kmh > 15120.0)) {
            CompoundTag tag = root(player);
            if (kmh > tag.getDoubleOr("MaxSpeedKmh", 0.0)) {
                tag.putDouble("MaxSpeedKmh", kmh);
            }
        }
    }

    public static double maxAltitude(Player player) {
        return root(player).getDoubleOr("MaxAltitude", 0.0);
    }

    public static void recordAltitude(Player player, double altitude) {
        CompoundTag tag = root(player);
        if (altitude > tag.getDoubleOr("MaxAltitude", 0.0)) {
            tag.putDouble("MaxAltitude", altitude);
        }
    }

    public static long stageTicks(Player player, int stage) {
        CompoundTag root = root(player);
        return root.get("StageTicks") instanceof CompoundTag stages
                ? stages.getLongOr("s" + Math.max(0, Math.min(5, stage)), 0L)
                : 0L;
    }

    public static void addStageTick(Player player, int stage) {
        CompoundTag root = root(player);
        CompoundTag stages;
        if (root.get("StageTicks") instanceof CompoundTag existing) {
            stages = existing;
        } else {
            stages = new CompoundTag();
            root.put("StageTicks", stages);
        }

        String key = "s" + Math.max(0, Math.min(5, stage));
        stages.putLong(key, stages.getLongOr(key, 0L) + 1L);
    }

    public static long sessionTicks(Player player) {
        return root(player).getLongOr("SessionTicks", 0L);
    }

    public static void addSessionTick(Player player) {
        CompoundTag root = root(player);
        long session = root.getLongOr("SessionTicks", 0L) + 1L;
        root.putLong("SessionTicks", session);
        if (session > root.getLongOr("MaxSessionTicks", 0L)) {
            root.putLong("MaxSessionTicks", session);
        }
    }

    public static void resetSession(Player player) {
        root(player).putLong("SessionTicks", 0L);
    }

    public static long maxSessionTicks(Player player) {
        return root(player).getLongOr("MaxSessionTicks", 0L);
    }

    public static double fuelBurned(Player player) {
        return root(player).getDoubleOr("FuelBurned", 0.0);
    }

    public static void addFuelBurned(Player player, double endurance) {
        if (!(endurance <= 0.0)) {
            CompoundTag root = root(player);
            root.putDouble("FuelBurned", root.getDoubleOr("FuelBurned", 0.0) + endurance);
        }
    }

    public static boolean hasLastPos(Player player) {
        return root(player).contains("LastX");
    }

    public static double lastX(Player player) {
        return root(player).getDoubleOr("LastX", 0.0);
    }

    public static double lastZ(Player player) {
        return root(player).getDoubleOr("LastZ", 0.0);
    }

    public static String lastDimension(Player player) {
        return root(player).getStringOr("LastDim", "");
    }

    public static void setLastPos(Player player, double x, double z, String dimension) {
        CompoundTag tag = root(player);
        tag.putDouble("LastX", x);
        tag.putDouble("LastZ", z);
        tag.putString("LastDim", dimension);
    }

    public static void clearLastPos(Player player) {
        CompoundTag tag = root(player);
        tag.remove("LastX");
        tag.remove("LastZ");
        tag.remove("LastDim");
    }

    public static void count(Player player, MachPlayerData.Counter counter) {
        CompoundTag tag = root(player);
        String key = counter.key;
        tag.putLong(key, tag.getLongOr(key, 0L) + 1L);
    }

    public static long counter(Player player, MachPlayerData.Counter counter) {
        return root(player).getLongOr(counter.key, 0L);
    }

    public static double fuelCharged(Player player) {
        return root(player).getDoubleOr("FuelCharged", 0.0);
    }

    public static void addFuelCharged(Player player, double endurance) {
        CompoundTag tag = root(player);
        tag.putDouble("FuelCharged", tag.getDoubleOr("FuelCharged", 0.0) + Math.max(0.0, endurance));
        tag.putLong("Charges", tag.getLongOr("Charges", 0L) + 1L);
    }

    public static long firstFlightDay(Player player) {
        return root(player).contains("FirstFlightDay") ? root(player).getLongOr("FirstFlightDay", 0L) : -1L;
    }

    public enum Counter {
        OVERDRIVE("OverdriveBurns"),
        BORDER_JUMP("BorderJumps"),
        OVERHEAT("Overheats"),
        CRASH("Crashes"),
        UPGRADE("Upgrades"),
        CORE_LOST("CoresLost"),
        CHARGE("Charges"),
        FLIGHT("Flights");

        private final String key;

        Counter(String key) {
            this.key = key;
        }
    }
}
