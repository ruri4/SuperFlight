package one.ruri.superflight.config.client;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.config.ConfigSpec;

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
                            + "server, so it is single player only; in multiplayer only the collision part applies.")
            .define("enableChunkSkip", true);
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED = SECTION.comment(
                    "Ceiling of the adaptive chunk skip threshold, in blocks per tick of HORIZONTAL speed: vertical motion does not "
                            + "cross chunks, so a vertical dive keeps normal collision and is caught by the ground. The real threshold starts at "
                            + "12 and learns: it drops just under the horizontal speed where the server started to struggle and climbs back "
                            + "while the server comfortably keeps up. This value only caps that learning. The threshold never limits the "
                            + "aircraft speed; it only decides when terrain collision is dropped.")
            .defineInRange("chunkSkipSpeedBlocksPerTick", 40.0, 7.0, 100.0);
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_OVERWORLD = SECTION.comment(
                    "Chunk skip in the overworld. Auto selected by dimension: the overworld, nether and end "
                            + "each read their own switch and speed ceiling.")
            .define("enableChunkSkipOverworld", true);
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_NETHER =
            SECTION.comment("Chunk skip in the nether (the roof travel route).").define("enableChunkSkipNether", true);
    public static final ConfigSpec.BooleanValue ENABLE_CHUNK_SKIP_END =
            SECTION.comment("Chunk skip in the end.").define("enableChunkSkipEnd", true);
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED_OVERWORLD = SECTION.comment(
                    "Overworld chunk skip threshold ceiling, blocks per tick of horizontal speed (7 to 100). Lower = drop collision earlier.")
            .defineInRange("chunkSkipSpeedOverworld", 40.0, 7.0, 100.0);
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED_NETHER = SECTION.comment(
                    "Nether chunk skip threshold ceiling, blocks per tick of horizontal speed (7 to 100).")
            .defineInRange("chunkSkipSpeedNether", 40.0, 7.0, 100.0);
    public static final ConfigSpec.DoubleValue CHUNK_SKIP_SPEED_END = SECTION.comment(
                    "End chunk skip threshold ceiling, blocks per tick of horizontal speed (7 to 100).")
            .defineInRange("chunkSkipSpeedEnd", 40.0, 7.0, 100.0);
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
                    "Landing load ritual. During a descent the mod computes the predicted landing point and pre-generates exactly one "
                            + "chunk there, just enough to catch the aircraft before it reaches missing terrain. The rest of the terrain is not "
                            + "touched until the aircraft is down; after touchdown a countdown is shown and only then the load starts, so the "
                            + "hitch is expected instead of surprising. Off: the old behaviour that starts prefetching during the descent and "
                            + "loads right after landing without a countdown.")
            .define("enableLandingRitual", true);
    public static final ConfigSpec.IntValue LANDING_RITUAL_SECONDS = SECTION.comment(
                    "Seconds the landing load waits after being caught. 0 (default) loads immediately, which makes an already generated "
                            + "area appear almost instantly; 1 to 10 shows a countdown in the HUD first so the hitch is expected.")
            .defineInRange("landingRitualDelaySeconds", 0, 0, 10);
    public static final ConfigSpec.BooleanValue PRELOAD_BEFORE_LANDING = SECTION.comment(
                    "Option B, off by default. On: pull the landing terrain in during the descent so the real ground is visible before "
                            + "the touchdown, at the cost of a 0.5 to 1.2 second client stall per chunk delivery in this mod pack (Distant "
                            + "Horizons + shaders). Off: the flight is completely smooth, the aircraft is caught by a temporary floor and the "
                            + "terrain loads right after the catch.")
            .define("preloadTerrainBeforeLanding", false);
    public static final ConfigSpec.BooleanValue CATCH_UP_WHEN_SLOW = SECTION.comment(
                    "Once the horizontal speed stays below the skip threshold for about two seconds, re-anchor the server player and "
                            + "restore the configured view distance so chunk loading catches up while still in the air. That one re-anchor is a "
                            + "chunk tracking update (a short hitch). Off keeps the gate closed until landing.")
            .define("catchUpWhenSlow", true);
    public static final ConfigSpec.BooleanValue SKIP_SMART_LOD_PROBE = SECTION.comment(
                    "Chunk-skip LOD collision master switch (default ON; greyed out when neither Distant Horizons "
                            + "nor Voxy is installed). ON: distant terrain stops the aircraft while chunks are skipped. "
                            + "OFF: no LOD collision at all; chunk skip still uses the real-terrain guard and void fallback. "
                            + "Existing configs are migrated to ON once in 1.1.12; a later manual OFF is kept.")
            .define("skipSmartLodProbe", true);
    public static final ConfigSpec.IntValue PRELOAD_PATCH_RADIUS = SECTION.comment(
                    "Radius of the landing patch the manual preload key prepares, in chunks: 1 is 3x3, 2 is 5x5, 3 is "
                            + "7x7. A bigger patch catches more reliably but takes longer to prepare.")
            .defineInRange("preloadPatchRadius", 2, 1, 4);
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

    public static double chunkSkipSpeed(Level level) {
        if (level != null) {
            ResourceKey<Level> dim = level.dimension();
            if (dim == Level.OVERWORLD) {
                return CHUNK_SKIP_SPEED_OVERWORLD.get();
            }

            if (dim == Level.NETHER) {
                return CHUNK_SKIP_SPEED_NETHER.get();
            }

            if (dim == Level.END) {
                return CHUNK_SKIP_SPEED_END.get();
            }
        }

        return CHUNK_SKIP_SPEED.get();
    }

    public static void setChunkSkipForAll(boolean enabled) {
        FxConfig.setValue(ENABLE_CHUNK_SKIP, enabled);
        FxConfig.setValue(ENABLE_CHUNK_SKIP_OVERWORLD, enabled);
        FxConfig.setValue(ENABLE_CHUNK_SKIP_NETHER, enabled);
        FxConfig.setValue(ENABLE_CHUNK_SKIP_END, enabled);
    }
}
