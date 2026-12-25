package one.ruri.superflight.survival.operator;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.SurvivalFeedback;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;

/** Upgrades without costs or requirements. Level caps still apply. */
public final class SurvivalGrants {
    private static final int TRACK_COUNT = 4;
    private static final int MAX_TRACK_LEVEL = 10;

    private SurvivalGrants() {}

    public static SurvivalFeedback mk(ServerPlayer player) {
        int current = MachPlayerData.mk(player);
        int cap = SurvivalConfig.maxMkLevel();
        if (current >= cap) {
            return SurvivalFeedback.fail(SurvivalFeedback.MK_CAP, 0.0, cap);
        }

        MachPlayerData.setMk(player, current + 1);
        return SurvivalFeedback.success(SurvivalFeedback.MK_UPGRADED, 0.0, current + 1, -1);
    }

    public static SurvivalFeedback track(ServerPlayer player, int track) {
        int level = MachPlayerData.track(player, track);
        if (level >= MAX_TRACK_LEVEL) {
            return new SurvivalFeedback(SurvivalFeedback.TRACK_MAXED, 0.0, 0.0, track, "", false);
        }

        MachPlayerData.setTrack(player, track, level + 1);
        return SurvivalFeedback.success(SurvivalFeedback.TRACK_UPGRADED, level + 1, 0.0, track);
    }

    /** Fills the tank, clears heat and brings the worn core back online. */
    public static SurvivalFeedback refill(ServerPlayer player) {
        ItemStack core = MachCoreData.wornCore(player);
        if (core.isEmpty()) {
            return SurvivalFeedback.fail(SurvivalFeedback.NEED_CORE);
        }

        MachCoreData.setFuel(core, SurvivalRules.tankMax(MachPlayerData.track(player, 2)));
        MachCoreData.setHeat(core, 0.0);
        MachCoreData.setOffline(core, false);
        return SurvivalFeedback.success(SurvivalFeedback.REFILLED, 0.0, 0.0, -1);
    }

    /** Returns false when the tier and every track were already at their caps. */
    public static boolean max(ServerPlayer player) {
        boolean changed = false;
        if (MachPlayerData.mk(player) < SurvivalConfig.maxMkLevel()) {
            MachPlayerData.setMk(player, SurvivalConfig.maxMkLevel());
            changed = true;
        }

        for (int track = 0; track < TRACK_COUNT; track++) {
            if (MachPlayerData.track(player, track) < MAX_TRACK_LEVEL) {
                MachPlayerData.setTrack(player, track, MAX_TRACK_LEVEL);
                changed = true;
            }
        }
        return changed;
    }
}
