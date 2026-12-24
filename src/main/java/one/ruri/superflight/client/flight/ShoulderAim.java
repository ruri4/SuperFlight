package one.ruri.superflight.client.flight;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.camera.FreeLook;
import org.slf4j.Logger;

public final class ShoulderAim {
    private static final Logger LOG = ModLog.forClass(ShoulderAim.class);
    private static final long FRESH_NANOS = 1000000000L;
    private static final double CAMERA_REACH = 128.0;
    private static final double CAMERA_ENTITY_REACH = 64.0;
    private static volatile Vec3 shotDirection;
    private static volatile UUID shotPlayer;
    private static volatile long shotNanos;
    private static boolean aimUsedLogged;

    public static boolean inShoulder(Minecraft mc) {
        return mc != null
                && mc.player != null
                && CameraController.getMode() == 1
                && !FreeLook.isOrbitActive()
                && !mc.options.getCameraType().isFirstPerson();
    }

    public static void tick(LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (player == null || !inShoulder(mc)) {
            shotDirection = null;
        } else if (player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem) {
            Vec3 direction = aimDirection(mc, player);
            if (direction != null) {
                shotDirection = direction;
                shotPlayer = player.getUUID();
                shotNanos = System.nanoTime();
            }
        }
    }

    private static Vec3 aimDirection(Minecraft mc, LocalPlayer player) {
        Vec3 look = player.getViewVector(1.0F);
        return look.lengthSqr() < 1.0E-6 ? null : look.normalize();
    }

    public static Vec3 takeShotDirection(Entity shooter) {
        Vec3 direction = shotDirection;
        if (direction != null && shooter != null && shotPlayer != null) {
            if (shotPlayer.equals(shooter.getUUID()) && System.nanoTime() - shotNanos <= 1000000000L) {
                if (!aimUsedLogged) {
                    aimUsedLogged = true;
                    LOG.debug("shoulder aim: arrow fired at the camera crosshair");
                }

                return direction;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    public static void clearShotDirection() {
        shotDirection = null;
    }

    public static void pickFromCamera(Minecraft mc, float partialTicks) {}

    private ShoulderAim() {}
}
