package one.ruri.superflight.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.survival.SurvivalClientState;

/** Shared static widgets and text/state helpers for the control panel. */
final class PanelParts {
    private PanelParts() {}

    static float chip(
            float x,
            float y,
            String label,
            float pixelSize,
            int textColor,
            int background,
            int border,
            float tracking) {
        float width = PanelDraw.textWidth(label, pixelSize, tracking) + 12.0F;
        float height = 15.0F;
        PanelShapes.box(x, y, width, height, 0.0F, background, border, 1.0F);
        PanelDraw.textCenter(
                label, x + width * 0.5F, y + height * 0.5F + pixelSize * 0.35F, pixelSize, textColor, tracking);
        return x + width;
    }

    static void sectionHeader(float x, float top, float width, String label, String right) {
        PanelDraw.text(label, x, top + 6.5F * 0.92F, 6.5F, PanelPalette.MUTED, 0.28F);
        float left = x + PanelDraw.textWidth(label, 6.5F, 0.28F) + 6.0F;
        float rightEdge = x + width - 4.0F;
        if (right != null) {
            PanelDraw.textRight(right, x + width, top + 5.98F, 6.5F, PanelPalette.FAINT, 0.14F);
            rightEdge -= PanelDraw.textWidth(right, 6.5F, 0.14F) + 6.0F;
        }

        if (rightEdge > left) {
            PanelShapes.hline(left, top + 6.5F * 0.55F, rightEdge - left, PanelPalette.LINE);
        }
    }

    static float meter(
            float top,
            float x,
            float width,
            String label,
            double percent,
            String value,
            String sub,
            boolean warn,
            int startColor,
            int endColor) {
        int valueColor = warn ? PanelPalette.HEAT : PanelPalette.INK2;
        PanelDraw.text(label, x, top + 5.2F, 6.0F, PanelPalette.MUTED, 0.16F);
        PanelDraw.textRight(
                PanelText.percent(percent),
                x + width,
                top + 5.8F,
                6.8F,
                warn ? PanelPalette.HEAT : PanelPalette.INK2,
                0.03F);
        PanelShapes.bar(
                x, top + 9.0F, width, 4.0F, (float) percent / 100.0F, PanelPalette.BAR_TRACK, startColor, endColor);
        float y = top + 15.0F;
        if (warn) {
            float pulse = 0.55F + 0.45F * (float) Math.sin(PanelDraw.time() / 300.0);
            PanelDraw.text(
                    sub + "  " + value,
                    x,
                    y + 4.6F,
                    5.3F,
                    PanelShapes.mix(PanelPalette.FAINT, PanelPalette.HEAT, pulse * 0.8F),
                    0.03F);
        } else {
            PanelDraw.text(sub + "  " + value, x, y + 4.6F, 5.3F, PanelPalette.FAINT, 0.03F);
        }

        return y + 7.0F;
    }

    static float statusRow(float top, float x, float width, String label, String value, int valueColor) {
        PanelDraw.text(label, x, top + 5.4F, 5.9F, PanelPalette.MUTED, 0.08F);
        PanelDraw.textRight(value, x + width, top + 5.8F, 6.4F, valueColor, 0.05F);
        dottedHline(x, top + 9.5F, width, PanelPalette.LINE);
        return top + 10.0F;
    }

    private static void dottedHline(float x, float y, float width, int color) {
        float step = 3.0F;

        for (float cursor = 0.0F; cursor < width; cursor += step) {
            PanelDraw.fill(
                    x + cursor,
                    y,
                    Math.min(1.5F, width - cursor),
                    Math.max(1.0F, PanelDraw.scale()) / PanelDraw.scale(),
                    color);
        }
    }

    private static float note(float x, float top, float width, boolean measureOnly) {
        float inner = width - 18.0F;
        List<PanelParts.Seg> body = new ArrayList<>();
        body.add(new PanelParts.Seg(
                "Upgrades need you landed and wearing the core; materials come from your inventory. Physics values are config only.",
                PanelPalette.MUTED));
        float bodyHeight = measureParagraph(inner, 5.8F, 0.02F, body);
        float height = 14.0F + bodyHeight + 5.0F;
        if (measureOnly) {
            return height;
        }

        PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        PanelDraw.fill(x, top, 2.0F, height, PanelPalette.BLUE_BRIGHT);
        PanelDraw.text("UPGRADE RULES", x + 8.0F, top + 12.0F, 5.4F, PanelPalette.INK2, 0.2F);
        paragraph(x + 8.0F, top + 15.0F, inner, 5.8F, 0.02F, body);
        return height;
    }

    static float paragraph(
            float x, float top, float width, float pixelSize, float tracking, List<PanelParts.Seg> segments) {
        float lineHeight = pixelSize * 1.5F;
        float pen = 0.0F;
        int line = 0;

        for (PanelParts.Seg segment : segments) {
            float segmentWidth = PanelDraw.textWidth(segment.text(), pixelSize, tracking);
            if (pen > 0.0F && pen + segmentWidth > width) {
                line++;
                pen = 0.0F;
            }

            PanelDraw.text(
                    segment.text(),
                    x + pen,
                    top + line * lineHeight + pixelSize * 0.92F,
                    pixelSize,
                    segment.color(),
                    tracking);
            pen += segmentWidth;
        }

        return (line + 1) * lineHeight;
    }

    static float measureParagraph(float width, float pixelSize, float tracking, List<PanelParts.Seg> segments) {
        float lineHeight = pixelSize * 1.5F;
        float pen = 0.0F;
        int line = 0;

        for (PanelParts.Seg segment : segments) {
            float segmentWidth = PanelDraw.textWidth(segment.text(), pixelSize, tracking);
            if (pen > 0.0F && pen + segmentWidth > width) {
                line++;
                pen = 0.0F;
            }

            pen += segmentWidth;
        }

        return (line + 1) * lineHeight;
    }

    static List<PanelParts.Seg> noCost() {
        return List.of(new PanelParts.Seg("NO COST", PanelPalette.BLUE));
    }

    static boolean operatorMode() {
        return OperatorClientState.operator() && Minecraft.getInstance().hasShiftDown();
    }

    static String operatorHint() {
        if (!OperatorClientState.operator()) {
            return null;
        }
        return operatorMode() ? "OP MODE" : "HOLD SHIFT FOR OP MODE";
    }

    // Creative displays every level as maxed, so free upgrades read the levels the player really has.
    static int ownedLevel(int track) {
        return switch (track) {
            case 0 -> SurvivalClientState.heatLevel();
            case 1 -> SurvivalClientState.coolLevel();
            case 2 -> SurvivalClientState.fuelLevel();
            default -> SurvivalClientState.recoveryLevel();
        };
    }

    static int trackLevel(int track) {
        return SurvivalClientState.displayLevel(track);
    }

    static String trackName(int track) {
        return switch (track) {
            case 0 -> "HEAT CAP";
            case 1 -> "COOLING";
            case 2 -> "FUEL TANK";
            default -> "FUEL REGEN";
        };
    }

    static int count(Item item) {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }

        int total = 0;

        for (ItemStack stack : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }

        ItemStack offhand = Minecraft.getInstance().player.getOffhandItem();
        if (offhand.is(item)) {
            total += offhand.getCount();
        }

        return total;
    }

    static int fade(int color, float amount) {
        return PanelShapes.mix(color, PanelPalette.tone().empty(), amount);
    }

    record Seg(String text, int color) {}
}
