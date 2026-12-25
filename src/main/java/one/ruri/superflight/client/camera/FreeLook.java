package one.ruri.superflight.client.camera;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.route.BorderDash;

/** Tracks Alt free-look and edit-mode camera orbit state and direction. */
public final class FreeLook {
    static boolean freeLook;
    static float freeYaw;
    static float freePitch;
    static boolean editOrbit;
    private static volatile boolean altHeldFromEvent;

    private FreeLook() {}

    public static boolean captureTurn(Entity entity, double yawDelta, double pitchDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (CameraController.mode != 1 && CameraController.mode != 2) {
            return false;
        } else if (BorderDash.isLocked()) {
            return false;
        } else if (entity == mc.player && altDown()) {
            freeLook = true;
            freeYaw += (float) (yawDelta * 0.15);
            freePitch = (float) Math.max(-89.0, Math.min(89.0, freePitch + (float) (pitchDelta * 0.15)));
            return true;
        } else {
            return false;
        }
    }

    public static boolean isOrbitActive() {
        boolean orbit = editOrbit
                || (CameraController.mode == 1 || CameraController.mode == 2)
                        && freeLook
                        && altDown()
                        && !BorderDash.isLocked();
        return orbit;
    }

    public static void setEditOrbit(boolean on, float yaw, float pitch) {
        editOrbit = on;
        freeLook = on;
        freeYaw = yaw;
        freePitch = pitch;
    }

    public static void nudgeEditOrbit(float dYaw, float dPitch) {
        freeYaw += dYaw;
        freePitch = (float) Math.max(-89.0, Math.min(89.0, freePitch + dPitch));
    }

    public static boolean isFreeLooking() {
        return isOrbitActive();
    }

    public static void onKeyInput(int key, int scanCode, int action, int modifiers) {
        if (key == 342 || key == 346) {
            altHeldFromEvent = action != 0;
        }
    }

    static boolean altDown() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) {
            return altHeldFromEvent;
        }

        return altHeldFromEvent
                || InputConstants.isKeyDown(InputConstants.KEY_LALT)
                || InputConstants.isKeyDown(InputConstants.KEY_RALT);
    }

    static Vec3 freeDirection(float playerYaw, float basePitch, float yawOffset, float pitchOffset) {
        float yaw = (float) Math.toRadians(playerYaw + yawOffset);
        float pitchRad = (float) Math.toRadians(Math.max(-88.0F, Math.min(88.0F, basePitch + pitchOffset)));
        return new Vec3(-Math.sin(yaw) * Math.cos(pitchRad), -Math.sin(pitchRad), Math.cos(yaw) * Math.cos(pitchRad));
    }
}
