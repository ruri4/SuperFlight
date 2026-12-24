package one.ruri.superflight.client.hud;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class UiSpec {
    private static final Logger LOG = ModLog.forClass(UiSpec.class);
    static List<UiSpec.Element> elements = new ArrayList<>();
    private static final int SPEC_VERSION = 2;
    private static final List<float[]> BASE = new ArrayList<>();
    private static float appliedOffsetX = 0.0F;
    private static float appliedOffsetY = 0.0F;
    private static long lastCheck;
    static long lastModified = -1L;

    private UiSpec() {}

    public static void tickReload() {
        long now = System.currentTimeMillis();
        if (now - lastCheck >= 500L) {
            lastCheck = now;

            try {
                Path file = UiSpecFile.path();
                if (!Files.exists(file)) {
                    defaults();
                    return;
                }

                long modified = Files.getLastModifiedTime(file).toMillis();
                if (modified == lastModified) {
                    return;
                }

                lastModified = modified;
                parse(Files.readString(file, StandardCharsets.UTF_8));
            } catch (IOException error) {
                LOG.debug("ui spec reload failed: {}", error.toString());
            }
        }
    }

    public static List<UiSpec.Element> elements() {
        return elements;
    }

    public static void ensureLoaded() {
        if (elements.isEmpty()) {
            lastCheck = 0L;
            lastModified = -1L;
            tickReload();
        }
    }

    private static void defaults() {
        if (!UiSpecFile.writeBundledDefault()) {
            fallbackDefaults();
            UiSpecFile.save();
        }
    }

    private static void fallbackDefaults() {
        elements = new ArrayList<>();
        UiSpec.Element speed = new UiSpec.Element();
        speed.bind = "speed.kmh";
        speed.size = 12.8F;
        speed.anchor = "CENTER";
        speed.marginX = -230.0F;
        speed.marginY = 86.0F;
        speed.align = "right";
        elements.add(speed);
        UiSpec.Element unit = new UiSpec.Element();
        unit.text = "km/h";
        unit.size = 6.4F;
        unit.anchor = "CENTER";
        unit.marginX = -160.0F;
        unit.marginY = 96.0F;
        elements.add(unit);
        UiSpec.Element mach = new UiSpec.Element();
        mach.bind = "speed.mach";
        mach.size = 6.4F;
        mach.anchor = "CENTER";
        mach.marginX = -230.0F;
        mach.marginY = 108.0F;
        mach.align = "right";
        mach.color = -6305560;
        elements.add(mach);
        UiSpec.Element altitude = new UiSpec.Element();
        altitude.bind = "altitude";
        altitude.size = 12.8F;
        altitude.anchor = "CENTER";
        altitude.marginX = 230.0F;
        altitude.marginY = 86.0F;
        elements.add(altitude);
        UiSpec.Element meter = new UiSpec.Element();
        meter.text = "m";
        meter.size = 7.2F;
        meter.anchor = "CENTER";
        meter.marginX = 290.0F;
        meter.marginY = 96.0F;
        elements.add(meter);
        captureBase();
    }

    private static void parse(String json) {
        List<UiSpec.Element> parsed;
        try {
            parsed = UiSpecReader.parseElements(json);
        } catch (RuntimeException ignored) {
            // Malformed specs fall back to defaults after keeping a backup.
            UiSpecFile.backupLegacySpec();
            defaults();
            return;
        }

        elements = parsed;
        captureBase();
        if (!UiSpecReader.hasCurrentWidgets(parsed)) {
            UiSpecFile.backupLegacySpec();
            defaults();
        }
    }

    static void captureBase() {
        BASE.clear();

        for (UiSpec.Element e : elements) {
            BASE.add(new float[] {
                e.marginX,
                e.marginY,
                e.size,
                e.width,
                e.suffixSize,
                e.suffixOffsetX,
                e.suffixOffsetY,
                e.ringRadius,
                e.ringThickness,
                e.strokeThickness,
                e.glowRadius,
                e.glowWidth
            });
        }

        appliedOffsetX = 0.0F;
        appliedOffsetY = 0.0F;
    }

    public static void applyOffset(float dx, float dy) {
        if (!BASE.isEmpty()) {
            if (!(Math.abs(dx - appliedOffsetX) < 0.001F) || !(Math.abs(dy - appliedOffsetY) < 0.001F)) {
                appliedOffsetX = dx;
                appliedOffsetY = dy;
                int count = Math.min(BASE.size(), elements.size());

                for (int i = 0; i < count; i++) {
                    UiSpec.Element e = elements.get(i);
                    float[] base = BASE.get(i);
                    e.marginX = base[0] + dx;
                    e.marginY = base[1] + dy;
                }
            }
        }
    }

    public static final class Element {
        public String type = "text";
        public String name = "";
        public String bind = "";
        public String text = "";
        public String font = "michroma";
        public float size = 12.8F;
        public String anchor = "CENTER";
        public float marginX;
        public float marginY;
        public String align = "left";
        public int color = -1510657;
        public float width = 60.0F;
        public boolean visible = true;
        public String suffix = "";
        public float suffixSize = 6.4F;
        public int suffixColor = -6305560;
        public float suffixOffsetX = 3.0F;
        public float suffixOffsetY = 0.0F;
        public int gradientTop = 0;
        public int gradientBottom = 0;
        public int borderColor = 0;
        public float borderWidth = 0.0F;
        public int glowColor = 0;
        public float glowRadius = 0.0F;
        public boolean pulse = false;
        public float pulseSpeed = 2.0F;
        public int gradientMid = 0;
        public boolean shimmer = false;
        public float shimmerSpeed = 1.0F;
        public String effect = "";
        public String bakeTag = "v2";
        public float ringThickness = 1.4F;
        public float ringAlpha = 0.09F;
        public float ringRadius = 12.0F;
        public float ringSpeed = 0.35F;
        public float ringTail = 0.2F;
        public int ringColor = -1;
        public float dashCount = 2.0F;
        public String shape = "diamond";
        public float ringDebug = 0.0F;
        public int fillColor = 1140850688;
        public int strokeColor = 1442840575;
        public float strokeThickness = 1.5F;
        public float glowWidth = 0.0F;
        public float progress = 1.0F;
        public String progressBind = "";
        public float progressMax = 1000.0F;
        public float sweepAmount = 0.0F;
        public float effectThreshold = 1000.0F;
        public float effectSpeedScale = 1.0F;
    }
}
