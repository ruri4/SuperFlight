package one.ruri.superflight.client.ui.tuning;

import com.mojang.blaze3d.platform.InputConstants;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import one.ruri.superflight.client.ui.draw.*;
import one.ruri.superflight.client.ui.panel.PanelChrome;
import one.ruri.superflight.config.ConfigStore;

/** Typed entry for slider values. One value is edited at a time. */
public final class SliderInput {
    private static final int MAX_LENGTH = 9;
    private static final float TEXT_SIZE = 6.0F;
    private static final float TRACKING = 0.04F;
    private static final Object TEXT_INPUT_OWNER = new Object();
    private static Target target;
    private static SliderFormat.Unit unit = SliderFormat.PLAIN;
    private static String text = "";
    private static int previousLetter;
    private static boolean selected;
    private static boolean changed;

    private SliderInput() {}

    /** The setting behind a slider. The id tells rows apart. */
    record Target(
            Object id, SliderFormat format, double min, double max, DoubleSupplier getter, DoubleConsumer setter) {}

    public static boolean isActive() {
        return target != null;
    }

    static boolean isEditing(Object id) {
        return target != null && target.id() == id;
    }

    public static void begin(Target next) {
        cancel();
        double value = next.getter().getAsDouble();
        target = next;
        unit = next.format().unit(value);
        text = plainNumber(value * unit.perConfigUnit());
        previousLetter = 0;
        selected = true;
        changed = false;
        // Typed characters only arrive while text input is switched on.
        Minecraft.getInstance().textInputManager().startTextInput(TEXT_INPUT_OWNER);
    }

    public static void cancel() {
        if (target != null) {
            target = null;
            Minecraft.getInstance().textInputManager().stopTextInput(TEXT_INPUT_OWNER);
        }
    }

    public static void commit() {
        Target edited = target;
        cancel();
        double typed = typedNumber();
        if (edited == null || !changed || Double.isNaN(typed)) {
            return;
        }

        double value = typed / unit.perConfigUnit();
        double allowed = Math.max(edited.min(), Math.min(edited.max(), value));
        edited.setter().accept(allowed);
        ConfigStore.save();
        if (Math.abs(value - allowed) > Math.abs(allowed) * 1.0E-3) {
            PanelChrome.showHint("ALLOWED: " + edited.format().show(edited.min()) + " TO "
                    + edited.format().show(edited.max()));
        }
    }

    public static void key(KeyEvent event) {
        if (event.isEscape()) {
            cancel();
        } else if (event.isConfirmation() || event.isCycleFocus()) {
            commit();
        } else if (event.key() == InputConstants.KEY_BACKSPACE || event.key() == InputConstants.KEY_DELETE) {
            erase();
        } else if (event.isSelectAll()) {
            selected = true;
        } else if (event.isPaste()) {
            Minecraft.getInstance().keyboardHandler.getClipboard().chars().forEach(SliderInput::append);
        } else if (event.isLeft() || event.isRight()) {
            selected = false;
        }
    }

    public static void type(int codepoint) {
        if (Character.isLetter(codepoint)) {
            switchUnit(codepoint);
        } else {
            append(codepoint);
        }
    }

    private static void switchUnit(int letter) {
        SliderFormat.Unit next = target.format().unitFor(letter, previousLetter, unit);
        previousLetter = letter;
        if (next != unit && !changed) {
            text = plainNumber(target.getter().getAsDouble() * next.perConfigUnit());
        }
        unit = next;
    }

    private static void append(int codepoint) {
        char c = codepoint == ',' ? '.' : (char) codepoint;
        String base = selected ? "" : text;
        boolean allowed = c >= '0' && c <= '9' || c == '.' && base.indexOf('.') < 0 || c == '-' && base.isEmpty();
        if (allowed && base.length() < MAX_LENGTH) {
            text = base + c;
            selected = false;
            changed = true;
        }
    }

    private static void erase() {
        text = selected || text.isEmpty() ? "" : text.substring(0, text.length() - 1);
        selected = false;
        changed = true;
    }

    private static double typedNumber() {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static String plainNumber(double value) {
        return new BigDecimal(value)
                .round(new MathContext(6))
                .stripTrailingZeros()
                .toPlainString();
    }

    static void draw(float right, float rowTop, float width) {
        PanelShapes.box(
                right - width, rowTop + 3.5F, width, 12.0F, 2.0F, PanelPalette.SURFACE, PanelPalette.BLUE, 1.0F);
        float baseline = rowTop + 12.5F;
        float x = right - 3.0F;
        if (!unit.suffix().isEmpty()) {
            PanelDraw.textRight(unit.suffix(), x, baseline, TEXT_SIZE, PanelPalette.MUTED, TRACKING);
            x -= PanelDraw.textWidth(unit.suffix(), TEXT_SIZE, TRACKING) + 2.0F;
        }

        float numberWidth = PanelDraw.textWidth(text, TEXT_SIZE, TRACKING);
        float numberRight = x - 1.5F;
        if (selected) {
            PanelDraw.fill(
                    numberRight - numberWidth - 1.0F, rowTop + 5.5F, numberWidth + 2.0F, 8.0F, PanelPalette.TRACK_SOFT);
        } else if (System.currentTimeMillis() / 500L % 2L == 0L) {
            PanelDraw.fill(x - 1.0F, rowTop + 5.5F, 1.0F, 8.0F, PanelPalette.BLUE_BRIGHT);
        }

        PanelDraw.textRight(text, numberRight, baseline, TEXT_SIZE, PanelPalette.BLUE_BRIGHT, TRACKING);
        PanelDraw.textRight(
                unit.prefix(), numberRight - numberWidth - 1.0F, baseline, TEXT_SIZE, PanelPalette.MUTED, TRACKING);
    }
}
