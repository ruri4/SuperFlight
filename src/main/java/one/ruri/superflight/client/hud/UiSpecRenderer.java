package one.ruri.superflight.client.hud;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.audio.VoiceCallout;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.flight.FlightBinds;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.Throttle;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.render.RawMeteorRenderer;
import one.ruri.superflight.client.survival.SurvivalClientState;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.client.world.ChunkSkip;
import org.joml.Vector3f;
import org.slf4j.Logger;

public class UiSpecRenderer {
    public static boolean enabled = true;
    public static boolean suspended = false;
    private static final Logger LOG = ModLog.forClass(UiSpecRenderer.class);
    private static long lastDiagMs = 0L;
    private static long hudTimingSum = 0L;
    private static long hudTimingCount = 0L;
    private static long hudTimingWindowStart = 0L;
    private static float fpmOffsetX;
    private static float fpmOffsetY;
    private static boolean fpmHasOffset;
    private static final float ALARM_SHAKE_PX = 1.75F;
    private static final float TAU = 6.2831855F;
    private static final Identifier SOFT_GLOW =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/soft_glow.png");
    private static float stickProgress;
    private static final float STAGE_LIFT = 38.0F;
    private static float stickPhase;
    private static float stickSpeedSmooth;
    private static float flowPhase;
    private static float flowSpeedSmooth = 1.15F;
    private static float frameDelta = 0.016F;
    private static float frameFlow;
    private static float frameRed;
    private static float frameGlitch;
    private static float warpGrade;
    private static final int ATTITUDE_SKY = 0xFF7FC9FF;
    private static final int OD_HIDDEN = 0;
    private static final int OD_READY = 1;
    private static final int OD_CHARGE = 2;
    private static final int OD_RELEASE = 3;
    private static final int OD_OVERHEAT = 4;
    private static final int OD_COOLDOWN = 5;
    private static final float OD_LIFT_PX = 25.0F;
    private static final float OD_EXPAND_START = 0.12F;
    private static final float OD_EXPAND_SECONDS = 0.4F;
    private static final float OD_FILL_START = 0.52F;
    private static final float OD_RETRACT_SECONDS = 0.55F;
    private static final float OD_FOLD_SECONDS = 0.35F;
    private static final float OD_DROP_SECONDS = 0.45F;
    private static final float OD_HEAT_BLINK_HZ = 9.0F;
    private static final float HEAT_WARM_TINT = 1.0F;
    private static final float HEAT_SHAKE_SCALE = 0.55F;
    private static final int OD_READY_RGB = 15398655;
    private static final int OD_CHARGE_RGB = 10279167;
    private static final int OD_COOLDOWN_RGB = 16747068;
    private static final int OD_HEAT_RGB = 16734490;
    private static final float CHIP_PAD_X = 5.0F;
    private static final float CHIP_PAD_Y = 2.2F;
    private static final float CHIP_RADIUS = 3.5F;
    private static final float CHIP_BORDER = 1.2F;
    private static float frameHeat;
    private static float frameHeatAlpha = 1.0F;
    private static final float OFFLINE_BLINK_SECONDS = 1.0F;
    private static int odState = 0;
    private static float odPhaseTime;
    private static float odLift;
    private static float odOpen;
    private static float odFill;
    private static float odBlink = 1.0F;
    private static float frameShakeX;
    private static float frameShakeY;
    private static float hudPower;
    private static long hudPowerNanos;
    private static float idlePulseT;
    private static boolean idleHoverLast;
    private static final float[] PERIMETER_A = new float[2];
    private static final float[] PERIMETER_B = new float[2];
    private static float stageLevelSmooth;
    private static float gearDim = 1.0F;
    private static float stagePulse;
    private static int stageTargetLast = -1;
    private static int stagePendingTarget = -1;
    private static long stagePendingSince;
    private static String stageSwapFrom;
    private static String stageSwapText;
    private static long stageSwapStart;
    private static long stageFxLastNanos;
    private static long lastFxDiagMs;
    private static float hudPush;
    private static float hudVel;
    private static final float IDLE_RING_SIZE = 43.2F;
    private static final float IDLE_TEXT_SIZE = 19.8F;
    private static final float IDLE_PCT_SIZE = 11.7F;
    private static final float IDLE_GAP = 10.8F;
    private static final float IDLE_SUFFIX_SIZE = 8.55F;
    private static final float IDLE_CENTER_DROP = 133.6F;
    private static final float IDLE_PCT_BASELINE = 3.98F;
    private static final float IDLE_PULSE_SECONDS = 1.1F;
    private static final float IDLE_PULSE_PERIOD = 2.6F;
    private static final float IDLE_STAGE_SIZE = 10.8F;
    private static final float IDLE_STAGE_LIFT = 36.0F;
    private static final float IDLE_REFUEL_SIZE = 6.75F;
    private static final float IDLE_REFUEL_DROP = 36.0F;
    private static final float IDLE_CHROME_FADE = 2.5F;
    private static boolean brakeHeld;
    private static final float BRAKE_BLINK_HZ = 5.0F;
    private static final Map<UiSpec.Element, float[]> EDIT_BOXES = new IdentityHashMap<>();
    private static final double VERTICAL_DEADZONE = 5.0;
    private static final double VERTICAL_STEP = 5.0;
    private static final float IDLE_RING_HALF = 21.6F;
    private static long lastPullUpVoiceMs;
    private static final long PULL_UP_VOICE_COOLDOWN_MS = 2500L;

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (!UiSkin.vanilla()) {
            if (!ControlPanelScreen.isOpen() && !EffectEditMode.isActive()) {
                if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_HUD.get()) {
                    if (enabled && !suspended) {
                        Minecraft mc = Minecraft.getInstance();
                        LocalPlayer player = mc.player;
                        if (player != null && !mc.gui.hud.isHidden() && !player.isSpectator()) {
                            updateHudPower(player);
                            float hudPresence = HudPresence.now();
                            boolean idleAllowed = idleInstrumentShown(player);
                            if (hudPresence > 0.0F && (!(hudPower <= 0.002F) || idleAllowed)) {
                                UiSpec.tickReload();
                                beginEditFrame();
                                applyFrameFx();
                                long hudStartNanos = System.nanoTime();
                                Font font = mc.font;
                                int guiWidth =
                                        Minecraft.getInstance().getWindow().getGuiScaledWidth();
                                int guiHeight =
                                        Minecraft.getInstance().getWindow().getGuiScaledHeight();
                                UiScale.pushHud(graphics, guiWidth, guiHeight);
                                int w = 854;
                                int h = 480;
                                frameGather(hudPresence, w, h);
                                MsdfFont.setOutlined(true);
                                HudGather.begin(graphics, HudGather.Side.OPEN);
                                HudHorizon.render(graphics, guiWidth, guiHeight, instrumentFade() * hudBootFade());
                                HudGather.end(graphics);

                                for (UiSpec.Element element : UiSpec.elements()) {
                                    if (element.visible) {
                                        HudGather.begin(graphics, gatherSide(element));
                                        if (element.type.equals("stick")) {
                                            renderStick(graphics, element, w, h);
                                        } else if (element.type.equals("od")) {
                                            renderOd(graphics, element, w, h);
                                        } else if (element.type.equals("attitude")) {
                                            renderAttitude(graphics, element, w, h);
                                        } else if (element.type.equals("fuel")) {
                                            renderFuel(graphics, element, w, h);
                                        } else if (element.type.equals("fpm")) {
                                            renderFpm(graphics, element, w, h);
                                        } else if (element.type.equals("progress")) {
                                            renderProgress(graphics, element, w, h);
                                        } else if (element.type.equals("ap")) {
                                            renderAutopilot(graphics, element, w, h);
                                        } else if (element.type.equals("rect")) {
                                            renderRect(graphics, element, w, h);
                                        } else if (element.type.equals("shape")) {
                                            float shapeWidth = element.width > 0.0F ? element.width : 120.0F;
                                            float shapeHeight = element.size > 0.0F ? element.size : 40.0F;

                                            int shapeAnchorX = switch (element.anchor) {
                                                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                                                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                                                default -> w / 2;
                                            };

                                            int shapeAnchorY = switch (element.anchor) {
                                                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                                                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                                                default -> h / 2;
                                            };
                                            float shapeX = shapeAnchorX + element.marginX;
                                            float shapeY = shapeAnchorY + element.marginY;

                                            shapeX += switch (element.align) {
                                                case "right" -> -shapeWidth;
                                                case "center" -> -shapeWidth / 2.0F;
                                                default -> 0.0F;
                                            };
                                            float shapeSeconds =
                                                    (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
                                            float shapeProgress = element.progress;
                                            if (!element.progressBind.isEmpty()) {
                                                float max =
                                                        element.progressMax > 1.0E-4F ? element.progressMax : 1000.0F;
                                                shapeProgress = (float) Math.max(
                                                        0.0, Math.min(1.0, numericValue(element.progressBind) / max));
                                            }

                                            EDIT_BOXES.put(
                                                    element,
                                                    new float[] {shapeX, shapeY, shapeWidth, shapeHeight, shapeY});
                                            HudShape.roundedBox(
                                                    graphics,
                                                    shapeX,
                                                    shapeY,
                                                    shapeWidth,
                                                    shapeHeight,
                                                    element.ringRadius,
                                                    FxTheme.remap(element.fillColor),
                                                    FxTheme.remap(element.strokeColor),
                                                    element.strokeThickness,
                                                    FxTheme.remap(element.glowColor),
                                                    element.glowWidth,
                                                    shapeProgress,
                                                    element.sweepAmount,
                                                    element.ringSpeed,
                                                    element.ringTail,
                                                    shapeSeconds);
                                        } else {
                                            String text = resolve(element, player);
                                            if (text != null && !text.isEmpty()) {
                                                if (System.currentTimeMillis() - lastDiagMs > 1000L) {
                                                    lastDiagMs = System.currentTimeMillis();
                                                    double scale = Minecraft.getInstance()
                                                            .getWindow()
                                                            .getGuiScale();
                                                    float flow = "msdf_flow".equals(element.effect)
                                                            ? flowAmount(element)
                                                            : ("msdf_test".equals(element.type) ? 1.0F : 0.0F);
                                                    LOG.debug(
                                                            "[hud] type={} effect={} bind={} text='{}' size={} flow={} guiScale={} "
                                                                    + "renderEm={} ring={}",
                                                            new Object[] {
                                                                element.type,
                                                                element.effect,
                                                                element.bind,
                                                                text,
                                                                element.size,
                                                                flow,
                                                                scale,
                                                                Math.round(element.size * scale),
                                                                element.ringThickness
                                                            });
                                                }

                                                if (!"msdf_flow".equals(element.effect)
                                                        || !drawMsdfFlow(graphics, element, text, w, h)) {
                                                    if (!"stage_fx".equals(element.effect)
                                                            && !"stage_tint".equals(element.effect)) {
                                                        boolean brakeElement = "brake_flash".equals(element.effect);
                                                        float brakeAlpha = brakeElement ? brakeAlpha() : 1.0F;
                                                        if (!brakeElement || !(brakeAlpha <= 0.001F)) {
                                                            UiSpecRenderer.IdleSlot idle = idleSlot(element, w, h);
                                                            float formM = hudBootFade();
                                                            if (idle != null || !(formM <= 0.002F)) {
                                                                float depth = brakeElement ? 1.0F : depthScale(element);
                                                                float pixelSize = element.size * depth * hudDolly();
                                                                float sizeRatio =
                                                                        pixelSize / Math.max(0.001F, element.size);
                                                                float width = layoutWidth(
                                                                        font, text, pixelSize, element.font);

                                                                int anchorX = switch (element.anchor) {
                                                                    case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                                                                    case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" ->
                                                                        w;
                                                                    default -> w / 2;
                                                                };

                                                                int anchorY = switch (element.anchor) {
                                                                    case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                                                                    case "BOTTOM_LEFT",
                                                                            "BOTTOM_CENTER",
                                                                            "BOTTOM_RIGHT" -> h;
                                                                    default -> h / 2;
                                                                };
                                                                float specX = anchorX + element.marginX;
                                                                float specY = anchorY + element.marginY;
                                                                float x = dollyPos(specX, w / 2.0F);
                                                                float y = dollyPos(specY, h / 2.0F);

                                                                x += switch (element.align) {
                                                                    case "right" -> -width;
                                                                    case "center" -> -width / 2.0F;
                                                                    default -> 0.0F;
                                                                };
                                                                float odWordLift = "od_state".equals(element.effect)
                                                                        ? 25.0F * odLift
                                                                        : 0.0F;
                                                                float specBaseline =
                                                                        specY + element.size * 0.84F - odWordLift;
                                                                float baseline = dollyPos(specBaseline, h / 2.0F);
                                                                float suffixPixel = element.suffixSize * sizeRatio;
                                                                if (idle != null) {
                                                                    float travel = hudTravel();
                                                                    float idleWidth = layoutWidth(
                                                                            font, text, idle.size(), element.font);
                                                                    float idleSuffixWidth = 0.0F;
                                                                    if (!element.suffix.isEmpty()
                                                                            && idle.suffix() > 0.0F) {
                                                                        idleSuffixWidth = 3.0F
                                                                                + layoutWidth(
                                                                                        font,
                                                                                        element.suffix,
                                                                                        idle.suffix(),
                                                                                        element.font);
                                                                    }
                                                                    float idleX = switch (idle.align()) {
                                                                        case "right" ->
                                                                            idle.x() - idleSuffixWidth - idleWidth;
                                                                        case "center" -> idle.x() - idleWidth / 2.0F;
                                                                        default -> idle.x();
                                                                    };
                                                                    x = idleX + (x - idleX) * travel;
                                                                    baseline = idle.baseline()
                                                                            + (baseline - idle.baseline()) * travel;
                                                                    pixelSize = idle.size()
                                                                            + (pixelSize - idle.size()) * travel;
                                                                    width = layoutWidth(
                                                                            font, text, pixelSize, element.font);
                                                                    suffixPixel = idle.suffix() > 0.0F
                                                                            ? idle.suffix()
                                                                                    + (suffixPixel - idle.suffix())
                                                                                            * travel
                                                                            : suffixPixel;
                                                                }

                                                                boolean machUnitPrefix = "mach".equals(element.name)
                                                                        && element.suffix != null
                                                                        && element.suffix
                                                                                .trim()
                                                                                .equalsIgnoreCase("M");
                                                                float machPrefixWidth = 0.0F;
                                                                if (machUnitPrefix) {
                                                                    float machPrefixPixel =
                                                                            element.suffixSize * sizeRatio;
                                                                    machPrefixWidth = layoutWidth(
                                                                                    font,
                                                                                    "M ",
                                                                                    machPrefixPixel,
                                                                                    element.font)
                                                                            + 3.0F * sizeRatio;

                                                                    x += switch (element.align) {
                                                                        case "right" -> -machPrefixWidth;
                                                                        case "center" -> -machPrefixWidth / 2.0F;
                                                                        default -> 0.0F;
                                                                    };
                                                                }

                                                                float alpha = brakeElement ? 1.0F : depthAlpha(element);
                                                                int color = idle != null
                                                                        ? withDepthAlphaKeep(
                                                                                FxTheme.remap(element.color),
                                                                                alpha * brakeAlpha)
                                                                        : withDepthAlpha(
                                                                                FxTheme.remap(element.color),
                                                                                alpha * brakeAlpha);
                                                                if ("charge_state".equals(element.effect)) {
                                                                    color = withDepthAlpha(chargeColor(), 1.0F);
                                                                }

                                                                if ("vertical_state".equals(element.effect)) {
                                                                    color = withDepthAlpha(verticalColor(), 1.0F);
                                                                }

                                                                if ("terrain_warning".equals(element.effect)) {
                                                                    color = withDepthAlpha(terrainWarningColor(), 1.0F);
                                                                }

                                                                if ("chunk_state".equals(element.effect)) {
                                                                    color = withDepthAlphaKeep(chunkColor(), 1.0F);
                                                                }

                                                                if ("lock_state".equals(element.effect)) {
                                                                    color = withDepthAlpha(lockColor(), 1.0F);
                                                                }

                                                                if ("od_state".equals(element.effect)) {
                                                                    color = withDepthAlpha(odColor(), 1.0F);
                                                                }

                                                                if ("fuel_warning".equals(element.effect)) {
                                                                    color = withDepthAlpha(fuelWarningColor(), 1.0F);
                                                                }

                                                                if (idle == null
                                                                        && (element.bind.startsWith("fuel.")
                                                                                || element.bind.startsWith(
                                                                                        "attitude.heading")
                                                                                || element.bind.startsWith(
                                                                                        "attitude.slip"))) {
                                                                    color = withDepthAlpha(color, instrumentFade());
                                                                }

                                                                if ("fuel.percent".equals(element.bind)) {
                                                                    int fuelLevel = fuelLevelRgb();
                                                                    if (fuelLevel != 0) {
                                                                        color = withDepthAlphaKeep(
                                                                                0xFF000000 | fuelLevel, alpha);
                                                                    }
                                                                }

                                                                if ("od_state".equals(element.effect)) {
                                                                    drawOdChip(
                                                                            graphics, x, baseline, width, pixelSize,
                                                                            sizeRatio);
                                                                } else if (("brake_flash".equals(element.effect)
                                                                                || "chunk_state".equals(element.effect)
                                                                                || "vertical_state"
                                                                                        .equals(element.effect)
                                                                                || "fuel_warning".equals(element.effect)
                                                                                || "terrain_warning"
                                                                                        .equals(element.effect)
                                                                                || "lock_state".equals(element.effect)
                                                                                        && !"speed_lock_value"
                                                                                                .equals(element.name))
                                                                        && !text.isEmpty()) {
                                                                    drawStatusChip(
                                                                            graphics, element, player, x, baseline,
                                                                            width, pixelSize, sizeRatio, color, w, h);
                                                                }

                                                                if (machUnitPrefix) {
                                                                    float machPrefixPixel =
                                                                            element.suffixSize * sizeRatio;
                                                                    int machPrefixColor = idle != null
                                                                            ? withDepthAlphaKeep(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha)
                                                                            : withDepthAlpha(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha);
                                                                    if (!MsdfFont.draw(
                                                                            graphics,
                                                                            "M ",
                                                                            x,
                                                                            baseline,
                                                                            machPrefixPixel,
                                                                            machPrefixColor)) {
                                                                        HudRenderer.drawScaledFont(
                                                                                graphics,
                                                                                font,
                                                                                "M ",
                                                                                Math.round(x),
                                                                                Math.round(baseline
                                                                                        - machPrefixPixel * 0.84F),
                                                                                machPrefixPixel / 8.0F,
                                                                                machPrefixColor,
                                                                                element.font);
                                                                    }

                                                                    x += machPrefixWidth;
                                                                }

                                                                EDIT_BOXES.put(
                                                                        element,
                                                                        new float[] {x, y, width, pixelSize, baseline});
                                                                if (!element.suffix.isEmpty() && !machUnitPrefix) {
                                                                    float sx = x + width + 3.0F * sizeRatio;
                                                                    String suffixText = unitSuffix(element.suffix);
                                                                    int suffixColor = idle != null
                                                                            ? withDepthAlphaKeep(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha)
                                                                            : withDepthAlpha(
                                                                                    FxTheme.remap(element.suffixColor),
                                                                                    alpha);
                                                                    if (!MsdfFont.draw(
                                                                            graphics,
                                                                            suffixText,
                                                                            sx,
                                                                            baseline,
                                                                            suffixPixel,
                                                                            suffixColor)) {
                                                                        float suffixScale = suffixPixel / 8.0F;
                                                                        HudRenderer.drawScaledFont(
                                                                                graphics,
                                                                                font,
                                                                                suffixText,
                                                                                Math.round(sx),
                                                                                Math.round(
                                                                                        baseline - suffixPixel * 0.84F),
                                                                                suffixScale,
                                                                                suffixColor,
                                                                                element.font);
                                                                    }
                                                                }

                                                                if (element.type.equals("rect")) {
                                                                    int rw = Math.round(element.width);
                                                                    int rh = Math.round(pixelSize);
                                                                    EDIT_BOXES.put(
                                                                            element,
                                                                            new float[] {x, y, width, rh, y + rh});
                                                                    graphics.fill(
                                                                            Math.round(x),
                                                                            Math.round(y),
                                                                            Math.round(x) + rw,
                                                                            Math.round(y) + rh,
                                                                            HudFx.fill(color));
                                                                } else if (element.type.equals("bar")) {
                                                                    graphics.fill(
                                                                            (int) x,
                                                                            (int) y,
                                                                            (int) (x + width + element.width),
                                                                            (int) (y
                                                                                    + Math.max(1.0F, pixelSize / 4.0F)),
                                                                            HudFx.fill(color));
                                                                } else {
                                                                    boolean tintFree = brakeElement
                                                                            || "charge_state".equals(element.effect)
                                                                            || "vertical_state".equals(element.effect)
                                                                            || "terrain_warning".equals(element.effect)
                                                                            || "lock_state".equals(element.effect)
                                                                            || "fuel_warning".equals(element.effect);
                                                                    boolean flowFree =
                                                                            "od_state".equals(element.effect);
                                                                    boolean drawn = tintFree
                                                                            ? MsdfFont.drawTintFree(
                                                                                    graphics, text, x, baseline,
                                                                                    pixelSize, color)
                                                                            : (flowFree
                                                                                    ? MsdfFont.drawFlowFree(
                                                                                            graphics, text, x, baseline,
                                                                                            pixelSize, color)
                                                                                    : MsdfFont.draw(
                                                                                            graphics, text, x, baseline,
                                                                                            pixelSize, color));
                                                                    if (!drawn) {
                                                                        HudRenderer.drawScaledFont(
                                                                                graphics,
                                                                                font,
                                                                                text,
                                                                                Math.round(x),
                                                                                Math.round(y),
                                                                                pixelSize / 8.0F,
                                                                                color,
                                                                                element.font);
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    } else {
                                                        drawStageFx(
                                                                graphics,
                                                                element,
                                                                text,
                                                                w,
                                                                h,
                                                                "stage_tint".equals(element.effect));
                                                    }
                                                }
                                            }
                                        }

                                        HudGather.end(graphics);
                                    }
                                }

                                HudGather.begin(graphics, HudGather.Side.OPEN);
                                drawDenyTag(graphics, w, h);
                                HudGather.end(graphics);
                                if (hudBootFade() < 0.999F) {
                                    drawIdleChrome(graphics, player, w, h);
                                }

                                MsdfFont.setOutlined(false);
                                UiScale.popHud(graphics);
                                hudTimingSum = hudTimingSum + (System.nanoTime() - hudStartNanos);
                                hudTimingCount++;
                                long nowPerfMs = System.currentTimeMillis();
                                if (hudTimingWindowStart == 0L) {
                                    hudTimingWindowStart = nowPerfMs;
                                } else if (nowPerfMs - hudTimingWindowStart >= 2000L) {
                                    LOG.debug(
                                            "[hud-perf] frames={} avg={} ms",
                                            hudTimingCount,
                                            Math.round(hudTimingSum / 1000000.0 / hudTimingCount * 100.0) / 100.0);
                                    hudTimingSum = 0L;
                                    hudTimingCount = 0L;
                                    hudTimingWindowStart = nowPerfMs;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static float flowAmount(UiSpec.Element element) {
        float threshold = element.effectThreshold;
        return smoothstep(threshold - 50.0F, threshold + 50.0F, (float) HudRenderer.measuredKmh());
    }

    private static float flowSpeed(UiSpec.Element element) {
        return 0.55F
                + Math.min(2.2F, (float) HudRenderer.measuredKmh() / 900.0F) * Math.max(0.1F, element.effectSpeedScale);
    }

    private static float seconds() {
        return (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
    }

    private static float fract(float value) {
        return value - (float) Math.floor(value);
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Math.max(0.0F, Math.min(1.0F, (value - edge0) / (edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }

    private static float odEaseOut(float t) {
        float x = clamp01(t);
        float inv = 1.0F - x;
        return 1.0F - inv * inv * inv;
    }

    private static float odEaseInOut(float t) {
        float x = clamp01(t);
        return x * x * (3.0F - 2.0F * x);
    }

    private static void renderStick(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        float progress = FlightState.current().borderDash().active() ? 1.0F : stickProgress;
        if (!(progress <= 0.002F) && HudStick.available()) {
            float halfW = Math.max(2.0F, (element.width > 0.0F ? element.width : 34.0F) * 0.5F);
            float halfH = Math.max(2.0F, (element.size > 0.0F ? element.size : 28.0F) * 0.5F);
            float scale = 0.55F + 0.45F * Math.min(1.0F, progress);

            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float dolly = hudDolly();
            float centerX = dollyPos(anchorX + element.marginX, w / 2.0F);
            float centerY = dollyPos(anchorY + element.marginY, h / 2.0F);
            float stickX = RealisticFlight.getStickRoll();
            float stickY = -RealisticFlight.getStickPitch();
            float baseSpeed = element.ringSpeed > 0.0F ? element.ringSpeed : 0.5F;
            float targetSpeed = baseSpeed + (float) (HudRenderer.measuredKmh() / 500.0);
            stickSpeedSmooth = stickSpeedSmooth + (targetSpeed - stickSpeedSmooth) * Math.min(1.0F, frameDelta * 6.0F);
            stickPhase = (stickPhase + stickSpeedSmooth * frameDelta) % 1024.0F;
            boolean round = "circle".equalsIgnoreCase(element.shape);
            int ringColor = FxTheme.remap(element.ringColor != 0 ? element.ringColor : -1);
            HudStick.draw(
                    graphics,
                    centerX,
                    centerY,
                    halfW * scale * dolly,
                    halfH * scale * dolly,
                    withDepthAlpha(FxTheme.remap(element.color), hudBootFade()),
                    withDepthAlpha(ringColor, hudBootFade()),
                    Math.max(0.6F, element.ringThickness) * dolly,
                    stickPhase,
                    round,
                    element.dashCount > 0.0F ? element.dashCount : 2.0F,
                    progress,
                    stickX,
                    stickY,
                    2.4F * dolly,
                    frameShakeX,
                    frameShakeY,
                    frameFlow,
                    frameRed,
                    frameGlitch,
                    warpGrade,
                    frameHeat,
                    frameHeatAlpha,
                    seconds());
        }
    }

    private static void renderAttitude(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        if (HudAttitude.available()) {
            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float entrance = instrumentEntrance();
            if (!(entrance <= 0.002F)) {
                float entranceScale = 0.55F + 0.45F * Math.min(1.0F, entrance);
                float fade = instrumentFade();
                float dolly = hudDolly();
                float size = element.size > 0.0F ? element.size : 40.0F;
                float halfW =
                        Math.max(4.0F, (element.width > 0.0F ? element.width : 40.0F) * 0.5F * dolly * entranceScale);
                float halfH = Math.max(4.0F, size * 0.5F * dolly * entranceScale);
                float centerX = dollyPos(anchorX + element.marginX, w / 2.0F);
                float centerY = dollyPos(anchorY + element.marginY, h / 2.0F);
                float roll = RealisticFlight.probeRoll();
                float pitch = -RealisticFlight.probePitch();
                float pxPerDeg = 0.42F * (size / 40.0F) * dolly;
                HudAttitude.draw(
                        graphics,
                        centerX,
                        centerY,
                        halfW,
                        halfH,
                        withDepthAlpha(FxTheme.remap(element.color), fade),
                        withDepthAlpha(FxTheme.remap(element.ringColor != 0 ? element.ringColor : -1378561), fade),
                        FxConfig.attitudeFill() ? withDepthAlpha(FxTheme.remap(ATTITUDE_SKY), fade) : 0,
                        Math.max(0.6F, element.ringThickness > 0.0F ? element.ringThickness : 1.2F) * dolly,
                        roll,
                        pitch,
                        pxPerDeg,
                        playerHeading(),
                        playerSlip(),
                        frameShakeX,
                        frameShakeY,
                        frameFlow,
                        frameRed,
                        frameGlitch,
                        warpGrade,
                        frameHeat,
                        frameHeatAlpha,
                        seconds());
            }
        }
    }

    /** Picks which readouts tuck in behind the fuel ring from which side. Only the compact layout puts them around it. */
    private static HudGather.Side gatherSide(UiSpec.Element element) {
        if (element.type.equals("fuel") || "fuel_pct".equals(element.name)) {
            return HudGather.Side.CIRCLE;
        }

        if (hudPower > 0.002F) {
            return HudGather.Side.OPEN;
        }

        return switch (element.name) {
            case "speed" -> HudGather.Side.LEFT;
            case "altitude_real" -> HudGather.Side.RIGHT;
            case "chunk" -> HudGather.Side.BELOW;
            default -> HudGather.Side.OPEN;
        };
    }

    private static void frameGather(float presence, int w, int h) {
        for (UiSpec.Element element : UiSpec.elements()) {
            if (element.visible && element.type.equals("fuel")) {
                UiSpecRenderer.FuelRing ring = fuelRing(element, w, h);
                HudGather.frame(presence, ring.x(), ring.y(), Math.min(ring.halfW(), ring.halfH()));
                return;
            }
        }

        HudGather.frame(presence, w / 2.0F, idleCenterY(h), 0.0F);
    }

    private static UiSpecRenderer.FuelRing fuelRing(UiSpec.Element element, int w, int h) {
        int anchorX = switch (element.anchor) {
            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
            default -> w / 2;
        };

        int anchorY = switch (element.anchor) {
            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
            default -> h / 2;
        };
        float travel = hudTravel();
        float flightScale = 0.5F * hudDolly() * (0.55F + 0.45F * Math.min(1.0F, instrumentEntrance()));
        float flightHalfW = Math.max(4.0F, (element.width > 0.0F ? element.width : 40.0F) * flightScale);
        float flightHalfH = Math.max(4.0F, (element.size > 0.0F ? element.size : 40.0F) * flightScale);
        float flightX = dollyPos(anchorX + element.marginX, w / 2.0F);
        float flightY = dollyPos(anchorY + element.marginY, h / 2.0F);
        float idleY = idleCenterY(h);
        return new UiSpecRenderer.FuelRing(
                w / 2.0F + (flightX - w / 2.0F) * travel,
                idleY + (flightY - idleY) * travel,
                IDLE_RING_HALF + (flightHalfW - IDLE_RING_HALF) * travel,
                IDLE_RING_HALF + (flightHalfH - IDLE_RING_HALF) * travel);
    }

    private static void renderFuel(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        FlightState flight = FlightState.current();
        if (HudFuel.available()) {
            float formM = hudBootFade();
            float alpha = 1.0F - (1.0F - instrumentFade()) * formM;
            float dolly = hudDolly();
            UiSpecRenderer.FuelRing ring = fuelRing(element, w, h);
            float centerX = ring.x();
            float centerY = ring.y();
            float halfW = ring.halfW();
            float halfH = ring.halfH();
            float fill = (float) Math.max(0.0, Math.min(1.0, flight.tank().percent() / 100.0));
            int level = fuelLevelRgb();
            boolean low = flight.tank().percent() < 10.0;
            float lowBlink = low ? (seconds() * 2.0F % 1.0F < 0.5F ? 1.0F : 0.25F) : 1.0F;
            int ringBase = level != 0 ? element.color & 0xFF000000 | level : FxTheme.remap(element.color);
            int ringColor = withDepthAlphaKeep(ringBase, alpha);
            int arcRgb = level != 0
                    ? 0xFF000000 | level
                    : FxTheme.remap(element.ringColor != 0 ? element.ringColor : -1378561);
            int liquidColor = withDepthAlphaKeep(arcRgb, alpha * lowBlink);
            double heatPercent = flight.tank().heatPercent();
            float heatFill = (float) Math.max(0.0, Math.min(1.0, heatPercent / 100.0));
            boolean heatAlert = flight.tank().heatCritical();
            boolean heatWarnNow = flight.tank().heatWarn();
            float heatBlink = heatAlert ? (seconds() * 2.0F % 1.0F < 0.5F ? 1.0F : 0.35F) : 1.0F;
            int heatRgb = heatAlert ? -29681 : (heatWarnNow ? -29681 : (heatPercent >= 60.0 ? -1544132 : -2531536));
            int heatColor = withDepthAlphaKeep(0xFF000000 | heatRgb, alpha * heatBlink);
            float thickness = 1.2F
                    + (Math.max(0.6F, element.ringThickness > 0.0F ? element.ringThickness : 1.2F) * dolly - 1.2F)
                            * formM;
            float arcThickness = 2.6F
                    + (Math.max(1.0F, element.borderWidth > 0.0F ? element.borderWidth : 2.6F) * dolly - 2.6F) * formM;
            HudFuel.draw(
                    graphics,
                    centerX,
                    centerY,
                    halfW,
                    halfH,
                    ringColor,
                    liquidColor,
                    thickness,
                    arcThickness,
                    fill,
                    heatFill,
                    heatColor,
                    frameShakeX,
                    frameShakeY,
                    frameFlow,
                    frameRed,
                    frameGlitch,
                    warpGrade,
                    frameHeat,
                    frameHeatAlpha,
                    seconds());
            if (formM < 0.5F && idlePulseT > 0.0F) {
                float p = Math.min(1.0F, idlePulseT / 1.1F);
                float ghost = IDLE_RING_HALF * (1.0F + 0.75F * p);
                int ghostAlpha = Math.round(255.0F * (1.0F - p) * 0.65F);
                HudFuel.draw(
                        graphics,
                        centerX,
                        centerY,
                        ghost,
                        ghost,
                        ghostAlpha << 24 | arcRgb & 16777215,
                        0,
                        thickness,
                        arcThickness,
                        0.0F,
                        0.0F,
                        0,
                        frameShakeX,
                        frameShakeY,
                        frameFlow,
                        frameRed,
                        frameGlitch,
                        warpGrade,
                        frameHeat,
                        frameHeatAlpha,
                        seconds());
            }
        }
    }

    private static void renderFpm(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && (player.isFallFlying() || FlightState.current().hovering())) {
            if (!CameraController.isFreeLooking() && !CameraController.isFlybyActive()) {
                Vec3 motion = player.getDeltaMovement();
                double speed = motion.length();
                if (speed < 0.08) {
                    fpmHasOffset = false;
                } else {
                    Vector3f look = new Vector3f();
                    Vector3f up = new Vector3f();
                    Vector3f right = new Vector3f();
                    RawMeteorRenderer.stageCameraBasis(look, up, right);
                    double dx = motion.x / speed;
                    double dy = motion.y / speed;
                    double dz = motion.z / speed;
                    double forward = dx * look.x + dy * look.y + dz * look.z;
                    if (forward < 0.15) {
                        fpmHasOffset = false;
                    } else {
                        double rightDot = dx * right.x + dy * right.y + dz * right.z;
                        double upDot = dx * up.x + dy * up.y + dz * up.z;

                        int anchorX = switch (element.anchor) {
                            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                            default -> w / 2;
                        };

                        int anchorY = switch (element.anchor) {
                            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                            default -> h / 2;
                        };
                        float dolly = hudDolly();
                        float size = Math.max(4.0F, (element.size > 0.0F ? element.size : 10.0F) * dolly);
                        double angleX = Math.toDegrees(Math.atan2(rightDot, forward));
                        double angleY = Math.toDegrees(Math.atan2(-upDot, forward));
                        double deadX = Math.signum(angleX) * Math.max(0.0, Math.abs(angleX) - 0.35);
                        double deadY = Math.signum(angleY) * Math.max(0.0, Math.abs(angleY) - 0.35);
                        float gain = size * 0.13F;
                        float limit = size * 4.0F;
                        float targetX = (float) Math.max(-limit, Math.min(limit, deadX * gain));
                        float targetY = (float) Math.max(-limit, Math.min(limit, deadY * gain));
                        if (!fpmHasOffset) {
                            fpmOffsetX = targetX;
                            fpmOffsetY = targetY;
                            fpmHasOffset = true;
                        } else {
                            float k = 1.0F - (float) Math.exp(-Math.max(0.0F, frameDelta) * 26.0F);
                            fpmOffsetX = fpmOffsetX + (targetX - fpmOffsetX) * k;
                            fpmOffsetY = fpmOffsetY + (targetY - fpmOffsetY) * k;
                        }

                        float cx = dollyPos(anchorX + element.marginX, w / 2.0F) + fpmOffsetX;
                        float cy = dollyPos(anchorY + element.marginY, h / 2.0F) + fpmOffsetY;
                        HudHorizon.placeMarker(cx, cy);
                        float half = size * 0.5F;
                        int arcColor = warnTint(
                                withDepthAlpha(FxTheme.remap(element.color != 0 ? element.color : -864040449), 1.0F));
                        int crossColor = warnTint(withDepthAlpha(FxTheme.remap(-1), 1.0F));
                        float shakeX = frameShakeX;
                        float shakeY = frameShakeY;
                        if (HudFpm.available()) {
                            float thickness = Math.max(
                                    0.6F, (element.ringThickness > 0.0F ? element.ringThickness : 0.9F) * hudDolly());
                            HudFpm.draw(
                                    graphics,
                                    cx + shakeX,
                                    cy + shakeY,
                                    half,
                                    thickness,
                                    Math.max(1.5F, half * 0.95F),
                                    Math.max(1.1F, half * 0.26F),
                                    arcColor,
                                    crossColor,
                                    warpGrade,
                                    frameHeat,
                                    frameHeatAlpha);
                        } else {
                            int fallbackArc = HudFx.fill(arcColor);
                            int fallbackCross = HudFx.fill(crossColor);
                            drawFpmArc(graphics, cx + shakeX, cy + shakeY, half, true, fallbackArc);
                            drawFpmArc(graphics, cx + shakeX, cy + shakeY, half, false, fallbackArc);
                            int wing = Math.max(3, Math.round(half * 0.95F));
                            int gap = Math.max(1, Math.round(half * 0.1F));
                            graphics.fill(
                                    Math.round(cx + shakeX - half - wing),
                                    Math.round(cy + shakeY),
                                    Math.round(cx + shakeX - half - gap),
                                    Math.round(cy + shakeY) + 1,
                                    fallbackCross);
                            graphics.fill(
                                    Math.round(cx + shakeX + half + gap),
                                    Math.round(cy + shakeY),
                                    Math.round(cx + shakeX + half + wing),
                                    Math.round(cy + shakeY) + 1,
                                    fallbackCross);
                            drawFpmDot(graphics, cx + shakeX, cy + shakeY, fallbackCross);
                        }
                    }
                }
            } else {
                fpmHasOffset = false;
            }
        }
    }

    private static void drawFpmArc(
            GuiGraphicsExtractor graphics, float cx, float cy, float radius, boolean top, int color) {
        int steps = Math.max(24, Math.round(radius * 8.0F));

        for (int i = 0; i <= steps; i++) {
            double angle = Math.toRadians(20.0 + 140.0 * i / steps);
            float x = cx + radius * (float) Math.cos(angle);
            float y = cy + (top ? -1.0F : 1.0F) * radius * (float) Math.sin(angle);
            int px = Math.round(x);
            int py = Math.round(y);
            graphics.fill(px, py, px + 1, py + 1, color);
        }
    }

    private static void drawFpmDot(GuiGraphicsExtractor graphics, float cx, float cy, int color) {
        int x = Math.round(cx);
        int y = Math.round(cy);
        graphics.fill(x - 1, y, x + 2, y + 1, color);
        graphics.fill(x, y - 1, x + 2, y, color);
        graphics.fill(x, y + 1, x + 2, y + 2, color);
    }

    private static void renderProgress(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        if (FlightState.current().borderDash().active()) {
            float progress = element.progress;
            if (!element.progressBind.isEmpty()) {
                float max = element.progressMax > 1.0E-4F ? element.progressMax : 100.0F;
                progress = (float) Math.max(0.0, Math.min(1.0, numericValue(element.progressBind) / max));
            }
            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float dolly = hudDolly();
            float width = (element.width > 0.0F ? element.width : 96.0F) * dolly;
            float height = Math.max(1.0F, (element.size > 0.0F ? element.size : 2.6F) * dolly);
            float left = dollyPos(anchorX + element.marginX, w / 2.0F) - width * 0.5F;
            float top = dollyPos(anchorY + element.marginY, h / 2.0F) - height * 0.5F;
            int track = HudFx.fill(warnTint(FxTheme.remap(element.color != 0 ? element.color : 1719650815)));
            int fill = HudFx.fill(warnTint(FxTheme.remap(element.ringColor != 0 ? element.ringColor : -8402433)));
            graphics.fill(Math.round(left), Math.round(top), Math.round(left + width), Math.round(top + height), track);
            graphics.fill(
                    Math.round(left),
                    Math.round(top),
                    Math.round(left + width * Math.min(1.0F, progress)),
                    Math.round(top + height),
                    fill);
        }
    }

    private static void renderAutopilot(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        FlightState flight = FlightState.current();
        if (flight.autopilot().active()) {
            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float depth = depthScale(element);
            float dolly = hudDolly();
            float sizeBase = element.size > 0.0F ? element.size : 7.614F;
            float valueSizeBase = element.suffixSize > 0.0F ? element.suffixSize : sizeBase * 0.872F;
            float size = sizeBase * depth * dolly;
            float valueSize = valueSizeBase * depth * dolly;
            float gap = element.ringThickness > 0.0F ? element.ringThickness : sizeBase * 1.09F;
            float x = dollyPos(anchorX + element.marginX, w / 2.0F);
            float baseline = dollyPos(anchorY + element.marginY + sizeBase * 0.84F, h / 2.0F);
            float valueBaseline = baseline + gap * (size / sizeBase);
            boolean dry = flight.tank().empty();
            int color = autopilotColor(dry);
            String word = "A/P";
            String value = dry ? "- - -" : "(" + Math.round(flight.autopilot().targetAltitude()) + " M)";
            float wordWidth = Math.max(1.0F, MsdfFont.width(word, size));
            float valueWidth = Math.max(1.0F, MsdfFont.width(value, valueSize));
            float blockWidth = Math.max(wordWidth, valueWidth);
            float wordX = x + (blockWidth - wordWidth) * 0.5F;
            float valueX = x + (blockWidth - valueWidth) * 0.5F;
            Font font = Minecraft.getInstance().font;
            if (!MsdfFont.drawTintFree(graphics, word, wordX, baseline, size, color)) {
                HudRenderer.drawScaledFont(
                        graphics,
                        font,
                        word,
                        Math.round(wordX),
                        Math.round(baseline - size * 0.84F),
                        size / 8.0F,
                        color,
                        element.font);
            }

            if (!MsdfFont.drawTintFree(graphics, value, valueX, valueBaseline, valueSize, color)) {
                HudRenderer.drawScaledFont(
                        graphics,
                        font,
                        value,
                        Math.round(valueX),
                        Math.round(valueBaseline - valueSize * 0.84F),
                        valueSize / 8.0F,
                        color,
                        element.font);
            }

            float top = baseline - size * 0.84F;
            float bottom = valueBaseline + valueSize * 0.16F;
            drawChip(
                    graphics,
                    x + blockWidth * 0.5F,
                    (top + bottom) * 0.5F,
                    blockWidth * 0.5F + 5.0F,
                    (bottom - top) * 0.5F + 2.2F,
                    warnTint(color),
                    1.0F,
                    false,
                    false,
                    false);
        }
    }

    private static void renderOd(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        if (HudOd.available() && !(odOpen <= 0.002F)) {
            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float cx = dollyPos(anchorX + element.marginX, w / 2.0F);
            float cy = dollyPos(anchorY + element.marginY, h / 2.0F);
            float dolly = hudDolly();
            float halfW = Math.max(3.0F, (element.width > 0.0F ? element.width : 116.0F) * 0.5F * dolly);
            float halfH = Math.max(3.0F, (element.size > 0.0F ? element.size : 20.0F) * 0.5F * dolly);
            int rgb = odRgb();

            HudOd.draw(
                    graphics,
                    cx,
                    cy,
                    halfW,
                    halfH,
                    withDepthAlpha(0xFF000000 | rgb, hudBootFade()),
                    withDepthAlpha(
                            switch (odState) {
                                case 2 -> {
                                    int specRgb = FxTheme.remap(element.ringColor != 0 ? element.ringColor : 8374783)
                                            & 16777215;
                                    yield -1711276032 | specRgb;
                                }
                                case 3 -> -1476395008 | FxTheme.remap(-1) & 16777215;
                                case 4 -> Math.round(224.0F * odBlink) << 24 | 16734490;
                                case 5 -> Math.round(160.0F * odBlink) << 24 | 16747068;
                                default -> 1711276032 | FxTheme.remap(-1) & 16777215;
                            },
                            hudBootFade()),
                    element.borderWidth > 0.0F ? element.borderWidth : 1.2F,
                    4.0F,
                    odFill,
                    odOpen,
                    odBlink,
                    frameShakeX,
                    frameShakeY,
                    0.0F,
                    frameRed,
                    frameGlitch,
                    warpGrade,
                    seconds());
        }
    }

    private static void drawOdChip(
            GuiGraphicsExtractor graphics, float x, float baseline, float width, float pixelSize, float sizeRatio) {
        if (HudOd.available() && odState != 0 && !(width <= 0.0F)) {
            float halfW = width * 0.5F + 5.0F * sizeRatio;
            float halfH = pixelSize * 0.5F + 2.2F * sizeRatio;
            int chipColor = odColor();
            float chipAlpha = 1.0F;
            if (odState == 4) {
                chipColor = -42726;
                chipAlpha = 1.0F;
            }

            drawChip(
                    graphics,
                    x + width * 0.5F,
                    baseline - pixelSize * 0.34F,
                    halfW,
                    halfH,
                    chipColor,
                    chipAlpha,
                    false,
                    true,
                    true);
        }
    }

    private static void drawStatusChip(
            GuiGraphicsExtractor graphics,
            UiSpec.Element element,
            LocalPlayer player,
            float x,
            float baseline,
            float width,
            float pixelSize,
            float sizeRatio,
            int color,
            int w,
            int h) {
        float halfW = width * 0.5F + 5.0F * sizeRatio;
        float halfH = pixelSize * 0.5F + 2.2F * sizeRatio;
        float centerY = baseline - pixelSize * 0.34F;
        if ("lock_state".equals(element.effect)) {
            for (UiSpec.Element other : UiSpec.elements()) {
                if ("speed_lock_value".equals(other.name) && other.visible) {
                    String valueText = resolve(other, player);
                    if (valueText != null && !valueText.isEmpty()) {
                        float valuePixel = other.size * depthScale(other) * hudDolly();
                        float valueWidth = Math.max(1.0F, Math.round(MsdfFont.width(valueText, valuePixel)));

                        int valueAnchorY = switch (other.anchor) {
                            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                            default -> h / 2;
                        };
                        float valueBaseline = dollyPos(valueAnchorY + other.marginY + other.size * 0.84F, h / 2.0F);
                        float top = Math.min(baseline - pixelSize * 0.84F, valueBaseline - valuePixel * 0.84F);
                        float bottom = Math.max(baseline + pixelSize * 0.16F, valueBaseline + valuePixel * 0.16F);
                        centerY = (top + bottom) * 0.5F;
                        halfW = Math.max(width, valueWidth) * 0.5F + 5.0F * sizeRatio;
                        halfH = (bottom - top) * 0.5F + 2.2F * sizeRatio;
                    }
                }
            }
        }

        boolean chunkChip = "chunk_state".equals(element.effect);
        drawChip(
                graphics,
                x + width * 0.5F,
                centerY,
                halfW,
                halfH,
                color,
                1.0F,
                chunkChip,
                chunkChip,
                true,
                chunkChip ? 1.0F : hudBootFade());
    }

    private static void drawChip(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            float extraAlpha) {
        drawChip(graphics, centerX, centerY, halfW, halfH, color, extraAlpha, true, true, true);
    }

    private static void drawChip(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            float extraAlpha,
            boolean eatFlow,
            boolean eatGlitch,
            boolean eatRed) {
        drawChip(
                graphics, centerX, centerY, halfW, halfH, color, extraAlpha, eatFlow, eatGlitch, eatRed, hudBootFade());
    }

    private static void drawChip(
            GuiGraphicsExtractor graphics,
            float centerX,
            float centerY,
            float halfW,
            float halfH,
            int color,
            float extraAlpha,
            boolean eatFlow,
            boolean eatGlitch,
            boolean eatRed,
            float formScale) {
        if (HudOd.available() && !(halfW <= 0.0F) && !(halfH <= 0.0F)) {
            int chipColor = heatRgb(color);
            float chipAlpha = extraAlpha;
            if (frameHeat > 0.001F) {
                chipColor = 0xFF000000 | chipColor & 16777215;
                chipAlpha = extraAlpha * frameHeatAlpha;
            }

            chipAlpha *= formScale;
            float glitch = eatGlitch ? frameGlitch * 0.45F : 0.0F;
            HudOd.draw(
                    graphics,
                    centerX,
                    centerY,
                    halfW,
                    halfH,
                    chipColor,
                    0,
                    1.2F,
                    3.5F,
                    0.0F,
                    1.0F,
                    chipAlpha,
                    frameShakeX,
                    frameShakeY,
                    eatFlow ? frameFlow : 0.0F,
                    eatRed ? frameRed : 0.0F,
                    glitch,
                    warpGrade,
                    seconds());
        }
    }

    private static int heatRgb(int color) {
        if (frameHeat <= 0.001F) {
            return color;
        }

        float k = frameHeat;
        int r = Math.round((color >>> 16 & 0xFF) * (1.0F - k) + 255.0F * k);
        int g = Math.round((color >>> 8 & 0xFF) * (1.0F - k) + 140.0F * k);
        int b = Math.round((color & 0xFF) * (1.0F - k) + 15.0F * k);
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int odRgb() {
        int rgb = switch (odState) {
            case 2 -> 10279167;
            case 3 -> 16777215;
            case 4 -> 16734490;
            case 5 -> 16747068;
            default -> 15398655;
        };
        return themed(rgb);
    }

    private static void renderRect(GuiGraphicsExtractor g, UiSpec.Element e, int screenW, int screenH) {
        int anchorX = switch (e.anchor) {
            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> screenW;
            default -> screenW / 2;
        };

        int anchorY = switch (e.anchor) {
            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> screenH;
            default -> screenH / 2;
        };
        int rx = Math.round(anchorX + e.marginX - e.width / 2.0F);
        int ry = Math.round(anchorY + e.marginY - e.size / 2.0F);
        int rw = Math.round(e.width);
        int rh = Math.round(e.size);
        float tsec = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
        float pulse = e.pulse ? 0.55F + 0.45F * (0.5F + 0.5F * (float) Math.sin(tsec * e.pulseSpeed)) : 1.0F;
        if (e.glowColor != 0 && e.glowRadius > 0.0F) {
            float blur = e.glowRadius * (0.6F + 0.4F * pulse);
            float glowAlpha = (e.glowColor >>> 24 & 0xFF) / 255.0F * 0.9F * pulse;
            drawSoftGlowRect(
                    g,
                    Math.round(rx - blur),
                    Math.round(ry - blur),
                    Math.round(rw + blur * 2.0F),
                    Math.round(rh + blur * 2.0F),
                    FxTheme.remap(e.glowColor) & 16777215,
                    glowAlpha);
        }

        if (e.gradientTop != 0 || e.gradientBottom != 0) {
            float perimeter = 2.0F * (rw + rh);
            float head = tsec * 1.9F % 1.0F * perimeter;
            float tailLength = Math.min(perimeter * 0.18F, 120.0F);

            for (int s = 0; s < 14; s++) {
                float a0 = (head - tailLength * s / 14.0F + perimeter) % perimeter;
                float a1 = (a0 + tailLength / 14.0F) % perimeter;
                int alpha = Math.round(229.5F * (1.0F - s / 14.0F));
                drawPerimeterSegment(g, a0, a1, rx, ry, rw, rh, alpha << 24 | 16777215);
            }
        }

        int plateAlpha = Math.round(255.0F * pulse);
        if (e.gradientTop == 0 && e.gradientBottom == 0) {
            g.fill(rx, ry, rx + rw, ry + rh, plateAlpha << 24 | FxTheme.remap(e.color) & 16777215);
        } else {
            int top = plateAlpha << 24 | FxTheme.remap(e.gradientTop) & 16777215;
            int bottom = plateAlpha << 24 | FxTheme.remap(e.gradientBottom) & 16777215;
            if (e.gradientMid != 0) {
                int mid = plateAlpha << 24 | e.gradientMid & 16777215;
                int midY = ry + rh / 2;
                g.fillGradient(rx, ry, rx + rw, midY, top, mid);
                g.fillGradient(rx, midY, rx + rw, ry + rh, mid, bottom);
            } else {
                g.fillGradient(rx, ry, rx + rw, ry + rh, top, bottom);
            }
        }

        g.enableScissor(rx, ry, rx + rw, ry + rh);
        int baseTop = withAlpha(16777215, 0.86F);
        int baseMid = withAlpha(16448255, 0.84F);
        int baseBottom = withAlpha(16776447, 0.86F);
        int midY = ry + Math.round(rh * 0.55F);
        g.fillGradient(rx, ry, rx + rw, midY, baseTop, baseMid);
        g.fillGradient(rx, midY, rx + rw, ry + rh, baseMid, baseBottom);
        float shift = tsec * 90.0F % 360.0F;
        float slide = (float) Math.sin(tsec * 0.9F) * rw * 0.6F;
        float gx0 = rx - rw * 0.2F;
        float gy0 = ry;
        float gx1 = rx + rw * 1.2F;
        float gy1 = ry + rh;
        int strips = Math.max(
                16,
                Math.min(
                        512,
                        Math.round(rw
                                * Math.max(1, (int)
                                        Minecraft.getInstance().getWindow().getGuiScale())
                                / 2.0F)));

        for (int i = 0; i < strips; i++) {
            float sx0 = rx + (float) rw * i / strips;
            float sx1 = rx + (float) rw * (i + 1) / strips;
            float px = (sx0 + sx1) * 0.5F - slide;
            int top = sheenColor(px, ry, gx0, gy0, gx1, gy1, shift);
            int bottom = sheenColor(px, ry + rh, gx0, gy0, gx1, gy1, shift);
            g.fillGradient(Math.round(sx0), ry, Math.round(sx1) + 1, ry + rh, top, bottom);
        }

        for (int i = 0; i < 4; i++) {
            float phase = tsec * (0.65F + i * 0.12F) + i * 1.9F;
            float cx = rx + rw * (0.5F + 0.35F * (float) Math.sin(phase));
            float cy = ry + rh * (0.5F + 0.32F * (float) Math.cos(phase * 1.1F + i));
            float radius = Math.max(rw, rh) * (0.6F + 0.15F * i);
            float hue = (shift + i * 85.0F) % 360.0F;
            drawSoftGlow(g, cx, cy, radius, hslRgb(hue, 1.0F, 0.78F), 0.1F * pulse);
        }

        g.disableScissor();
        if (e.borderColor != 0 && e.borderWidth > 0.0F) {
            int b = Math.max(1, Math.round(e.borderWidth));
            int bc = FxTheme.remap(e.borderColor);
            g.fill(rx, ry, rx + rw, ry + b, bc);
            g.fill(rx, ry + rh - b, rx + rw, ry + rh, bc);
            g.fill(rx, ry, rx + b, ry + rh, bc);
            g.fill(rx + rw - b, ry, rx + rw, ry + rh, bc);
        }
    }

    private static void drawPerimeterSegment(
            GuiGraphicsExtractor g, float from, float to, int rx, int ry, int rw, int rh, int argb) {
        perimeterPoint(from, rx, ry, rw, rh, PERIMETER_A);
        perimeterPoint(to, rx, ry, rw, rh, PERIMETER_B);
        float dx = PERIMETER_B[0] - PERIMETER_A[0];
        float dy = PERIMETER_B[1] - PERIMETER_A[1];
        int steps = Math.max(2, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy) / 1.5));
        int soft = (argb >>> 24 & 0xFF) / 3 << 24 | argb & 16777215;

        for (int s = 0; s <= steps; s++) {
            float t = (float) s / steps;
            int x = Math.round(PERIMETER_A[0] + dx * t);
            int y = Math.round(PERIMETER_A[1] + dy * t);
            g.fill(x - 2, y - 2, x + 2, y + 2, soft);
            g.fill(x - 1, y - 1, x + 1, y + 1, argb);
        }
    }

    private static void perimeterPoint(float distance, int rx, int ry, int rw, int rh, float[] out) {
        float perimeter = 2.0F * (rw + rh);
        float p = (distance % perimeter + perimeter) % perimeter;
        if (p < rw) {
            out[0] = rx + p;
            out[1] = ry;
        } else {
            p -= rw;
            if (p < rh) {
                out[0] = rx + rw;
                out[1] = ry + p;
            } else {
                p -= rh;
                if (p < rw) {
                    out[0] = rx + rw - p;
                    out[1] = ry + rh;
                } else {
                    p -= rw;
                    out[0] = rx;
                    out[1] = ry + rh - p;
                }
            }
        }
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        return a << 24 | rgb & 16777215;
    }

    private static int sheenColor(float px, float py, float gx0, float gy0, float gx1, float gy1, float shift) {
        float dx = gx1 - gx0;
        float dy = gy1 - gy0;
        float t = ((px - gx0) * dx + (py - gy0) * dy) / (dx * dx + dy * dy);
        t = Math.max(0.0F, Math.min(1.0F, t));
        float f = t * 6.0F;
        int index = Math.max(0, Math.min(5, (int) f));
        float local = Math.max(0.0F, Math.min(1.0F, f - index));
        int from = hslArgb((shift + index * 60.0F) % 360.0F, 0.98F, 0.62F, 0.62F);
        int to = hslArgb((shift + (index + 1) * 60.0F) % 360.0F, 0.98F, 0.62F, 0.62F);
        return lerpArgb(from, to, local);
    }

    private static int lerpArgb(int from, int to, float t) {
        int a = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * t);
        int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * t);
        int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * t);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static int hslArgb(float hueDegrees, float saturation, float lightness, float alpha) {
        return withAlpha(hslRgb(hueDegrees, saturation, lightness), alpha);
    }

    private static int hslRgb(float hueDegrees, float saturation, float lightness) {
        float hue = (hueDegrees % 360.0F + 360.0F) % 360.0F / 360.0F;
        float q = lightness < 0.5F ? lightness * (1.0F + saturation) : lightness + saturation - lightness * saturation;
        float p = 2.0F * lightness - q;
        float r = hueToChannel(p, q, hue + 0.33333334F);
        float g = hueToChannel(p, q, hue);
        float b = hueToChannel(p, q, hue - 0.33333334F);
        return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
    }

    private static float hueToChannel(float p, float q, float t) {
        float value = t;
        if (value < 0.0F) {
            value++;
        }

        if (value > 1.0F) {
            value--;
        }

        if (value < 0.16666667F) {
            return p + (q - p) * 6.0F * value;
        } else if (value < 0.5F) {
            return q;
        } else {
            return value < 0.6666667F ? p + (q - p) * (0.6666667F - value) * 6.0F : p;
        }
    }

    private static void drawSoftGlow(GuiGraphicsExtractor g, float cx, float cy, float radius, int rgb, float alpha) {
        int size = Math.round(radius * 2.0F);
        if (size >= 2) {
            int tint = net.minecraft.util.ARGB.colorFromFloat(
                    Math.clamp(alpha * 2.4F, 0.0F, 1.0F),
                    (rgb >> 16 & 0xFF) / 255.0F,
                    (rgb >> 8 & 0xFF) / 255.0F,
                    (rgb & 0xFF) / 255.0F);
            g.blit(
                    GuiPipeline.TEXTURED,
                    SOFT_GLOW,
                    Math.round(cx - radius),
                    Math.round(cy - radius),
                    0.0F,
                    0.0F,
                    size,
                    size,
                    64,
                    64,
                    64,
                    64,
                    tint);
        }
    }

    private static void drawSoftGlowRect(
            GuiGraphicsExtractor g, int x, int y, int width, int height, int rgb, float alpha) {
        if (width > 0 && height > 0 && !(alpha <= 0.0F)) {
            int tint = net.minecraft.util.ARGB.colorFromFloat(
                    Math.clamp(alpha, 0.0F, 1.0F),
                    (rgb >> 16 & 0xFF) / 255.0F,
                    (rgb >> 8 & 0xFF) / 255.0F,
                    (rgb & 0xFF) / 255.0F);
            g.blit(GuiPipeline.TEXTURED, SOFT_GLOW, x, y, 0.0F, 0.0F, width, height, 64, 64, 64, 64, tint);
        }
    }

    private static float elementDepth(String name) {
        if ("stage".equals(name)) {
            return -0.55F;
        } else if ("speed".equals(name) || "mach".equals(name)) {
            return -0.1F;
        } else {
            return !"altitude".equals(name) && !"altitude_real".equals(name) ? 0.12F : 0.3F;
        }
    }

    private static float depthScale(UiSpec.Element element) {
        return Math.max(0.5F, 1.0F - 0.13F * elementDepth(element.name));
    }

    private static float hudDolly() {
        return Math.max(0.55F, Math.min(1.25F, 1.0F - 0.1F * hudPush)) * (0.58F + 0.42F * hudBootFade());
    }

    private static float dollyPos(float spec, float centre) {
        return centre + (spec - centre) * hudDolly();
    }

    private static float depthAlpha(UiSpec.Element element) {
        return Math.max(0.45F, 1.0F - 0.12F * Math.max(0.0F, elementDepth(element.name)) - 0.05F * hudPush);
    }

    private static int withDepthAlpha(int color, float scale) {
        float factor = Math.max(0.0F, Math.min(1.0F, scale)) * hudBootFade();
        int alpha = Math.round((color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 16777215;
    }

    private static int withDepthAlphaKeep(int color, float scale) {
        float factor = Math.max(0.0F, Math.min(1.0F, scale));
        int alpha = Math.round((color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 16777215;
    }

    private static float idleCenterY(int h) {
        return h / 2.0F + 133.6F;
    }

    private static boolean idleHovering(LocalPlayer player) {
        return player != null && FlightState.current().hovering();
    }

    private static UiSpecRenderer.IdleSlot idleSlot(UiSpec.Element element, int w, int h) {
        float cx = w / 2.0F;
        float cy = idleCenterY(h);

        return switch (element.name) {
            case "chunk" -> new UiSpecRenderer.IdleSlot(cx, cy + 36.0F, 6.75F, "center", -1.0F);
            case "fuel_pct" -> new UiSpecRenderer.IdleSlot(cx, cy + 3.98F, 11.7F, "center", -1.0F);
            case "speed" ->
                new UiSpecRenderer.IdleSlot(cx - IDLE_RING_HALF - 10.8F, cy + 6.732F, 19.8F, "right", 8.55F);
            case "altitude_real" ->
                new UiSpecRenderer.IdleSlot(cx + IDLE_RING_HALF + 10.8F, cy + 6.732F, 19.8F, "left", 8.55F);
            default -> null;
        };
    }

    private static void drawIdleChrome(GuiGraphicsExtractor graphics, LocalPlayer player, int w, int h) {
        float formM = hudBootFade();
        float alpha = Math.max(0.0F, 1.0F - Math.min(1.0F, formM * 2.5F));
        if (!(alpha <= 0.004F)) {
            float cx = w / 2.0F;
            float cy = idleCenterY(h);
            UiSpec.Element stageElement = null;

            for (UiSpec.Element candidate : UiSpec.elements()) {
                if ("stage.en".equals(candidate.bind) && candidate.visible) {
                    stageElement = candidate;
                    break;
                }
            }

            if (stageElement != null) {
                String word = resolve(stageElement, player);
                if (word != null && !word.isEmpty()) {
                    float size = 10.8F;
                    float width = Math.max(1.0F, MsdfFont.width(word, size));
                    float baseline = cy - 36.0F;
                    int rgb = FxTheme.remap(stageElement.color != 0 ? stageElement.color : -1378561) & 16777215;
                    int argb = withAlphaFraction(0xFF000000 | rgb, alpha);
                    HudGather.begin(graphics, HudGather.Side.ABOVE);
                    drawChip(
                            graphics,
                            cx,
                            baseline - size * 0.34F,
                            width * 0.5F + 5.0F,
                            size * 0.5F + 2.2F,
                            0xFF000000 | rgb,
                            1.0F,
                            false,
                            false,
                            true,
                            alpha);
                    if (!MsdfFont.drawTintFree(graphics, word, cx - width / 2.0F, baseline, size, argb)) {
                        Font font = Minecraft.getInstance().font;
                        HudRenderer.drawScaledFont(
                                graphics,
                                font,
                                word,
                                Math.round(cx - width / 2.0F),
                                Math.round(baseline - size * 0.84F),
                                size / 8.0F,
                                argb,
                                stageElement.font);
                    }

                    HudGather.end(graphics);
                }
            }

            String refuel = idleRefuelText();
            if (!refuel.isEmpty() && chunkLabel().isEmpty()) {
                float size = 6.75F;
                float width = Math.max(1.0F, MsdfFont.width(refuel, size));
                int refuelRgb = FxTheme.remap(-1378561) & 16777215;
                int argb = withAlphaFraction(0xFF000000 | refuelRgb, alpha);
                HudGather.begin(graphics, HudGather.Side.BELOW);
                drawChip(
                        graphics,
                        cx,
                        cy + 36.0F - size * 0.34F,
                        width * 0.5F + 5.0F,
                        size * 0.5F + 2.2F,
                        0xFF000000 | refuelRgb,
                        1.0F,
                        false,
                        false,
                        true,
                        alpha);
                if (!MsdfFont.drawTintFree(graphics, refuel, cx - width / 2.0F, cy + 36.0F, size, argb)) {
                    Font font = Minecraft.getInstance().font;
                    HudRenderer.drawScaledFont(
                            graphics,
                            font,
                            refuel,
                            Math.round(cx - width / 2.0F),
                            Math.round(cy + 36.0F - size * 0.84F),
                            size / 8.0F,
                            argb,
                            "michroma");
                }

                HudGather.end(graphics);
            }
        }
    }

    private static String idleRefuelText() {
        FlightState flight = FlightState.current();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !player.isFallFlying() && ElytraPhysics.wearingUnit(player)) {
            if (!idleHovering(player) && !(flight.tank().percent() >= 99.95)) {
                double remaining = flight.tank().refuelSeconds();
                if (remaining < 0.5) {
                    return "";
                }

                long secs = Math.max(1L, Math.round(remaining));
                String time = secs >= 60L ? String.format("%dm%02ds", secs / 60L, secs % 60L) : secs + "s";
                return "FULL IN " + time;
            } else {
                return "";
            }
        } else {
            return "";
        }
    }

    private static int fuelLevelRgb() {
        double pct = FlightState.current().tank().percent();
        if (pct < 10.0) {
            return 16726830;
        } else if (pct < 25.0) {
            return 16747068;
        } else {
            return pct < 50.0 ? 16765514 : 0;
        }
    }

    private static int withAlphaFraction(int color, float alpha) {
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
        return a << 24 | color & 16777215;
    }

    private static float instrumentEntrance() {
        return FlightState.current().borderDash().active() ? 1.0F : Math.max(0.0F, Math.min(1.0F, stickProgress));
    }

    private static float instrumentFade() {
        return Math.min(1.0F, instrumentEntrance() * 1.25F);
    }

    private static void updateHudPower(LocalPlayer player) {
        long now = System.nanoTime();
        float delta = hudPowerNanos == 0L ? 0.016F : Math.min(0.1F, (float) (now - hudPowerNanos) / 1.0E9F);
        hudPowerNanos = now;
        boolean flying = flyingForm(player);
        float rate = flying ? 1.75F : 1.95F;
        hudPower = Math.min(1.0F, Math.max(0.0F, hudPower + (flying ? rate : -rate) * delta));
    }

    private static boolean flyingForm(LocalPlayer player) {
        FlightState flight = FlightState.current();
        if (player == null) {
            return false;
        }

        boolean worn = ElytraPhysics.wearingUnit(player);
        return !worn
                ? false
                : player.isFallFlying()
                        || flight.stage() != 0
                        || flight.borderDash().active();
    }

    private static boolean idleInstrumentShown(LocalPlayer player) {
        return player != null && hudPower <= 0.002F && ElytraPhysics.wearingUnit(player);
    }

    private static float hudBootFade() {
        float t = Math.min(1.0F, Math.max(0.0F, hudPower));
        return t * t * (3.0F - 2.0F * t);
    }

    private static float hudTravel() {
        float t = 1.0F - hudBootFade();
        return 1.0F - t * t * t;
    }

    private static int brakeStageColor() {
        float on = seconds() * 5.0F % 1.0F < 0.55F ? 1.0F : 0.22F;
        return Math.round(255.0F * on) << 24 | 16747068;
    }

    private static float brakeAlpha() {
        if (stageTargetLast >= 1 && brakeHeld) {
            if (HudRenderer.measuredKmh() < 100.0) {
                return 1.0F;
            } else {
                return seconds() * 5.0F % 1.0F < 0.55F ? 1.0F : 0.0F;
            }
        } else {
            return 0.0F;
        }
    }

    public static int stageTarget() {
        FlightState flight = FlightState.current();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && ElytraPhysics.wearingUnit(mc.player)
                && (mc.player.isFallFlying() || flight.stage() > 0)) {
            int stage = flight.stage();
            if (stage >= 3) {
                return 4;
            } else if (stage >= 2) {
                return 3;
            } else {
                return stage >= 1 ? 2 : 1;
            }
        } else {
            return -1;
        }
    }

    private static void drawDenyTag(GuiGraphicsExtractor graphics, int w, int h) {
        FlightState flight = FlightState.current();
        int pulse = flight.refusal().pulseTicks();
        if (pulse > 0) {
            String head = "BOOST DENIED";
            String why = flight.refusal().reason() == 2 ? "HEAT CAPACITY ALMOST FULL" : "NOT ENOUGH FUEL";
            float life = Math.min(1.0F, (float) pulse / Math.max(1, DabrBoost.denyPulseLength()));
            float strobe = seconds() * 8.0F % 1.0F < 0.5F ? 1.0F : 0.35F;
            int alpha = Math.round(255.0F * life * strobe);
            float dolly = hudDolly();
            float headPixel = 9.0F * dolly;
            float whyPixel = 7.0F * dolly;
            float baseline = h / 2.0F + 26.0F;
            drawDenyLine(graphics, head, w, baseline, headPixel, alpha << 24 | 16726830);
            drawDenyLine(graphics, why, w, baseline + 12.0F * dolly, whyPixel, (int) (alpha * 0.85F) << 24 | 16738890);
        }
    }

    private static void drawDenyLine(
            GuiGraphicsExtractor graphics, String text, int w, float baseline, float pixel, int color) {
        float x = w / 2.0F - MsdfFont.width(text, pixel) / 2.0F;
        if (!MsdfFont.drawTintFree(graphics, text, x, baseline, pixel, color)) {
            HudRenderer.drawScaledFont(
                    graphics,
                    Minecraft.getInstance().font,
                    text,
                    Math.round(x),
                    Math.round(baseline - pixel * 0.84F),
                    pixel / 8.0F,
                    color,
                    null);
        }
    }

    private static void applyFrameFx() {
        FlightState flight = FlightState.current();
        HudTuning.tick();
        long now = System.nanoTime();
        float delta = stageFxLastNanos == 0L ? 0.016F : Math.min(0.1F, (float) (now - stageFxLastNanos) / 1.0E9F);
        stageFxLastNanos = now;
        frameDelta = delta;
        int target = stageTarget();
        long nowMillis = System.currentTimeMillis();
        if (target != stageTargetLast) {
            if (target != stagePendingTarget) {
                stagePendingTarget = target;
                stagePendingSince = nowMillis;
            } else if (nowMillis - stagePendingSince >= 220L) {
                if (stageTargetLast >= 0 && target > stageTargetLast && target >= 4) {
                    stagePulse = 1.0F;
                }

                stageTargetLast = target;
                stagePendingTarget = -1;
            }
        } else {
            stagePendingTarget = -1;
        }

        stageLevelSmooth = stageLevelSmooth + (Math.max(0, target) - stageLevelSmooth) * Math.min(1.0F, delta * 9.0F);
        stagePulse = Math.max(0.0F, stagePulse - delta * 1.7F);
        float secs = seconds();
        float kmh = (float) HudRenderer.measuredKmh();
        float dimTarget = DabrBoost.belowGearMinimum(kmh / 72.0) ? 0.45F : 1.0F;
        gearDim += (dimTarget - gearDim) * Math.min(1.0F, delta * 7.0F);
        float mach = kmh / 1111.0F;
        float flow = 0.0F;
        double ceilingKmh = Math.max(1.0, HudTuning.kmh(DabrBoost.getStageCeiling(2)));
        float redStart = (float) (ceilingKmh * 0.93);
        float redRamp = Math.max(40.0F, (float) ((ceilingKmh - redStart) * 0.3));
        float red = smoothstep(redStart, redStart + redRamp, kmh);
        float over = Math.max(0.0F, 1.0F - Math.abs(stageLevelSmooth - 4.0F));
        float limit = Math.max(0.0F, 1.0F - Math.abs(stageLevelSmooth - 3.0F));
        float limitAmp = 1.05F * limit * red;
        float shakeX =
                (float) (Math.sin(secs * 71.0F) * 0.6800000071525574 + Math.sin(secs * 43.0F) * 0.41999998688697815)
                                * 1.2F
                                * over
                        + (float) Math.sin(secs * 38.0F) * limitAmp;
        float shakeY =
                (float) (Math.sin(secs * 57.0F) * 0.5 + Math.sin(secs * 31.0F) * 0.3499999940395355) * 1.2F * over
                        + (float) Math.sin(secs * 31.0F) * 0.7F * limitAmp;
        Minecraft mc = Minecraft.getInstance();
        brakeHeld = FlightBinds.throttleDown() && Throttle.atZero();
        boolean hovering = flight.hovering();
        if (hovering) {
            if (!idleHoverLast) {
                idlePulseT = 1.0E-4F;
            }

            idleHoverLast = true;
            idlePulseT += delta;
            if (idlePulseT >= 2.6F) {
                idlePulseT = 1.0E-4F;
            }
        } else if (idleHoverLast) {
            idleHoverLast = false;
            idlePulseT = 1.0E-4F;
        } else if (idlePulseT > 0.0F) {
            idlePulseT += delta;
            if (idlePulseT >= 2.6F) {
                idlePulseT = 0.0F;
            }
        }

        float throttle = 0.0F;
        if (stageTargetLast >= 1) {
            if (FlightBinds.throttleUp()) {
                throttle++;
            }

            if (FlightBinds.throttleDown()) {
                throttle--;
            }
        }

        hudVel = hudVel + ((throttle - hudPush) * 46.0F * delta - hudVel * 7.2F * delta);
        hudPush = Math.max(-1.25F, Math.min(1.45F, hudPush + hudVel * delta));
        float stickTarget = stageTargetLast < 1 && !flight.borderDash().active() ? 0.0F : 1.0F;
        stickProgress = stickProgress + (stickTarget - stickProgress) * Math.min(1.0F, delta * 7.0F);
        if (flight.borderDash().active()) {
            stickProgress = 1.0F;
        }

        int odNext = 0;
        float odChargeElapsed = 0.0F;
        LocalPlayer odPlayer = mc.player;
        if (odPlayer != null) {
            if (flight.overdrive().charging()) {
                odNext = 2;
                int total = FlightState.Overdrive.COUNTDOWN_TICKS;
                int left = Math.max(0, Math.min(total, flight.overdrive().countdownTicksLeft()));
                odChargeElapsed = (total - left) / 20.0F;
            } else if (flight.overdrive().burning()) {
                odNext = HeatAlarm.critical() ? 4 : 3;
            }

            if (odNext == 0) {
                if (flight.overdrive().cooldownTicks() > 0) {
                    odNext = 5;
                } else if (flight.stage() == 2
                        && odPlayer.isFallFlying()
                        && odPlayer.getDeltaMovement().length() >= DabrBoost.overdriveArmSpeed()
                        && flight.overdrive().available()) {
                    odNext = 1;
                }
            }
        }

        if (odNext != odState) {
            odState = odNext;
            odPhaseTime = 0.0F;
        } else {
            odPhaseTime += delta;
        }

        float odChargeSeconds = 3.0F;
        switch (odState) {
            case 2:
                odLift = odEaseOut(odChargeElapsed / 0.3F);
                odOpen = odEaseOut((odChargeElapsed - 0.12F) / 0.4F);
                odFill = clamp01((odChargeElapsed - 0.52F) / Math.max(0.01F, odChargeSeconds - 0.52F));
                odBlink = 1.0F;
                break;
            case 3:
                odLift = 1.0F;
                odOpen = 1.0F;
                odFill = 1.0F;
                odBlink = 1.0F;
                break;
            case 4:
                odLift = 1.0F;
                odOpen = 1.0F;
                odFill = 1.0F;
                odBlink = fract(secs * 9.0F) < 0.45F ? 1.0F : 0.16F;
                break;
            case 5:
                odFill = 1.0F - odEaseInOut(odPhaseTime / 0.55F);
                odOpen = 1.0F - odEaseInOut((odPhaseTime - 0.55F) / 0.35F);
                odLift = 1.0F - odEaseInOut((odPhaseTime - 0.55F - 0.35F) / 0.45F);
                odBlink = 0.4F + 0.6F * (0.5F + 0.5F * (float) Math.sin(odPhaseTime * 2.0F * 3.1415927F * 1.2F));
                break;
            default:
                odLift = 0.0F;
                odOpen = 0.0F;
                odFill = 0.0F;
                odBlink = 1.0F;
        }

        float flowTarget = (float) (1.15 * (1.0 + HudRenderer.measuredKmh() / 1500.0));
        flowSpeedSmooth = flowSpeedSmooth + (flowTarget - flowSpeedSmooth) * Math.min(1.0F, delta * 4.0F);
        flowPhase = (flowPhase + flowSpeedSmooth * delta) % 1024.0F;
        MsdfFont.setFlowPhase(flowPhase);
        warpGrade =
                warpGrade + ((flight.borderDash().active() ? 1.0F : 0.0F) - warpGrade) * Math.min(1.0F, delta * 6.0F);
        MsdfFont.setWarp(warpGrade);
        if (flight.borderDash().active()) {
            flow = 1.0F;
            over = 1.0F;
        }

        boolean heatCritical = HeatAlarm.critical();
        boolean heatWarmNow = HeatAlarm.warm();
        boolean coreOffline = SurvivalClientState.offline() && SurvivalClientState.survivalActive();
        float offlineBlink = 0.5F + 0.5F * (float) Math.sin(secs * 6.2831855F / 1.0F);
        offlineBlink = offlineBlink * offlineBlink * (3.0F - 2.0F * offlineBlink);
        float offlineWeight = coreOffline ? 0.004F + 0.996F * offlineBlink : 0.0F;
        HudFx.setOffline(offlineWeight);
        int denyTicks = flight.refusal().pulseTicks();
        float denyLevel =
                denyTicks <= 0 ? 0.0F : Math.min(1.0F, (float) denyTicks / Math.max(1, DabrBoost.denyPulseLength()));
        float flowOut = !heatCritical && !heatWarmNow && !coreOffline ? flow : 0.0F;
        float redOut = !heatCritical && !heatWarmNow && !coreOffline ? Math.max(red, denyLevel * 0.95F) : 0.0F;
        float alarmShake = coreOffline
                ? 0.0F
                : Math.max(
                        Math.max(over, flight.borderDash().active() ? 1.0F : 0.0F),
                        Math.max(heatCritical ? 0.55F : 0.0F, denyLevel * 0.8F));
        if (alarmShake > 0.001F) {
            float bx = (float)
                    (Math.sin(secs * 71.0F) * 0.6800000071525574 + Math.sin(secs * 43.0F) * 0.41999998688697815);
            float by = (float) (Math.sin(secs * 57.0F) * 0.5 + Math.sin(secs * 31.0F) * 0.3499999940395355);
            float k = 1.75F * alarmShake;
            shakeX = bx / 1.1F * k;
            shakeY = by / 0.85F * k;
        }

        frameHeat = heatCritical ? 1.0F : (heatWarmNow ? 1.0F : 0.0F);
        float heatStrobe = fract(secs * 9.0F) < 0.45F ? 1.0F : 0.0F;
        frameHeatAlpha = heatCritical ? heatStrobe : 1.0F;
        if (coreOffline) {
            frameHeat = 0.0F;
            frameHeatAlpha = 1.0F;
        }

        MsdfFont.setFrameFx(flowOut, over, redOut, shakeX, shakeY, secs);
        MsdfFont.setHeat(frameHeat, frameHeatAlpha);
        MsdfFont.setOffline(offlineWeight);
        frameFlow = flowOut;
        frameRed = redOut;
        frameGlitch = over;
        frameShakeX = shakeX;
        frameShakeY = shakeY;
        MsdfFont.resetWipe();
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastFxDiagMs > 1000L) {
            lastFxDiagMs = nowMs;
            LOG.debug("[hudfx] kmh={} mach={} flow={} red={} stage={} throttle={} push={} dolly={}", new Object[] {
                Math.round(kmh),
                Math.round(mach * 100.0F) / 100.0F,
                Math.round(flow * 100.0F) / 100.0F,
                Math.round(red * 100.0F) / 100.0F,
                Math.round(stageLevelSmooth * 100.0F) / 100.0F,
                throttle,
                Math.round(hudPush * 100.0F) / 100.0F,
                Math.round(hudDolly() * 1000.0F) / 1000.0F
            });
        }
    }

    private static void drawStageFx(
            GuiGraphicsExtractor graphics, UiSpec.Element element, String text, int w, int h, boolean soft) {
        if (brakeHeld) {
            drawBrakeStage(graphics, element, w, h);
        } else {
            boolean onGround = stageTargetLast < 0;
            float pixelSize = element.size * depthScale(element) * hudDolly();
            int color = withDepthAlpha(FxTheme.remap(element.color), depthAlpha(element) * gearDim);
            float width = Math.max(1.0F, Math.round(MsdfFont.width(text, pixelSize)));

            int anchorX = switch (element.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
                default -> w / 2;
            };

            int anchorY = switch (element.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
                default -> h / 2;
            };
            float specX = anchorX + element.marginX;
            float specY = anchorY + element.marginY - 38.0F * stickProgress;
            float anchoredX = dollyPos(specX, w / 2.0F);

            float x = anchoredX
                    - switch (element.align) {
                        case "right" -> width;
                        case "center" -> width / 2.0F;
                        default -> 0.0F;
                    };
            float baseline = dollyPos(specY + element.size * 0.84F, h / 2.0F);
            float stageRatio = pixelSize / Math.max(0.001F, element.size);
            drawChip(
                    graphics,
                    x + width * 0.5F,
                    baseline - pixelSize * 0.34F,
                    width * 0.5F + 5.0F * stageRatio,
                    pixelSize * 0.5F + 2.2F * stageRatio,
                    color,
                    1.0F);
            if (onGround) {
                MsdfFont.draw(
                        graphics, text, x, baseline, pixelSize, withDepthAlpha(FxTheme.remap(-1), depthAlpha(element)));
                stageSwapFrom = null;
            } else {
                if (!soft) {
                    if (stageSwapText == null) {
                        stageSwapText = text;
                    } else if (!text.equals(stageSwapText)) {
                        stageSwapFrom = stageSwapText;
                        stageSwapStart = System.currentTimeMillis();
                        stageSwapText = text;
                    }

                    long elapsed = System.currentTimeMillis() - stageSwapStart;
                    if (stageSwapFrom != null && elapsed < 200L) {
                        float progress = Math.min(1.0F, (float) elapsed / 200.0F);
                        float outP = Math.min(1.0F, progress / 0.4F);
                        if (outP < 1.0F) {
                            float flash = (float) Math.sin(outP * 3.141592653589793);
                            float oldWidth = Math.max(1.0F, Math.round(MsdfFont.width(stageSwapFrom, pixelSize)));
                            anchoredX = dollyPos(specX, w / 2.0F);

                            float oldX = anchoredX
                                    - switch (element.align) {
                                        case "right" -> oldWidth;
                                        case "center" -> oldWidth / 2.0F;
                                        default -> 0.0F;
                                    };
                            MsdfFont.setWipe(Math.max(0.001F, 1.0F - outP), flash, oldX, oldX + oldWidth);
                            MsdfFont.drawStage(
                                    graphics,
                                    stageSwapFrom,
                                    oldX,
                                    baseline,
                                    pixelSize,
                                    color,
                                    stageLevelSmooth,
                                    stagePulse,
                                    soft);
                        }

                        float inP = Math.max(0.0F, (progress - 0.26F) / 0.74F);
                        if (inP > 0.0F) {
                            float flash = (float) Math.sin(Math.min(1.0F, inP) * 3.141592653589793) * 0.9F;
                            MsdfFont.setWipe(Math.max(0.001F, inP), flash, x, x + width);
                            MsdfFont.drawStage(
                                    graphics, text, x, baseline, pixelSize, color, stageLevelSmooth, stagePulse, soft);
                        }

                        MsdfFont.resetWipe();
                        return;
                    }

                    stageSwapFrom = null;
                }

                MsdfFont.drawStage(graphics, text, x, baseline, pixelSize, color, stageLevelSmooth, stagePulse, soft);
            }
        }
    }

    private static void drawBrakeStage(GuiGraphicsExtractor graphics, UiSpec.Element element, int w, int h) {
        String word = "BRAKE";
        float pixelSize = element.size * depthScale(element) * hudDolly();
        int color = brakeStageColor();
        float width = Math.max(1.0F, Math.round(MsdfFont.width(word, pixelSize)));

        int anchorX = switch (element.anchor) {
            case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
            case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> w;
            default -> w / 2;
        };

        int anchorY = switch (element.anchor) {
            case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
            case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> h;
            default -> h / 2;
        };
        float specX = anchorX + element.marginX;
        float specY = anchorY + element.marginY - 38.0F * stickProgress;
        float anchoredX = dollyPos(specX, w / 2.0F);

        float x = anchoredX
                - switch (element.align) {
                    case "right" -> width;
                    case "center" -> width / 2.0F;
                    default -> 0.0F;
                };
        float baseline = dollyPos(specY + element.size * 0.84F, h / 2.0F);
        float stageRatio = pixelSize / Math.max(0.001F, element.size);
        drawChip(
                graphics,
                x + width * 0.5F,
                baseline - pixelSize * 0.34F,
                width * 0.5F + 5.0F * stageRatio,
                pixelSize * 0.5F + 2.2F * stageRatio,
                color,
                1.0F,
                false,
                false,
                false);
        MsdfFont.drawTintFree(graphics, word, x, baseline, pixelSize, withDepthAlpha(color, hudBootFade()));
        stageSwapFrom = null;
    }

    private static boolean drawMsdfFlow(
            GuiGraphicsExtractor g, UiSpec.Element e, String text, int screenW, int screenH) {
        if (MsdfFont.available() && !text.isEmpty()) {
            float flow = flowAmount(e);
            if (flow <= 0.01F) {
                return false;
            }

            float pixelSize = e.size;
            float width = MsdfFont.width(text, pixelSize);
            if (width <= 0.0F) {
                return false;
            }

            int anchorX = switch (e.anchor) {
                case "TOP_LEFT", "LEFT_CENTER", "BOTTOM_LEFT" -> 0;
                case "TOP_RIGHT", "RIGHT_CENTER", "BOTTOM_RIGHT" -> screenW;
                default -> screenW / 2;
            };

            int anchorY = switch (e.anchor) {
                case "TOP_LEFT", "TOP_CENTER", "TOP_RIGHT" -> 0;
                case "BOTTOM_LEFT", "BOTTOM_CENTER", "BOTTOM_RIGHT" -> screenH;
                default -> screenH / 2;
            };
            float x = anchorX + e.marginX;
            float y = anchorY + e.marginY;

            x += switch (e.align) {
                case "right" -> -width;
                case "center" -> -width / 2.0F;
                default -> 0.0F;
            };
            float baseline = y + pixelSize * 0.84F;
            float seconds = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
            MsdfFont.drawFlow(
                    g, text, x, baseline, pixelSize, FxTheme.remap(e.color), flow, 0.0F, 0.0F, seconds, 300.0F);
            if (flow > 0.01F && e.ringThickness > 0.0F) {
                HudRing.draw(
                        g,
                        x - 10.0F,
                        y - 8.0F,
                        width + 20.0F,
                        e.size + 16.0F,
                        e.ringRadius,
                        e.ringThickness,
                        ringColor(e.ringAlpha),
                        flow,
                        e.ringSpeed,
                        e.ringTail,
                        seconds);
            }

            if (!e.suffix.isEmpty()) {
                float sx = x + width + 3.0F;
                float suffixBaseline = baseline;
                if (!MsdfFont.draw(g, e.suffix, sx, suffixBaseline, e.suffixSize, FxTheme.remap(e.suffixColor))) {
                    float suffixScale = e.suffixSize / 8.0F;
                    HudRenderer.drawScaledFont(
                            g,
                            Minecraft.getInstance().font,
                            e.suffix,
                            Math.round(sx),
                            Math.round(suffixBaseline - e.suffixSize * 0.84F),
                            suffixScale,
                            e.suffixColor,
                            e.font);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private static int ringColor(float alphaFraction) {
        int alpha = Math.max(0, Math.min(255, Math.round(alphaFraction * 255.0F)));
        return alpha << 24 | 16777215;
    }

    public static float[] editBox(UiSpec.Element element) {
        return EDIT_BOXES.get(element);
    }

    public static void beginEditFrame() {
        EDIT_BOXES.clear();
    }

    private static float layoutWidth(Font font, String text, float size, String fontName) {
        float msdf = MsdfFont.width(text, size);
        return msdf > 0.0F ? msdf : HudRenderer.measureFont(font, text, size / 8.0F, fontName);
    }

    public static float width(Font font, UiSpec.Element element, LocalPlayer player) {
        if (element.type.equals("rect")) {
            return element.width;
        }

        String text = resolve(element, player);
        if (text == null) {
            return 0.0F;
        }

        float total = layoutWidth(font, text, element.size, element.font);
        if (!element.suffix.isEmpty()) {
            total += 3.0F + layoutWidth(font, unitSuffix(element.suffix), element.suffixSize, element.font);
        }

        return total;
    }

    private static String unitSuffix(String suffix) {
        if (suffix == null || suffix.isEmpty()) {
            return suffix == null ? "" : suffix;
        } else if (FxConfig.usingMps() && suffix.contains("km/h")) {
            return suffix.replace("km/h", "m/s");
        } else {
            return FxConfig.usingMph() && suffix.contains("km/h") ? suffix.replace("km/h", "mph") : suffix;
        }
    }

    public static double numericValue(String bind) {
        return switch (bind) {
            case "speed.kmh" -> HudRenderer.measuredKmh();
            case "speed.blocks" -> HudRenderer.measuredKmh() / 72.0;
            case "speed.mach" -> HudRenderer.measuredMach();
            case "altitude" ->
                Minecraft.getInstance().player != null
                        ? Minecraft.getInstance().player.getY()
                        : 0.0;
            case "altitude.relative" ->
                Minecraft.getInstance().player != null
                        ? Minecraft.getInstance().player.getY()
                                - Minecraft.getInstance().player.level().getSeaLevel()
                        : 0.0;
            case "vertical.speed" -> HudRenderer.measuredVertical() * 20.0;
            case "border.progress" -> FlightState.current().borderDash().progress() * 100.0;
            case "attitude.yaw" -> RealisticFlight.probeYaw();
            case "attitude.pitch" -> RealisticFlight.probePitch();
            case "attitude.roll" -> RealisticFlight.probeRoll();
            case "attitude.heading" -> playerHeading();
            case "attitude.slip" -> playerSlip();
            default -> 0.0;
        };
    }

    private static String chargeLabel() {
        FlightState flight = FlightState.current();
        if (HeatAlarm.active()) {
            return "OVERHEAT";
        } else if (flight.overdriveBurning()) {
            return "OVERDRIVE";
        } else if (flight.overdrive().charging()) {
            return "CHARGING";
        } else {
            return flight.overdrive().cooldownTicks() > 0 ? "COOLDOWN" : "READY";
        }
    }

    private static int chargeColor() {
        String state = chargeLabel();

        float pulse = switch (state) {
            case "OVERHEAT" -> 0.45F + 0.55F * Math.abs((float) Math.sin(seconds() * 2.2F));
            case "OVERDRIVE" -> 0.55F + 0.45F * Math.abs((float) Math.sin(seconds() * 1.4F));
            default -> 1.0F;
        };

        int rgb = switch (state) {
            case "OVERHEAT" -> 16726830;
            case "OVERDRIVE" -> 15398655;
            case "CHARGING" -> 10279167;
            case "COOLDOWN" -> 7245728;
            default -> 8372191;
        };
        rgb = themed(rgb);
        int alpha = Math.round(255.0F * pulse);
        return alpha << 24 | rgb;
    }

    private static String chunkLabel() {
        if (ChunkSkip.isSkipping()) {
            return "CHUNK SKIP";
        } else if (ChunkSkip.isTerrainLoading()) {
            int waitSeconds = ChunkSkip.surfaceTpWaitSeconds();
            return waitSeconds >= 1 ? "CHUNK LOADING " + waitSeconds + "s" : "CHUNK LOADING";
        } else {
            return "";
        }
    }

    private static int chunkColor() {
        if (chunkLabel().startsWith("CHUNK LOADING")) {
            float pulse = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(seconds() * 2.0F * 3.1415927F * 3.0F));
            return Math.round(255.0F * pulse) << 24 | themed(16765514);
        } else {
            return "CHUNK SKIP".equals(chunkLabel()) ? 0xFF000000 | themed(8374783) : 0xFF000000 | themed(15398655);
        }
    }

    private static int lockColor() {
        float pulse = 0.55F + 0.45F * (0.5F + 0.5F * (float) Math.sin(seconds() * 2.0F * 3.1415927F * 0.8F));
        int alpha = FlightState.current().speedHold().ignitePulseTicks() > 0 ? 255 : Math.round(255.0F * pulse);
        return alpha << 24 | 11069126;
    }

    private static int themed(int rgb) {
        return FxTheme.remap(0xFF000000 | rgb & 16777215) & 16777215;
    }

    private static int warnTint(int color) {
        if (frameRed <= 0.001F) {
            return color;
        }

        float warm = Math.min(1.0F, frameRed);
        float beat = warningBeatCpu(seconds()) * warm;
        float toRed = warm * (1.0F - beat * 0.85F);
        int r = Math.round((color >>> 16 & 0xFF) * (1.0F - toRed) + 255.0F * toRed);
        int g = Math.round((color >>> 8 & 0xFF) * (1.0F - toRed) + 59.0F * toRed);
        int b = Math.round((color & 0xFF) * (1.0F - toRed) + 46.0F * toRed);
        float white = beat * 0.9F;
        if (white > 0.001F) {
            r = Math.round(r * (1.0F - white) + 255.0F * white);
            g = Math.round(g * (1.0F - white) + 255.0F * white);
            b = Math.round(b * (1.0F - white) + 255.0F * white);
        }

        return color & 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    private static float warningBeatCpu(float time) {
        float p = time * 0.8F % 1.0F;
        float first = smoothCpu(0.0F, 0.018F, p) * (1.0F - smoothCpu(0.12F, 0.165F, p));
        float second = smoothCpu(0.22F, 0.238F, p) * (1.0F - smoothCpu(0.33F, 0.395F, p));
        return Math.max(first, second);
    }

    private static float smoothCpu(float edge0, float edge1, float x) {
        float t = Math.max(0.0F, Math.min(1.0F, (x - edge0) / Math.max(1.0E-6F, edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }

    private static int autopilotColor(boolean dry) {
        if (dry) {
            return -11702;
        }

        if (!FlightState.current().autopilot().inputWarning()) {
            return lockColor();
        }

        float pulse = 0.3F + 0.7F * (0.5F + 0.5F * (float) Math.sin(seconds() * 2.0F * 3.1415927F * 5.5F));
        return Math.round(255.0F * pulse) << 24 | 16726830;
    }

    private static int odColor() {
        float secs = seconds();
        if (odState == 1) {
            float pulse = 0.45F + 0.55F * (0.5F + 0.5F * (float) Math.sin(secs * 2.0F * 3.1415927F * 2.0F));
            return Math.round(255.0F * pulse) << 24 | themed(15398655);
        } else if (odState == 5) {
            float pulse = 0.4F + 0.6F * (0.5F + 0.5F * (float) Math.sin(odPhaseTime * 2.0F * 3.1415927F * 1.2F));
            return Math.round(255.0F * pulse) << 24 | 16747068;
        } else {
            return odState == 4 ? -42726 : 0xFF000000 | odRgb();
        }
    }

    private static String verticalReadout() {
        double vertical = verticalSpeed();
        if (Math.abs(vertical) < 5.0) {
            return "";
        }

        String arrow = vertical > 0.0 ? "^" : "v";
        long step = Math.round(Math.abs(vertical) / 5.0) * 5L;
        return String.format("%s %d BLK/S", arrow, step);
    }

    private static double verticalSpeed() {
        return HudRenderer.measuredVertical() * 20.0;
    }

    private static int verticalColor() {
        double vertical = Math.abs(verticalSpeed());
        float blinkHz = 0.6F + (float) Math.min(0.9, vertical * 0.03);
        float pulse = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(seconds() * 2.0F * 3.1415927F * blinkHz));
        int rgb = verticalSpeed() > 0.0 ? 5563291 : 16735050;
        int alpha = Math.round(255.0F * pulse);
        return alpha << 24 | rgb;
    }

    private static String terrainWarningText(LocalPlayer player) {
        if (player != null && (player.isFallFlying() || FlightState.current().hovering())) {
            double altitude = radarAltitude(player);
            double descent = -verticalSpeed();
            if (!(altitude >= 2000.0) && !(descent <= 500.0)) {
                long now = System.currentTimeMillis();
                if (now - lastPullUpVoiceMs >= 2500L) {
                    lastPullUpVoiceMs = now;
                    VoiceCallout.pullUp();
                }

                return "PULL UP";
            } else {
                return "";
            }
        } else {
            return "";
        }
    }

    private static int terrainWarningColor() {
        float pulse = 0.35F + 0.65F * (0.5F + 0.5F * (float) Math.sin(seconds() * 2.0F * 3.1415927F * 5.0F));
        return Math.round(255.0F * pulse) << 24 | 16735050;
    }

    private static String borderReadoutText() {
        FlightState flight = FlightState.current();
        if (!flight.borderDash().active()) {
            return "";
        }

        double km = flight.borderDash().remainingBlocks() / 1000.0;
        String distance = km >= 1000.0
                ? String.format("%.0fK KM", km / 1000.0)
                : (km >= 100.0 ? String.format("%.0f KM", km) : String.format("%.2f KM", Math.max(0.0, km)));
        double eta = flight.borderDash().etaSeconds();
        if (eta < 0.0) {
            return "BORDER " + distance;
        }

        long secs = Math.round(eta);
        String time = secs >= 3600L
                ? String.format("%dh%02dm", secs / 3600L, secs % 3600L / 60L)
                : (secs >= 60L ? String.format("%dm%02ds", secs / 60L, secs % 60L) : secs + "s");
        return "BORDER " + distance + "  " + time;
    }

    public static String resolve(UiSpec.Element element, LocalPlayer player) {
        FlightState flight = FlightState.current();
        return switch (element.bind) {
            case "speed.kmh" -> String.format("%.0f", FxConfig.displaySpeed(HudRenderer.measuredKmh()));
            case "speed.mach" -> String.format("M %.2f", HudRenderer.measuredMach());
            case "speed.mach.value" -> String.format("%.2f", HudRenderer.measuredMach());
            case "altitude" -> String.format("%.0f", player.getY());
            case "vertical" ->
                HudRenderer.measuredVertical() > 0.02 ? "^" : (HudRenderer.measuredVertical() < -0.02 ? "v" : "-");
            case "stage.en", "stage" -> {
                if (SurvivalClientState.offline() && SurvivalClientState.survivalActive()) {
                    yield "OFFLINE";
                } else if (HeatAlarm.warm()) {
                    yield "OVERHEAT";
                } else if (flight.borderDash().active()) {
                    yield "WARP";
                } else if (Minecraft.getInstance().player == null
                        || !Minecraft.getInstance().player.isFallFlying() && flight.stage() <= 0) {
                    yield idleHovering(player) ? "HOVER" : "GROUND";
                } else {
                    int stage = flight.stage();
                    switch (stage) {
                        case 1:
                            yield "PUSH";
                        case 2:
                            yield "SUPERSONIC";
                        case 3:
                            yield "OVERDRIVE";
                        default:
                            yield player.isFallFlying() ? "CRUISE" : "HOVER";
                    }
                }
            }
            case "speed.blocks" -> String.format("%.1f", HudRenderer.measuredKmh() / 72.0);
            case "altitude.relative" ->
                String.format("%.0f", player.getY() - player.level().getSeaLevel());
            case "altitude.radar" -> String.format("%.0f", radarAltitude(player));
            case "altitude.real" -> String.format("%.0f", player.getY());
            case "vertical.speed" -> String.format("%.1f", HudRenderer.measuredVertical() * 20.0);
            case "attitude.yaw" -> String.format("%.0f", RealisticFlight.probeYaw());
            case "attitude.pitch" -> String.format("%.0f", RealisticFlight.probePitch());
            case "attitude.roll" -> String.format("%.0f", RealisticFlight.probeRoll());
            case "attitude.vector" ->
                String.format(
                        "%.0f/%.0f/%.0f",
                        RealisticFlight.probeYaw(), RealisticFlight.probePitch(), RealisticFlight.probeRoll());
            case "attitude.heading" ->
                player.isFallFlying() ? String.format("HDG %03d", Math.round(playerHeading()) % 360) : "";
            case "attitude.slip" ->
                !player.isFallFlying() ? "" : String.format(Locale.ROOT, "AOA %d", Math.round(angleOfAttack(player)));
            case "charge" -> chargeLabel();
            case "chunk" -> chunkLabel();
            case "fuel.percent" -> flight.tank().percentText();
            case "fuel.warning" -> fuelWarningText();
            case "fuel.time" -> player.isFallFlying() ? flight.tank().timeText() : "";
            case "fuel.distance" -> player.isFallFlying() ? flight.tank().distanceText() : "";
            case "fuel.temperature" -> player.isFallFlying() ? flight.tank().heatText() : "";
            case "border.readout" -> borderReadoutText();
            case "terrain.warning" -> terrainWarningText(player);
            case "vertical.readout" -> verticalReadout();
            case "speed.lock" ->
                flight.speedHold().locked()
                        ? String.format(
                                "LOCK %.0f",
                                FxConfig.displaySpeed(flight.speedHold().kmh()))
                        : "";
            case "speed.lock.label" -> flight.speedHold().locked() ? "S-LOCK" : "";
            case "od.state" -> {
                switch (odState) {
                    case 1:
                        yield "OD READY";
                    case 2:
                        yield "CHARGE";
                    case 3:
                        yield "RELEASE";
                    case 4:
                        yield "OVERHEAT";
                    case 5:
                        yield "COOLDOWN " + Math.max(0, (flight.overdrive().cooldownTicks() + 19) / 20) + "s";
                    default:
                        yield "";
                }
            }
            case "speed.lock.value" ->
                flight.speedHold().locked()
                        ? String.format(
                                "(%.0f %s)",
                                FxConfig.displaySpeed(flight.speedHold().kmh()), FxConfig.speedUnitChip())
                        : "";
            default -> element.text;
        };
    }

    private static String fuelWarningText() {
        FlightState flight = FlightState.current();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isFallFlying()) {
            return "";
        }

        if (flight.tank().empty()) {
            return "FUEL OUT";
        }

        if (HeatAlarm.warm()) {
            return "OVERHEAT " + Math.round(flight.tank().heatPercent()) + "%";
        }

        if (flight.tank().percent() > 10.0) {
            return "";
        }

        long secs = Math.max(1L, Math.round(flight.tank().remainingSeconds()));
        String time = secs >= 60L ? String.format("%dm%02ds", secs / 60L, secs % 60L) : secs + "s";
        return "LOW FUEL " + time;
    }

    private static int fuelWarningColor() {
        boolean dry = FlightState.current().tank().empty();
        if (HeatAlarm.critical()) {
            return -29681;
        }

        if (HeatAlarm.warm()) {
            return -29681;
        }

        float rate = dry ? 6.0F : 3.0F;
        float on = seconds() * rate % 1.0F < 0.55F ? 1.0F : 0.22F;
        int rgb = 16726830;
        return Math.round(255.0F * on) << 24 | rgb;
    }

    private static float playerHeading() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 0.0F;
        }

        float heading = Mth.wrapDegrees(mc.player.getYRot() + 180.0F);
        return heading < 0.0F ? heading + 360.0F : heading;
    }

    private static float angleOfAttack(LocalPlayer player) {
        Vec3 velocity = player.getDeltaMovement();
        double speed = velocity.length();
        if (speed < 0.05) {
            return 0.0F;
        }

        Vec3 direction = velocity.scale(1.0 / speed);
        double along = direction.dot(RealisticFlight.getPhysicsForward());
        double across = direction.dot(RealisticFlight.getPhysicsUp());
        return (float) Math.toDegrees(Math.atan2(-across, Math.max(0.05, along)));
    }

    private static float playerSlip() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return 0.0F;
        } else {
            Vec3 look = player.getLookAngle();
            Vec3 motion = player.getDeltaMovement();
            double lookLength = Math.sqrt(look.x * look.x + look.z * look.z);
            double motionLength = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            if (!(lookLength < 1.0E-4) && !(motionLength < 0.05)) {
                double forwardX = look.x / lookLength;
                double forwardZ = look.z / lookLength;
                double forward = (motion.x * forwardX + motion.z * forwardZ) / motionLength;
                double right = (motion.x * -forwardZ + motion.z * forwardX) / motionLength;
                return forward < 0.05 ? 0.0F : (float) (-Math.toDegrees(Math.atan2(right, forward)));
            } else {
                return 0.0F;
            }
        }
    }

    private static double radarAltitude(LocalPlayer player) {
        return ChunkSkip.radarAltitude(player);
    }

    private record IdleSlot(float x, float baseline, float size, String align, float suffix) {}

    private record FuelRing(float x, float y, float halfW, float halfH) {}
}
