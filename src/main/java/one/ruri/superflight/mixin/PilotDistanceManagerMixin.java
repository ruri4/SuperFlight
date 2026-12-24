package one.ruri.superflight.mixin;

import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;
import one.ruri.superflight.server.world.skip.PilotChunkRadius;
import one.ruri.superflight.server.world.skip.PilotTicketState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DistanceManager.class)
public abstract class PilotDistanceManagerMixin {
    @Shadow
    private int simulationDistance;

    @Shadow
    private TicketStorage ticketStorage;

    @Unique
    private final Map<ServerPlayer, PilotTicketState> superflight$pilotStates = new IdentityHashMap<>();

    @Inject(method = "addPlayer", at = @At("HEAD"), cancellable = true)
    private void superflight$addPilot(SectionPos section, ServerPlayer player, CallbackInfo ci) {
        if (PilotChunkRadius.active(player)) {
            this.superflight$installPilot(player, section);
            ci.cancel();
        }
    }

    @Inject(method = "removePlayer", at = @At("HEAD"), cancellable = true)
    private void superflight$removePilot(SectionPos section, ServerPlayer player, CallbackInfo ci) {
        if (this.superflight$pilotStates.containsKey(player)) {
            this.superflight$uninstallPilot(player);
            ci.cancel();
        }
    }

    @Inject(method = "updateSimulationDistance", at = @At("TAIL"))
    private void superflight$retuneTicking(int distance, CallbackInfo ci) {
        if (PilotChunkRadius.PILOT_SIM_TICKET == null) {
            return;
        }

        int newLevel = this.superflight$playerTicketLevel();

        for (PilotTicketState state : this.superflight$pilotStates.values()) {
            if (state.tickLevel != newLevel) {
                this.ticketStorage.removeTicket(
                        new Ticket(PilotChunkRadius.PILOT_SIM_TICKET, state.tickLevel), state.tickChunk);
                this.ticketStorage.addTicket(new Ticket(PilotChunkRadius.PILOT_SIM_TICKET, newLevel), state.tickChunk);
                state.tickLevel = newLevel;
            }
        }
    }

    @Unique
    private int superflight$playerTicketLevel() {
        return Math.max(0, ChunkLevel.byStatus(FullChunkStatus.ENTITY_TICKING) - this.simulationDistance);
    }

    @Unique
    private void superflight$installPilot(ServerPlayer player, SectionPos section) {
        if (PilotChunkRadius.PILOT_LOAD_TICKET == null || PilotChunkRadius.PILOT_SIM_TICKET == null) {
            return;
        }

        this.superflight$uninstallPilot(player);
        int radius = PilotChunkRadius.radius(player);
        if (radius >= 2) {
            ChunkPos base = section.chunk();
            Set<ChunkPos> chunks = new LinkedHashSet<>();
            int playerTicketLevel = ChunkLevel.byStatus(FullChunkStatus.ENTITY_TICKING);

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    ChunkPos chunk = new ChunkPos(base.x() + dx, base.z() + dz);
                    this.ticketStorage.addTicket(
                            new Ticket(PilotChunkRadius.PILOT_LOAD_TICKET, playerTicketLevel), chunk);
                    chunks.add(chunk);
                }
            }

            int tickLevel = this.superflight$playerTicketLevel();
            this.ticketStorage.addTicket(new Ticket(PilotChunkRadius.PILOT_SIM_TICKET, tickLevel), base);
            this.superflight$pilotStates.put(player, new PilotTicketState(chunks, base, tickLevel));
        }
    }

    @Unique
    private void superflight$uninstallPilot(ServerPlayer player) {
        if (PilotChunkRadius.PILOT_LOAD_TICKET == null || PilotChunkRadius.PILOT_SIM_TICKET == null) {
            return;
        }

        PilotTicketState state = this.superflight$pilotStates.remove(player);
        if (state != null) {
            int playerTicketLevel = ChunkLevel.byStatus(FullChunkStatus.ENTITY_TICKING);

            for (ChunkPos chunk : state.chunks) {
                this.ticketStorage.removeTicket(
                        new Ticket(PilotChunkRadius.PILOT_LOAD_TICKET, playerTicketLevel), chunk);
            }

            this.ticketStorage.removeTicket(
                    new Ticket(PilotChunkRadius.PILOT_SIM_TICKET, state.tickLevel), state.tickChunk);
        }
    }
}
