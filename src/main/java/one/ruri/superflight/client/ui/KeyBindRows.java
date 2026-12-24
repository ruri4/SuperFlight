package one.ruri.superflight.client.ui;

import java.util.List;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.flight.BindLabels;
import one.ruri.superflight.client.flight.MachBinds;

/** Key binding and flight axis rows for the settings page. */
final class KeyBindRows {
    private static final String[] AXIS_MIRROR = new String[] {"mousePitch", "mouseRoll", "mouseYaw", "mouseThrottle"};

    private KeyBindRows() {}

    static void keyBinds(float boxX, float top, float width, List<PanelHit> hits) {
        float columnWidth = width / 3.0F;
        int[] actions = {
            MachBinds.PANEL,
            MachBinds.BOOST,
            MachBinds.AUTOPILOT,
            MachBinds.SPEED_LOCK,
            MachBinds.CAM_DISTANCE,
            MachBinds.DOWNSHIFT
        };

        for (int i = 0; i < actions.length; i++) {
            int action = actions[i];
            float x = boxX + i % 3 * columnWidth;
            float rowTop = top + i / 3 * 18.0F;
            PanelDraw.text(BindLabels.name(action), x + 9.0F, rowTop + 13.0F, 6.0F, PanelPalette.INK2, 0.05F);
            String text = BindLabels.describe(action);
            float chipWidth = Math.max(52.0F, PanelDraw.textWidth(text, 5.4F, 0.06F) + 12.0F);
            float chipX = x + columnWidth - 9.0F - chipWidth;
            PanelShapes.box(
                    chipX, rowTop + 2.0F, chipWidth, 15.0F, 0.0F, PanelPalette.SURFACE, PanelPalette.LINE_BLUE, 1.0F);
            PanelDraw.textCenter(text, chipX + chipWidth * 0.5F, rowTop + 12.0F, 5.4F, PanelPalette.INK2, 0.06F);
            hits.add(new PanelHit(chipX, rowTop + 2.0F, chipWidth, 15.0F, () -> {
                PanelSounds.click();
                Minecraft mc = Minecraft.getInstance();
                mc.gui.setScreen(new KeyBindScreen(action, mc.gui.screen()));
            }));
        }
    }

    static void flightBinds(float boxX, float top, float width, List<PanelHit> hits) {
        for (int axis = 0; axis < 4; axis++) {
            int a = axis;
            float rowTop = top + axis * 2.0F * 18.0F;
            PanelDraw.text(axisName(axis), boxX + 9.0F, rowTop + 12.0F, 6.0F, PanelPalette.INK2, 0.05F);
            String spec = mouseAxis(axis);
            char mode = spec.isEmpty() ? ' ' : spec.charAt(spec.length() - 1);
            boolean inverted = spec.startsWith("-");
            float chipW = 18.0F;
            float gap = 3.0F;
            float invertW = 32.0F;
            float total = 3.0F * chipW + 2.0F * gap + 6.0F + invertW;
            float x0 = boxX + width - 9.0F - total;
            PanelDraw.text("MOUSE", x0 - 44.0F, rowTop + 12.0F, 5.2F, PanelPalette.MUTED, 0.05F);
            char[] modes = new char[] {' ', 'X', 'Y'};
            String[] labels = new String[] {"OFF", "X", "Y"};

            for (int i = 0; i < 3; i++) {
                int choice = i;
                float x = x0 + i * (chipW + gap);
                axisChip(x, rowTop + 2.0F, chipW, labels[i], mode == modes[i], hits, () -> {
                    String next = choice == 0 ? "" : (choice == 1 ? "X" : "Y");
                    if (inverted && choice != 0) {
                        next = "-" + next;
                    }

                    setMouseAxis(a, next);
                });
            }

            float invX = x0 + 3.0F * chipW + 2.0F * gap + 6.0F;
            axisChip(invX, rowTop + 2.0F, invertW, "INV", inverted, hits, () -> {
                if (!spec.isEmpty()) {
                    setMouseAxis(a, inverted ? spec.substring(1) : "-" + spec);
                }
            });
            float chipTop = rowTop + 18.0F + 1.0F;
            float bindW = (width - 18.0F - 6.0F) * 0.5F;
            bindChip(boxX + 9.0F, chipTop, bindW, axisPosAction(axis), axisPosLabel(axis), hits);
            bindChip(boxX + 9.0F + bindW + 6.0F, chipTop, bindW, axisNegAction(axis), axisNegLabel(axis), hits);
        }
    }

