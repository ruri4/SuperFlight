package one.ruri.superflight.config.client;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.config.ConfigStore;

public final class ChunkSkipSettings {
    public static final ConfigSpec.Section SECTION = ConfigSpec.section(
            "chunkSkip",
            "Chunk streaming cannot follow the aircraft at MAX and above: several chunks are crossed per tick, and a chunk that has "
                    + "not arrived yet has no collision, so the flight drops through the terrain. The terrain that does arrive late can also "
                    + "arrive around the aircraft and trap it.");

    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP = SECTION.comment(
                    "High speed chunk skip. Above the threshold speed the aircraft ignores terrain collision entirely, so a missing chunk and "
                            + "late terrain can neither drop it through the world nor stop it dead. Below the threshold the chunk under the player is "
                            + "generated and the aircraft is lifted onto the surface if it ended up inside terrain. Generation uses the integrated "
                            + "server in single player and the server's own copy of the mod in multiplayer. Without it on the server, only the "
                            + "collision part applies.")
            .define("enableChunkSkip", true);
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_OVERWORLD = SECTION.comment(
                    "Chunk skip in the overworld. Auto selected by dimension: the overworld, nether and end "
                            + "each read their own switch.")
            .define("enableChunkSkipOverworld", true);
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_NETHER =
            SECTION.comment("Chunk skip in the nether (the roof travel route).").define("enableChunkSkipNether", true);
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_END =
            SECTION.comment("Chunk skip in the end.").define("enableChunkSkipEnd", true);
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_EXIT_SPEED = SECTION.comment(
                    "Speed in blocks per tick at or below which chunk skip automatically disengages mid-flight so normal chunks reload around you (0 disables auto-exit and keeps skip on until flight ends). Kept below the 7.0 b/t packet-margin engage line for clean hysteresis. Default 5.0 (~360 km/h).")
            .defineInRange("chunkSkipExitSpeedBlocksPerTick", 5.0, 0.0, 6.5);
    public static final ConfigSpec.IntValue CHUNK_SKIP_EXIT_HOLD_TICKS = SECTION.comment(
                    "Ticks speed must remain at or below chunkSkipExitSpeedBlocksPerTick before chunk skip automatically turns off mid-flight. 20 ticks = 1 s.")
            .defineInRange("chunkSkipExitHoldTicks", 20, 0, 200);
    public static final ConfigSpec.DoubleValue VOID_FLOOR_OFFSET = SECTION.comment(
                    "Void fallback catch height, in blocks ABOVE the bedrock layer (minBuildHeight). 1 = one block above "
                            + "the bedrock, the default and the same rule in normal and superflat worlds. 0 catches exactly at "
                            + "the bottom block. No terrain height is sampled.")
            .defineInRange("voidFloorOffsetBlocks", 1.0, 0.0, 16.0);
    public static final ConfigSpec.IntValue SERVER_VIEW_DISTANCE = SECTION.comment(
                    "Fixed server chunk tracking radius for the whole session, 2 to 32. The mod used to resize the server view distance "
                            + "around every landing to keep the re-anchor cheap, but every runtime resize re-checks all loaded chunks and "
                            + "unloads thousands of them - that was the landing hitch. A fixed radius avoids that. Default: 12, the vanilla "
                            + "render distance, so the ground chunk coverage always matches what the client renders and wearing the unit cannot "
                            + "change the player's visible render distance. Lowering it cuts the chunks the server has to track (6 is 169 "
                            + "chunks, 12 is 625), but the mod then also lowers the client render distance to the same value - otherwise the "
                            + "shaders leave a see-through band between the last vanilla chunk and the first LOD. The stored value is only used "
                            + "when Distant Horizons is present: without DH the mod always uses the vanilla 12. Applied on the next world join.")
            .defineInRange("serverViewDistance", 12, 2, 32);
    public static final ConfigSpec.BooleanValue ENABLE_LANDING_RITUAL = SECTION.comment(
                    "Shrink the server chunk tracking radius while chunk skip is active and restore it after the flight, so the "
                            + "server tracks fewer chunks in the air. Off: the radius stays at serverViewDistance.")
            .define("enableLandingRitual", true);
    public static final ConfigSpec.BooleanValue SKIP_SMART_LOD_PROBE = SECTION.comment(
                    "Chunk-skip LOD collision master switch (default ON; greyed out when neither Distant Horizons "
                            + "nor Voxy is installed). ON: distant terrain stops the aircraft while chunks are skipped. "
                            + "OFF: no LOD collision at all; chunk skip still uses the real-terrain guard and void fallback. "
                            + "Existing configs are migrated to ON once in 1.1.12; a later manual OFF is kept.")
            .define("skipSmartLodProbe", true);
    public static final ConfigSpec.BooleanValue BORDER_DASH = SECTION.comment(
                    "Border dash (experiment): an overdrive locks the current heading and altitude and solves its own "
                            + "acceleration so the burn ends at the world border. Real flight, no teleport - the coordinates fly past. "
                            + "Off by default: the normal overdrive envelope is used instead.")
            .define("borderDash", false);
    public static final ConfigSpec.BooleanValue WARP_CREATIVE_DEFAULTED = SECTION.comment(
                    "Internal: the first creative session has already applied the WARP default (off), so a later explicit switch-on is kept.")
            .define("warpCreativeDefaulted", false);
    public static final ConfigSpec.IntValue DRAG_DELAY_TICKS = SECTION.comment(
                    "How many ticks the natural drag stays off after the forward key is released. 40 = 2 s: letting go of "
                            + "W keeps the current speed for two seconds before drag eats it again. 20 ticks = 1 s.")
            .defineInRange("dragDelayTicks", 40, 0, 400);
    public static final ConfigSpec.IntValue FLIGHT_RENDER_DISTANCE = SECTION.comment(
                    "Client render distance used while flying in chunk skip mode. Shader packs compose Distant Horizons only beyond the "
                            + "vanilla render distance, so this also sets how close the DH terrain starts. 2 removes the player centred "
                            + "see-through bubble completely; raise it if the view looks too foggy, but the bubble can come back.")
            .defineInRange("flightRenderDistance", 2, 1, 8);
    public static final ConfigSpec.BooleanValue TEST_SHRINK_CLIENT_RENDER_DISTANCE = SECTION.comment(
                    "TEMPORARY bisect switch for the chunk skip entry hitch. False: the client render distance is not shrunk to "
                            + "flightRenderDistance while the flight chunk gate is closed, which also skips the LevelRenderer.allChanged() "
                            + "rebuild. Default true is the current behaviour; turn it off, fly once and compare the hitch, then turn it back "
                            + "on. The camera near field may show the DH see-through bubble while it is off.")
            .define("testShrinkClientRenderDistance", true);
    public static final ConfigSpec.BooleanValue TEST_SHRINK_SERVER_VIEW_DISTANCE = SECTION.comment(
                    "TEMPORARY bisect switch for the chunk skip entry hitch. False: starting a chunk skip does not shrink the server "
                            + "chunk tracking radius to 2; it stays at serverViewDistance, so the landing re-anchor has to stream that radius. "
                            + "Default true is the current behaviour.")
            .define("testShrinkServerViewDistance", true);
    public static final ConfigSpec.BooleanValue TEST_WRITE_DH_OVERDRAW = SECTION.comment(
                    "TEMPORARY bisect switch for the chunk skip entry hitch. False: the mod stops rewriting Distant "
                            + "Horizons' overdrawPrevention and restores the player's own DH value. Default true is the "
                            + "current behaviour (DH LODs are pulled right up to the camera while the gate is closed).")
            .define("testWriteDhOverdraw", true);
    public static final ConfigSpec.BooleanValue TEST_BYPASS_RENDER_DISTANCE_REBUILD = SECTION.comment(
                    "TEMPORARY test switch for the chunk skip entry hitch. True: the client render distance is changed by writing the "
                            + "option value and LevelRenderer.lastViewDistance directly, which skips LevelRenderer.allChanged() and its full "
                            + "chunk renderer rebuild. Off is vanilla behaviour. Side effect: far chunks are not unloaded or recycled "
                            + "immediately and the picture can flicker; test only.")
            .define("testBypassRenderDistanceRebuild", true);

    private ChunkSkipSettings() {}

    public static boolean chunkSkipEnabled(Level level) {
        if (level != null) {
            ResourceKey<Level> dim = level.dimension();
            if (dim == Level.OVERWORLD) {
                return ENABLE_CHUNK_SKIP_OVERWORLD.get();
            }

            if (dim == Level.NETHER) {
                return ENABLE_CHUNK_SKIP_NETHER.get();
            }

            if (dim == Level.END) {
                return ENABLE_CHUNK_SKIP_END.get();
            }
        }

        return ENABLE_CHUNK_SKIP.get();
    }

    public static void setChunkSkipForAll(boolean enabled) {
        ConfigStore.set(ENABLE_CHUNK_SKIP, enabled);
        ConfigStore.set(ENABLE_CHUNK_SKIP_OVERWORLD, enabled);
        ConfigStore.set(ENABLE_CHUNK_SKIP_NETHER, enabled);
        ConfigStore.set(ENABLE_CHUNK_SKIP_END, enabled);
    }
}
