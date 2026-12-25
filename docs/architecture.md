# SuperFlight Architecture

Technical reference for the SuperFlight Fabric mod (`superflight`, group `one.ruri.superflight`). Covers build setup, initialization, package layout, configuration state, flight physics, survival systems, and the client-side HUD/render/audio stack.

## Build & Toolchain

- Gradle wrapper 9.9.4, Fabric Loom `1.20-SNAPSHOT`, Java 25 toolchain (`options.release = 25`, UTF-8).
- Versions (`gradle.properties`):
  - `minecraft_version=26.4.1`
  - `loader_version=0.20.1`
  - `fabric_api_version=0.170.0+26.4.1`
  - `version=0.1.0+mc26.4.1`, `group=one.ruri.superflight`, output jar `build/libs/superflight.jar`
- Commands: `./gradlew compileJava`, `./gradlew test`, `./gradlew build`, `./gradlew runClient`.
- `engineCheck` (part of `build`) compiles `engine/` with an empty classpath, so a reference to Minecraft, Fabric or any other mod package fails the build.
- Error Prone runs inside every compile, and any warning from it or from `javac` fails the build. Deprecated API use only prints a note. Mixins are excluded from Error Prone, because their handlers and shadow fields look unused to it. Disabled checks are listed in `build.gradle`.

- `processResources` expands `${version}` into `src/main/resources/fabric.mod.json`.

## Initialization & Entrypoints

### `SuperflightFabric` (`main` entrypoint, `MOD_ID = "superflight"`)

1. Registers `ClientConfig.SPEC` (`"client"`) and `SurvivalConfig.SPEC` (`"server"`) with `ConfigStore`.
2. Calls `ConfigStore.loadAll()` and `ConfigMigrations.migrateDefaults()`.
3. Initializes `ModSounds.init()`, `ModItems.init()`, `SurvivalNetwork.registerCommon()`, `ContrailNetwork.registerCommon()`, and `FabricServerBridge.initCommon()`.

### `FabricServerBridge`

Hooks server tick, player join/logout/clone, commands (`/superflight`), and elytra/damage events.

### `SuperflightFabricClient` (`client` entrypoint)

Delegates to `FabricClientBridge.initClient()`: registers `ClientNetwork`, keybinds (`ControlPanelKey.KEY`), client tick, render/HUD hooks, disconnect cleanup, and custom shaders/pipelines.

## Package Map

Root: `src/main/java/one/ruri/superflight/`

