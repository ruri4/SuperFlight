package one.ruri.superflight.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModSounds;

public final class PanelSounds {
    private static final float VOLUME = 0.55F;
    private static final float HOVER_VOLUME = 0.22F;

    private PanelSounds() {}

    public static void open() {
        play(ModSounds.PANEL_OPEN, 0.55F);
    }

    public static void close() {
        play(ModSounds.PANEL_CLOSE, 0.55F);
    }

    public static void hover() {
        play(ModSounds.UI_HOVER, 0.22F);
    }

    public static void click() {
        play(ModSounds.UI_CLICK, 0.55F);
    }

    public static void switchValue() {
        play(ModSounds.UI_SWITCH, 0.44000003F);
    }

    public static void ok() {
        play(ModSounds.UI_OK, 0.55F);
    }

    public static void deny() {
        play(ModSounds.UI_DENY, 0.55F);
    }

    private static void play(SoundEvent sound, float volume) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.getSoundManager() != null) {
            if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SOUND.get()) {
                float master = FxConfig.SPEC.isLoaded()
                        ? (float) FxConfig.MASTER_VOLUME.get().doubleValue()
                        : 1.0F;
                float panel = FxConfig.SPEC.isLoaded()
                        ? (float) FxConfig.PANEL_VOLUME.get().doubleValue()
                        : 1.0F;
                master *= panel;
                minecraft
                        .getSoundManager()
                        .play(SimpleSoundInstance.forUI(Holder.direct(sound), 1.0F, volume * master));
            }
        }
    }
}
