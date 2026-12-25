package one.ruri.superflight.client.ui.keybind;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.flight.input.BindLabels;

final class KeyBindViews {
    static final int[] PRESS_OPTIONS = new int[] {2, 3, 4, 5};
    static final int[] INTERVAL_OPTIONS = new int[] {150, 250, 400, 600};

    private KeyBindViews() {}

    static void renderChoose(GuiGraphicsExtractor graphics, Font font, float cx, float cy, int mouseX, int mouseY) {
        KeyBindStyle.drawText(
                graphics, font, "PICK A TYPE, THEN CAPTURE", cx + 16.0F, cy + 56.0F, 5.4F, KeyBindStyle.subColor());
        float x = cx + 16.0F;
        float w = 348.0F;
        float y = cy + 64.0F;
        KeyBindStyle.drawButton(graphics, font, x, y, w, 22.0F, "SINGLE KEY", false, mouseX, mouseY);
        KeyBindStyle.drawButton(graphics, font, x, y + 26.0F, w, 22.0F, "COMBO (HOLD SEVERAL)", false, mouseX, mouseY);
        KeyBindStyle.drawButton(
                graphics, font, x, y + 52.0F, w, 22.0F, "MULTI PRESS (COUNT + GAP)", false, mouseX, mouseY);
        KeyBindStyle.drawButton(graphics, font, x, y + 78.0F, w, 22.0F, "CLEAR BINDING", false, mouseX, mouseY);
    }

    static void renderMultiOptions(
            GuiGraphicsExtractor graphics,
            Font font,
            int presses,
            int interval,
            float cx,
            float cy,
            int mouseX,
            int mouseY) {
        KeyBindStyle.drawText(
                graphics, font, "MULTI PRESS SETUP", cx + 16.0F, cy + 58.0F, 6.4F, KeyBindStyle.accentColor());
        KeyBindStyle.drawText(graphics, font, "PRESSES:", cx + 16.0F, cy + 78.0F, 5.6F, KeyBindStyle.subColor());

        for (int i = 0; i < PRESS_OPTIONS.length; i++) {
            float x = cx + 74.0F + i * 46.0F;
            boolean selected = presses == PRESS_OPTIONS[i];
            KeyBindStyle.drawButton(
                    graphics,
                    font,
                    x,
                    cy + 66.0F,
                    40.0F,
                    16.0F,
                    String.valueOf(PRESS_OPTIONS[i]),
                    selected,
                    mouseX,
                    mouseY);
        }

        KeyBindStyle.drawText(graphics, font, "GAP:", cx + 16.0F, cy + 106.0F, 5.6F, KeyBindStyle.subColor());

        for (int i = 0; i < INTERVAL_OPTIONS.length; i++) {
            float x = cx + 74.0F + i * 62.0F;
            boolean selected = interval == INTERVAL_OPTIONS[i];
            KeyBindStyle.drawButton(
                    graphics, font, x, cy + 94.0F, 56.0F, 16.0F, INTERVAL_OPTIONS[i] + " ms", selected, mouseX, mouseY);
        }

        KeyBindStyle.drawButton(
                graphics, font, cx + 16.0F, cy + 126.0F, 150.0F, 22.0F, "RECORD KEY", true, mouseX, mouseY);
        KeyBindStyle.drawButton(graphics, font, cx + 174.0F, cy + 126.0F, 90.0F, 22.0F, "BACK", false, mouseX, mouseY);
    }

    static void renderCapture(
            GuiGraphicsExtractor graphics,
            Font font,
            int pendingType,
            List<Integer> comboOrder,
            int presses,
            int interval,
            float cx,
            float cy) {
        String hint;
        if (pendingType == 0) {
            hint = "PRESS A KEY, MOUSE BUTTON OR WHEEL";
        } else if (pendingType == 2) {
            hint = "PRESS THE KEY TO REPEAT";
        } else {
            hint = "HOLD THE COMBO, RELEASE TO SAVE";
        }

        KeyBindStyle.drawText(graphics, font, hint, cx + 16.0F, cy + 74.0F, 6.4F, KeyBindStyle.accentColor());
        if (pendingType == 1) {
            StringBuilder held = new StringBuilder();

            for (int token : comboOrder) {
                if (held.length() > 0) {
                    held.append(" + ");
                }

                held.append(BindLabels.label(token));
            }

            KeyBindStyle.drawText(
                    graphics,
                    font,
                    held.length() == 0 ? "(nothing held yet)" : held.toString(),
                    cx + 16.0F,
                    cy + 100.0F,
                    7.0F,
                    KeyBindStyle.titleColor());
        } else {
            KeyBindStyle.drawText(
                    graphics, font, "WAITING...", cx + 16.0F, cy + 100.0F, 6.0F, KeyBindStyle.hintColor());
        }

        if (pendingType == 2) {
            KeyBindStyle.drawText(
                    graphics,
                    font,
                    "SETUP: " + presses + " x / " + interval + " ms",
                    cx + 16.0F,
                    cy + 120.0F,
                    5.4F,
                    KeyBindStyle.subColor());
        }
    }
}
