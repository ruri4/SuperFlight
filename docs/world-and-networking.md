# World Streaming & Networking

Internal technical reference for chunk streaming, networking protocols, and soft third-party compatibility in SuperFlight.

## Chunk Skip (`client/world/ChunkSkip.java`)

A client/server tick state machine with phases `0..3` (normal, skip, handoff, surface-tp) that sustains supersonic and Overdrive speeds past normal chunk loading limits.

### Engagement

Engagement requires `bridge.canReanchor()` and a pressure condition held for `PRESSURE_CONFIRM_TICKS = 2` ticks:

- `packetPressure`: fall-flying with total speed `> SAFE_PACKET_SPEED` (7.0 blocks/tick).
- `chunkPressure`: chunks ahead missing with safety margin, above exit band, `canDropCollisionNow`, and no real terrain block within 1.5 ticks.

### Auto-disengage

- Exit speed: `ChunkSkipSettings.CHUNK_SKIP_EXIT_SPEED` (default `5.0`, range `0..6.5`), clamped to `SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN = 6.5` blocks/tick max.
- Disengages automatically when total speed (`getDeltaMovement().length()`) stays `<=` the clamped exit for `ChunkSkipSettings.CHUNK_SKIP_EXIT_HOLD_TICKS` consecutive ticks (default `20` = 1 s, range `0..200`), while fall-flying and outside surface-tp/rescue/landing-hold.

### Tuning and guard constants

| Constant | Value |
|---|---|
| `SAFE_LOOKAHEAD_SECONDS` | `1.0` |
| `FLIGHT_VIEW_DISTANCE` | `2` |
| `REENGAGE_COOLDOWN_TICKS` | `20` |
| `EXIT_CHUNK_GRACE_TICKS` | `80` |
| `SERVER_LAG_TICK_MS` | `70` |
| `CLIENT_LAG_TICK_MS` | `100` |

### Per-dimension toggles

`overworld`, `nether`, and `end` can be toggled independently in `ChunkSkipSettings` or, for the singleplayer or LAN host, via `/superflight skip <dim> <bool>`.

## Chunk Hole Repair, Safe Landing & Flight Resume

### ChunkHoleRepair

Activates after 40 stable ticks (on ground, not fall-flying, wearing unit, not skipping/surface-tp/stale). Runs a spiral scan up to `min(renderDistance, local ? 8 : 4)` radius with 24 checks per tick and a 20-tick pass cooldown, then pushes ready server chunks missing on the client with `RETRY_MS = 3000`, a 5-tick push cooldown, and at most 3 attempts per chunk.

### SafeLanding

When `ENABLE_SAFE_LANDING` is on, checks every 10 ticks whether `mc.level.hasChunkAt(player.blockPosition())` and requests the chunk through `ServerBridge` if missing.

### FlightResume

Saves v2 flight checkpoints per player UUID to `config/superflight-flight-resume-<uuid>.txt` with:

- 1 s write interval
- 12 h max age
- 400-tick restore timeout
- `MIN_RESTORE_DISTANCE = 32.0`

Players logging out mid-skip can recover safely on rejoin.

## Server Bridge & Pilot View Distance

### ServerBridge resolution

`ServerBridge.current(mc)` resolves to one of:

- `ServerBridge.Local` — integrated server
- `PeerServerBridge.INSTANCE` — dedicated server with peer bridge enabled
- `NONE`

`ServerBridge.Local` marshals all server-side chunk, ticket, teleport, and view-distance operations onto the server thread via `server.execute(...)`, checks `.mca` region headers for `chunkExistsOnDisk`, adjusts view distance (skipping global changes while other players are present), widens the client chunk cache (`12..64`), and resets server movement bookkeeping via `ServerMoveBookkeepingAccessor`.

### Ground view ramp

Chunk skip lowers the server view distance to 2 in flight. After landing, or when a flight ends early through death or losing the drive, `GroundViewRamp` raises it by 2 chunks at a time up to the player's render distance. Each step waits until the current radius has loaded on the client, for 10 to 100 ticks. The ramp pauses while movement packets are held back or a position sync is pending, and stops when other players join or the render distance setting changes. With Distant Horizons installed the full distance is restored in one step.

### PilotViewDistanceServer + PilotChunkRadius

- Tracks the per-player active radius (minimum 2).
- Registers custom chunk tickets:
  - `superflight:pilot_load` (`FLAG_LOADING`)
  - `superflight:pilot_sim` (`FLAG_SIMULATION | FLAG_KEEP_DIMENSION_ACTIVE`)
- Restores the player's saved `requestedViewDistance` when cleared.
- Sets the volatile `suppressIntegratedViewSync` flag read by `PilotIntegratedServerMixin`.

## Networking Protocols

All payloads are registered on both sides in `registerCommon()`. `ContrailNetwork`, `SurvivalNetwork` and the payload classes next to them only define payloads and the server side, and must not import `client/`. `ClientNetwork.register()` registers the client handlers, and client code sends through `ClientNetwork.sendToServer(...)`.

### Contrail & Flight FX (`ContrailNetwork`)

Seven C2S/S2C pairs under `superflight:contrail/*`:

