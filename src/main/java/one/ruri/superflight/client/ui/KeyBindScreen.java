package one.ruri.superflight.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.flight.BindLabels;
import one.ruri.superflight.client.flight.BindStore;
import one.ruri.superflight.client.flight.MachBinds;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.hud.UiSkin;

public final class KeyBindScreen extends Screen {
    private static final int[] PRESS_OPTIONS = new int[] {2, 3, 4, 5};
    private static final int[] INTERVAL_OPTIONS = new int[] {150, 250, 400, 600};
    private final int action;
    private final Screen parent;
    private final boolean axisOnly;
    private int step;
    private int pendingType = -1;
    private int presses = 3;
    private int interval = 250;
    private final Set<Integer> comboDown = new LinkedHashSet<>();
    private final List<Integer> comboOrder = new ArrayList<>();

    public KeyBindScreen(int action, Screen parent) {
        super(Component.literal("Key Binding"));
        this.action = action;
        this.parent = parent;
        BindStore.ensureLoaded();
        this.axisOnly = MachBinds.isAxisAction(action);
        if (this.axisOnly) {
            this.step = 1;
            this.pendingType = 0;
        }
    }

    public boolean isPauseScreen() {
        return true;
    }

    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private float cardX() {
        return this.width / 2.0F - 190.0F;
    }

    private float cardY() {
        return this.height / 2.0F - 96.0F;
    }

    private boolean inside(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private boolean vanilla() {
        return UiSkin.vanilla();
    }

    private static int pick(int mach, int dark, int vanilla) {
        return switch (UiSkin.style()) {
            case MACH -> mach;
            case MACH_DARK -> dark;
            case VANILLA -> vanilla;
        };
    }

    private float textWidth(String text, float size) {
        return this.vanilla() ? this.font.width(text) * size / 8.0F : MsdfFont.width(text, size);
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, float x, float baseline, float size, int color) {
        if (text != null && !text.isEmpty()) {
            if (this.vanilla()) {
                float glyphScale = size / 8.0F;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x, baseline - size * 0.82F);
                graphics.pose().scale(glyphScale, glyphScale);
                graphics.text(this.font, text, 0, 0, color, true);
                graphics.pose().popMatrix();
            } else {
                MsdfFont.draw(graphics, text, x, baseline, size, color);
            }
        }
    }

