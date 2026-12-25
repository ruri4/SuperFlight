package one.ruri.superflight.client.hud.frame;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.flight.boost.StageSpeeds;
import one.ruri.superflight.client.flight.state.FlightState;

/** Overdrive phase state and transition updates for the HUD. */
public final class HudOverdriveState {
    public static int odState = 0;
    static float odPhaseTime;
    public static float odLift;
    public static float odOpen;
    public static float odFill;
    public static float odBlink = 1.0F;

    private HudOverdriveState() {}

    static void update(LocalPlayer odPlayer, FlightState flight, float delta, float secs) {
        int odNext = 0;
        float odChargeElapsed = 0.0F;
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
                        && odPlayer.getDeltaMovement().length() >= StageSpeeds.overdriveArmSpeed()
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
                odLift = HudEase.odEaseOut(odChargeElapsed / 0.3F);
                odOpen = HudEase.odEaseOut((odChargeElapsed - 0.12F) / 0.4F);
                odFill = HudEase.clamp01((odChargeElapsed - 0.52F) / Math.max(0.01F, odChargeSeconds - 0.52F));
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
                odBlink = HudEase.fract(secs * 9.0F) < 0.45F ? 1.0F : 0.16F;
                break;
            case 5:
                odFill = 1.0F - HudEase.odEaseInOut(odPhaseTime / 0.55F);
                odOpen = 1.0F - HudEase.odEaseInOut((odPhaseTime - 0.55F) / 0.35F);
                odLift = 1.0F - HudEase.odEaseInOut((odPhaseTime - 0.55F - 0.35F) / 0.45F);
                odBlink = 0.4F + 0.6F * (0.5F + 0.5F * (float) Math.sin(odPhaseTime * 2.0F * 3.1415927F * 1.2F));
                break;
            default:
                odLift = 0.0F;
                odOpen = 0.0F;
                odFill = 0.0F;
                odBlink = 1.0F;
        }
    }
}
