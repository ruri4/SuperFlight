package one.ruri.superflight.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.client.camera.FreeLook;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.render.EffectOffsets;

public final class EffectEditScreen extends Screen {
    private static String pendingId = "afterburner";
    private final List<EffectEditScreen.Btn> buttons = new ArrayList<>();
    private final List<EffectEditScreen.Slider> sliders = new ArrayList<>();
    private final List<EffectEditScreen.EffectBtn> effectButtons = new ArrayList<>();
    private final List<EffectEditScreen.SliderReset> sliderResets = new ArrayList<>();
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

    private void layout() {
        this.buttons.clear();
        this.sliders.clear();
        this.effectButtons.clear();
        this.sliderResets.clear();
        float cardW = 306.0F;
        float cardX = this.width - cardW - 8.0F;
        float cardY = 10.0F;
        float bw = (cardW - 22.0F) * 0.5F;

        for (int i = 0; i < EffectOffsets.EFFECTS.size(); i++) {
            EffectOffsets.Entry entry = EffectOffsets.EFFECTS.get(i);
            float x = cardX + 8.0F + i % 2 * (bw + 6.0F);
            int row = i / 2;
            float y = cardY + 54.0F + row * 21.0F;
            this.effectButtons.add(
                    new EffectEditScreen.EffectBtn(entry.id(), EffectEditEntries.name(entry.id()), x, y, bw, 18.0F));
        }

        List<Integer> components = EffectEditEntries.components(this.current);
        int rows = (EffectOffsets.EFFECTS.size() + 1) / 2;
        float rowY = cardY + 54.0F + rows * 21.0F + 8.0F;

        for (int component : components) {
            float min = (float) EffectOffsets.componentMin(this.current, component);
            float max = (float) EffectOffsets.componentMax(this.current, component);
            float trackLeft = cardX + 96.0F;
            float trackW = cardW - 96.0F - 54.0F;
            this.sliders.add(new EffectEditScreen.Slider(
                    trackLeft - 4.0F,
                    rowY - 2.0F,
                    trackW + 8.0F,
                    16.0F,
                    component,
                    min,
                    Math.max(1.0E-4F, max - min),
                    trackLeft,
                    trackW));
            this.sliderResets.add(new EffectEditScreen.SliderReset(cardX + 8.0F, rowY, 24.0F, 13.0F, component));
            rowY += 19.0F;
        }

        if ("odmeteor".equals(this.current)) {
            rowY += 24.0F;
        }

        this.buttons.add(
                new EffectEditScreen.Btn(cardX + 8.0F, rowY + 6.0F, 100.0F, 18.0F, "EXIT EDIT", this::exitEditing));
    }

    private void select(String id) {
        this.current = id;
        EffectEditMode.setEffect(id);
        this.layout();
        PanelSounds.click();
    }

    private void exitEditing() {
        EffectEditMode.exit();
        Minecraft.getInstance().gui.setScreen(null);
    }

