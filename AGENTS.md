# AGENTS.md

Guidelines and invariants for coding agents working in this repository.

## Project Overview

- **Name**: SuperFlight (mod ID `superflight`, package `one.ruri.superflight`)
- **Origin**: Unofficial fork of ProjecT Mach
- **License**: All Rights Reserved by Ruri (Arcelia) - see `LICENSE`. Do not introduce code with incompatible terms.
- **Stack**: Minecraft `26.4.1`, Fabric Loader `>= 0.20.0` (`0.20.1`), Fabric API `0.170.0+26.4.1`, Fabric Loom `1.20-SNAPSHOT`, Java 25 toolchain, Gradle wrapper 9.9.4.

## Documentation Map

- `README.md` - Lean, user-facing documentation for players. Do not put internal architecture, Java symbols, mixins, or build commands here.
- `docs/architecture.md` - Entrypoints, package layout, flight physics, survival engine, HUD/radar, rendering, audio, and build setup.
- `docs/world-and-networking.md` - Chunk Skip (`client/world/skip/`, `server/world/skip/`), `ServerBridge` (`LocalServerBridge`, `PeerServerBridge`), `PeerBridgeServer` opcodes, network payloads, and optional mod compatibility.
- `docs/mixins-and-invariants.md` - Mixin catalog (`superflight.mixins.json`) and runtime thread/state invariants.
- `docs/modpack-api.md` - client `compat` switches and `SuperflightApi` reference.

Keep internal developer docs under `docs/<title>.md`.

## Build and Verification

Run commands via the repo Gradle wrapper:

- `./gradlew spotlessApply` - Format all Java sources. `./gradlew build` fails on unformatted code.
- `./gradlew compileJava` - Fast compile verification after edits. Runs Error Prone, and any new warning fails it. Fix the cause, or use a local `@SuppressWarnings("CheckName")` with a comment stating the reason. The first failing file can hide warnings in later ones.
- `./gradlew test` - Unit tests for the `engine/` rules.
- `./gradlew build` - Full build, resource expansion, and jar packaging.
- `./gradlew runClient` - Launch a local Fabric test client (writes to gitignored `run/`).

Unit tests cover only `engine/`. After code changes, always run `./gradlew spotlessApply` first, then `./gradlew compileJava` (or `./gradlew build` when touching resources, mixins, or Gradle config), and report the exact commands and results.

## Repository Rules

- Keep local runtime outputs and IDE artifacts untracked (`run/`, `build/`, `.gradle/`, `bin/`, `out/`). Never commit secrets or personal client state.
- Protect unrelated working-tree changes. Stage only explicit paths for the requested task; never use `git add .` or `git add -A`.
- Parts of the codebase originate from an imported/decompiled baseline (for example `ChunkSkip.java`, `SurvivalCommand.java`). Prefer surgical, localized edits over sweeping reformats or rewrites unless explicitly asked to refactor.
- Keep `fabric.mod.json`, `gradle.properties`, and `superflight.mixins.json` in sync when adding mixins, dependencies, or bumping versions.

## Code Conventions

- **Subsystem layout**: Keep code grouped by subsystem under `src/main/java/one/ruri/superflight/`:
  - `fabric/` (entrypoints and platform bridges)
  - `config/` (`SurvivalConfig`, `ConfigStore`, `ConfigSpec`, `YamlIO`), `config/client/` (`ClientConfig`, one class per client config section)
  - `api/` (`SuperflightApi`)
  - `engine/` (game rules as plain Java: numbers in, numbers out. No Minecraft, Fabric, config or other mod packages, enforced by the `engineCheck` task)
  - `item/` (`ModItems`, `MachDriveItem`)
  - `network/` (`ContrailNetwork`, packet payload classes)
  - `survival/` (progression, fuel/heat engine, commands, guards, persistence)
  - `server/world/skip/` (server side of Chunk Skip: remote player requests, surface rescue, terrain heights, pilot view distance)
  - `mixin/` (all common and client mixins)
  - `client/{audio,camera,flight,hud,render,survival,theme,ui,world}/`
- **Formatting**: 4-space indentation for Java source, 2-space indentation for JSON and YAML files.
- **Logging**: Use `ModLog.forScope(...)` or `ModLog.forClass(...)`. Keep runtime console output quiet; use `debug` for frequent/per-tick diagnostics, `info` for lifecycle events, and `warn`/`error` for failures.
- **Configuration**: Client keys belong in the `config/client/` class of their section, server keys in `SurvivalConfig`. New sections are listed in `ClientConfig.SPEC` in file order. Read settings with `.get()` directly, it returns the default until the config is loaded. Both serialize atomically to `config/superflight/config.yml`. When changing an existing client default, bump `CURRENT_CONFIG_REVISION` and add a migration step in `ConfigMigrations.migrateDefaults()`.
- **Boundary validation**: Validate untrusted inputs (network packets, command arguments, YAML/JSON files, NBT data) at the boundary and fail cleanly without silent corruption.
- **Soft compatibility**: Integrations with third-party mods (`DhCompat`, `DhTuning`, `DhPresence`, `YsmCompat`, `XaeroTrackedFeed`) must remain pure reflection / config-file checks with no hard compile-time mod dependencies.
- **Public API**: Keep `one.ruri.superflight.api.SuperflightApi` static methods backwards-compatible and swallow external listener exceptions to debug logs so modpack hooks cannot crash flight ticks.

## Critical Runtime Invariants

- **Network thread safety in packet mixins**: Client packet hooks (`ClientPacketListenerMotionMixin`, `ClientPacketListenerEntitySyncMixin`) execute on the Netty network thread as well as the main thread. Always guard `Minecraft.getInstance().isSameThread()` before touching `mc.level`, `mc.player`, or client flight state.
- **Server thread marshaling**: `LocalServerBridge` must schedule all server mutations via `server.execute(...)`. `PeerBridgeServer` must preserve per-tick chunk/surface budgets, queue caps, and `MachCoreData.hasCore(player)` gating.
- **Mixin registration**: Register every mixin in `src/main/resources/superflight.mixins.json` under `mixins` (common/server) or `client` (client-only). `defaultRequire` is `1`; use `require = 0` only for genuinely optional hooks. Avoid `@Redirect` when `@Inject` works (`PilotIntegratedServerMixin` is the only redirect).
- **Render thread & GUI uniforms**: `GuiRendererUniformMixin` manages per-draw `GpuBufferSlice` bindings and draw splits on the render thread. Route new pipelines through `MachPipelines` and uniform uploads through `GpuUploads`.
- **Sound replay guard**: `SoundEngineMixin` uses `ThreadLocal` `SUPERFLIGHT_REPLAY` to prevent infinite recursion when replaying wrapped/scaled sounds. Preserve this guard on any audio interception change.
- **Distant Horizons config backup**: Any DH setting changed by `DhTuning` must be backed up to `config/superflight-dh-original.txt` and restored on cleanup or crash recovery.
- **Chunk Skip exit hysteresis**: Keep `SkipDecision` auto-disengage speed clamped below `SAFE_PACKET_SPEED - EXIT_HYSTERESIS_MARGIN` (`6.5` b/t) so skip mode does not oscillate around the packet speed limit.