| Package | Contents |
|---|---|
| root | `ModSounds` (73 `SoundEvent`s), `ModLog` (SLF4J logger factory: `Superflight` / `Superflight/<scope>`) |
| `api/` | `SuperflightApi` (static modpack integration hooks, see [modpack-api.md](modpack-api.md)) |
| `config/` | `SurvivalConfig` (server settings), `ConfigStore`, `ConfigSpec`, the setting types (`ConfigValue`, `BooleanValue`, `IntValue`, `DoubleValue`, `EnumValue`), `YamlIO` (atomic `.tmp` + rename writer with `# Range:` and `# Allowed:` comments), `YamlScalars` |
| `config/client/` | one settings class per client section (`SoundSettings`, `HudSettings`, `ChunkSkipSettings`, ...), `ClientConfig` (section order), `TuningLock` and `ConfigMigrations` |
| `fabric/`, `fabric/client/` | Fabric loader entrypoints and event bridges |
| `item/` | `ModItems` (`superflight:mach_drive`, creative tab `superflight:main`), `MachDriveItem` (chest `Equippable`, armor 10 / toughness 5 / enchantability 12, elytra flight gated on core online state unless creative/spectator) |
| `network/` | `ContrailNetwork` (payload registration and sending), the 7 C2S/S2C payload pairs (`SamplePackets`, `HeadPackets`, `EffectPackets`, `SoundPackets`, `PeerPackets`) |
| `engine/flight/` | flight rules as plain Java: thrust, drag and stage limits (`Airframe`, `AirDrag`, `DownshiftEnvelope`), one tick of powered flight (`StickFlight`) and hover (`HoverFlight`), stick shaping (`StickResponse`), throttle, speed and course hold (`FlightHold`), border dash distance and acceleration (`BorderRun`) |
| `engine/survival/` | fuel, heat, cooling, refuel and upgrade rules as plain Java (`SurvivalRules`, `SurvivalTick`), no Minecraft, Fabric or config access |
| `survival/` | `SurvivalEngine` (the bridge from the player to the fuel/heat rules), `SurvivalUpgrades` (upgrades and charging), `SurvivalEvents`, `SurvivalFeedback`, `SurvivalReports`, `MachCosts`, `FuelItems`, `HoverMiningServer` |
| `survival/player/` | saved progress: `MachCoreData`, `MachPlayerData`, `PlayerDataStore` |
| `survival/network/` | `SurvivalNetwork`, `SurvivalStateMessage` |
| `survival/command/` | `SurvivalCommand`, `SurvivalStatus`, `SurvivalMessages` |
| `survival/operator/` | `OperatorControls`, `OperatorCheat`, `OperatorMessage`, `SurvivalGrants` |
| `survival/guard/` | `BodyGuard`, `FloatingGuard`, `PassengerSync`, `ServerAbilitiesGuard` |
| `server/world/skip/` | `PeerBridgeServer` (opcodes 0..16) with `PeerChunkPump` (chunk queue), `PeerAnchorPump` (anchor, resume and surface queues) and `PeerRescue` (rescue replies), `PeerState` (queued work per player), `PeerTickets` (chunk tickets), `SurfaceRescue` (surface/void lift rescue with an outcome callback, using `RescueTarget` to find the safe height and `SurfacePrewarm` to load the column early), terrain heights (`PathSurfaceProbe`, `PathHeights`), and pilot view distance and chunk tracking (`PilotChunkRadius`, `PilotViewDistanceServer`, `PilotChunkTrackingInvoker`, `PilotServerPlayerAccess`, `PilotTicketState`) |
| `mixin/` | 9 common/server + 40 client mixins (`superflight.mixins.json`) |
| `client/flight/` | the bridge from the player and settings to the flight rules: `FlightTuning` (reads the settings), `ShoulderAim`, `Milestones`, `OnboardingHandler` |
| `client/flight/state/` | what the rest of the client sees of the flight: `FlightState`, `FlightPublisher`, `FlightListener`, `FlightEvents` |
| `client/flight/boost/` | stages and speed: `DabrBoost` tick, `BoostTransitions` (entering and leaving stages), `StageSpeeds` limits, `DownshiftCeiling`, `BoostFuelGate`, `Stage3Sequence`, `Throttle`, `SpeedLock`, `CoastDrag`, `BoostTelemetry` |
| `client/flight/attitude/` | stick flight: `RealisticFlight` tick, `FlightAttitude` rotation and stick state, `FlightMotion` thrust and movement, `RenderAttitude` smoothing, `FlightAxes` directions, `FlightFeel` aim mode, `FlightProbes`, body pose (`FlightLimbAnim`, `YsmModelPose`) |
| `client/flight/elytra/` | wearing the drive, hover and gliding: `ElytraPhysics` tick, `ElytraFlightControl` (hover movement, starting and ending flight), `ElytraHoverTransition` (water, lava, landing, jump toggle), `HoverMining`, `EntitySharedFlags` |
| `client/flight/input/` | keybinds: `MachBinds` actions, `BindStore`, `BindInput`, `BindLabels`, `FlightBinds` stick input, `ClientKeys` |
| `client/flight/route/` | `Autopilot`, `BorderDash`, `FlightResume` with `FlightResumeRestore` (saved position after a disconnect), `SafeLanding`, `VoidLimits` |
| `client/flight/survival/` | `SurvivalGate` (what progression allows), `FuelGauge`, `SurvivalReporter` |
| `client/hud/` | `UiSpecRenderer` (draws the main HUD each frame) and pieces every HUD shares: `UiScale`, `UiSkin`, `HudFx` fades, `HudPop`, `HudPresence`, `FlightSpeed` |
| `client/hud/frame/` | per-frame HUD state and values: `HudFrame`, `HudOverdriveState`, `HudReadouts`, `HudColors`, `HudDepth`, `HudGather`, `HudEase`, `HudTuning`, `FlightReadings` |
| `client/hud/element/` | the parts the main HUD draws: `HudTextElement` layout with `HudTextDraw`, `HudShapeElement`, `HudBoxes`, `HudInstruments`, `HudGuidance`, `HudHorizon`, `HudStages`, `HudChips`, `HudOverdrive`, `HudIdle` |
| `client/hud/shape/` | shader-drawn shapes: `HudShape` boxes, `HudRing`, `HudStick`, `HudOd`, `HudAttitude`, `HudFuel`, `HudFpm`, `HudStageFx` |
| `client/hud/text/` | MSDF text: `MsdfFont` entry points, `MsdfQuads` glyph meshes, `MsdfStage` stage glyphs, `MsdfAtlas`, `MsdfEffects`, and the vanilla font fallback `HudText` |
| `client/hud/spec/` | the editable HUD layout: `UiSpec`, `UiSpecFile`, `UiSpecReader` |
| `client/hud/radar/` | HSD radar: `RadarHudRenderer`, `RadarTerrain`, `RadarBlips`, `RadarTracker` range and contacts, `RadarTerrainCache` terrain heights |
| `client/hud/vanilla/` | the vanilla-style HUD: `VanillaHudRenderer`, `VanillaHudPanels`, `VanillaHudText` |
| `client/ui/` | `ControlPanelKey` (opens the panel), `CoreGate` (whether the pilot wears the drive and may open the panel) |
| `client/ui/panel/` | 5-page Control Panel: `ControlPanelScreen`, `PanelHeader`, `PanelChrome` (border, footer, hints), page one columns (`UpgradeColumn`, `CoreColumn`, `SystemsColumn`), `FlightLogPage`, `PanelButtons`, `PanelParts` |
| `client/ui/draw/` | panel drawing: `PanelDraw`, `PanelShapes`, `PanelText`, `PanelImages`, `PanelPalette`, `PanelTone`, `PanelHit` click areas, `PanelRing` |
| `client/ui/settings/` | `SettingsPage` with `SettingsDisplayBox` and `SettingsAudioBox`, `SettingsWidgets`, `SettingsSliders`, `ThemeColorBox` |
| `client/ui/tuning/` | `TuningPage` and its boxes (`TuningThrustBoxes`, `TuningHandlingBoxes`, `TuningSurvivalBox`, `TuningSystemBoxes`), `TuningWidgets`, `TuningSliders`, `TuningToggleRows`, `TuningScroll`, typed values (`SliderInput`, `SliderFormat`) |
| `client/ui/effect/` | `EffectsPage` with `EffectParamRows` and `ContrailRows`, `EffectWheelScreen`, `EffectEditScreen` with `EffectEditLayout` and `EffectEditRender` |
| `client/ui/keybind/` | `KeyBindScreen` with `KeyBindViews` and `KeyBindStyle`, `KeyBindRows` on the settings page |
| `client/ui/onboarding/` | first-time setup: `OnboardingScreen`, `OnboardingBoot`, `OnboardingSetup` pages, `OnboardingCards` |
| `client/theme/` | `Theme` (player-picked colours and HUD recolouring), `Hsv` (colour conversions) |
| `client/camera/` | `CameraController` (OFF/SHOULDER/CHASE/FLYBY), `CameraPose` (camera position per mode), `CameraCrosshair`, `FlybyCamera`, `CameraFlybyTick`, `FreeLook`, `CameraZoom`, `CameraLens` (FOV and fog), `AimReticle`, `CameraRollHelper`, `CameraHandler` (procedural shake), `FovHandler` |
| `client/render/` | speed effects (`ClientFxHandler`, `PostFxHandler`, `FlightEffects`, `FlightFov`, `FlightShake`, `FlightBooms`, `MachCrossing`, `FlightWind`, `StageRamp`), `PresenceTimer` build and fade timing, `TerrainSight` occlusion, freeze reports (`HangWatchdog`) |
| `client/render/gpu/` | shared render helpers: `MachRender` passes, `MachPipelines`, `GpuUploads`, `SceneCopies`, `SceneDepth`, `PilotDepth`, `HudQuads`, `LevelRenderFrame` |
| `client/render/effect/` | effect placement (`EffectOffsets` values, `EffectOffsetDefaults` limits, `EffectOffsetStore` saved file, `EffectAnchor`, `EffectSpace`), `EffectClock`, effect edit mode (`EffectEditMode`, `EffectEditGizmo`) |
| `client/render/remote/` | other pilots: `RemotePilots` registry, `RemotePilot*`, `RemotePoseHistory` smoothing, `RemoteTrails`, `RemoteAfterburner`, `RemoteFx*` effect passes, `LocalHeadSender` |
| `client/render/contrail/` | contrails (`ContrailRenderer`, `ContrailPuffs`, `ContrailQuads`, `ContrailOccluders`, `ContrailDraw`, `LocalTrail`) and `VapourBursts` |
| `client/render/afterburner/` | `AfterburnerFx` state, `AfterburnerPass`, `AfterburnerGeometry`, `PlumeRenderer`, `ThrusterRenderer`, `ThrusterMesh`, `ThrusterSounds` |
| `client/render/meteor/` | stage 3 airflow (`RawMeteorRenderer`, `RawMeteorVolumePass`, `MeteorVolume`), shockwaves, overdrive meteor, exit rays, dim filter, charge orb |
| `client/render/pack/` | worn drive unit (`WornPack` motion, `WornPackMesh` parts, `WornPackSplit` mesh reading, `WornPackVertices` posing and block upload, `WornPackWire` build-in outline, `WornPackRings` overdrive opening, `WornPackSpring` part swing, `WornPackJet` exhaust length and strength; the solid parts are drawn from the armor layer, `WornPackGlow` draws flames, ring light and outline after the level so shader packs cannot restyle them; bodies without vanilla layers fall back to `AfterburnerPass`) |
| `client/render/model/` | own pilot model: `SelfModelFallback`, `SelfModelPoseBlend`, `SelfModelWire`, `HoverPose`, `ModelDissolve`, `ModelAnchor` |
| `client/render/overlay/` | screen overlays: `CountdownOverlay` with `CountdownOrbs` and `CountdownProjection`, `RingOverlay`, `SpeedLinesOverlay`, `TerrainLoadOverlay` |
| `client/audio/` | `FlightSounds`, `OverdriveSounds`, `HeatAlarm`, `ThrusterEngineAudio`, `CruiseEdgeAudio`, `VoiceCallout`, `ElytraSoundMute`, remote/panel sound helpers |
| `client/world/` | `ClientNetwork`, `ChunkHoleRepair`, `YsmCompat`, `XaeroTrackedFeed` |
| `client/world/bridge/` | `ServerBridge` (interface), `LocalServerBridge` (with `LocalPlayerSync`, `LocalViewDistance`), `PeerServerBridge` (with `PeerRequests`, `PeerChunkCache`, `PeerServerStatus`), `ResendGate`, `RescueResult` |
| `client/world/lod/` | distant terrain: `LodTerrain`, Distant Horizons (`DhCompat`, `DhReflection`, `DhHeightCache`, `DhColumnDebug`, `DhTuning`, `DhTuningBackup`, `DhPresence`), Voxy (`VoxyCompat`, `VoxyCursor`, `VoxyAccess`) |
| `client/world/skip/` | `ChunkSkip` (entry point), `SkipState` and `SkipPhase`, `SkipDecision`, `TerrainContact`, height sources (`TerrainProbe`, `NetherProbe`, `LodHeights`, `LodRay`), rescues (`TerrainRescue`, `SurfaceTeleport`, `RoofCatch`), `Handback`, `MovementHold`, view distance (`ServerFlightView`, `ClientFlightView`, `FlightShrink`, `RenderDistanceOption`, `GroundViewRamp`, `ViewCenter`), `LandingFlare`, `TerrainLoad`, `ServerClock` |
| `client/survival/` | What the server last sent: `SurvivalClientState` (fuel, heat, MK, flight log), `OperatorClientState`, `ClientFeedback` |

