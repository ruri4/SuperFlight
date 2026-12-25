package one.ruri.superflight.client.ui.panel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.operator.OperatorControls;

/** Core gauge, fuel/heat meters, and charge button column for page one. */
final class CoreColumn {
    private final PanelButtons buttons;

    CoreColumn(PanelButtons buttons) {
        this.buttons = buttons;
    }

    void coreColumn(GuiGraphicsExtractor graphics) {
        float x = 228.0F;
        float width = 214.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.1F, 0.16F), 8.0F)) {
            PanelParts.sectionHeader(x, 57.0F, width, "CORE", null);
            PanelDraw.popBlock();
        }

        float wrapTop = 73.0F;
        float centerX = x + width * 0.5F;
        float centerY = wrapTop + 66.0F;
        boolean available = SurvivalClientState.available();
        double fuelPercent = available ? SurvivalClientState.fuelPercent() : 0.0;
        double heatPercent = available ? SurvivalClientState.heatPercent() : 0.0;
        boolean offlineCore = SurvivalClientState.offline();
        float coreFlash = 0.5F + 0.5F * (float) Math.sin(PanelDraw.animSeconds() * 2.0F * 3.1415927F);
        int coreOfflineColor = Math.round(255.0F * (0.3F + 0.7F * coreFlash)) << 24 | 14232351;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.13F, 0.2F), 12.0F)) {
            if (PanelPalette.vanilla()) {
                CoreColumn.vanillaCore(centerX, centerY, fuelPercent, heatPercent, offlineCore, coreOfflineColor);
            } else {
                PanelRing.ticks(
                        graphics,
                        PanelDraw.sx(centerX),
                        PanelDraw.sy(centerY),
                        PanelDraw.sl(69.25F),
                        PanelDraw.sl(3.5F),
                        48,
                        0.7F,
                        offlineCore
                                ? PanelDraw.tint(coreOfflineColor)
                                : PanelDraw.tint(PanelPalette.tone().coreTick()));
                PanelRing.arc(
                        graphics,
                        PanelDraw.sx(centerX),
                        PanelDraw.sy(centerY),
                        PanelDraw.sl(61.25F),
                        PanelDraw.sl(5.5F),
                        offlineCore ? 1.0F : (float) heatPercent / 100.0F,
                        offlineCore ? PanelDraw.tint(coreOfflineColor) : PanelDraw.tint(PanelPalette.HEAT_SOFT),
                        offlineCore ? PanelDraw.tint(coreOfflineColor) : PanelDraw.tint(PanelPalette.HEAT),
                        offlineCore ? PanelDraw.tint(869870367) : PanelDraw.tint(PanelPalette.HEAT_TRACK));
                PanelRing.arc(
                        graphics,
                        PanelDraw.sx(centerX),
                        PanelDraw.sy(centerY),
                        PanelDraw.sl(54.5F),
                        PanelDraw.sl(7.0F),
                        offlineCore ? 1.0F : (float) fuelPercent / 100.0F,
                        offlineCore ? PanelDraw.tint(coreOfflineColor) : PanelDraw.tint(PanelPalette.BLUE),
                        offlineCore ? PanelDraw.tint(coreOfflineColor) : PanelDraw.tint(PanelPalette.BLUE_BRIGHT),
                        offlineCore
                                ? PanelDraw.tint(869870367)
                                : PanelDraw.tint(PanelPalette.tone().coreTrack()));
                PanelRing.disc(
                        graphics,
                        PanelDraw.sx(centerX),
                        PanelDraw.sy(centerY),
                        PanelDraw.sl(49.0F),
                        PanelDraw.tint(PanelPalette.tone().discTop()),
                        PanelDraw.tint(PanelPalette.tone().discBottom()),
                        offlineCore ? PanelDraw.tint(coreOfflineColor) : PanelDraw.tint(PanelPalette.LINE_BLUE),
                        1.0F);
                PanelDraw.textCenter(
                        PanelText.mk(SurvivalClientState.displayMk()),
                        centerX,
                        centerY + 10.0F,
                        18.0F,
                        PanelPalette.INK,
                        0.08F);
                PanelDraw.textCenter("MACH CORE", centerX, centerY + 20.5F, 5.4F, PanelPalette.MUTED, 0.28F);
                PanelDraw.textCenter(
                        SurvivalClientState.creative() ? "CREATIVE · FREE" : "SURVIVAL",
                        centerX,
                        centerY + 27.5F,
                        5.2F,
                        PanelPalette.BLUE,
                        0.2F);
            }

            PanelDraw.popBlock();
        }

        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.18F, 0.18F), 8.0F)) {
            boolean offline = SurvivalClientState.offline();
            boolean heatWarn = heatPercent >= 85.0;
            float y = wrapTop + 132.0F + 2.0F;
            float bannerHeight = 19.0F;
            int bannerBackground = offline
                    ? PanelPalette.tone().offlineBanner()
                    : (heatWarn ? PanelPalette.tone().heatBanner() : PanelPalette.PALE);
            int bannerAccent = offline ? PanelPalette.HEAT : (heatWarn ? PanelPalette.HEAT_SOFT : PanelPalette.BLUE);
            PanelDraw.fill(x, y, width, bannerHeight, bannerBackground);
            PanelDraw.fill(x, y, 2.0F, bannerHeight, bannerAccent);
            int stageMk = SurvivalClientState.displayMk();
            int stageIndex = Math.max(0, Math.min(5, stageMk - 1));
            if (stageMk >= 6 && !BorderDash.enabled()) {
                stageIndex = 4;
            }

            String stageValue = offline ? "OFFLINE" : PanelText.stage(stageIndex);
            int stageColor = offline ? PanelPalette.HEAT : (heatWarn ? PanelPalette.WARN : PanelPalette.BLUE);
            PanelDraw.text("ACTIVE STAGE", x + 10.0F, y + 11.6F, 5.6F, PanelPalette.MUTED, 0.18F);
            float labelWidth = PanelDraw.textWidth("ACTIVE STAGE", 5.6F, 0.18F);
            PanelDraw.text(stageValue, x + 10.0F + labelWidth + 7.0F, y + 12.2F, 8.6F, stageColor, 0.1F);
            y += bannerHeight + 7.0F;
            double fuel = available ? SurvivalClientState.fuel() : 0.0;
            double tank = available ? SurvivalClientState.tank() : 0.0;
            y = PanelParts.meter(
                            y,
                            x,
                            width,
                            "FUEL",
                            fuelPercent,
                            PanelText.num(fuel) + " / " + PanelText.num(tank) + " END.",
                            PanelText.num(fuel / 2.5) + " COAL BLOCKS",
                            false,
                            PanelPalette.BLUE,
                            PanelPalette.BLUE_BRIGHT)
                    + 6.0F;
            double heat = available ? SurvivalClientState.heat() : 0.0;
            double cap = available ? SurvivalClientState.cap() : 0.0;
            double cooling = SurvivalRules.coolingRate(SurvivalClientState.displayLevel(1));
            String heatDetail = "DRAIN IN " + String.format("%.1f", cap / cooling / 60.0) + " MIN · COOLING "
                    + String.format("%.2f", cooling) + " U/S";
            y = PanelParts.meter(
                            y,
                            x,
                            width,
                            "HEAT",
                            heatPercent,
                            PanelText.num(heat) + " / " + PanelText.num(cap) + " END.",
                            heatDetail,
                            heatWarn,
                            PanelPalette.HEAT,
                            PanelPalette.HEAT_SOFT)
                    + 6.0F;
            boolean free = SurvivalClientState.creative() || !SurvivalClientState.survivalActive();
            String coreState = free ? "FREE" : (offline ? "OFFLINE" : (heatWarn ? "OVERHEAT WARN" : "ONLINE"));
            int coreStateColor = free
                    ? PanelPalette.BLUE
                    : (offline ? PanelPalette.HEAT : (heatWarn ? PanelPalette.WARN : PanelPalette.OK));
            y = PanelParts.statusRow(y, x, width, "CORE STATE", coreState, coreStateColor);
            boolean full = available && fuel >= tank - 0.05;
            boolean flying = Minecraft.getInstance().player != null
                    && Minecraft.getInstance().player.isFallFlying();
            String chargeState = offline ? "OFFLINE" : (full ? "TANK FULL" : (flying ? "IN FLIGHT" : "LANDED"));
            int chargeStateColor = offline
                    ? PanelPalette.HEAT
                    : (full ? PanelPalette.MUTED : (flying ? PanelPalette.WARN : PanelPalette.INK2));
            y = PanelParts.statusRow(y, x, width, "CHARGE WHEN", chargeState, chargeStateColor);
            boolean canCharge = SurvivalClientState.survivalActive()
                    && !SurvivalClientState.creative()
                    && SurvivalClientState.hasCore()
                    && !full
                    && !offline;
            if (PanelParts.operatorMode()) {
                this.buttons.primaryButton(
                        x,
                        y + 7.0F,
                        width,
                        21.0F,
                        "REFILL + COOL",
                        6.4F,
                        OperatorControls.REFILL,
                        SurvivalClientState.hasCore());
            } else {
                this.buttons.primaryButton(x, y + 7.0F, width, 21.0F, "CHARGE", 6.4F, 5, canCharge);
            }
            PanelDraw.popBlock();
        }
    }

    private static void vanillaCore(
            float centerX, float centerY, double fuelPercent, double heatPercent, boolean offline, int offlineColor) {
        float width = 144.0F;
        float height = 118.0F;
        float x = centerX - width * 0.5F;
        float top = centerY - height * 0.5F;
        PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        PanelDraw.fill(x + 1.0F, top + 1.0F, width - 2.0F, 2.0F, -11908534);
        int mkColor = offline ? offlineColor : PanelPalette.INK;
        PanelDraw.textCenter(
                PanelText.mk(SurvivalClientState.displayMk()), centerX, top + 30.0F, 18.0F, mkColor, 0.06F);
        PanelDraw.textCenter("MACH CORE", centerX, top + 43.0F, 5.8F, PanelPalette.MUTED, 0.18F);
        PanelDraw.textCenter(
                SurvivalClientState.creative() ? "CREATIVE · FREE" : "SURVIVAL",
                centerX,
                top + 53.0F,
                5.4F,
                offline ? offlineColor : PanelPalette.BLUE,
                0.12F);
        float barX = centerX - 58.0F;
        float barW = 116.0F;
        PanelDraw.text("FUEL", barX, top + 68.0F, 5.6F, PanelPalette.MUTED, 0.1F);
        PanelDraw.textRight(PanelText.percent(fuelPercent), barX + barW, top + 68.0F, 5.6F, PanelPalette.INK2, 0.03F);
        PanelShapes.inset(barX - 1.0F, top + 71.0F, barW + 2.0F, 7.0F);
        PanelShapes.bar(
                barX,
                top + 72.0F,
                barW,
                5.0F,
                (float) fuelPercent / 100.0F,
                PanelPalette.BAR_TRACK,
                PanelPalette.BLUE_BRIGHT,
                PanelPalette.BLUE);
        PanelDraw.text("HEAT", barX, top + 86.0F, 5.6F, PanelPalette.MUTED, 0.1F);
        PanelDraw.textRight(PanelText.percent(heatPercent), barX + barW, top + 86.0F, 5.6F, PanelPalette.INK2, 0.03F);
        PanelShapes.inset(barX - 1.0F, top + 89.0F, barW + 2.0F, 7.0F);
        PanelShapes.bar(
                barX,
                top + 90.0F,
                barW,
                5.0F,
                (float) heatPercent / 100.0F,
                PanelPalette.BAR_TRACK,
                PanelPalette.HEAT,
                PanelPalette.HEAT_SOFT);
        if (offline) {
            PanelShapes.hline(barX - 1.0F, top + 99.0F, barW + 2.0F, -16777216);
            PanelDraw.textCenter("OFFLINE", centerX, top + 112.0F, 6.4F, offlineColor, 0.16F);
        }
    }
}