    private void drawButton(
            GuiGraphicsExtractor graphics,
            float x,
            float y,
            float w,
            float h,
            String label,
            boolean primary,
            int mouseX,
            int mouseY) {
        boolean hover = this.inside(mouseX, mouseY, x, y, w, h);
        if (this.vanilla()) {
            int fill = primary ? (hover ? -10575030 : -11630020) : (hover ? -6250336 : -7631989);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), fill);
            int light = !primary && !hover ? -4144960 : -1;
            int dark = -11908534;
            graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, light);
            graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), light);
            graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), dark);
            graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), dark);
            outline(graphics, x, y, w, h, -16777216);
            if (hover && !primary) {
                outline(graphics, x, y, w, h, -1);
            }

            float textWidth = this.textWidth(label, 6.0F);
            this.drawText(graphics, label, x + w / 2.0F - textWidth / 2.0F, y + h / 2.0F + 5.0F, 6.0F, -1);
        } else {
            boolean lit = primary || hover;
            int fill = UiSkin.dark() ? (lit ? 0xFF1B3044 : 0xFF172636) : (lit ? -1379329 : -1);
            int border = UiSkin.dark() ? 0xFF35587A : -6307616;
            int labelColor = lit ? this.accentColor() : (UiSkin.dark() ? 0xFFC3D3E0 : -14732473);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), fill);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, border);
            graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), border);
            graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), border);
            graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), border);
            this.drawText(
                    graphics,
                    label,
                    x + w / 2.0F - this.textWidth(label, 6.0F) / 2.0F,
                    y + h / 2.0F + 5.0F,
                    6.0F,
                    labelColor);
        }
    }

    private static void outline(GuiGraphicsExtractor graphics, float x, float y, float w, float h, int color) {
        graphics.fill((int) x, (int) y, (int) (x + w), (int) y + 1, color);
        graphics.fill((int) x, (int) (y + h) - 1, (int) (x + w), (int) (y + h), color);
        graphics.fill((int) x, (int) y, (int) x + 1, (int) (y + h), color);
        graphics.fill((int) (x + w) - 1, (int) y, (int) (x + w), (int) (y + h), color);
    }

    private int cardBackground() {
        return pick(-525314, 0xFF111C28, -535818224);
    }

    private int cardBorder() {
        return pick(-8476984, 0xFF35587A, -16777216);
    }

    private int titleColor() {
        return pick(-15322550, 0xFFEAF2F9, -1513240);
    }

    private int subColor() {
        return pick(-10848880, 0xFF8CA3B7, -5197648);
    }

    private int accentColor() {
        return pick(-14395720, 0xFF5BA8E5, 0xFF000000 | UiSkin.mainRgb() & 16777215);
    }

    private int hintColor() {
        return pick(-8744022, 0xFF6F879D, -7434610);
    }

    private int scrimColor() {
        return pick(1711276032, 0x8C000000, -1341124592);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        boolean vanilla = this.vanilla();
        graphics.fill(0, 0, this.width, this.height, this.scrimColor());
        float cx = this.cardX();
        float cy = this.cardY();
        graphics.fill((int) cx, (int) cy, (int) cx + 380, (int) cy + 192, this.cardBackground());
        if (vanilla) {
            graphics.fill((int) cx, (int) cy, (int) cx + 380, (int) cy + 1, -6645094);
            graphics.fill((int) cx, (int) cy, (int) cx + 1, (int) cy + 192, -6645094);
            graphics.fill((int) cx, (int) cy + 191, (int) cx + 380, (int) cy + 192, -12961222);
            graphics.fill((int) cx + 379, (int) cy, (int) cx + 380, (int) cy + 192, -12961222);
            outline(graphics, cx, cy, 380.0F, 192.0F, -16777216);
        } else {
            graphics.fill((int) cx, (int) cy, (int) cx + 380, (int) cy + 1, this.cardBorder());
            graphics.fill((int) cx, (int) cy + 191, (int) cx + 380, (int) cy + 192, this.cardBorder());
            graphics.fill((int) cx, (int) cy, (int) cx + 1, (int) cy + 192, this.cardBorder());
            graphics.fill((int) cx + 379, (int) cy, (int) cx + 380, (int) cy + 192, this.cardBorder());
        }

        this.drawText(graphics, BindLabels.name(this.action), cx + 16.0F, cy + 22.0F, 8.0F, this.titleColor());
        this.drawText(
                graphics, "NOW: " + BindLabels.describe(this.action), cx + 16.0F, cy + 36.0F, 5.6F, this.subColor());
        switch (this.step) {
            case 0:
                this.renderChoose(graphics, cx, cy, mouseX, mouseY);
                break;
            case 2:
                this.renderMultiOptions(graphics, cx, cy, mouseX, mouseY);
                break;
            default:
                this.renderCapture(graphics, cx, cy);
        }

        this.drawText(
                graphics,
                this.axisOnly ? "DELETE CLEAR · ESC BACK" : "ESC BACK",
                cx + 16.0F,
                cy + 184.0F,
                5.0F,
                this.hintColor());
    }

    private void renderChoose(GuiGraphicsExtractor graphics, float cx, float cy, int mouseX, int mouseY) {
        this.drawText(graphics, "PICK A TYPE, THEN CAPTURE", cx + 16.0F, cy + 56.0F, 5.4F, this.subColor());
        float x = cx + 16.0F;
        float w = 348.0F;
        float y = cy + 64.0F;
        this.drawButton(graphics, x, y, w, 22.0F, "SINGLE KEY", false, mouseX, mouseY);
        this.drawButton(graphics, x, y + 26.0F, w, 22.0F, "COMBO (HOLD SEVERAL)", false, mouseX, mouseY);
        this.drawButton(graphics, x, y + 52.0F, w, 22.0F, "MULTI PRESS (COUNT + GAP)", false, mouseX, mouseY);
        this.drawButton(graphics, x, y + 78.0F, w, 22.0F, "CLEAR BINDING", false, mouseX, mouseY);
    }

    private void renderMultiOptions(GuiGraphicsExtractor graphics, float cx, float cy, int mouseX, int mouseY) {
        this.drawText(graphics, "MULTI PRESS SETUP", cx + 16.0F, cy + 58.0F, 6.4F, this.accentColor());
        this.drawText(graphics, "PRESSES:", cx + 16.0F, cy + 78.0F, 5.6F, this.subColor());

        for (int i = 0; i < PRESS_OPTIONS.length; i++) {
            float x = cx + 74.0F + i * 46.0F;
            boolean selected = this.presses == PRESS_OPTIONS[i];
            this.drawButton(
                    graphics, x, cy + 66.0F, 40.0F, 16.0F, String.valueOf(PRESS_OPTIONS[i]), selected, mouseX, mouseY);
        }

        this.drawText(graphics, "GAP:", cx + 16.0F, cy + 106.0F, 5.6F, this.subColor());

        for (int i = 0; i < INTERVAL_OPTIONS.length; i++) {
            float x = cx + 74.0F + i * 62.0F;
            boolean selected = this.interval == INTERVAL_OPTIONS[i];
            this.drawButton(
                    graphics, x, cy + 94.0F, 56.0F, 16.0F, INTERVAL_OPTIONS[i] + " ms", selected, mouseX, mouseY);
        }

        this.drawButton(graphics, cx + 16.0F, cy + 126.0F, 150.0F, 22.0F, "RECORD KEY", true, mouseX, mouseY);
        this.drawButton(graphics, cx + 174.0F, cy + 126.0F, 90.0F, 22.0F, "BACK", false, mouseX, mouseY);
    }

    private void renderCapture(GuiGraphicsExtractor graphics, float cx, float cy) {
        String hint;
        if (this.pendingType == 0) {
            hint = "PRESS A KEY, MOUSE BUTTON OR WHEEL";
        } else if (this.pendingType == 2) {
            hint = "PRESS THE KEY TO REPEAT";
        } else {
            hint = "HOLD THE COMBO, RELEASE TO SAVE";
        }

        this.drawText(graphics, hint, cx + 16.0F, cy + 74.0F, 6.4F, this.accentColor());
        if (this.pendingType == 1) {
            StringBuilder held = new StringBuilder();

            for (int token : this.comboOrder) {
                if (held.length() > 0) {
                    held.append(" + ");
                }

                held.append(BindLabels.label(token));
            }

            this.drawText(
                    graphics,
                    held.length() == 0 ? "(nothing held yet)" : held.toString(),
                    cx + 16.0F,
                    cy + 100.0F,
                    7.0F,
                    this.titleColor());
        } else {
            this.drawText(graphics, "WAITING...", cx + 16.0F, cy + 100.0F, 6.0F, this.hintColor());
        }

        if (this.pendingType == 2) {
            this.drawText(
                    graphics,
                    "SETUP: " + this.presses + " x / " + this.interval + " ms",
                    cx + 16.0F,
                    cy + 120.0F,
                    5.4F,
                    this.subColor());
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        float cx = this.cardX();
        float cy = this.cardY();
        if (this.step == 0) {
            float x = cx + 16.0F;
            float w = 348.0F;
            float y = cy + 64.0F;
            if (this.inside(mouseX, mouseY, x, y, w, 22.0F)) {
                this.startCapture(0);
                return true;
            } else if (this.inside(mouseX, mouseY, x, y + 26.0F, w, 22.0F)) {
                this.startCapture(1);
                return true;
            } else if (this.inside(mouseX, mouseY, x, y + 52.0F, w, 22.0F)) {
                this.step = 2;
                PanelSounds.click();
                return true;
            } else if (this.inside(mouseX, mouseY, x, y + 78.0F, w, 22.0F)) {
                MachBinds.clear(this.action);
                PanelSounds.ok();
                this.onClose();
                return true;
            } else {
                return super.mouseClicked(event, doubleClick);
            }
        } else if (this.step == 2) {
            for (int i = 0; i < PRESS_OPTIONS.length; i++) {
                if (this.inside(mouseX, mouseY, cx + 74.0F + i * 46.0F, cy + 66.0F, 40.0F, 16.0F)) {
                    this.presses = PRESS_OPTIONS[i];
                    PanelSounds.switchValue();
                    return true;
                }
            }

            for (int i = 0; i < INTERVAL_OPTIONS.length; i++) {
                if (this.inside(mouseX, mouseY, cx + 74.0F + i * 62.0F, cy + 94.0F, 56.0F, 16.0F)) {
                    this.interval = INTERVAL_OPTIONS[i];
                    PanelSounds.switchValue();
                    return true;
                }
            }

            if (this.inside(mouseX, mouseY, cx + 16.0F, cy + 126.0F, 150.0F, 22.0F)) {
                this.startCapture(2);
                return true;
            } else if (this.inside(mouseX, mouseY, cx + 174.0F, cy + 126.0F, 90.0F, 22.0F)) {
                this.step = 0;
                PanelSounds.click();
                return true;
            } else {
                return super.mouseClicked(event, doubleClick);
            }
        } else if (button > 0) {
            int token = BindStore.mouseToken(button);
            if (this.pendingType == 0) {
                MachBinds.bindSingle(this.action, token);
                this.finish();
                return true;
            }

            if (this.pendingType == 2) {
                MachBinds.bindMulti(this.action, token, this.presses, this.interval);
                this.finish();
                return true;
            }

            if (!this.comboDown.contains(token)) {
                this.comboDown.add(token);
                this.comboOrder.add(token);
            }

            return true;
        } else {
            return super.mouseClicked(event, doubleClick);
        }
    }

    private void startCapture(int type) {
        this.pendingType = type;
        this.step = 1;
        this.comboDown.clear();
        this.comboOrder.clear();
        PanelSounds.click();
    }

    private void finish() {
        PanelSounds.ok();
        this.onClose();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == InputConstants.KEY_ESCAPE) {
            if (this.step == 1 && !this.axisOnly) {
                this.step = this.pendingType == 2 ? 2 : 0;
                this.pendingType = -1;
                this.comboDown.clear();
                this.comboOrder.clear();
                return true;
            } else {
                this.onClose();
                return true;
            }
        } else {
            if (this.step != 1) {
                return super.keyPressed(event);
            }

            if (!this.axisOnly || keyCode != InputConstants.KEY_DELETE && keyCode != InputConstants.KEY_BACKSPACE) {
                if (keyCode <= 0) {
                    return true;
                }

                int token = BindStore.keyToken(keyCode);
                if (this.pendingType == 1) {
                    if (!this.comboDown.contains(token)) {
                        this.comboDown.add(token);
                        this.comboOrder.add(token);
                    }

                    return true;
                } else if (this.pendingType == 2) {
                    MachBinds.bindMulti(this.action, token, this.presses, this.interval);
                    this.finish();
                    return true;
                } else {
                    MachBinds.bindSingle(this.action, token);
                    this.finish();
                    return true;
                }
            } else {
                MachBinds.clear(this.action);
                this.finish();
                return true;
            }
        }
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        int keyCode = event.key();
        if (this.step == 1 && this.pendingType == 1) {
            this.comboDown.remove(BindStore.keyToken(keyCode));
            if (this.comboDown.isEmpty() && !this.comboOrder.isEmpty()) {
                int[] tokens = new int[this.comboOrder.size()];

                for (int i = 0; i < tokens.length; i++) {
                    tokens[i] = this.comboOrder.get(i);
                }

                MachBinds.bindCombo(this.action, tokens);
                this.finish();
            }

            return true;
        } else {
            return super.keyReleased(event);
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.step == 1 && this.pendingType == 0 && scrollY != 0.0) {
            MachBinds.bindSingle(this.action, scrollY > 0.0 ? 2000 : 2001);
            this.finish();
            return true;
        } else {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        int button = event.button();
        if (this.step == 1 && this.pendingType == 1) {
            this.comboDown.remove(BindStore.mouseToken(button));
            if (this.comboDown.isEmpty() && !this.comboOrder.isEmpty()) {
                int[] tokens = new int[this.comboOrder.size()];

                for (int i = 0; i < tokens.length; i++) {
                    tokens[i] = this.comboOrder.get(i);
                }

                MachBinds.bindCombo(this.action, tokens);
                this.finish();
            }

            return true;
        } else {
            return super.mouseReleased(event);
        }
    }
}