## Configuration & Local State Files

All under `config/`:

- `superflight/config.yml` — unified YAML file. Changes are written immediately, except while the mouse is held in the Control Panel, where `ConfigStore.holdSaves()` collects them until release.
- `superflight/config.backup.yml` — copy of `config.yml` taken before start-up rewrites it because it was unreadable, had invalid values or lacked settings. If the copy fails, nothing is saved that session.
  - `client:` (`ClientConfig`): sections `general`, `speed`, `physics`, `chunkSkip`, `cruise`, `maneuver`, `stagefx`, `cockpit`, `trail`, `countdown`, `impact`, `sound`, `hotkeys`, `overdrive`, `hud`, `radar`, `effects`, `compat`, `internal`.
  - `server:` (`SurvivalConfig`): `survival.*` and `multiplayer.peerChunkSkip`.
- `client.internal.configRevision` (currently `26`) drives selective default migration in `ConfigMigrations.migrateDefaults()` without overwriting user edits.
- `superflight-ui.json` — HUD layout/spec file seeded from `/superflight-ui-default.json` (`UiSpec` v2, live reload via `tickReload`).
- `superflight-onboarding.done` — first-launch onboarding completion marker (`OnboardingHandler`).
- `superflight-flight-resume-<uuid>.txt` — per-player v2 flight position checkpoint (`FlightResume`, 12 h max age).
- `superflight-dh-original.txt` — Distant Horizons settings backup (`DhTuning`).

