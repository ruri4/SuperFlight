package one.ruri.superflight.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.config.client.HudSettings;

public final class FlightLogPage {
    private static final float LEFT_X = 14.0F;
    private static final float RIGHT_X = 366.0F;
    private static final float COL_W = 340.0F;
    private static final float TOP = 57.0F;

    private FlightLogPage() {}

    public static void render(GuiGraphicsExtractor graphics) {
        float y = 57.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.02F, 0.18F), 8.0F)) {
            header(14.0F, y, 340.0F, "FLIGHT LOG", "SURVIVES DEATH");
            PanelDraw.popBlock();
        }

        float statsTop = y + 16.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.06F, 0.18F), 8.0F)) {
            bigStat(14.0F, statsTop, 166.0F, "TOTAL TIME", duration(SurvivalClientState.flightTicks()), "");
            bigStat(188.0F, statsTop, 166.0F, "TOTAL DISTANCE", PanelText.num(SurvivalClientState.distanceKm()), "km");
            bigStat(
                    14.0F,
                    statsTop + 46.0F,
                    166.0F,
                    "TOP SPEED",
                    PanelText.num(HudSettings.displaySpeed(SurvivalClientState.maxSpeedKmh())),
                    HudSettings.speedUnitLabel());
            bigStat(
                    188.0F,
                    statsTop + 46.0F,
                    166.0F,
                    "TOP ALTITUDE",
                    PanelText.num(SurvivalClientState.maxAltitude()),
                    "m");
            PanelDraw.popBlock();
        }

        float stageTop = statsTop + 92.0F + 10.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.1F, 0.18F), 8.0F)) {
            header(14.0F, stageTop, 340.0F, "TIME PER STAGE", null);
            long longest = 0L;

            for (int i = 0; i < 6; i++) {
                longest = Math.max(longest, SurvivalClientState.stageTicks(i));
            }

            for (int i = 0; i < 6; i++) {
                long ticks = SurvivalClientState.stageTicks(i);
                logBar(
                        14.0F,
                        stageTop + 16.0F + i * 23.0F,
                        340.0F,
                        PanelText.stage(i),
                        duration(ticks),
                        longest <= 0L ? 0.0F : (float) ticks / (float) longest);
            }

            PanelDraw.popBlock();
        }

        float rightY = 73.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.08F, 0.18F), 8.0F)) {
            header(366.0F, 57.0F, 340.0F, "COUNTERS", null);
            String[][] counters = new String[][] {
                {"OVERDRIVE", count(0)},
                {"BORDER JUMPS", count(1)},
                {"OVERHEATS", count(2)},
                {"CRASHES", count(3)},
                {"UPGRADES", count(4)},
                {"CORES LOST", count(5)},
                {"CHARGES", count(6)},
                {"FLIGHTS", count(7)},
                {"FUEL CHARGED", PanelText.num(SurvivalClientState.fuelCharged()) + " END."},
                {"FUEL BURNED", PanelText.num(SurvivalClientState.fuelBurned()) + " END."},
                {"LONGEST FLIGHT", duration(SurvivalClientState.maxSessionTicks())},
                {
                    "AVERAGE SPEED",
                    PanelText.num(HudSettings.displaySpeed(SurvivalClientState.averageSpeedKmh())) + " "
                            + HudSettings.speedUnitLabel()
                }
            };
            float columnWidth = 170.0F;

            for (int i = 0; i < counters.length; i++) {
                float x = 366.0F + i % 2 * columnWidth;
                float rowTop = rightY + i / 2 * 12.0F;
                counterRow(x, rowTop, columnWidth - 10.0F, counters[i][0], counters[i][1]);
            }

            PanelDraw.popBlock();
        }

        float recordTop = rightY + 72.0F + 10.0F;
        if (PanelDraw.pushBlock(PanelDraw.pageBlock(0.12F, 0.18F), 8.0F)) {
            header(366.0F, recordTop, 340.0F, "RECORDS", null);
            long firstDay = SurvivalClientState.firstFlightDay();
            String first = firstDay < 0L ? "NEVER" : "DAY " + (firstDay / 24000L + 1L);
            int stageIndex = currentStageIndex();
            String[][] records = new String[][] {
                {"FIRST FLIGHT", first},
                {"CURRENT MK", PanelText.mk(SurvivalClientState.displayMk())},
                {"CURRENT STAGE", PanelText.stage(stageIndex)},
                {
                    "CORE",
                    SurvivalClientState.hasCore() ? (SurvivalClientState.offline() ? "OFFLINE" : "ONLINE") : "NOT WORN"
                }
            };

            for (int i = 0; i < records.length; i++) {
                counterRow(366.0F, recordTop + 16.0F + i * 13.0F, 340.0F, records[i][0], records[i][1]);
            }

            PanelDraw.popBlock();
        }
    }

    private static int currentStageIndex() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return 0;
        }

        if (!player.isFallFlying()) {
            return 0;
        }

        return switch (FlightState.current().stage()) {
            case 1 -> 2;
            case 2 -> 3;
            case 3 -> 4;
            default -> 1;
        };
    }

    private static void header(float x, float top, float width, String label, String right) {
        float pixelSize = 6.5F;
        float tracking = 0.28F;
        PanelDraw.text(label, x, top + pixelSize * 0.92F, pixelSize, PanelPalette.MUTED, tracking);
        float left = x + PanelDraw.textWidth(label, pixelSize, tracking) + 6.0F;
        float rightEdge = x + width - 4.0F;
        if (right != null) {
            PanelDraw.textRight(right, x + width, top + 5.98F, 6.5F, PanelPalette.FAINT, 0.14F);
            rightEdge -= PanelDraw.textWidth(right, 6.5F, 0.14F) + 6.0F;
        }

        if (rightEdge > left) {
            PanelShapes.hline(left, top + pixelSize * 0.55F, rightEdge - left, PanelPalette.LINE);
        }
    }

    private static void bigStat(float x, float top, float width, String label, String value, String unit) {
        PanelShapes.box(x, top, width, 40.0F, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        PanelDraw.text(label, x + 8.0F, top + 11.0F, 5.3F, PanelPalette.MUTED, 0.18F);
        float valueWidth = PanelDraw.textWidth(value, 16.0F, 0.02F);
        PanelDraw.text(value, x + 8.0F, top + 32.0F, 16.0F, PanelPalette.INK, 0.02F);
        if (!unit.isEmpty()) {
            PanelDraw.text(unit, x + 8.0F + valueWidth + 3.0F, top + 32.0F, 6.0F, PanelPalette.MUTED, 0.06F);
        }
    }

    private static void logBar(float x, float top, float width, String label, String value, float ratio) {
        PanelDraw.text(label, x, top + 6.0F, 5.9F, PanelPalette.MUTED, 0.05F);
        PanelDraw.textRight(value, x + width, top + 6.0F, 6.2F, PanelPalette.INK2, 0.05F);
        PanelDraw.fill(x, top + 10.0F, width, 3.0F, PanelPalette.TRACK_SOFT);
        float clamped = Math.max(0.0F, Math.min(1.0F, ratio));
        if (clamped > 0.002F) {
            PanelShapes.bar(
                    x,
                    top + 10.0F,
                    width * clamped,
                    3.0F,
                    1.0F,
                    PanelPalette.TRACK_SOFT,
                    PanelPalette.BLUE_BRIGHT,
                    PanelPalette.BLUE);
        }
    }

    private static void counterRow(float x, float top, float width, String label, String value) {
        PanelDraw.text(label, x, top + 9.0F, 6.0F, PanelPalette.MUTED, 0.05F);
        PanelDraw.textRight(value, x + width, top + 9.0F, 6.4F, PanelPalette.INK2, 0.05F);
        dottedLine(x, top + 11.5F, width, PanelPalette.LINE);
    }

    private static void dottedLine(float x, float y, float width, int color) {
        float step = 3.0F;

        for (float cursor = 0.0F; cursor < width; cursor += step) {
            PanelDraw.fill(x + cursor, y, Math.min(1.5F, width - cursor), 0.6F, color);
        }
    }

    private static float noteHeight() {
        return 37.0F;
    }

    private static void note(float x, float top, float width, float height) {
        PanelShapes.box(x, top, width, height, 0.0F, PanelPalette.CARD, PanelPalette.LINE, 1.0F);
        PanelDraw.fill(x, top, 2.0F, height, PanelPalette.BLUE_BRIGHT);
        PanelDraw.text("ABOUT THE LOG", x + 8.0F, top + 12.0F, 5.4F, PanelPalette.INK2, 0.2F);
        String body = "The log follows the pilot through death; on a server every pilot keeps their own.";
        PanelDraw.text(body, x + 8.0F, top + 23.0F, 5.8F, PanelPalette.MUTED, 0.02F);
    }

    private static String count(int index) {
        return String.valueOf(SurvivalClientState.counter(index));
    }

    public static String duration(long ticks) {
        long seconds = Math.max(0L, ticks / 20L);
        if (seconds < 60L) {
            return seconds + " s";
        }

        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return minutes + " m";
        }

        long hours = minutes / 60L;
        long rest = minutes % 60L;
        return hours + " h " + String.format("%02d", rest) + " m";
    }
}
