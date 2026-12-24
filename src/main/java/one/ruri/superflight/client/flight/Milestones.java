package one.ruri.superflight.client.flight;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.client.HudSettings;
import org.slf4j.Logger;

public final class Milestones {
    private static final Logger LOG = ModLog.forClass(Milestones.class);
    private static final String SONIC_BARRIER = "break_sound_barrier";
    private static final String BECOME_A_METEOR = "become_a_meteor";
    private static final String TRANSCEND_TIME = "transcend_time";

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && !mc.player.isSpectator()) {
            int stage = DabrBoost.getStage();
            if (stage >= 2 && !HudSettings.MILESTONE_SONIC_BARRIER.get()) {
                grant(mc, "break_sound_barrier", HudSettings.MILESTONE_SONIC_BARRIER);
            }

            if (stage >= 3 && !HudSettings.MILESTONE_OVERDRIVE.get()) {
                grant(mc, "become_a_meteor", HudSettings.MILESTONE_OVERDRIVE);
            }

            if (BorderDash.leapStarts() > 0 && !HudSettings.MILESTONE_BORDER_LEAP.get()) {
                grant(mc, "transcend_time", HudSettings.MILESTONE_BORDER_LEAP);
            }
        }
    }

    private static void grant(Minecraft mc, String id, ConfigSpec.BooleanValue flag) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server != null) {
            ServerPlayer serverPlayer = null;

            for (ServerPlayer candidate : server.getPlayerList().getPlayers()) {
                if (candidate.getUUID().equals(mc.player.getUUID())) {
                    serverPlayer = candidate;
                    break;
                }
            }

            if (serverPlayer != null) {
                AdvancementHolder advancement =
                        server.getAdvancements().get(Identifier.fromNamespaceAndPath("superflight", id));
                if (advancement != null) {
                    flag.set(true);
                    ConfigStore.save();
                    boolean granted = serverPlayer.getAdvancements().award(advancement, "code");
                    LOG.debug("milestone advancement {} {}", id, granted ? "granted" : "already had it");
                }
            }
        }
    }
}