    private static void axisChip(
            float x, float y, float width, String label, boolean selected, List<PanelHit> hits, Runnable action) {
        boolean hover = PanelDraw.inside(x, y, width, 15.0F);
        PanelShapes.box(
                x,
                y,
                width,
                15.0F,
                2.0F,
                selected ? PanelPalette.BLUE : (hover ? PanelPalette.PALE : PanelPalette.SURFACE),
                selected ? PanelPalette.BLUE : PanelPalette.LINE_BLUE,
                1.0F);
        PanelDraw.textCenter(label, x + width * 0.5F, y + 10.5F, 5.0F, selected ? -1 : PanelPalette.INK2, 0.04F);
        hits.add(new PanelHit(x, y, width, 15.0F, () -> {
            PanelSounds.click();
            action.run();
        }));
    }

    private static void bindChip(float x, float y, float width, int action, String dir, List<PanelHit> hits) {
        boolean hover = PanelDraw.inside(x, y, width, 15.0F);
        PanelShapes.box(
                x,
                y,
                width,
                15.0F,
                0.0F,
                hover ? PanelPalette.PALE : PanelPalette.SURFACE,
                PanelPalette.LINE_BLUE,
                1.0F);
        String text = dir + ": " + BindLabels.describe(action);
        PanelDraw.text(text, x + 6.0F, y + 10.6F, 5.2F, PanelPalette.INK2, 0.04F);
        hits.add(new PanelHit(x, y, width, 15.0F, () -> {
            PanelSounds.click();
            Minecraft mc = Minecraft.getInstance();
            mc.gui.setScreen(new KeyBindScreen(action, mc.gui.screen()));
        }));
    }

    private static String axisName(int axis) {
        return switch (axis) {
            case 0 -> "PITCH";
            case 1 -> "ROLL";
            case 2 -> "YAW";
            default -> "THROTTLE";
        };
    }

    private static String axisPosLabel(int axis) {
        return switch (axis) {
            case 0 -> "NOSE DN";
            case 1 -> "ROLL R";
            case 2 -> "YAW L";
            default -> "UP";
        };
    }

    private static String axisNegLabel(int axis) {
        return switch (axis) {
            case 0 -> "NOSE UP";
            case 1 -> "ROLL L";
            case 2 -> "YAW R";
            default -> "DOWN";
        };
    }

    private static int axisPosAction(int axis) {
        return switch (axis) {
            case 0 -> 5;
            case 1 -> 7;
            case 2 -> 9;
            default -> 11;
        };
    }

    private static int axisNegAction(int axis) {
        return switch (axis) {
            case 0 -> 6;
            case 1 -> 8;
            case 2 -> 10;
            default -> 12;
        };
    }

    private static String mouseAxis(int axis) {
        if (!FxConfig.SPEC.isLoaded()) {
            return axis == 0 ? "Y" : (axis == 1 ? "X" : "");
        }

        return switch (axis) {
            case 0 -> (String) FxConfig.BIND_PITCH_MOUSE.get();
            case 1 -> (String) FxConfig.BIND_ROLL_MOUSE.get();
            case 2 -> (String) FxConfig.BIND_YAW_MOUSE.get();
            default -> (String) FxConfig.BIND_THROTTLE_MOUSE.get();
        };
    }

    private static void setMouseAxis(int axis, String spec) {
        if (FxConfig.SPEC.isLoaded()) {
            switch (axis) {
                case 0:
                    FxConfig.setValue(FxConfig.BIND_PITCH_MOUSE, spec);
                    break;
                case 1:
                    FxConfig.setValue(FxConfig.BIND_ROLL_MOUSE, spec);
                    break;
                case 2:
                    FxConfig.setValue(FxConfig.BIND_YAW_MOUSE, spec);
                    break;
                default:
                    FxConfig.setValue(FxConfig.BIND_THROTTLE_MOUSE, spec);
            }

            FxConfig.saveClient();
        }
    }
}
