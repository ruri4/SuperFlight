package one.ruri.superflight.survival.command;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.SurvivalFeedback;
import one.ruri.superflight.survival.SurvivalReports;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;

final class SurvivalStatus {
    private static final long TICKS_PER_MINUTE = 1200L;

    private SurvivalStatus() {}

    static int show(CommandSourceStack source, ServerPlayer player) {
        SurvivalMessages.send(source, Component.literal("Status").withStyle(ChatFormatting.WHITE));
        SurvivalMessages.row(source, "Rules", rules(player), ChatFormatting.WHITE);
        SurvivalMessages.row(source, "Tier", "MK-" + MachPlayerData.mk(player) + " of 6", ChatFormatting.WHITE);
        SurvivalMessages.row(source, "Upgrades", upgrades(player), ChatFormatting.WHITE);
        showCore(source, player);
        SurvivalMessages.row(source, "Flight", flight(player), ChatFormatting.WHITE);
        SurvivalMessages.row(source, "Flown", flown(player), ChatFormatting.WHITE);
        return 1;
    }

    private static void showCore(CommandSourceStack source, ServerPlayer player) {
        ItemStack core = MachCoreData.wornCore(player);
        if (core.isEmpty()) {
            SurvivalMessages.row(source, "Core", "not worn", ChatFormatting.YELLOW);
            return;
        }

        boolean offline = MachCoreData.offline(core);
        SurvivalMessages.row(
                source, "Core", offline ? "offline" : "online", offline ? ChatFormatting.RED : ChatFormatting.GREEN);
        SurvivalMessages.row(
                source,
                "Fuel",
                amount(MachCoreData.fuel(core), SurvivalRules.tankMax(MachPlayerData.track(player, 2))),
                ChatFormatting.WHITE);
        SurvivalMessages.row(
                source,
                "Heat",
                amount(MachCoreData.heat(core), SurvivalRules.heatCap(MachPlayerData.track(player, 0))),
                ChatFormatting.WHITE);
    }

    private static String rules(ServerPlayer player) {
        if (!SurvivalConfig.survivalEnabled()) {
            return "survival rules are off on this server";
        }
        return player.isCreative() ? "creative, no fuel or heat limits" : "survival";
    }

    private static String upgrades(ServerPlayer player) {
        StringBuilder text = new StringBuilder();
        for (int track = 0; track < 4; track++) {
            if (track > 0) {
                text.append(", ");
            }
            text.append(SurvivalFeedback.trackName(track)).append(' ').append(MachPlayerData.track(player, track));
        }
        return text.toString();
    }

    private static String flight(ServerPlayer player) {
        SurvivalReports.Report report = SurvivalReports.get(player);
        if (report != null && report.hover()) {
            return "hovering";
        }
        if (report != null && report.flying()) {
            return "flying, stage " + report.stage();
        }
        return player.isFallFlying() ? "gliding" : "not flying";
    }

    private static String flown(ServerPlayer player) {
        long minutes = MachPlayerData.flightTicks(player) / TICKS_PER_MINUTE;
        return String.format(
                Locale.ROOT, "%.1f km in %dh %dm", MachPlayerData.mileageKm(player), minutes / 60L, minutes % 60L);
    }

    private static String amount(double value, double max) {
        return String.format(Locale.ROOT, "%.1f / %.0f", value, max);
    }
}
