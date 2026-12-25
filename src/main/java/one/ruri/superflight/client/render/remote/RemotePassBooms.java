package one.ruri.superflight.client.render.remote;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.audio.RemoteAudioCue;
import one.ruri.superflight.client.audio.RemotePassSound;
import one.ruri.superflight.network.SoundPackets;

/** Plays the boom of a supersonic remote pilot passing the listener, and keeps it apart from the Mach crossing cue. */
public final class RemotePassBooms {
    private static final double MIN_SPEED = 343.0;
    private static final double MAX_SPEED = 2500.0;
    private static final double MIN_DISTANCE = 0.001;
    private static final double MAX_DISTANCE = 10000.0;
    private static final long REPEAT_MS = 10000L;
    private static final long CROSSING_OVERLAP_MS = 1000L;
    private static final int CUE_CROSSING = 3;
    private static final int FX_OVERDRIVE = 4;

    private RemotePassBooms() {}

    public static void tick() {
        LocalPlayer listener = Minecraft.getInstance().player;
        if (listener == null) {
            return;
        }

        long nowMs = System.currentTimeMillis();
        for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
            tickPilot(driven, listener, nowMs);
        }
    }

    private static void tickPilot(RemotePilot driven, LocalPlayer listener, long nowMs) {
        double speed = Math.sqrt(
                driven.fxVelX * driven.fxVelX + driven.fxVelY * driven.fxVelY + driven.fxVelZ * driven.fxVelZ);
        boolean overdrive = (driven.fxFlags & FX_OVERDRIVE) != 0;
        if (!RemoteHeadSync.isFresh(driven.id) || overdrive || speed < MIN_SPEED || speed > MAX_SPEED) {
            resetPass(driven);
            return;
        }

        double[] pose = driven.renderPose(nowMs);
        double dx = pose[0] - listener.getX();
        double dy = pose[1] - listener.getY();
        double dz = pose[2] - listener.getZ();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < MIN_DISTANCE || distance > MAX_DISTANCE) {
            resetPass(driven);
            return;
        }

        double closing = -(driven.fxVelX * dx + driven.fxVelY * dy + driven.fxVelZ * dz) / distance;
        boolean atPass = driven.passLastClosing > 0.0 && closing <= 0.0;
        if (!driven.passSeen && (atPass || RemotePassSound.isImmediate(distance, closing))) {
            driven.passSeen = true;
            if (nowMs - driven.lastBoomMs > REPEAT_MS) {
                RemotePassSound.playPass(pose[0], pose[1], pose[2], distance);
                driven.lastBoomMs = nowMs;
            }
        }

        driven.passLastClosing = closing;
    }

    private static void resetPass(RemotePilot driven) {
        driven.passSeen = false;
        driven.passLastClosing = 0.0;
    }

    /** Plays a received cue. A crossing cue and a pass boom from the same pilot never sound together. */
    public static void playCue(SoundPackets.S2CAudioCue cue) {
        RemotePilot driven = cue.kind() == CUE_CROSSING ? RemotePilots.DRIVEN.get(cue.senderId()) : null;
        long nowMs = System.currentTimeMillis();
        if (driven != null && nowMs - driven.lastBoomMs < CROSSING_OVERLAP_MS) {
            return;
        }

        boolean played = RemoteAudioCue.play(cue.kind(), cue.x(), cue.y(), cue.z());
        if (played && driven != null) {
            driven.lastBoomMs = nowMs;
        }
    }
}