    private float textWidth(String text, float size) {
        return !EffectEditStyle.vanilla() && MsdfFont.supports(text, size)
                ? MsdfFont.width(text, size)
                : this.font.width(text) * size / 8.0F;
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, float x, float baseline, float size, int color) {
        if (text != null && !text.isEmpty()) {
            if (!EffectEditStyle.vanilla() && MsdfFont.supports(text, size)) {
                MsdfFont.draw(graphics, text, x, baseline, size, color);
            } else {
                float glyphScale = size / 8.0F;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x, baseline - size * 0.82F);
                graphics.pose().scale(glyphScale, glyphScale);
                graphics.text(this.font, text, 0, 0, color, true);
                graphics.pose().popMatrix();
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        this.layout();
        boolean vanilla = EffectEditStyle.vanilla();
        float cardW = 306.0F;
        float cardX = this.width - cardW - 8.0F;
        float cardY = 10.0F;
        float cardH = this.height - 20.0F;
        if (vanilla) {
            graphics.fill((int) cardX, (int) cardY, (int) (cardX + cardW), (int) (cardY + cardH), -535818224);
            EffectEditStyle.outline(graphics, cardX, cardY, cardW, cardH, -16777216);
        } else {
            graphics.fill((int) cardX, (int) cardY, (int) (cardX + cardW), (int) (cardY + cardH), -435481054);
            graphics.fill((int) cardX, (int) cardY, (int) cardX + 1, (int) (cardY + cardH), 2000207352);
        }

        this.drawText(graphics, "EDIT EFFECT", cardX + 10.0F, cardY + 26.0F, 10.0F, EffectEditStyle.titleColor());
        if ("odmeteor".equals(this.current)) {
            float noteX = cardX + 10.0F;
            float noteY = this.sliders.isEmpty()
                    ? (this.buttons.isEmpty()
                            ? cardY + 240.0F
                            : this.buttons.get(0).y() - 20.0F)
                    : this.sliders.get(this.sliders.size() - 1).y() + 24.0F;
            this.drawText(
                    graphics,
                    "FOR PRESENTATION, OD HIDES THE PLAYER MODEL,",
                    noteX,
                    noteY,
                    6.0F,
                    EffectEditStyle.subColor());
            this.drawText(
                    graphics,
                    "SO NO EFFECT IS SHOWN; ONLY THE ANCHOR IS SAVED.",
                    noteX,
                    noteY + 13.0F,
                    6.0F,
                    EffectEditStyle.subColor());
        }

        for (EffectEditScreen.EffectBtn btn : this.effectButtons) {
            boolean locked = EffectEditEntries.locked(btn.id());
            boolean hot = !locked && btn.id().equals(this.current);
            boolean hover = !locked && inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h());
            boolean hidden = !EffectOffsets.visible(btn.id());
            if (vanilla) {
                EffectEditStyle.vanillaButton(graphics, btn.x(), btn.y(), btn.w(), btn.h(), hover, hot);
                this.drawText(
                        graphics,
                        btn.label(),
                        btn.x() + 7.0F,
                        btn.y() + 12.5F,
                        5.6F,
                        locked ? -10855846 : (hidden ? -7697782 : -1));
            } else {
                graphics.fill(
                        (int) btn.x(),
                        (int) btn.y(),
                        (int) (btn.x() + btn.w()),
                        (int) (btn.y() + btn.h()),
                        locked ? -15722980 : (hot ? -14861481 : (hover ? -15192001 : -15588561)));
                if (hot) {
                    graphics.fill(
                            (int) btn.x(), (int) btn.y(), (int) btn.x() + 2, (int) (btn.y() + btn.h()), -13058568);
                }

                MsdfFont.draw(
                        graphics,
                        btn.label(),
                        btn.x() + 7.0F,
                        btn.y() + 12.5F,
                        5.6F,
                        locked ? -12300196 : (hidden ? -10851464 : (hot ? -8530948 : -4599068)));
            }

            if (locked) {
                float lockX = btn.x() + btn.w() - 6.0F;
                float lockY = btn.y() + btn.h() * 0.5F;
                graphics.fill((int) lockX, (int) lockY - 1, (int) lockX + 3, (int) lockY + 2, -8355712);
            } else if (hidden) {
                float dotX = btn.x() + btn.w() - 6.0F;
                float dotY = btn.y() + btn.h() * 0.5F;
                graphics.fill((int) dotX, (int) dotY - 1, (int) dotX + 3, (int) dotY + 2, -42422);
            }
        }

        for (EffectEditScreen.SliderReset reset : this.sliderResets) {
            boolean resetHover = inside(mouseX, mouseY, reset.x(), reset.y(), reset.w(), reset.h());
            int chipBg = resetHover ? (vanilla ? -11908534 : -14861481) : (vanilla ? -14013910 : -15588561);
            graphics.fill(
                    (int) reset.x(),
                    (int) reset.y(),
                    (int) (reset.x() + reset.w()),
                    (int) (reset.y() + reset.h()),
                    chipBg);
            if (vanilla) {
                this.drawText(graphics, "DEF", reset.x() + 4.0F, reset.y() + 9.5F, 4.4F, -3881788);
            } else {
                MsdfFont.draw(graphics, "DEF", reset.x() + 4.0F, reset.y() + 9.5F, 4.4F, -8530948);
            }
        }

        for (EffectEditScreen.Slider slider : this.sliders) {
            double value = EffectOffsets.component(this.current, slider.component());
            double ratio = Math.max(0.0, Math.min(1.0, (value - slider.min()) / slider.span()));
            float trackY = slider.y() + 7.0F;
            float knobX = slider.trackLeft() + slider.trackW() * (float) ratio;
            if (vanilla) {
                this.drawText(
                        graphics,
                        EffectEditEntries.componentLabel(slider.component()),
                        cardX + 36.0F,
                        slider.y() + 12.0F,
                        5.6F,
                        -3881788);
                graphics.fill(
                        (int) slider.trackLeft() - 1,
                        (int) trackY - 1,
                        (int) (slider.trackLeft() + slider.trackW()) + 1,
                        (int) trackY + 3,
                        -16777216);
                graphics.fill(
                        (int) slider.trackLeft(),
                        (int) trackY,
                        (int) (slider.trackLeft() + slider.trackW()),
                        (int) trackY + 2,
                        -12961222);
                int fillColor = EffectEditStyle.accentColor();
                graphics.fill((int) slider.trackLeft(), (int) trackY, (int) knobX, (int) trackY + 2, fillColor);
                graphics.fill((int) slider.trackLeft(), (int) trackY, (int) knobX, (int) trackY + 1, 1442840575);
                graphics.fill((int) knobX - 4, (int) trackY - 3, (int) knobX + 4, (int) trackY + 5, -3750202);
                graphics.fill((int) knobX - 4, (int) trackY - 3, (int) knobX + 4, (int) trackY - 2, -1);
                graphics.fill((int) knobX - 4, (int) trackY + 4, (int) knobX + 4, (int) trackY + 5, -11908534);
                EffectEditStyle.outline(graphics, knobX - 4.0F, trackY - 3.0F, 8.0F, 8.0F, -16777216);
            } else {
                MsdfFont.draw(
                        graphics,
                        EffectEditEntries.componentLabel(slider.component()),
                        cardX + 36.0F,
                        slider.y() + 12.0F,
                        5.6F,
                        -3876632);
                graphics.fill(
                        (int) slider.trackLeft(),
                        (int) trackY,
                        (int) (slider.trackLeft() + slider.trackW()),
                        (int) trackY + 2,
                        -14138537);
                graphics.fill((int) slider.trackLeft(), (int) trackY, (int) knobX, (int) trackY + 2, -13058568);
                graphics.fill((int) knobX - 4, (int) trackY - 3, (int) knobX + 4, (int) trackY + 5, -1);
            }

            String text = slider.component() <= 2 ? String.format("%+.2f", value) : String.format("%.2f", value);
            this.drawText(
                    graphics,
                    text,
                    cardX + cardW - 8.0F - this.textWidth(text, 5.6F),
                    slider.y() + 12.0F,
                    5.6F,
                    EffectEditStyle.titleColor());
        }

        for (EffectEditScreen.Btn btn : this.buttons) {
            boolean hover = inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h());
            if (vanilla) {
                EffectEditStyle.vanillaButton(graphics, btn.x(), btn.y(), btn.w(), btn.h(), hover, false);
                float labelWidth = this.textWidth(btn.label(), 6.0F);
                this.drawText(
                        graphics,
                        btn.label(),
                        btn.x() + btn.w() / 2.0F - labelWidth / 2.0F,
                        btn.y() + btn.h() / 2.0F + 5.0F,
                        6.0F,
                        -1);
            } else {
                graphics.fill(
                        (int) btn.x(),
                        (int) btn.y(),
                        (int) (btn.x() + btn.w()),
                        (int) (btn.y() + btn.h()),
                        hover ? -14861481 : -15588561);
                graphics.fill((int) btn.x(), (int) btn.y(), (int) (btn.x() + btn.w()), (int) btn.y() + 1, -12620660);
                MsdfFont.draw(
                        graphics,
                        btn.label(),
                        btn.x() + 7.0F,
                        btn.y() + 12.5F,
                        5.4F,
                        EffectEditStyle.buttonTextColor());
            }
        }

