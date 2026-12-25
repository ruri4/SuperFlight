package one.ruri.superflight.client.ui.effect;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.text.MsdfFont;
import one.ruri.superflight.client.render.effect.EffectOffsets;

final class EffectEditRender {
    private EffectEditRender() {}

    private static float textWidth(String text, Font font, float size) {
        return !EffectEditStyle.vanilla() && MsdfFont.supports(text, size)
                ? MsdfFont.width(text, size)
                : font.width(text) * size / 8.0F;
    }

    private static void drawText(
            GuiGraphicsExtractor graphics, Font font, String text, float x, float baseline, float size, int color) {
        if (text != null && !text.isEmpty()) {
            if (!EffectEditStyle.vanilla() && MsdfFont.supports(text, size)) {
                MsdfFont.draw(graphics, text, x, baseline, size, color);
            } else {
                float glyphScale = size / 8.0F;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x, baseline - size * 0.82F);
                graphics.pose().scale(glyphScale, glyphScale);
                graphics.text(font, text, 0, 0, color, true);
                graphics.pose().popMatrix();
            }
        }
    }

    static void render(
            GuiGraphicsExtractor graphics,
            Font font,
            int width,
            int height,
            String current,
            EffectEditLayout layout,
            int mouseX,
            int mouseY) {
        boolean vanilla = EffectEditStyle.vanilla();
        float cardW = 306.0F;
        float cardX = width - cardW - 8.0F;
        float cardY = 10.0F;
        float cardH = height - 20.0F;
        if (vanilla) {
            graphics.fill((int) cardX, (int) cardY, (int) (cardX + cardW), (int) (cardY + cardH), -535818224);
            EffectEditStyle.outline(graphics, cardX, cardY, cardW, cardH, -16777216);
        } else {
            graphics.fill((int) cardX, (int) cardY, (int) (cardX + cardW), (int) (cardY + cardH), -435481054);
            graphics.fill((int) cardX, (int) cardY, (int) cardX + 1, (int) (cardY + cardH), 2000207352);
        }

        drawText(graphics, font, "EDIT EFFECT", cardX + 10.0F, cardY + 26.0F, 10.0F, EffectEditStyle.titleColor());
        if ("odmeteor".equals(current)) {
            float noteX = cardX + 10.0F;
            float noteY = layout.sliders.isEmpty()
                    ? (layout.buttons.isEmpty()
                            ? cardY + 240.0F
                            : layout.buttons.get(0).y() - 20.0F)
                    : layout.sliders.get(layout.sliders.size() - 1).y() + 24.0F;
            drawText(
                    graphics,
                    font,
                    "FOR PRESENTATION, OD HIDES THE PLAYER MODEL,",
                    noteX,
                    noteY,
                    6.0F,
                    EffectEditStyle.subColor());
            drawText(
                    graphics,
                    font,
                    "SO NO EFFECT IS SHOWN; ONLY THE ANCHOR IS SAVED.",
                    noteX,
                    noteY + 13.0F,
                    6.0F,
                    EffectEditStyle.subColor());
        }

        for (EffectEditLayout.EffectBtn btn : layout.effectButtons) {
            boolean locked = EffectEditEntries.locked(btn.id());
            boolean hot = !locked && btn.id().equals(current);
            boolean hover = !locked && EffectEditLayout.inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h());
            boolean hidden = !EffectOffsets.visible(btn.id());
            if (vanilla) {
                EffectEditStyle.vanillaButton(graphics, btn.x(), btn.y(), btn.w(), btn.h(), hover, hot);
                drawText(
                        graphics,
                        font,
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

        for (EffectEditLayout.SliderReset reset : layout.sliderResets) {
            boolean resetHover = EffectEditLayout.inside(mouseX, mouseY, reset.x(), reset.y(), reset.w(), reset.h());
            int chipBg = resetHover ? (vanilla ? -11908534 : -14861481) : (vanilla ? -14013910 : -15588561);
            graphics.fill(
                    (int) reset.x(),
                    (int) reset.y(),
                    (int) (reset.x() + reset.w()),
                    (int) (reset.y() + reset.h()),
                    chipBg);
            if (vanilla) {
                drawText(graphics, font, "DEF", reset.x() + 4.0F, reset.y() + 9.5F, 4.4F, -3881788);
            } else {
                MsdfFont.draw(graphics, "DEF", reset.x() + 4.0F, reset.y() + 9.5F, 4.4F, -8530948);
            }
        }

        for (EffectEditLayout.Slider slider : layout.sliders) {
            double value = EffectOffsets.component(current, slider.component());
            double ratio = Math.max(0.0, Math.min(1.0, (value - slider.min()) / slider.span()));
            float trackY = slider.y() + 7.0F;
            float knobX = slider.trackLeft() + slider.trackW() * (float) ratio;
            if (vanilla) {
                drawText(
                        graphics,
                        font,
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
            drawText(
                    graphics,
                    font,
                    text,
                    cardX + cardW - 8.0F - textWidth(text, font, 5.6F),
                    slider.y() + 12.0F,
                    5.6F,
                    EffectEditStyle.titleColor());
        }

        for (EffectEditLayout.Btn btn : layout.buttons) {
            boolean hover = EffectEditLayout.inside(mouseX, mouseY, btn.x(), btn.y(), btn.w(), btn.h());
            if (vanilla) {
                EffectEditStyle.vanillaButton(graphics, btn.x(), btn.y(), btn.w(), btn.h(), hover, false);
                float labelWidth = textWidth(btn.label(), font, 6.0F);
                drawText(
                        graphics,
                        font,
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

        drawText(
                graphics,
                font,
                "ESC EXIT · DRAG TO TUNE",
                cardX + 10.0F,
                cardY + cardH - 10.0F,
                4.6F,
                EffectEditStyle.subColor());
    }
}
