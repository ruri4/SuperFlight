package one.ruri.superflight.survival.operator;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import one.ruri.superflight.survival.SurvivalFeedback;
import one.ruri.superflight.survival.player.MachPlayerData;

/** Free actions and personal cheats for operators. Cheats end on logout or when operator permission is lost. */
public final class OperatorControls {
    public static final int FREE_MK = 10;
    public static final int FREE_TRACK = 11;
    public static final int REFILL = 15;
    public static final int MAX_ALL = 16;
    public static final int TOGGLE_CHEAT = 20;
    private static final Map<UUID, EnumSet<OperatorCheat>> ACTIVE = new ConcurrentHashMap<>();

    private OperatorControls() {}

    static boolean isOperator(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /** Custom flight tuning is allowed for operators and for the owner of a singleplayer or LAN world. */
    static boolean canTune(ServerPlayer player) {
        return isOperator(player) || player.level().getServer().isSingleplayerOwner(player.nameAndId());
    }

    public static boolean owns(int action) {
        return action >= FREE_MK;
    }

    public static SurvivalFeedback handle(ServerPlayer player, int action) {
        if (!isOperator(player)) {
            return SurvivalFeedback.fail(SurvivalFeedback.OPERATOR_ONLY);
        }

        return switch (action) {
            case FREE_MK -> SurvivalGrants.mk(player);
            case FREE_TRACK, FREE_TRACK + 1, FREE_TRACK + 2, FREE_TRACK + 3 ->
                SurvivalGrants.track(player, action - FREE_TRACK);
            case REFILL -> SurvivalGrants.refill(player);
            case MAX_ALL ->
                SurvivalGrants.max(player)
                        ? SurvivalFeedback.success(SurvivalFeedback.MAXED_OUT, 0.0, MachPlayerData.mk(player), -1)
                        : SurvivalFeedback.fail(SurvivalFeedback.ALREADY_MAXED);
            default -> toggleCheat(player, OperatorCheat.byIndex(action - TOGGLE_CHEAT));
        };
    }

    private static SurvivalFeedback toggleCheat(ServerPlayer player, OperatorCheat cheat) {
        if (cheat == null) {
            return SurvivalFeedback.fail(SurvivalFeedback.UNKNOWN_ACTION);
        }
        return setCheat(player, cheat, !active(player, cheat));
    }

    // Ordinal is the cheat index sent in the feedback payload.
    @SuppressWarnings("EnumOrdinal")
    public static SurvivalFeedback setCheat(ServerPlayer player, OperatorCheat cheat, boolean enabled) {
        EnumSet<OperatorCheat> cheats =
                ACTIVE.computeIfAbsent(player.getUUID(), id -> EnumSet.noneOf(OperatorCheat.class));
        if (enabled) {
            cheats.add(cheat);
        } else {
            cheats.remove(cheat);
        }
        return SurvivalFeedback.success(SurvivalFeedback.CHEAT_CHANGED, enabled ? 1.0 : 0.0, 0.0, cheat.ordinal());
    }

    public static boolean active(ServerPlayer player, OperatorCheat cheat) {
        EnumSet<OperatorCheat> cheats = ACTIVE.get(player.getUUID());
        return cheats != null && cheats.contains(cheat) && isOperator(player);
    }

    static int cheatMask(ServerPlayer player) {
        int mask = 0;
        for (OperatorCheat cheat : OperatorCheat.values()) {
            if (active(player, cheat)) {
                mask |= cheat.mask();
            }
        }
        return mask;
    }

    public static void tick(ServerPlayer player) {
        if (ACTIVE.containsKey(player.getUUID()) && !isOperator(player)) {
            clear(player);
        }
    }

    public static void clear(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
    }
}
