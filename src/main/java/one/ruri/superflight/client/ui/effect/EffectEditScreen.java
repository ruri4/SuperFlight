package one.ruri.superflight.client.ui.effect;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.render.effect.*;
import one.ruri.superflight.client.ui.CoreGate;

public final class EffectEditScreen extends Screen {
    private static String pendingId = "afterburner";
    private final EffectEditLayout layout = new EffectEditLayout();
    private String current = "afterburner";
    private int draggingComponent = -1;
    private boolean orbiting;
    private double orbitLastX;
    private double orbitLastY;
    private double dragLastX;

    public EffectEditScreen() {
        super(Component.literal("Edit Effect"));
    }

    public static void open(String effectId) {
        if (CoreGate.allowPanel()) {
            pendingId = effectId;
            Minecraft.getInstance().gui.setScreen(new EffectEditScreen());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        this.current = pendingId;
        if (EffectEditEntries.locked(this.current)) {
            for (EffectOffsets.Entry entry : EffectOffsets.EFFECTS) {
                if (!EffectEditEntries.locked(entry.id())) {
                    this.current = entry.id();
                    break;
                }
            }
        }

        if (!EffectEditMode.isActive() || !this.current.equals(EffectEditMode.effectId())) {
            EffectEditMode.enter(this.current);
        }
    }

    private void select(String id) {
        this.current = id;
        EffectEditMode.setEffect(id);
        this.layout.rebuild(this.width, this.current, this::exitEditing);
        PanelSounds.click();
    }

    private void exitEditing() {
        EffectEditMode.exit();
        Minecraft.getInstance().gui.setScreen(null);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        this.layout.rebuild(this.width, this.current, this::exitEditing);
        EffectEditRender.render(
                graphics, this.font, this.width, this.height, this.current, this.layout, mouseX, mouseY);
    }

    private boolean buttonClicked(double mouseX, double mouseY) {
        for (EffectEditLayout.Btn btn : this.layout.buttons) {
            if (EffectEditLayout.inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h())) {
                btn.action().run();
                return true;
            }
        }

        for (EffectEditLayout.EffectBtn btn : this.layout.effectButtons) {
            if (EffectEditLayout.inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h())) {
                if (EffectEditEntries.locked(btn.id())) {
                    PanelSounds.deny();
                    return true;
                }

                this.select(btn.id());
                return true;
            }
        }

        for (EffectEditLayout.SliderReset reset : this.layout.sliderResets) {
            if (EffectEditLayout.inside(mouseX, mouseY, reset.x(), reset.y(), reset.w(), reset.h())) {
                EffectOffsets.setComponent(
                        this.current,
                        reset.component(),
                        EffectOffsetDefaults.componentDefault(this.current, reset.component()));
                EffectOffsetStore.flush();
                PanelSounds.ok();
                return true;
            }
        }

        for (int i = 0; i < this.layout.sliders.size(); i++) {
            EffectEditLayout.Slider slider = this.layout.sliders.get(i);
            if (EffectEditLayout.inside(mouseX, mouseY, slider.x(), slider.y(), slider.w(), slider.h())) {
                this.draggingComponent = i;
                this.dragLastX = mouseX;
                return true;
            }
        }

        return false;
    }

    private void dragTo(double mouseX) {
        if (this.draggingComponent >= 0 && this.draggingComponent < this.layout.sliders.size()) {
            EffectEditLayout.Slider slider = this.layout.sliders.get(this.draggingComponent);
            double delta = (mouseX - this.dragLastX) / Math.max(1.0F, slider.trackW()) * slider.span() * 0.25;
            this.dragLastX = mouseX;
            if (delta != 0.0) {
                EffectOffsets.setComponent(
                        this.current,
                        slider.component(),
                        EffectOffsets.component(this.current, slider.component()) + delta);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.isLeftMouse() && this.buttonClicked(mouseX, mouseY)) {
            return true;
        } else if (event.isLeftMouse()) {
            this.orbiting = true;
            this.orbitLastX = mouseX;
            this.orbitLastY = mouseY;
            return true;
        } else {
            return super.mouseClicked(event, doubleClick);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (this.draggingComponent >= 0) {
            this.dragTo(mouseX);
            return true;
        } else if (this.orbiting) {
            FreeLook.nudgeEditOrbit(
                    (float) (mouseX - this.orbitLastX) * 0.45F, (float) (mouseY - this.orbitLastY) * 0.45F);
            this.orbitLastX = mouseX;
            this.orbitLastY = mouseY;
            return true;
        } else {
            return super.mouseDragged(event, dragX, dragY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.draggingComponent >= 0) {
            this.draggingComponent = -1;
            EffectOffsetStore.flush();
            return true;
        } else if (this.orbiting) {
            this.orbiting = false;
            return true;
        } else {
            return super.mouseReleased(event);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            this.exitEditing();
            return true;
        } else {
            return super.keyPressed(event);
        }
    }

    @Override
    public void onClose() {
        this.exitEditing();
    }
}
