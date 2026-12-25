package one.ruri.superflight.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.config.client.CompatSettings;
import one.ruri.superflight.survival.player.MachCoreData;

public final class CoreGate {

    private CoreGate() {}

    public static boolean worn() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        } else {
            return !CompatSettings.REQUIRE_DRIVE_UNIT.get() ? true : MachCoreData.hasCore(player);
        }
    }

    public static boolean allowPanel() {
        if (!CompatSettings.ENABLE_CONTROL_PANEL.get()) {
            return false;
        }

        if (worn()) {
            return true;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.sendOverlayMessage(Component.translatable("item.superflight.mach_drive.need_core"));
            PanelSounds.close();
        }

        return false;
    }
}