## Flight Physics & Stage State Machine

### `DabrBoost` stages

`OFF=0`, `STAGE1=1`, `STAGE2=2`, `STAGE3=3` (OVERDRIVE).

- Default ceilings/floors: `stage1Min=5.0`, `stage1Max=17.5` b/t (clamped to `16.9785` b/t in survival when supersonic is locked), `stage2Min=10.0`, `stage2Max=0` (derived from thrust/drag equilibrium), `stage3Min=30.0`, `stage3MaxBlocksPerTick=857.5` (Mach 50, 0 = uncapped).
- Default thrusts: 508 N (Stage 1), 972 N (Stage 2), 3974 N (Stage 3); drag `0.6125 * DRAG_AREA_M2 / MASS_KG`, capped during thrust so stages settle at their ceiling; 40-tick coast delay.
- Stage minimums are not speed floors. Below `stage2Min`, Stage 2 thrust scales by `(speed / stage2Min)⁴`, bounded below at 70% of Stage 1 thrust (`Airframe.gearFade`), and the gear label dims below the selected stage's minimum. Wind loops follow speed: Stage 1 loop from `startSpeed`, Stage 2 loop from Mach 1 (released below 15.5 b/t), vanilla elytra wind below `startSpeed`.
- Stage 3 Overdrive arms at `STAGE3_ARM_MACH = 4.75`, runs countdown + burn (`Stage3Sequence`), accelerates at `stage3AccelKmhPerSec` (default 500 km/h/s) or `BorderDash.accelOverride()`, and supports mid-burn cancel (throttle down at idle).
- Above the normal top speed (`Airframe.normalTop`, the Stage 2 ceiling) only drag, gravity and the air brake change speed, in any gear. Drag scales with air density: `exp(-(height - airThinningStartBlocks) / airThinningBlocks)` above sea level, floored at `airMinDensity` and multiplied by `coastDragMultiplier`. `absoluteSpeedLimitBlocksPerTick` (0 = off, the default) is the one hard cap: it holds every gear, the Stage 3 burn (`StageSpeeds.stage3Cap`), border dash and the coast after it. `stage3MaxBlocksPerTick` only holds the normal Stage 3 burn: an active `BorderDash` ignores it, and `BorderDash.finish` drops the speed to it when the dash is cut short.
- Below that speed, downshifts follow the smooth envelope (`downshiftCeiling`, `downshiftDecelKmhPerSec`) and drag uses sea level air at every height.
- Manual gear downshift via `DOWNSHIFT` bind (`X` by default).

