package one.ruri.superflight.survival.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.SurvivalFeedback;
import one.ruri.superflight.survival.SurvivalUpgrades;
import one.ruri.superflight.survival.network.SurvivalNetwork;
import one.ruri.superflight.survival.operator.*;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;

public final class SurvivalCommand {
    private static final String NO_CORE = "Wear a Mach core first";
    private static final List<Track> TRACKS = List.of(
            new Track("heatcap", 0),
            new Track("cool", 1),
            new Track("fuel", 2),
            new Track("regen", 3),
            new Track("regeneration", 3));
    private static final List<String> DIMENSIONS = List.of("overworld", "nether", "end", "all");

    private SurvivalCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralCommandNode<CommandSourceStack> root = dispatcher.register(Commands.literal("superflight")
                .then(action("status", SurvivalStatus::show))
                .then(action("charge", SurvivalCommand::charge))
                .then(skipTree())
                .then(operator(action("fill", SurvivalCommand::fill)))
                .then(operator(upgradeTree()))
                .then(operator(setTree()))
                .then(operator(cheatTree())));
        dispatcher.register(Commands.literal("sf").redirect(root));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> skipTree() {
        LiteralArgumentBuilder<CommandSourceStack> skip = Commands.literal("skip");
        for (String dimension : DIMENSIONS) {
            skip.then(Commands.literal(dimension)
                    .then(Commands.argument("state", BooleanArgument.bool())
                            .executes(ctx ->
                                    setSkip(ctx.getSource(), dimension, BooleanArgument.getBool(ctx, "state")))));
        }
        return skip;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> upgradeTree() {
        LiteralArgumentBuilder<CommandSourceStack> upgrade = Commands.literal("upgrade")
                .then(action("max", SurvivalCommand::upgradeMax))
                .then(action("mk", (source, player) -> upgrade(source, player, SurvivalGrants.mk(player))));
        for (Track track : TRACKS) {
            upgrade.then(action(
                    track.name(),
                    (source, player) -> upgrade(source, player, SurvivalGrants.track(player, track.index()))));
        }
        return upgrade;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> setTree() {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set")
                .then(number("mk", 1, 6, SurvivalCommand::setMk))
                .then(number("all", 0, 10, SurvivalCommand::setAllTracks))
                .then(number("heat", 0, 100, SurvivalCommand::setHeatPercent))
                .then(number("fuelpct", 0, 100, SurvivalCommand::setFuelPercent))
                .then(Commands.literal("mileage")
                        .then(Commands.argument("km", DoubleArgument.doubleArg(0.0, 1000000.0))
                                .executes(ctx -> asPlayer(
                                        ctx.getSource(),
                                        (source, player) ->
                                                setMileage(source, player, DoubleArgument.getDouble(ctx, "km"))))));
        for (Track track : TRACKS) {
            set.then(number(
                    track.name(), 0, 10, (source, player, level) -> setTrack(source, player, track.index(), level)));
        }
        return set;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> cheatTree() {
        LiteralArgumentBuilder<CommandSourceStack> cheats = Commands.literal("cheat");
        for (OperatorCheat cheat : OperatorCheat.values()) {
            cheats.then(Commands.literal(cheat.commandName())
                    .then(action("on", (source, player) -> setCheat(source, player, cheat, true)))
                    .then(action("off", (source, player) -> setCheat(source, player, cheat, false))));
        }
        return cheats;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String name, PlayerAction action) {
        return Commands.literal(name).executes(ctx -> asPlayer(ctx.getSource(), action));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> number(
            String name, int min, int max, NumberAction action) {
        return Commands.literal(name)
                .then(Commands.argument("value", IntegerArgument.integer(min, max))
                        .executes(ctx -> asPlayer(
                                ctx.getSource(),
                                (source, player) ->
                                        action.run(source, player, IntegerArgument.getInteger(ctx, "value")))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> operator(
            LiteralArgumentBuilder<CommandSourceStack> node) {
        return node.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
    }

    // Chunk Skip is a client setting, so the command only applies where the server shares the player's config.
    private static boolean isHost(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player != null && source.getServer().isSingleplayerOwner(player.nameAndId());
    }

    private static int asPlayer(CommandSourceStack source, PlayerAction action) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return SurvivalMessages.fail(source, "Only players can use this command");
        }
        return action.run(source, player);
    }

    private static int setSkip(CommandSourceStack source, String dimension, boolean enabled) {
        // Checked here because requires() only accepts permission checks.
        if (!isHost(source)) {
            return SurvivalMessages.fail(
                    source, "Chunk Skip is a personal setting here, change it in the Control Panel");
        }

        switch (dimension) {
            case "overworld" -> ConfigStore.set(ChunkSkipSettings.ENABLE_CHUNK_SKIP_OVERWORLD, enabled);
            case "nether" -> ConfigStore.set(ChunkSkipSettings.ENABLE_CHUNK_SKIP_NETHER, enabled);
            case "end" -> ConfigStore.set(ChunkSkipSettings.ENABLE_CHUNK_SKIP_END, enabled);
            default -> ChunkSkipSettings.setChunkSkipForAll(enabled);
        }

        if (!ConfigStore.save()) {
            return SurvivalMessages.fail(
                    source, "Chunk Skip changed for now, but the settings file could not be saved");
        }
        String place = dimension.equals("all") ? "all dimensions" : "the " + dimension;
        return SurvivalMessages.changed(source, "Chunk Skip in " + place, enabled ? "on" : "off");
    }

    private static int charge(CommandSourceStack source, ServerPlayer player) {
        return SurvivalMessages.feedback(source, SurvivalUpgrades.chargeFromInventory(player));
    }

    private static int fill(CommandSourceStack source, ServerPlayer player) {
        SurvivalFeedback result = SurvivalGrants.refill(player);
        SurvivalNetwork.send(player);
        return SurvivalMessages.feedback(source, result);
    }

    private static int upgrade(CommandSourceStack source, ServerPlayer player, SurvivalFeedback result) {
        SurvivalNetwork.send(player);
        return SurvivalMessages.feedback(source, result);
    }

    private static int upgradeMax(CommandSourceStack source, ServerPlayer player) {
        if (!SurvivalGrants.max(player)) {
            return SurvivalMessages.fail(source, "Everything is already maxed out");
        }

        SurvivalNetwork.send(player);
        return SurvivalMessages.ok(
                source, "Everything maxed out: MK-" + MachPlayerData.mk(player) + " and all upgrades at level 10");
    }

    private static int setCheat(CommandSourceStack source, ServerPlayer player, OperatorCheat cheat, boolean enabled) {
        SurvivalFeedback result = OperatorControls.setCheat(player, cheat, enabled);
        SurvivalNetwork.send(player);
        return SurvivalMessages.feedback(source, result);
    }

    private static int setMk(CommandSourceStack source, ServerPlayer player, int tier) {
        MachPlayerData.setMk(player, tier);
        SurvivalNetwork.send(player);
        return SurvivalMessages.changed(source, "Core tier", "MK-" + tier);
    }

    private static int setTrack(CommandSourceStack source, ServerPlayer player, int track, int level) {
        MachPlayerData.setTrack(player, track, level);
        SurvivalNetwork.send(player);
        return SurvivalMessages.changed(source, SurvivalFeedback.trackTitle(track), "level " + level);
    }

    private static int setAllTracks(CommandSourceStack source, ServerPlayer player, int level) {
        for (int track = 0; track < 4; track++) {
            MachPlayerData.setTrack(player, track, level);
        }
        SurvivalNetwork.send(player);
        return SurvivalMessages.changed(source, "All upgrades", "level " + level);
    }

    private static int setHeatPercent(CommandSourceStack source, ServerPlayer player, int percent) {
        ItemStack core = MachCoreData.wornCore(player);
        if (core.isEmpty()) {
            return SurvivalMessages.fail(source, NO_CORE);
        }

        MachCoreData.setHeat(core, SurvivalRules.heatCap(MachPlayerData.track(player, 0)) * percent / 100.0);
        MachCoreData.setOffline(core, false);
        SurvivalNetwork.send(player);
        return SurvivalMessages.changed(source, "Heat", percent + "%");
    }

    private static int setFuelPercent(CommandSourceStack source, ServerPlayer player, int percent) {
        ItemStack core = MachCoreData.wornCore(player);
        if (core.isEmpty()) {
            return SurvivalMessages.fail(source, NO_CORE);
        }

        MachCoreData.setFuel(core, SurvivalRules.tankMax(MachPlayerData.track(player, 2)) * percent / 100.0);
        SurvivalNetwork.send(player);
        return SurvivalMessages.changed(source, "Fuel", percent + "%");
    }

    private static int setMileage(CommandSourceStack source, ServerPlayer player, double km) {
        MachPlayerData.setMileageKm(player, km);
        SurvivalNetwork.send(player);
        return SurvivalMessages.changed(source, "Mileage", String.format(Locale.ROOT, "%.1f km", km));
    }

    private record Track(String name, int index) {}

    @FunctionalInterface
    private interface PlayerAction {
        int run(CommandSourceStack source, ServerPlayer player);
    }

    @FunctionalInterface
    private interface NumberAction {
        int run(CommandSourceStack source, ServerPlayer player, int value);
    }
}
