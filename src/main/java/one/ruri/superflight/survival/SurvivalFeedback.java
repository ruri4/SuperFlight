package one.ruri.superflight.survival;

import one.ruri.superflight.survival.operator.OperatorCheat;

public record SurvivalFeedback(int code, double a, double b, int index, String itemId, boolean success) {
    public static final int RULES_DISABLED = 0;
    public static final int LAND_FIRST = 1;
    public static final int NEED_CORE = 2;
    public static final int MK_CAP = 3;
    public static final int NEED_XP = 4;
    public static final int NEED_MILEAGE = 5;
    public static final int NEED_BRANCH = 6;
    public static final int NEED_MATERIALS = 7;
    public static final int MK_UPGRADED = 8;
    public static final int TRACK_MAXED = 9;
    public static final int TRACK_UPGRADED = 10;
    public static final int CHARGE_OK = 11;
    public static final int CHARGE_FULL = 12;
    public static final int CHARGE_NO_FUEL = 13;
    public static final int UNKNOWN_ACTION = 14;
    public static final int NEED_DRAGON_EGG = 15;
    public static final int NEED_ELYTRA = 16;
    public static final int CREATIVE_MODE = 17;

    public static final int OPERATOR_ONLY = 18;
    public static final int REFILLED = 19;
    public static final int MAXED_OUT = 20;
    public static final int ALREADY_MAXED = 21;
    public static final int CHEAT_CHANGED = 22;

    public static SurvivalFeedback success(int code, double a, double b, int index) {
        return new SurvivalFeedback(code, a, b, index, "", true);
    }

    public static SurvivalFeedback fail(int code) {
        return new SurvivalFeedback(code, 0.0, 0.0, -1, "", false);
    }

    public static SurvivalFeedback fail(int code, double a, double b) {
        return new SurvivalFeedback(code, a, b, -1, "", false);
    }

    public static SurvivalFeedback branch(int track, double required, double have) {
        return new SurvivalFeedback(6, required, have, track, "", false);
    }

    public static SurvivalFeedback materials(String itemId, double required, double have) {
        return new SurvivalFeedback(7, required, have, -1, itemId == null ? "" : itemId, false);
    }

    public static String trackName(int track) {
        return switch (track) {
            case 0 -> "heat cap";
            case 1 -> "cooling";
            case 2 -> "fuel tank";
            case 3 -> "fuel regeneration";
            default -> "unknown";
        };
    }

    public static String trackTitle(int track) {
        String name = trackName(track);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** Text for a CHEAT_CHANGED result, for example "No heat is on". */
    public String cheatText() {
        OperatorCheat cheat = OperatorCheat.byIndex(this.index);
        return cheat == null ? "Unknown cheat" : cheat.title() + (this.a > 0.0 ? " is on" : " is off");
    }

    public String english() {
        return switch (this.code) {
            case RULES_DISABLED -> "Survival rules are off on this server";
            case LAND_FIRST -> "Land first";
            case NEED_CORE -> "Wear a Mach core first";
            case MK_CAP -> "Already at MK-" + Math.round(this.b) + ", the highest tier on this server";
            case NEED_XP -> "Need " + Math.round(this.a) + " XP levels, have " + Math.round(this.b);
            case NEED_MILEAGE -> String.format("Need %.0f km flown, have %.1f km", this.a, this.b);
            case NEED_BRANCH ->
                "Needs " + trackName(this.index) + " level " + Math.round(this.a) + ", currently " + Math.round(this.b);
            case NEED_MATERIALS ->
                "Missing " + this.itemId + " x" + Math.round(this.a) + " (have " + Math.round(this.b) + ")";
            case MK_UPGRADED -> "Core upgraded to MK-" + Math.round(this.b);
            case TRACK_MAXED -> trackTitle(this.index) + " is already at the max level";
            case TRACK_UPGRADED -> trackTitle(this.index) + " upgraded to level " + Math.round(this.a);
            case CHARGE_OK -> String.format("Refueled +%.1f from your inventory", this.a);
            case CHARGE_FULL -> "Fuel tank is already full";
            case CHARGE_NO_FUEL -> "No usable fuel in your inventory";
            case NEED_DRAGON_EGG -> "Carry a dragon egg (it is not consumed)";
            case NEED_ELYTRA -> "Carry an elytra (it is not consumed)";
            case CREATIVE_MODE -> "Creative mode already unlocks every tier";
            case OPERATOR_ONLY -> "Only operators can do that";
            case REFILLED -> "Core refueled and cooled down";
            case MAXED_OUT -> "Everything maxed out: MK-" + Math.round(this.b) + " and all upgrades at level 10";
            case ALREADY_MAXED -> "Everything is already maxed out";
            case CHEAT_CHANGED -> this.cheatText();
            default -> "Unknown action";
        };
    }
}
