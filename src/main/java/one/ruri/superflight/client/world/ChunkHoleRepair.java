package one.ruri.superflight.client.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.world.skip.ChunkSkip;
import org.slf4j.Logger;

public final class ChunkHoleRepair {
    private static final Logger LOG = ModLog.forClass(ChunkHoleRepair.class);
    private static final int MAX_RADIUS = 8;
    private static final int MAX_PEER_RADIUS = 4;
    private static final int CHECKS_PER_TICK = 24;
    private static final int SCAN_COOLDOWN_TICKS = 20;
    private static final int PUSH_INTERVAL_TICKS = 5;
    private static final long RETRY_MS = 3000L;
    private static final int STABLE_TICKS_BEFORE_SCAN = 40;
    private static Object lastLevel;
    private static int[] offsets = new int[0];
    private static int cursor;
    private static int scanCooldown;
    private static int pushCooldown;
    private static int stableTicks;
    private static final Map<Long, Long> lastPushMs = new HashMap<>();
    private static final Map<Long, Integer> pushAttempts = new HashMap<>();
    private static final int MAX_PUSH_ATTEMPTS = 3;

    private ChunkHoleRepair() {}

    private static void reset() {
        offsets = new int[0];
        cursor = 0;
        scanCooldown = 0;
        pushCooldown = 0;
        stableTicks = 0;
        lastPushMs.clear();
        pushAttempts.clear();
    }

    public static void tick(Minecraft mc, LocalPlayer player, ServerBridge bridge) {
        if (mc != null && mc.level != null && player != null && bridge != null && !mc.isPaused()) {
            if (mc.level != lastLevel) {
                lastLevel = mc.level;
                reset();
            }

            boolean stable = !player.isSpectator()
                    && !player.isPassenger()
                    && !player.isFallFlying()
                    && ElytraPhysics.wearingUnit(player)
                    && !ChunkSkip.isSkipping()
                    && !ChunkSkip.isSurfaceTpPending()
                    && !ChunkSkip.isPositionStale();
            if (!stable) {
                stableTicks = 0;
            } else if (stableTicks < 40) {
                stableTicks++;
            } else {
                if (pushCooldown > 0) {
                    pushCooldown--;
                }

                if (scanCooldown > 0) {
                    scanCooldown--;
                } else {
                    if (cursor >= offsets.length / 2) {
                        rebuildQueue(mc.options.getEffectiveRenderDistance(), bridge.local());
                    }

                    if (offsets.length != 0) {
                        int baseX = player.blockPosition().getX() >> 4;
                        int baseZ = player.blockPosition().getZ() >> 4;
                        long nowMs = System.currentTimeMillis();
                        int checked = 0;

                        while (checked < 24 && cursor < offsets.length / 2) {
                            int cx = baseX + offsets[cursor * 2];
                            int cz = baseZ + offsets[cursor * 2 + 1];
                            cursor++;
                            checked++;
                            long key = (long) cx << 32 ^ cz & 4294967295L;
                            if (clientChunkUsable(mc, cx, cz)) {
                                lastPushMs.remove(key);
                                pushAttempts.remove(key);
                            } else if (bridge.serverChunkReady(player, cx, cz) && pushCooldown <= 0) {
                                Long last = lastPushMs.get(key);
                                if (last == null || nowMs - last >= 3000L) {
                                    int attempts = pushAttempts.getOrDefault(key, 0);
                                    if (attempts < 3) {
                                        pushAttempts.put(key, attempts + 1);
                                        lastPushMs.put(key, nowMs);
                                        pushCooldown = 5;
                                        bridge.pushChunk(player, cx, cz);
                                        LOG.debug("chunk repair: re-requesting missing chunk {},{}", cx, cz);
                                        break;
                                    }
                                }
                            }
                        }

                        if (cursor >= offsets.length / 2) {
                            scanCooldown = 20;
                        }
                    }
                }
            }
        }
    }

    private static void rebuildQueue(int renderDistance, boolean local) {
        int radius = Math.max(1, Math.min(renderDistance, local ? 8 : 4));
        List<int[]> order = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                order.add(new int[] {dx, dz});
            }
        }

        order.sort(Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        offsets = new int[order.size() * 2];

        for (int i = 0; i < order.size(); i++) {
            offsets[i * 2] = order.get(i)[0];
            offsets[i * 2 + 1] = order.get(i)[1];
        }

        cursor = 0;
    }

    private static boolean clientChunkUsable(Minecraft mc, int chunkX, int chunkZ) {
        if (mc.level == null) {
            return false;
        }

        LevelChunk chunk = mc.level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        return chunk != null && chunk.getHighestFilledSectionIndex() >= 0;
    }
}