        this.drawText(
                graphics,
                "ESC EXIT · DRAG TO TUNE",
                cardX + 10.0F,
                cardY + cardH - 10.0F,
                4.6F,
                EffectEditStyle.subColor());
    }

    private static boolean inside(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private boolean buttonClicked(double mouseX, double mouseY) {
        for (EffectEditScreen.Btn btn : this.buttons) {
            if (inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h())) {
                btn.action().run();
                return true;
            }
        }

        for (EffectEditScreen.EffectBtn btn : this.effectButtons) {
            if (inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h())) {
                if (EffectEditEntries.locked(btn.id())) {
                    PanelSounds.deny();
                    return true;
                }

                this.select(btn.id());
                return true;
            }
        }

        for (EffectEditScreen.SliderReset reset : this.sliderResets) {
            if (inside(mouseX, mouseY, reset.x(), reset.y(), reset.w(), reset.h())) {
                EffectOffsets.setComponent(
                        this.current,
                        reset.component(),
                        EffectOffsets.componentDefault(this.current, reset.component()));
                EffectOffsets.flush();
                PanelSounds.ok();
                return true;
            }
        }

        for (int i = 0; i < this.sliders.size(); i++) {
            EffectEditScreen.Slider slider = this.sliders.get(i);
            if (inside(mouseX, mouseY, slider.x(), slider.y(), slider.w(), slider.h())) {
                this.draggingComponent = i;
                this.dragLastX = mouseX;
                return true;
            }
        }

        return false;
    }

    private void dragTo(double mouseX) {
        if (this.draggingComponent >= 0 && this.draggingComponent < this.sliders.size()) {
            EffectEditScreen.Slider slider = this.sliders.get(this.draggingComponent);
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
            EffectOffsets.flush();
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

    private record Btn(float x, float y, float w, float h, String label, Runnable action) {}

    private record EffectBtn(String id, String label, float x, float y, float w, float h) {}

    private record Slider(
            float x,
            float y,
            float w,
            float h,
            int component,
            double min,
            double span,
            float trackLeft,
            float trackW) {}

    private record SliderReset(float x, float y, float w, float h, int component) {}
}
