package one.ruri.superflight.client.ui.panel;

import java.util.*;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.MachCosts;
import one.ruri.superflight.survival.operator.OperatorControls;

/** Subsystem track upgrade cards column for page one. */
final class SystemsColumn {
    private final PanelButtons buttons;

    SystemsColumn(PanelButtons buttons) {
        this.buttons = buttons;
    }

    void systemsColumn() {
        float x = 454.0F;
        float width = 252.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.14F, 0.16F), 8.0F)) {
            PanelParts.sectionHeader(x, 57.0F, width, "SYSTEMS", PanelParts.operatorHint());
            PanelDraw.popBlock();
        }

        float y = 73.0F;

        for (int track = 0; track < 4; track++) {
            y = this.trackCard(x, y, width, track, 0.16F + track * 0.035F);
        }
    }

    private float trackCard(float x, float top, float width, int track, float delay) {
        int level = PanelParts.trackLevel(track);
        boolean maxed = level >= 10;
        String name = PanelParts.trackName(track);
        String value;
        if (track == 0) {
            value = PanelText.num(SurvivalClientState.cap()) + " END.";
        } else if (track == 1) {
            value = String.format("%.2f", SurvivalRules.coolingRate(level)) + " U/S";
        } else if (track == 3) {
            value = recoveryText(level);
        } else {
            value = PanelText.num(SurvivalClientState.tank()) + " END. ×"
                    + String.format(Locale.ROOT, "%.2f", SurvivalRules.fuelTankEfficiency(level));
        }

        float left = x + 8.0F;
        float inner = width - 16.0F;
        List<PanelParts.Seg> bill = new ArrayList<>();
        if (!maxed) {
            for (MachCosts.ItemCost cost : MachCosts.trackBill(track, level)) {
                int have = PanelParts.count(cost.item());
                bill.add(new PanelParts.Seg(
                        new ItemStack(cost.item()).getHoverName().getString() + " ×" + cost.count() + "  ",
                        have >= cost.count() ? PanelPalette.MUTED : PanelPalette.BAD));
            }
        } else {
            bill.add(new PanelParts.Seg("MAXED OUT", PanelPalette.FAINT));
        }

        float costHeight = PanelParts.measureParagraph(inner, 5.5F, 0.02F, bill);
        float height = 31.0F + costHeight + 3.0F + 17.0F + 5.0F;
        if (PanelDraw.pushBlock(PanelDraw.block(delay, 0.18F), 8.0F)) {
            PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
            float cursor = top + 6.0F;
            PanelDraw.text(name, left, cursor + 6.2F, 7.0F, PanelPalette.INK2, 0.14F);
            PanelDraw.textRight(value, left + inner, cursor + 5.8F, 6.0F, PanelPalette.BLUE, 0.06F);
            cursor += 9.0F;
            PanelDraw.text("Lv " + level + " / 10", left, cursor + 5.0F, 5.8F, PanelPalette.FAINT, 0.12F);
            cursor += 7.0F;

            for (int i = 0; i < 10; i++) {
                float px = left + i * 13.0F;
                if (i < level) {
                    PanelDraw.fill(px, cursor, 10.0F, 5.0F, PanelPalette.BLUE_BRIGHT);
                } else if (i == level && !maxed) {
                    PanelDraw.fill(
                            px, cursor + 1.0F, 10.0F, 3.0F, PanelPalette.tone().empty());
                    PanelShapes.stroke(px, cursor + 1.0F, 10.0F, 3.0F, PanelPalette.BLUE);
                } else {
                    PanelDraw.fill(px, cursor, 10.0F, 5.0F, PanelPalette.BAR_TRACK);
                }
            }

            cursor += 9.0F;
            PanelParts.paragraph(
                    left, cursor, inner, 5.5F, 0.02F, PanelParts.operatorMode() ? PanelParts.noCost() : bill);
            cursor += costHeight + 3.0F;
            if (PanelParts.operatorMode()) {
                boolean full = PanelParts.ownedLevel(track) >= 10;
                this.buttons.primaryButton(
                        left,
                        cursor,
                        inner,
                        17.0F,
                        full ? "MAXED" : "FREE +1",
                        5.8F,
                        OperatorControls.FREE_TRACK + track,
                        !full);
            } else {
                boolean enabled = SurvivalClientState.survivalActive() && !SurvivalClientState.creative() && !maxed;
                this.buttons.primaryButton(
                        left, cursor, inner, 17.0F, maxed ? "MAXED" : "UPGRADE", 5.8F, track + 1, enabled);
            }
            PanelDraw.popBlock();
        }

        return top + height;
    }

    private static String recoveryText(int level) {
        int minutes = (int) Math.round(SurvivalRules.naturalRefuelMinutes(level));
        if (minutes <= 0) {
            return "CHARGE ONLY";
        }

        String time;
        if (minutes >= 60) {
            int hours = minutes / 60;
            int rest = minutes % 60;
            time = rest == 0 ? hours + "h" : hours + "h" + String.format("%02dm", rest);
        } else {
            time = minutes + "m";
        }

        return "FULL " + time;
    }
}
