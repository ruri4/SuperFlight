package one.ruri.superflight.client.ui.draw;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.survival.SurvivalFeedback;
import org.slf4j.Logger;

public final class PanelText {
    private static final Logger LOG = ModLog.forClass(PanelText.class);
    static final String[] STAGE_EN = new String[] {"HOVER", "CRUISE", "PUSH", "SUPERSONIC", "OVERDRIVE", "BORDER JUMP"};
    static final String[] SPEED_EN =
            new String[] {"75 KM/H", "420 KM/H", "~1,340 KM/H", "6,174 KM/H", "37,044 KM/H", "30M BLOCKS"};

    private PanelText() {}

    public static String stage(int index) {
        if (index >= 0 && index < 6) {
            return STAGE_EN[index];
        } else {
            return "";
        }
    }

    public static String speed(int index) {
        if (index >= 0 && index < 6) {
            return SPEED_EN[index];
        } else {
            return "";
        }
    }

    public static String num(double value) {
        double rounded = Math.round(value * 10.0) / 10.0;
        String text = Math.abs(rounded - Math.rint(rounded)) < 0.05
                ? String.valueOf((long) Math.rint(rounded))
                : String.format("%.1f", rounded);
        int dot = text.indexOf(46);
        String head = dot < 0 ? text : text.substring(0, dot);
        String tail = dot < 0 ? "" : text.substring(dot);
        StringBuilder out = new StringBuilder();

        for (int i = 0; i < head.length(); i++) {
            if (i > 0 && (head.length() - i) % 3 == 0) {
                out.append(' ');
            }

            out.append(head.charAt(i));
        }

        return out + tail;
    }

    public static String roman(int level) {
        String[] romans = new String[] {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return level >= 1 && level <= romans.length ? romans[level - 1] : String.valueOf(level);
    }

    public static String mk(int level) {
        return "MK-" + roman(level);
    }

    public static String percent(double value) {
        return String.format("%.0f%%", Math.max(0.0, Math.min(100.0, value)));
    }

    public static String trackName(int track) {
        return switch (track) {
            case 0 -> "heat cap";
            case 1 -> "cooling";
            case 2 -> "fuel tank";
            case 3 -> "fuel regeneration";
            default -> "?";
        };
    }

    private static String itemName(String id) {
        try {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
            if (item != null) {
                return new ItemStack(item).getHoverName().getString();
            }
        } catch (RuntimeException error) {
            LOG.debug("item name lookup failed: {}", error.toString());
        }

        return id;
    }

    public static String feedback(SurvivalFeedback result) {
        if (result == null) {
            return "";
        }

        return switch (result.code()) {
            case 0 -> "Survival rules are disabled";
            case 1 -> "Land before upgrading";
            case 2 -> "Wear a Mach core first";
            case 3 -> "MK-" + num(result.b()) + " is the cap on this server";
            case 4 -> "Need " + num(result.a()) + " XP levels, have " + num(result.b());
            case 5 -> "Need " + num(result.a()) + " km flown, have " + num(result.b()) + " km";
            case 6 ->
                "Requires " + trackName(result.index()) + " level " + num(result.a()) + ", have " + num(result.b());
            case 7 ->
                "Missing " + itemName(result.itemId()) + " ×" + num(result.a()) + " (have " + num(result.b()) + ")";
            case 8 -> "Upgraded to MK-" + roman((int) Math.round(result.b()));
            case 9 -> trackName(result.index()) + " is already maxed";
            case 10 -> trackName(result.index()) + " reached level " + num(result.a());
            case 11 -> "Charged +" + num(result.a()) + " endurance";
            case 12 -> "Tank already full";
            case 13 -> "No usable fuel in the inventory";
            case 15 -> "Carry a dragon egg (not consumed)";
            case 16 -> "Carry an elytra for the cruise upgrade (not consumed)";
            case 17 -> "Creative mode already unlocks every tier";
            case SurvivalFeedback.OPERATOR_ONLY -> "Only operators can do that";
            case SurvivalFeedback.REFILLED -> "Core refueled and cooled down";
            case SurvivalFeedback.MAXED_OUT -> "Everything maxed out at MK-" + roman((int) Math.round(result.b()));
            case SurvivalFeedback.ALREADY_MAXED -> "Everything is already maxed out";
            case SurvivalFeedback.CHEAT_CHANGED -> result.cheatText();
            default -> "Unknown action";
        };
    }
}