### Flight control

- `FlightListener` reports flight changes at the moment they happen: stage entered or lowered, boost ended or refused, OVERDRIVE charging, ignition, burn, burnout, cancel, stop and ready, border dash, autopilot. `client/flight` announces them through `FlightEvents` and must not import `client/audio` or `client/render`. `FabricClientBridge` registers the listeners in call order: `FlightEffects` (booms, shake, burnout fade), `FlightSounds` (voice lines, refusal cue, vanilla wind), `OverdriveSounds` (countdown, ignition and burn wind).
- `FlightState` is the read-only view of the flight that HUD, rendering, camera and audio use: stage, throttle, hover, OVERDRIVE phase, speed lock, autopilot, border dash, fuel and heat. `FlightPublisher.publish()` replaces it in `FabricClientBridge` after every client tick step that changes flight state, so readers later in the same tick see current values. `ElytraSoundMute.filterSound` is the one live reader, because it runs in the middle of a stage change. Attitude is read per frame from `RealisticFlight`, since it is smoothed between ticks.
- `ElytraPhysics`: hover over land/water/lava (`tickHoverState`, double-tap jump ignition). Gliding is handled by `RealisticFlight`.
- `RealisticFlight` & `FlightFeel`: `MANEUVER` (realistic attitude/omega stick flight) is the only control style. `AIM` was removed, and `RealisticFlight` resets a saved `AIM` setting to `MANEUVER`.
- `Throttle` (0..1 smoothed lever), `Autopilot` (PI-style altitude and heading hold), `SpeedLock` (double-tap forward within 280 ms or optional bind), `BorderDash` (world-border leap), `ShoulderAim` (third-person bow aim), `SafeLanding` (chunk pre-request).

