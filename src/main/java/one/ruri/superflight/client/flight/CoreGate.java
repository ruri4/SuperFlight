package one.ruri.superflight.client.flight;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.PanelSounds;
import one.ruri.superflight.survival.MachCoreData;

public final class CoreGate {
    private static final String NEED_CORE = "item.superflight.mach_drive.need_core";

    private CoreGate() {}

    public static boolean worn() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        } else {
            return FxConfig.SPEC.isLoaded() && !FxConfig.REQUIRE_DRIVE_UNIT.get() ? true : MachCoreData.hasCore(player);
        }
    }

    public static boolean allowPanel() {
        if (FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_CONTROL_PANEL.get()) {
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
