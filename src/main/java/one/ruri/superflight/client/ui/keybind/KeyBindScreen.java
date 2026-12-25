package one.ruri.superflight.client.ui.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.flight.input.*;

public final class KeyBindScreen extends Screen {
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

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private float cardX() {
        return this.width / 2.0F - 190.0F;
    }

    private float cardY() {
        return this.height / 2.0F - 96.0F;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        graphics.fill(0, 0, this.width, this.height, KeyBindStyle.scrimColor());
        float cx = this.cardX();
        float cy = this.cardY();
        KeyBindStyle.drawCard(graphics, cx, cy);
        KeyBindStyle.drawText(
                graphics,
                this.font,
                BindLabels.name(this.action),
                cx + 16.0F,
                cy + 22.0F,
                8.0F,
                KeyBindStyle.titleColor());
        KeyBindStyle.drawText(
                graphics,
                this.font,
                "NOW: " + BindLabels.describe(this.action),
                cx + 16.0F,
                cy + 36.0F,
                5.6F,
                KeyBindStyle.subColor());
        switch (this.step) {
            case 0:
                KeyBindViews.renderChoose(graphics, this.font, cx, cy, mouseX, mouseY);
                break;
            case 2:
                KeyBindViews.renderMultiOptions(
                        graphics, this.font, this.presses, this.interval, cx, cy, mouseX, mouseY);
                break;
            default:
                KeyBindViews.renderCapture(
                        graphics, this.font, this.pendingType, this.comboOrder, this.presses, this.interval, cx, cy);
        }

        KeyBindStyle.drawText(
                graphics,
                this.font,
                this.axisOnly ? "DELETE CLEAR · ESC BACK" : "ESC BACK",
                cx + 16.0F,
                cy + 184.0F,
                5.0F,
                KeyBindStyle.hintColor());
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
            if (KeyBindStyle.inside(mouseX, mouseY, x, y, w, 22.0F)) {
                this.startCapture(0);
                return true;
            } else if (KeyBindStyle.inside(mouseX, mouseY, x, y + 26.0F, w, 22.0F)) {
                this.startCapture(1);
                return true;
            } else if (KeyBindStyle.inside(mouseX, mouseY, x, y + 52.0F, w, 22.0F)) {
                this.step = 2;
                PanelSounds.click();
                return true;
            } else if (KeyBindStyle.inside(mouseX, mouseY, x, y + 78.0F, w, 22.0F)) {
                MachBinds.clear(this.action);
                PanelSounds.ok();
                this.onClose();
                return true;
            } else {
                return super.mouseClicked(event, doubleClick);
            }
        } else if (this.step == 2) {
            for (int i = 0; i < KeyBindViews.PRESS_OPTIONS.length; i++) {
                if (KeyBindStyle.inside(mouseX, mouseY, cx + 74.0F + i * 46.0F, cy + 66.0F, 40.0F, 16.0F)) {
                    this.presses = KeyBindViews.PRESS_OPTIONS[i];
                    PanelSounds.switchValue();
                    return true;
                }
            }

            for (int i = 0; i < KeyBindViews.INTERVAL_OPTIONS.length; i++) {
                if (KeyBindStyle.inside(mouseX, mouseY, cx + 74.0F + i * 62.0F, cy + 94.0F, 56.0F, 16.0F)) {
                    this.interval = KeyBindViews.INTERVAL_OPTIONS[i];
                    PanelSounds.switchValue();
                    return true;
                }
            }

            if (KeyBindStyle.inside(mouseX, mouseY, cx + 16.0F, cy + 126.0F, 150.0F, 22.0F)) {
                this.startCapture(2);
                return true;
            } else if (KeyBindStyle.inside(mouseX, mouseY, cx + 174.0F, cy + 126.0F, 90.0F, 22.0F)) {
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
            this.releaseCombo(BindStore.keyToken(keyCode));
            return true;
        } else {
            return super.keyReleased(event);
        }
    }

    private void releaseCombo(int token) {
        this.comboDown.remove(token);
        if (this.comboDown.isEmpty() && !this.comboOrder.isEmpty()) {
            int[] tokens = new int[this.comboOrder.size()];

            for (int i = 0; i < tokens.length; i++) {
                tokens[i] = this.comboOrder.get(i);
            }

            MachBinds.bindCombo(this.action, tokens);
            this.finish();
        }
    }

    @Override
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
            this.releaseCombo(BindStore.mouseToken(button));
            return true;
        } else {
            return super.mouseReleased(event);
        }
    }
}
