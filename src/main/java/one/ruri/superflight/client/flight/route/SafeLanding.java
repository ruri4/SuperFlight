package one.ruri.superflight.client.flight.route;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import one.ruri.superflight.config.client.PhysicsSettings;
import org.slf4j.Logger;

public class SafeLanding {
    private static final Logger LOG = ModLog.forClass(SafeLanding.class);
    private static int cooldown;

    public static void onClientTick() {
        if (PhysicsSettings.ENABLE_SAFE_LANDING.get()) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            MinecraftServer server = mc.getSingleplayerServer();
            if (player != null && server != null && mc.level != null) {
                if (cooldown > 0) {
                    cooldown--;
                } else {
                    BlockPos pos = player.blockPosition();
                    if (!mc.level.hasChunkAt(pos)) {
                        cooldown = 10;
                        ServerBridge bridge = ServerBridge.current(mc);
                        bridge.requestChunk(player, pos);
                        LOG.debug(
                                "safe landing: chunk missing at {} {} - background generation requested",
                                pos.getX(),
                                pos.getZ());
                    }
                }
            }
        }
    }
}
