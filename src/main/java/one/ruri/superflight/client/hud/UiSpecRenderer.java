package one.ruri.superflight.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.hud.element.*;
import one.ruri.superflight.client.hud.frame.*;
import one.ruri.superflight.client.hud.spec.UiSpec;
import one.ruri.superflight.client.hud.text.MsdfEffects;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import one.ruri.superflight.config.client.HudSettings;
import org.slf4j.Logger;

public class UiSpecRenderer {
    public static boolean enabled = true;
    public static boolean suspended = false;
    private static final Logger LOG = ModLog.forClass(UiSpecRenderer.class);
    private static long hudTimingSum = 0L;
    private static long hudTimingCount = 0L;
    private static long hudTimingWindowStart = 0L;

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (!UiSkin.vanilla()) {
            if (!ControlPanelScreen.isOpen() && !EffectEditMode.isActive()) {
                if (HudSettings.ENABLE_HUD.get()) {
                    if (enabled && !suspended) {
                        Minecraft mc = Minecraft.getInstance();
                        LocalPlayer player = mc.player;
                        if (player != null && !mc.gui.hud.isHidden() && !player.isSpectator()) {
                            HudDepth.updateHudPower(player);
                            float hudPresence = HudPresence.now();
                            boolean idleAllowed = HudDepth.idleInstrumentShown(player);
                            if (hudPresence > 0.0F && (!(HudDepth.hudPower <= 0.002F) || idleAllowed)) {
                                UiSpec.tickReload();
                                HudReadouts.beginEditFrame();
                                HudFrame.applyFrameFx();
                                long hudStartNanos = System.nanoTime();
                                Font font = mc.font;
                                int guiWidth =
                                        Minecraft.getInstance().getWindow().getGuiScaledWidth();
                                int guiHeight =
                                        Minecraft.getInstance().getWindow().getGuiScaledHeight();
                                UiScale.pushHud(graphics, guiWidth, guiHeight);
                                int w = 854;
                                int h = 480;
                                HudInstruments.frameGather(hudPresence, w, h);
                                MsdfEffects.setOutlined(true);
                                HudGather.begin(graphics, HudGather.Side.OPEN);
                                HudHorizon.render(
                                        graphics,
                                        guiWidth,
                                        guiHeight,
                                        HudDepth.instrumentFade() * HudDepth.hudBootFade());
                                HudGather.end(graphics);

                                for (UiSpec.Element element : UiSpec.elements()) {
                                    if (element.visible) {
                                        HudGather.begin(graphics, HudInstruments.gatherSide(element));
                                        if (element.type.equals("stick")) {
                                            HudInstruments.renderStick(graphics, element, w, h);
                                        } else if (element.type.equals("od")) {
                                            HudOverdrive.renderOd(graphics, element, w, h);
                                        } else if (element.type.equals("attitude")) {
                                            HudInstruments.renderAttitude(graphics, element, w, h);
                                        } else if (element.type.equals("fuel")) {
                                            HudInstruments.renderFuel(graphics, element, w, h);
                                        } else if (element.type.equals("fpm")) {
                                            HudGuidance.renderFpm(graphics, element, w, h);
                                        } else if (element.type.equals("progress")) {
                                            HudGuidance.renderProgress(graphics, element, w, h);
                                        } else if (element.type.equals("ap")) {
                                            HudGuidance.renderAutopilot(graphics, element, w, h);
                                        } else if (element.type.equals("rect")) {
                                            HudBoxes.renderRect(graphics, element, w, h);
                                        } else if (element.type.equals("shape")) {
                                            HudShapeElement.render(graphics, element, w, h);
                                        } else {
                                            HudTextElement.render(graphics, font, player, element, w, h);
                                        }

                                        HudGather.end(graphics);
                                    }
                                }

                                HudGather.begin(graphics, HudGather.Side.OPEN);
                                HudChips.drawDenyTag(graphics, w, h);
                                HudGather.end(graphics);
                                if (HudDepth.hudBootFade() < 0.999F) {
                                    HudIdle.drawIdleChrome(graphics, player, w, h);
                                }

                                MsdfEffects.setOutlined(false);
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
}
