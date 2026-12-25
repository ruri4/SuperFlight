package one.ruri.superflight.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.hud.UiSkin;
import one.ruri.superflight.client.hud.text.MsdfFont;

/** Displays temporary camera status notices on the HUD. */
public final class CameraNotice {
    static int noticeTicks;
    private static String noticeText = "";

    private CameraNotice() {}

    static void drawNoticeChip(GuiGraphicsExtractor hud) {
        String notice = noticeText();
        Minecraft mc = Minecraft.getInstance();
        if (notice != null
                && mc.gui != null
                && mc.player != null
                && mc.gui.screen() == null
                && !mc.gui.hud.isHidden()) {
            boolean vanilla = UiSkin.vanilla();
            int guiWidth = mc.getWindow().getGuiScaledWidth();
            int guiHeight = mc.getWindow().getGuiScaledHeight();
            UiScale.pushHud(hud, guiWidth, guiHeight);
            float size = 8.0F;
            float textWidth = vanilla ? mc.font.width(notice) * 0.9F : MsdfFont.width(notice, size);
            int x = (int) ((854.0F - textWidth) / 2.0F);
            int y = 273;
            hud.fill(x - 4, y - 2, (int) (x + textWidth + 4.0F), y + 10, -1879048192);
            if (vanilla) {
                hud.pose().pushMatrix();
                hud.pose().translate(x, y);
                hud.pose().scale(0.9F, 0.9F);
                hud.text(mc.font, notice, 0, 0, -1, true);
                hud.pose().popMatrix();
            } else {
                MsdfFont.drawPlain(hud, notice, x, y + 7.0F, size, -1);
            }

            UiScale.popHud(hud);
        }
    }

    static void showNotice(String text) {
        noticeTicks = 60;
        noticeText = text;
    }

    public static String noticeText() {
        return noticeTicks > 0 ? noticeText : null;
    }
}