### Keybinds

`MachBinds` & `FlightBinds`: 14 indexed actions (`PANEL=0 .. DOWNSHIFT=13`) stored as SDL scancode strings (`S:k<code`, `C:...`, `M:...`) plus 4 analog/digital axes (`PITCH`, `ROLL`, `YAW`, `THROTTLE`). Only two vanilla `KeyMapping`s exist: `ControlPanelKey.KEY` (`R`) and `RealisticFlight.HIDE_HAND_KEY` (`F9`).

### Milestones

- `superflight:break_sound_barrier` (stage >= 2)
- `superflight:become_a_meteor` (stage >= 3)
- `superflight:transcend_time` (`BorderDash.leapStarts() > 0`)
- `superflight:sky_no_limit` triggers on obtaining `superflight:mach_drive`

## Survival Progression, Persistence & Guards

### `SurvivalRules` & `SurvivalGate`

MK 1..6 (`MAX_MK=6`) and 4 upgrade tracks (`0=heat cap`, `1=cooling`, `2=fuel tank`, `3=fuel regeneration`, levels 0..10).

- MK unlocks: MK 1 hover only; MK 2 cruise (stage 0); MK 3 Stage 1 (Mach 1); MK 4 Stage 2 (supersonic); MK 5 Stage 3 (Overdrive); MK 6 Border Leap.
- Branch prerequisites: MK2->3 cooling 3; MK3->4 heat+cooling 5; MK4->5 heat+fuel 8; MK5->6 heat+cooling+fuel 10.
- XP costs `{0, 15, 25, 35, 50, 75}` scaled by `xpCostMultiplier`; item bills defined in `MachCosts`.
- Refuel items: coal/charcoal (0.25), blaze powder (0.1875), blaze rod (0.375), dried kelp block (0.625), coal block (2.5), lava bucket (3.125).

### `SurvivalEngine` & `SurvivalEvents`

`SurvivalEngine.tick` collects the player's state into plain values, calls `SurvivalTick.advance` for fuel, heat, burst costs and offline lockout/recovery, then stores the result on the core. Block and biome lookups for cooling run only while the drive is not producing thrust, because they can load chunks. `FuelItems` maps items to burn time.

`SurvivalEvents` handles fall and `fly_into_wall` damage cancellation when wearing an online core, death handling (`dropCoreOnDeath` preserves core in `KEPT_CORES` when false), periodic `SurvivalNetwork.send` state sync.

### Persistence

`MachPlayerData` & `PlayerDataPersistenceMixin`: persists pilot MK, tracks, mileage, and flight log under `SuperflightPersistent` / `SuperflightPilot` NBT (survives death).

### Guards

- `BodyGuard`: 200-tick protection leases.
- `PassengerSync`: recursive passenger movement sync.
- `FloatingGuard`: resets server floating kick counters for core wearers.
- `ServerAbilitiesGuard`: keeps vanilla creative fly off while wearing unit.
- `HoverMiningServer`: 5x airborne mining speed compensation while hovering.

### Commands

`SurvivalCommand`: `/superflight` subcommands (alias `/sf`): `status`, `charge`, `skip` (singleplayer or LAN host only), plus GM level 2 `fill`, `upgrade`, `set`, `cheat`. `upgrade` applies `SurvivalGrants`, which skips costs and requirements but keeps level caps; Control Panel upgrades go through the paid `SurvivalEngine` path.

`OperatorControls` handles the operator-only Control Panel actions (`Action` ids 10 and up) and the per-player `OperatorCheat` set. Every call checks `Permissions.COMMANDS_GAMEMASTER` on the server. Cheats live in memory only and are cleared on logout or loss of permission. `OperatorMessage` tells the client whether it is an operator, whether flight tuning is allowed (operators and the singleplayer or LAN owner), and which cheats are on.

Flight tuning keys are listed in `TuningLock.lockWhen(...)`, which `FabricClientBridge` calls at client start. While `OperatorClientState.tuningLocked()` is true, `ConfigValue.get()` returns the default and saving writes `stored()`, so the player's own values survive. The lock is applied by the client, so it covers the UI and edited config files but not a modified client.

