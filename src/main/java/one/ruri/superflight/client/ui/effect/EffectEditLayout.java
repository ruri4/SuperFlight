package one.ruri.superflight.client.ui.effect;

import java.util.ArrayList;
import java.util.List;
import one.ruri.superflight.client.render.effect.EffectOffsetDefaults;
import one.ruri.superflight.client.render.effect.EffectOffsets;

final class EffectEditLayout {
    final List<Btn> buttons = new ArrayList<>();
    final List<Slider> sliders = new ArrayList<>();
    final List<EffectBtn> effectButtons = new ArrayList<>();
    final List<SliderReset> sliderResets = new ArrayList<>();

    void rebuild(int width, String current, Runnable onExit) {
        this.buttons.clear();
        this.sliders.clear();
        this.effectButtons.clear();
        this.sliderResets.clear();
        float cardW = 306.0F;
        float cardX = width - cardW - 8.0F;
        float cardY = 10.0F;
        float bw = (cardW - 22.0F) * 0.5F;

        for (int i = 0; i < EffectOffsets.EFFECTS.size(); i++) {
            EffectOffsets.Entry entry = EffectOffsets.EFFECTS.get(i);
            float x = cardX + 8.0F + i % 2 * (bw + 6.0F);
            int row = i / 2;
            float y = cardY + 54.0F + row * 21.0F;
            this.effectButtons.add(new EffectBtn(entry.id(), EffectEditEntries.name(entry.id()), x, y, bw, 18.0F));
        }

        List<Integer> components = EffectEditEntries.components(current);
        int rows = (EffectOffsets.EFFECTS.size() + 1) / 2;
        float rowY = cardY + 54.0F + rows * 21.0F + 8.0F;

        for (int component : components) {
            float min = (float) EffectOffsetDefaults.componentMin(current, component);
            float max = (float) EffectOffsetDefaults.componentMax(current, component);
            float trackLeft = cardX + 96.0F;
            float trackW = cardW - 96.0F - 54.0F;
            this.sliders.add(new Slider(
                    trackLeft - 4.0F,
                    rowY - 2.0F,
                    trackW + 8.0F,
                    16.0F,
                    component,
                    min,
                    Math.max(1.0E-4F, max - min),
                    trackLeft,
                    trackW));
            this.sliderResets.add(new SliderReset(cardX + 8.0F, rowY, 24.0F, 13.0F, component));
            rowY += 19.0F;
        }

        if ("odmeteor".equals(current)) {
            rowY += 24.0F;
        }

        this.buttons.add(new Btn(cardX + 8.0F, rowY + 6.0F, 100.0F, 18.0F, "EXIT EDIT", onExit));
    }

    static boolean inside(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    record Btn(float x, float y, float w, float h, String label, Runnable action) {}

    record EffectBtn(String id, String label, float x, float y, float w, float h) {}

    record Slider(
            float x,
            float y,
            float w,
            float h,
            int component,
            double min,
            double span,
            float trackLeft,
            float trackW) {}

    record SliderReset(float x, float y, float w, float h, int component) {}
}