| Channel | Purpose |
|---|---|
| `samples` | contrail trail samples |
| `head` | remote pilot pose/head sync |
| `fx_event` | remote VFX events |
| `sonic_boom` | remote sonic boom cues |
| `audio_cue` | remote audio cues |
| `peer_request` / `s2c_peer_reply` | Peer Bridge RPC stream |
| `path_heights` | surface height probes along flight path |

### Peer Bridge (`PeerBridgeServer`)

Server-side handler for `C2SPeerRequest` / `S2CPeerReply` (`seq, op, x, y, z, yaw, pitch, a, b`), gated by `SurvivalConfig.PEER_CHUNK_SKIP`. Ops `1..9`, `11`, and `14..16` additionally require `MachCoreData.hasCore(player)`.

| Op | Meaning | Notes |
|---|---|---|
| `0` | hello | allowed flag + world hash `31 * levelNameHash + seedHash`; also pushed on login |
| `1` | anchor | ticket destination chunk, move server player copy, zero velocity, reset fall distance, reply with landing surface; 600-tick timeout |
| `2..7` | chunk jobs | push, prepare, force, unforce, status, disk check; queue cap 256, budget 8/tick |
| `8` | surface sample | queue cap 16, budget 2/tick |
| `9` | rotation reset | |
| `10` | clear glide | |
| `11` | set chunk cache radius | range `2..64` |
| `12` | status | last tick ms, tick age, pending count |
| `13` | `BodyGuard` protection | on/off |
| `14` | flight resume teleport | |
| `15` | `SurfaceRescue` request | |
| `16` | anchor cancel | |

Forced tickets are released on logout. Pumps execute from `FabricServerBridge` `END_SERVER_TICK`.

### Survival (`SurvivalNetwork`)

Five payloads under `superflight:survival/*`:

| Channel | Direction | Payload |
|---|---|---|
| `action` | C2S | `0=upgradeMk`, `1..4=upgradeTrack`, `5=chargeFromInventory` |
| `flight_report` | C2S | per-tick stage, flying, hover, speed, altitude, thrust, jump/boost ignition flags; stored in `SurvivalReports` with 40-tick expiry |
| `state` | S2C | MK, tracks, fuel/heat/tank/cap, mileage, flight log stats/counters |
| `feedback` | S2C | feedback codes `0..22` + numeric params |
| `operator` | S2C | `OperatorMessage`: operator flag, tuning flag, cheat bit mask; sent with the survival state when the client can receive it |

## Soft Third-Party Compatibility

All compatibility is reflection or config-file based with zero compile-time dependencies.

### Distant Horizons (`DhPresence`, `DhCompat`, `DhTuning`)

- Presence check via `FabricLoader.isModLoaded("distanthorizons")`.
- `DhCompat` reflects `DhApi$Delayed.terrainRepo` / `worldProxy` with 1 s retry; thread-local raycast cache; async 2-thread LOD surface height pool (512 pending cap, 16384-slot cache, 2 s NaN TTL); client-thread level wrapper priming.
- `DhTuning` reflects DH client config (`Culling.overdrawPrevention`, `Quality.ditherDhFade`, `Culling.reduceOverdrawWithFastMovement`), backs up original values to `config/superflight-dh-original.txt`, recovers from the backup on startup after an unclean exit, and restores originals via `restoreAll()`.

### Voxy (`VoxyCompat`, `VoxyCursor`, `VoxyAccess`)

- Presence check via `FabricLoader.isModLoaded("voxy")`. An unsupported Voxy version logs one warning and turns the integration off.
- `VoxyAccess` binds the world engine, section, and mapper methods as method handles.
- `VoxyCursor` descends from the coarsest detail level to blocks. A coarse voxel is air only when every block in it is air, so rays and column scans cross open space in large steps. It holds an engine reference and at most one section per level until closed, and must run off the client thread.
- `VoxyCompat` queries block-accurate heights on worker threads. Client-thread callers (radar, contrail occlusion) get a cached height at four-block detail with a background refresh. In dimensions with a ceiling, column scans start at the player's height so the roof does not count as the ground.

`LodTerrain` is the entry point for callers: Distant Horizons answers first, Voxy covers whatever it does not know.

### Sodium (`BulkVertexAccess`)

- Binds `VertexBufferWriter.sodium$tryOf` and `sodium$push` as method handles so the drive unit is uploaded as one block of entity vertices. Iris converts that block for shader packs.
- Without Sodium, or with a version that lacks these methods, vertices are written one at a time.
- Never mix single vertices and blocks in one draw. Iris fills in shader data per quad by counting single vertices, and a block in between throws that count off.

### Yes Steve Model (`YsmCompat`)

Reads `<configDir>/yes_steve_model-client.toml` `[general] DisableSelfModel` with a 1 s TTL and mtime check, so `RealisticFlight` respects hidden self-models.

### Xaero's Minimap / World Map (`XaeroTrackedFeed`)

Reflects `xaero.common.XaeroMinimapSession` and `xaero.map.WorldMapSession` during `GameRendererFrameMixin` (`onRenderFramePre`) to push live pilot coordinates to `getSyncedTrackedPlayerManager()`.