## HUD, UI, Camera, Rendering & Audio

### HUD

- `GuiRenderMixin` runs the HUD renderers after the vanilla HUD is drawn. They are skipped while a pause menu is open.
- `UiSpec`/`UiSpecRenderer` render the editable JSON HUD layer; `UiSkin` switches `MACH`/`VANILLA`.
- `MsdfFont` draws MSDF text (`core/mach_msdf_text`). `MsdfEffects.setOutlined` adds a dark edge around the glyphs. The HUD turns it on for its own readouts, and the gauge shaders draw the same edge, so both stay readable on a white sky.
- `HudHorizon` (`core/mach_hud_horizon`) draws the horizon line, compass marks, pitch lines and the arrow back to the horizon in both skins. Angles and focal length come from `MachRender.stageCameraBasis`, so the line sits on the world's horizon in every camera mode it is shown in (it hides in free look and Flyby). `HudSettings.HORIZON_GUIDE` (`hud.horizonGuide`) sets the strength, which rises with pitch and bank. The other `hud.horizon*` keys switch its parts and scale its lines and labels, and `hud.hudOutline` scales the dark edge on the guide, text and gauges. The lines fade out over the default readout area, the hotbar, the radar and the flight marker, whose position both skins report through `HudHorizon.placeMarker`. Compass labels that would land on the marker slide above it.
- `HudAttitude` fills the ball with sky and ground and holds the horizon inside the ring at steep pitch.
- `HudPresence` (0..1) hides the HUD and radar on the ground. It uses the same `PresenceTimer` rules as `WornPack`: half a second each way, fading 40 ticks after landing. In the `MACH` skin `HudGather` draws the readouts in behind the fuel ring, clipped at its edge, then shrinks and fades the ring. The `VANILLA` block and the radar have no centre circle to tuck behind, so `HudPop` shrinks them into their own centre. The fade is `HudFx.fade`, carried by the vertex colour alpha that every HUD shader multiplies in as `vFade`. `radarAlwaysShow` keeps the radar out regardless.

### Radar

`RadarHudRenderer` (3 shaders: `mach_hud_radar_terrain`, `mach_hud_radar_overlay`, `mach_hud_radar_vector`, 27x27 grid, 16-block contours) backed by `RadarTracker` (180 cells/tick round-robin, 8192-entry cache, DH fallback capped at 24/tick, range 280..3200 scaled by stage/speed and `RADAR_RANGE_SCALE`, disabled in ceiling dimensions).

### UI Screens

`ControlPanelScreen` (frame + Page 1 upgrades/systems), `SettingsPage` (display/settings/audio/keys/flight), `EffectsPage` (VFX offsets/contrail/3rd-person sound), `FlightLogPage` (flight log/records), `TuningPage` (speed/physics/hover/chunk-skip/radar/overdrive/handling/camera/survival tuning), plus `KeyBindScreen`, `EffectWheelScreen`, `EffectEditScreen`, `OnboardingScreen`.

### Camera & FOV

`CameraController` (`OFF=0`, `SHOULDER=1`, `CHASE=2`, `FLYBY=3`, zoom cycle on tap and reset on hold, free-look orbit, terrain-safe flyby), `CameraRollHelper`, `CameraHandler` (procedural sine buzz/drift shake), `FovHandler` (clamped at 150, smoothed transitions).

### Rendering

`MachPipelines` builds every HUD/3D/fullscreen/post pipeline, `GpuUploads` packs and uploads uniforms and vertices, and `MachRender` opens the passes. Core pipelines include `mach_hud_*`, `mach_msdf_text`, `mach_ab_{circle,plume,thruster}`, `mach_contrail`, `mach_shockwave`, `mach_remote_fx`, `mach_raw_{meteor,glow}`, `mach_od_{meteor,exit_rays}`, `mach_self_wire`, `mach_countdown`, `mach_charge_orb`, `mach_panel_ring`, and post passes `post/mach_{aberration,od_dim,sonic_boom}`. `EffectEditMode` freezes a preview anchor for live VFX offset tuning.

### Audio

- `ThrusterEngineAudio`: looping bed + timed clips from `sounds/thruster_engine_timing.txt`.
- `CruiseEdgeAudio`, `VoiceCallout` (rate-limited cockpit callouts), `ElytraSoundMute` (suppresses/scales vanilla elytra wind).
