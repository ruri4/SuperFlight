package one.ruri.superflight.fabric.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.audio.CruiseEdgeAudio;
import one.ruri.superflight.client.audio.ElytraSoundMute;
import one.ruri.superflight.client.audio.FlightSounds;
import one.ruri.superflight.client.audio.HeatAlarm;
import one.ruri.superflight.client.audio.OverdriveSounds;
import one.ruri.superflight.client.audio.SoundPreviews;
import one.ruri.superflight.client.audio.VoiceCallout;
import one.ruri.superflight.client.camera.AimReticle;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.BorderDash;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.FlightEvents;
import one.ruri.superflight.client.flight.FlightFeel;
import one.ruri.superflight.client.flight.FlightLimbAnim;
import one.ruri.superflight.client.flight.FlightPublisher;
import one.ruri.superflight.client.flight.FlightResume;
import one.ruri.superflight.client.flight.Milestones;
import one.ruri.superflight.client.flight.OnboardingHandler;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.SafeLanding;
import one.ruri.superflight.client.flight.SpeedLock;
import one.ruri.superflight.client.flight.SurvivalReporter;
import one.ruri.superflight.client.flight.Throttle;
import one.ruri.superflight.client.hud.FlightSpeed;
import one.ruri.superflight.client.hud.HudAttitude;
import one.ruri.superflight.client.hud.HudFpm;
import one.ruri.superflight.client.hud.HudFuel;
import one.ruri.superflight.client.hud.HudOd;
import one.ruri.superflight.client.hud.HudPresence;
import one.ruri.superflight.client.hud.HudRing;
import one.ruri.superflight.client.hud.HudShape;
import one.ruri.superflight.client.hud.HudStageFx;
import one.ruri.superflight.client.hud.HudStick;
import one.ruri.superflight.client.hud.MsdfFont;
import one.ruri.superflight.client.hud.RadarHudRenderer;
import one.ruri.superflight.client.hud.RadarTracker;
import one.ruri.superflight.client.render.AfterburnerFx;
import one.ruri.superflight.client.render.AfterburnerPass;
import one.ruri.superflight.client.render.ChargeOrbRenderer;
import one.ruri.superflight.client.render.ClientFxHandler;
import one.ruri.superflight.client.render.ContrailRenderer;
import one.ruri.superflight.client.render.CountdownOverlay;
import one.ruri.superflight.client.render.EffectClock;
import one.ruri.superflight.client.render.EffectEditMode;
import one.ruri.superflight.client.render.FlightEffects;
import one.ruri.superflight.client.render.HoverPose;
import one.ruri.superflight.client.render.LevelRenderFrame;
import one.ruri.superflight.client.render.PostFxHandler;
import one.ruri.superflight.client.render.PreloadMarkerRenderer;
import one.ruri.superflight.client.render.RawMeteorRenderer;
import one.ruri.superflight.client.render.RawShockwaveRenderer;
import one.ruri.superflight.client.render.RemoteFxRenderer;
import one.ruri.superflight.client.render.SceneDepth;
import one.ruri.superflight.client.render.SelfModelFallback;
import one.ruri.superflight.client.render.WornPack;
import one.ruri.superflight.client.render.WornPackGlow;
import one.ruri.superflight.client.survival.OperatorClientState;
import one.ruri.superflight.client.ui.ControlPanelKey;
import one.ruri.superflight.client.ui.PanelRing;
import one.ruri.superflight.client.world.ChunkSkip;
import one.ruri.superflight.client.world.ClientNetwork;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public final class FabricClientBridge {
    private static boolean shaderHooksFired;
    private static @Nullable FrameContext lastFrame;

    private FabricClientBridge() {}

    public static void initClient() {
        ClientNetwork.register();
        FxConfig.lockFlightTuning(OperatorClientState::tuningLocked);
        KeyMappingHelper.registerKeyMapping(ControlPanelKey.KEY);
        ServerTickEvents.END_SERVER_TICK.register(ChunkSkip::onServerTick);
        FlightEvents.register(new FlightEffects());
        FlightEvents.register(new FlightSounds());
        FlightEvents.register(new OverdriveSounds());

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            fireShaderHooksOnce(client);
            if (client.isPaused()) {
                return;
            }

            CameraController.onClientTickPre();
            RealisticFlight.onClientTickPre();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.isPaused()) {
                onPausedTick();
                return;
            }

            Throttle.onClientTick();
            ClientFxHandler.onClientTick();
            DabrBoost.onClientTick();
            // Published after every step that changes the flight, so later readers in this tick are never a tick
            // behind.
            FlightPublisher.publish();
            FlightSpeed.sampleSpeed();
            RadarTracker.onClientTick();
            ContrailRenderer.onClientTick();
            CameraController.onClientTick();
            FlightFeel.onClientTick();
            RealisticFlight.onClientTick();
            SafeLanding.onClientTick();
            ChunkSkip.onClientTick();
            FlightResume.onClientTick();
            ElytraSoundMute.onClientTick();
            CruiseEdgeAudio.onClientTick();
            SoundPreviews.onClientTick();
            CountdownOverlay.onClientTick();
            AfterburnerFx.onClientTick();
            EffectEditMode.onClientTick();
            ControlPanelKey.onClientTick();
            SurvivalReporter.onClientTick();
            FlightPublisher.publish();
            HeatAlarm.onClientTick();
            VoiceCallout.onClientTick();
            SpeedLock.onClientTick();
            FlightPublisher.publish();
            FlightLimbAnim.onClientTick();
            HoverPose.onClientTick();
            WornPack.onClientTick();
            HudPresence.onClientTick();
            BorderDash.onClientTick();
            FlightPublisher.publish();
            Milestones.onClientTick();
        });

        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null) {
                return;
            }
            Camera camera = mc.gameRenderer.mainCamera();
            CameraRenderState camState = context.levelState().cameraRenderState;
            DeltaTracker tracker = mc.getDeltaTracker();
            Matrix4f proj = new Matrix4f(camState.projectionMatrix);
            Matrix4f viewRot = new Matrix4f(camState.viewRotationMatrix);
            lastFrame = new FrameContext(context.levelRenderer(), proj, viewRot, camera, camState, tracker, level);

            LevelRenderFrame frame = new LevelRenderFrame(
                    context.levelRenderer(),
                    context.poseStack(),
                    proj,
                    viewRot,
                    camera,
                    camState,
                    context.submitNodeCollector(),
                    tracker,
                    level,
                    false);
            ContrailRenderer.onRenderAfterEntities(frame);
            SelfModelFallback.onRenderAfterEntities(frame);
            AimReticle.onCaptureCrosshairMatrices(frame);
            AfterburnerPass.onRenderAfterEntities(frame);
            EffectEditMode.onRenderAfterEntities(frame);
            SceneDepth.onCaptureEffectDepth(frame);
            WornPackGlow.drawOnly(context.submitNodeCollector());
        });

        ScreenEvents.AFTER_INIT.register(
                (client, screen, scaledWidth, scaledHeight) -> OnboardingHandler.onScreenInit(screen));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            lastFrame = null;
            RadarTracker.reset();
            HoverPose.clear();
            WornPack.clear();
            if (client.level != null) {
                ContrailRenderer.onLevelUnload(client.level);
                ChunkSkip.onLevelUnload(client.level);
            }
            ChunkSkip.onLoggingOut();
            FlightResume.onLoggingOut();
        });
    }

    /** Client ticks keep firing while the game is paused, so flight timers and sound cues must not run from here. */
    private static void onPausedTick() {
        // Feeds the hang watchdog, which reports a freeze when client ticks stop arriving.
        ContrailRenderer.onClientTick();
        // Records when the pause began and ended.
        ChunkSkip.onClientTick();
        SoundPreviews.onClientTick();
    }

    private static void fireShaderHooksOnce(Minecraft client) {
        if (!shaderHooksFired && client.getResourceManager() != null) {
            shaderHooksFired = true;
            ResourceProvider resources = client.getResourceManager();
            MsdfFont.onRegisterShaders(resources);
            HudRing.onRegisterShaders(resources);
            HudShape.onRegisterShaders(resources);
            HudStick.onRegisterShaders(resources);
            HudOd.onRegisterShaders(resources);
            HudStageFx.onRegisterShaders(resources);
            HudAttitude.onRegisterShaders(resources);
            HudFuel.onRegisterShaders(resources);
            HudFpm.onRegisterShaders(resources);
            RadarHudRenderer.onRegisterShaders(resources);
            PanelRing.onRegisterShaders(resources);
        }
    }

    public static Matrix4f lastProjectionMatrix() {
        FrameContext frame = lastFrame;
        return frame != null ? new Matrix4f(frame.projection()) : new Matrix4f();
    }

    public static Matrix4f lastViewRotationMatrix() {
        FrameContext frame = lastFrame;
        return frame != null ? new Matrix4f(frame.viewRotation()) : new Matrix4f();
    }

    public static void flushDeferredAfterLevel() {
        FrameContext frame = lastFrame;
        if (frame == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            lastFrame = null;
            return;
        }
        EffectClock.advance();
        LevelRenderFrame renderFrame = new LevelRenderFrame(
                frame.levelRenderer(),
                new PoseStack(),
                new Matrix4f(frame.projection()),
                new Matrix4f(frame.viewRotation()),
                frame.camera(),
                frame.cameraRenderState(),
                null,
                frame.tickCounter(),
                frame.world(),
                false);
        PreloadMarkerRenderer.onRenderAfterLevel(renderFrame);
        ContrailRenderer.onRenderAfterLevel(renderFrame);
        SelfModelFallback.onRenderAfterLevel(renderFrame);
        RawMeteorRenderer.onRenderAfterLevel(renderFrame);
        CountdownOverlay.onRenderAfterLevel(renderFrame);
        RawShockwaveRenderer.onRenderAfterLevel(renderFrame);
        RemoteFxRenderer.onRenderAfterLevel(renderFrame);
        ChargeOrbRenderer.onRenderAfterLevel(renderFrame);
        WornPackGlow.onRenderAfterLevel(renderFrame);
        AfterburnerPass.onRenderAfterLevel(renderFrame);
        // Shifts the finished image, so anything drawn after it would stay still while the scene shakes.
        PostFxHandler.onRenderAfterLevel(renderFrame);
    }

    private record FrameContext(
            LevelRenderer levelRenderer,
            Matrix4f projection,
            Matrix4f viewRotation,
            Camera camera,
            CameraRenderState cameraRenderState,
            DeltaTracker tickCounter,
            ClientLevel world) {}
}
