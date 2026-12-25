package one.ruri.superflight.client.flight;

import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.ui.onboarding.OnboardingScreen;
import one.ruri.superflight.config.client.CompatSettings;
import org.slf4j.Logger;

public final class OnboardingHandler {
    private static final Logger LOG = ModLog.forClass(OnboardingHandler.class);
    private static boolean shownThisLaunch;

    public static void onScreenInit(Screen screen) {
        if (!shownThisLaunch) {
            if (screen instanceof TitleScreen && !(screen instanceof OnboardingScreen)) {
                shownThisLaunch = true;
                if (CompatSettings.ENABLE_ONBOARDING.get()) {
                    if (!alreadyCompleted()) {
                        Minecraft mc = Minecraft.getInstance();
                        mc.execute(() -> mc.gui.setScreen(new OnboardingScreen()));
                    }
                }
            }
        }
    }

    public static void markCompleted() {
        try {
            FabricLoader.getInstance()
                    .getConfigDir()
                    .resolve("superflight-onboarding.done")
                    .toFile()
                    .createNewFile();
        } catch (IOException error) {
            LOG.debug("onboarding completion marker not written: {}", error.toString());
        }
    }

    public static boolean alreadyCompleted() {
        try {
            return FabricLoader.getInstance()
                    .getConfigDir()
                    .resolve("superflight-onboarding.done")
                    .toFile()
                    .exists();
        } catch (RuntimeException ignored) {
            // An unreadable marker leaves onboarding pending.
            return false;
        }
    }
}
