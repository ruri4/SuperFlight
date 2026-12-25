package one.ruri.superflight.survival.command;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.survival.SurvivalFeedback;

final class SurvivalMessages {
    private SurvivalMessages() {}

    static int ok(CommandSourceStack source, String text) {
        return send(source, Component.literal(text).withStyle(ChatFormatting.GREEN));
    }

    static int changed(CommandSourceStack source, String label, String value) {
        return send(
                source,
                Component.empty()
                        .append(Component.literal(label + " set to ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(value).withStyle(ChatFormatting.GREEN)));
    }

    static int fail(CommandSourceStack source, String text) {
        source.sendFailure(prefixed(Component.literal(text).withStyle(ChatFormatting.RED)));
        return 0;
    }

    static int feedback(CommandSourceStack source, SurvivalFeedback feedback) {
        return feedback.success() ? ok(source, feedback.english()) : fail(source, feedback.english());
    }

    static void row(CommandSourceStack source, String label, String value, ChatFormatting color) {
        Component line = Component.empty()
                .append(Component.literal("  " + label + ": ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(value).withStyle(color));
        source.sendSuccess(() -> line, false);
    }

    static int send(CommandSourceStack source, Component body) {
        Component line = prefixed(body);
        source.sendSuccess(() -> line, false);
        return 1;
    }

    private static Component prefixed(Component body) {
        return Component.empty()
                .append(Component.literal("SuperFlight").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
                .append(body);
    }
}
