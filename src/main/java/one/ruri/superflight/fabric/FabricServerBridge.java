package one.ruri.superflight.fabric;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import one.ruri.superflight.item.MachDriveItem;
import one.ruri.superflight.server.world.skip.PeerBridgeServer;
import one.ruri.superflight.server.world.skip.SurfaceRescue;
import one.ruri.superflight.survival.BodyGuard;
import one.ruri.superflight.survival.ServerAbilitiesGuard;
import one.ruri.superflight.survival.SurvivalCommand;
import one.ruri.superflight.survival.SurvivalEvents;

public final class FabricServerBridge {
    private FabricServerBridge() {}

    public static void initCommon() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            BodyGuard.onServerTick(server);
            ServerAbilitiesGuard.onServerTick(server);
            PeerBridgeServer.onServerTick(server);
            SurfaceRescue.onServerTick(server);
            SurvivalEvents.onServerTick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(SurfaceRescue::onServerStopped);
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> SurvivalCommand.register(dispatcher));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            BodyGuard.onLogin(handler.player);
            PeerBridgeServer.onLogin(handler.player);
            SurvivalEvents.onLogin(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            BodyGuard.onLogout(handler.player);
            PeerBridgeServer.onLogout(handler.player);
            SurfaceRescue.onLoggedOut(handler.player);
            SurvivalEvents.onLogout(handler.player);
        });
        ServerPlayerEvents.COPY_FROM.register(
                (oldPlayer, newPlayer, alive) -> SurvivalEvents.onClone(oldPlayer, newPlayer, !alive));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> BodyGuard.onRespawn(newPlayer));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (BodyGuard.shouldCancelDamage(entity, source, amount)) {
                return false;
            }
            return !SurvivalEvents.shouldCancelDamage(entity, source, amount);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register(SurvivalEvents::onLivingDeath);
        EntityElytraEvents.ALLOW.register(entity -> {
            ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
            if (chest.getItem() instanceof MachDriveItem) {
                return !MachDriveItem.dead(chest, entity);
            }
            return true;
        });
    }
}
