# Mixin Registry & Runtime Invariants

Reference for SuperFlight's mixin configuration, the full mixin registry, and the invariants that must hold at runtime.

## Mixin Configuration (`src/main/resources/superflight.mixins.json`)

- Package: `one.ruri.superflight.mixin`
- `required: true`, `minVersion: "0.8"`, `compatibilityLevel: "JAVA_25"`, `defaultRequire: 1`
- All mixins use default priority (`1000`).
- Only `PilotIntegratedServerMixin` uses `@Redirect`; all others use `@Inject`, `@Accessor`, `@Invoker`, or `@Shadow`.
- 49 total: 9 common/server mixins + 40 client mixins.

## Common / Server Mixins (9)

| Group | Mixin | Role |
|---|---|---|
| Server movement & anti-cheat | `ServerFloatingGuardMixin` | tick HEAD -> `FloatingGuard.resetIfWearingCore` |
| | `ServerMoveBookkeepingAccessor` | `firstGood`/`lastGood` X/Y/Z setters |
| Flight & fall rules | `PlayerElytraFlyMixin` | |
| | `LivingFallMixin` | |
| | `LivingEntityFallFlyingMixin` | |
| Pilot chunk tracking & view distance | `PilotChunkTrackingMixin` | `ChunkMap` `@Invoker updatePlayerStatus` |
| | `PilotServerPlayerMixin` | `requestedViewDistance` accessor |
| | `PilotDistanceManagerMixin` | installs/removes `superflight:pilot_load` and `superflight:pilot_sim` tickets, retunes sim distance |
| Persistence | `PlayerDataPersistenceMixin` | saves/loads `PlayerDataStore` under `SuperflightPersistent` NBT |

## Client Mixins (40)

### Integrated server

- `PilotIntegratedServerMixin` — `@Redirect` of `OptionInstance.get()` ordinal 0 in `tickServer` when `PilotChunkRadius.isSuppressIntegratedViewSync()` is active.

### Packet / entity sync

- `ClientPacketListenerMotionMixin` — `handleSetEntityMotion` HEAD cancel.
- `ClientPacketListenerEntitySyncMixin` — `handleMoveEntity` / `handleTeleportEntity` HEAD cancel -> `RemoteHeadSync`.

### Camera

- `CameraMixin` — `alignWithEntity` TAIL -> `CameraController.computeCamera` + roll
- `CameraInvoker`
- `CameraInternalsMixin` (`CameraInternalAccess`)

### Rendering, HUD & shaders

`GameRendererFrameMixin`, `GameRendererPostLevelMixin`, `GameRendererFovMixin`, `GameRendererPickMixin` (`require = 0`), `FogRendererMixin`, `GuiRenderMixin`, `GuiCrosshairMixin`, `GuiRendererUniformMixin`, `EntityRenderDispatcherMixin`, `EntityRenderDistanceMixin`, `RemotePlayerRenderDistanceMixin`, `FirstPersonHandHider`, `HandBobMixin`, `HandBobTermMixin`, `ItemInHandRollMixin`, `CapeLayerMixin`, `HumanoidArmorLayerMixin`, `PlayerRendererElytraPoseMixin`, `PlayerModelPoseMixin`, `HumanoidModelAccessor`.

### Flight, movement & player

`LivingEntityTravelMixin`, `LivingEntityWalkAnimMixin`, `LocalPlayerSendPositionMixin`, `LocalPlayerSneakMixin`, `LocalPlayerCreativeFlightMixin`, `PlayerElytraStartBlockMixin`, `PlayerBreakSpeedMixin`, `EntityTurnMixin`, `ProjectileAimMixin` (`require = 0`), `EntitySharedFlagInvoker`.

### Input

- `KeyboardHandlerMixin` — window-handle filtered -> `FreeLook.onKeyInput`
- `MouseHandlerScrollMixin`
- `KeyMappingAccessor`

### Audio

- `SoundEngineMixin` — `play` HEAD cancel with `ThreadLocal SUPERFLIGHT_REPLAY`

## Critical Runtime Invariants

1. **Netty vs. main thread in packet mixins.** `ClientPacketListenerMotionMixin` and `ClientPacketListenerEntitySyncMixin` inject at `HEAD`, which executes on the Netty I/O thread before vanilla schedules onto the client thread. Both MUST check `Minecraft.getInstance().isSameThread()` before reading `mc.level`, `mc.player`, or mutating client flight state.

2. **GUI uniform draw splitting stays on the render thread.** `GuiRendererUniformMixin` shadows `draws` and `previousDraw`, tracks per-draw `GpuBufferSlice` bindings in an `IdentityHashMap`, and forces draw splits for uniform-backed GUI elements (`@Coerce` on internal GUI types). Changes must stay strictly on the render thread and be checked against Minecraft updates.

3. **Sound replay recursion guard.** `SoundEngineMixin` intercepts `SoundEngine.play` and may replay a wrapped/scaled `SoundInstance`. The `ThreadLocal` `SUPERFLIGHT_REPLAY` flag prevents infinite recursion; returning null from the filter suppresses the sound cleanly.

4. **Integrated server view-distance sync.** `PilotIntegratedServerMixin` redirects `OptionInstance.get()` at ordinal 0 in `tickServer` while `PilotChunkRadius.isSuppressIntegratedViewSync()` is true. Verify the bytecode ordinal whenever updating Minecraft versions.

5. **Chunk skip hysteresis.** `SkipDecision` clamps its auto-disengage speed to `SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN` (`6.5` b/t) and requires consecutive ticks below threshold (`chunkSkipExitHoldTicks`) to avoid rapid engage/disengage oscillation.

6. **Server thread & core gating.** `LocalServerBridge` must marshal server work via `server.execute(...)`, and `PeerBridgeServer` enforces queue caps, per-tick budgets, and `MachCoreData.hasCore(player)` on privileged opcodes.

7. **Config revision migration.** Changing a client default requires bumping `CURRENT_CONFIG_REVISION` (currently 26) and adding a targeted migration in `ConfigMigrations.migrateDefaults()` so existing player configs migrate selectively without wiping custom values.

8. **Distant Horizons backup recovery.** `DhTuning` persists original DH settings to `config/superflight-dh-original.txt` and recovers on next launch if the client crashed mid-flight.
