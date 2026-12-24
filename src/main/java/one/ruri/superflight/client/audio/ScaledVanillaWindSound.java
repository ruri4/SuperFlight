package one.ruri.superflight.client.audio;

import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

public final class ScaledVanillaWindSound implements TickableSoundInstance {
    private final ElytraOnPlayerSoundInstance delegate;

    public ScaledVanillaWindSound(ElytraOnPlayerSoundInstance delegate) {
        this.delegate = delegate;
    }

    @Override
    public void tick() {
        this.delegate.tick();
    }

    @Override
    public boolean isStopped() {
        return this.delegate.isStopped();
    }

    @Override
    public Identifier getIdentifier() {
        return this.delegate.getIdentifier();
    }

    @Override
    public boolean resolveAndSelectSound(SoundManager manager) {
        return this.delegate.resolveAndSelectSound(manager);
    }

    @Override
    public WeighedSoundEvents getSoundEvent() {
        return this.delegate.getSoundEvent();
    }

    @Override
    public Sound getSound() {
        return this.delegate.getSound();
    }

    @Override
    public SoundSource getSource() {
        return this.delegate.getSource();
    }

    @Override
    public boolean isLooping() {
        return this.delegate.isLooping();
    }

    @Override
    public boolean isRelative() {
        return this.delegate.isRelative();
    }

    @Override
    public int getDelay() {
        return this.delegate.getDelay();
    }

    @Override
    public float getVolume() {
        return this.delegate.getVolume() * ElytraSoundMute.windGain();
    }

    @Override
    public float getPitch() {
        return this.delegate.getPitch();
    }

    @Override
    public double getX() {
        return this.delegate.getX();
    }

    @Override
    public double getY() {
        return this.delegate.getY();
    }

    @Override
    public double getZ() {
        return this.delegate.getZ();
    }

    @Override
    public Attenuation getAttenuation() {
        return this.delegate.getAttenuation();
    }

    @Override
    public boolean canStartSilent() {
        return this.delegate.canStartSilent();
    }

    @Override
    public boolean canPlaySound() {
        return this.delegate.canPlaySound();
    }
}
