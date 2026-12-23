# SuperFlight Modpack & API Reference

Reference for modpack authors and addon developers. Covers compat switches in `config/superflight/config.yml`, server-side survival knobs, and the `SuperflightApi` Java integration hooks.

## Client Compat Switches (`FxConfig`)

All under `client.compat` in `config/superflight/config.yml`, all default `true`.

| Key | Effect when `false` |
|---|---|
| `enableCameraOverrides` | Disables SuperFlight camera ownership (chase/shoulder/orbit/distance/roll/hand bob) so vanilla or another camera mod (e.g. CMDCam) controls the camera. |
| `enableFlightPhysics` | **EXPERIMENTAL.** Disables SuperFlight's own flight physics so vanilla or another flight mod (e.g. Do a Barrel Roll) drives motion while keeping SuperFlight's visuals and HUD driven by ordinary fall-flying state. Hover, cruise, and stage controls are not driven in this mode. |
| `requireDriveUnit` | **EXPERIMENTAL.** Removes the Mach Drive Unit requirement so a modpack can gate flight through its own progression gear. |
| `enableVoiceCallouts` | Disables spoken cockpit voice callouts. |
| `enableControlPanel` | Disables opening the Control Panel, HUD editor, and effect editor via hotkeys. |
| `enableOnboarding` | Disables the first-launch onboarding screen. |

## Server Survival Knobs

Under `server.survival` and `server.multiplayer` in `config/superflight/config.yml`:

- `survival.enabled`, `survival.dropCoreOnDeath`, `survival.maxMkLevel` (1..6)
- `survival.costs.xpCostMultiplier`, `survival.costs.requireBranchLevels`
- `survival.rates.fuelRateMultiplier`, `survival.rates.heatRateMultiplier`, `survival.rates.coolingMultiplier`, `survival.rates.naturalRefuelEnabled`
- `multiplayer.peerChunkSkip`

## `SuperflightApi` Java Reference

Class: `one.ruri.superflight.api.SuperflightApi` — static modpack integration hooks.

### Flight gates

```java
public static void registerFlightGate(Predicate<Player> gate)
public static void clearFlightGates()
public static boolean externalFlightAllowed(Player player)
```

`externalFlightAllowed` returns `true` if `player == null` or all registered gates return `true`.

### Tier providers

```java
public static void registerFlightTierProvider(ToIntFunction<Player> provider)
public static void clearFlightTierProviders()
public static int externalTierCap(Player player)
```

`externalTierCap` returns the minimum non-negative result across providers, or `-1` for no cap.

### Listeners

```java
public static void registerFlightStartListener(Consumer<Player> listener)
public static void registerFlightStopListener(Consumer<Player> listener)
public static void registerStageChangeListener(BiConsumer<Player, Integer> listener)
public static void notifyFlightStart(Player player)
public static void notifyFlightStop(Player player)
public static void notifyStageChange(Player player, int stage)
```

### Utility & cleanup

```java
public static boolean visualOnlyMode()
public static void clearListeners()
```

- `visualOnlyMode()` returns `FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_FLIGHT_PHYSICS.get()`.
- `clearListeners()` clears gates, tier providers, start/stop, and stage listeners.

### Concurrency & Error Semantics

- All registrations are backed by `CopyOnWriteArrayList`.
- There is no individual unregister method, only the `clear*` methods.
- Exceptions thrown by external gates/providers/listeners are caught and logged at debug level, so third-party hooks do not crash flight ticks.

### Example

```java
package com.example.mymod;

import net.minecraft.world.entity.player.Player;
import one.ruri.superflight.api.SuperflightApi;

import java.util.function.Consumer;

public final class MyModIntegration {
    public static void init() {
        // Gate flight on our own quest completion.
        SuperflightApi.registerFlightGate(player ->
            player.getPersistentData().getBoolean("myquest:flight_certified"));

        // Cap stages at 2 until the player finds our booster item.
        SuperflightApi.registerFlightTierProvider(player ->
            player.getInventory().countItem(MyItems.BOOSTER.get()) > 0 ? 3 : 2);

        // React to stage changes.
        SuperflightApi.registerStageChangeListener((player, stage) -> {
            if (stage >= 3) {
                MyAdvancements.award(player, MyAdvancements.METEOR_SEEN);
            }
        });
    }
}
```

Call `MyModIntegration.init()` from your mod's client or common initializer once, during mod initialization. To drop every hook your mod registered, call `SuperflightApi.clearListeners()`.
