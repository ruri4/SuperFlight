package one.ruri.superflight.fabric;

import net.fabricmc.api.ModInitializer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.config.ConfigStore;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.config.client.ClientConfig;
import one.ruri.superflight.config.client.ConfigMigrations;
import one.ruri.superflight.item.ModItems;
import one.ruri.superflight.network.ContrailNetwork;
import one.ruri.superflight.server.world.skip.PilotChunkRadius;
import one.ruri.superflight.survival.network.SurvivalNetwork;
import org.slf4j.Logger;

public final class SuperflightFabric implements ModInitializer {
    public static final String MOD_ID = "superflight";
    public static final Logger LOG = ModLog.forClass(SuperflightFabric.class);

    @Override
    public void onInitialize() {
        LOG.info("Initializing Superflight common entrypoint");
        PilotChunkRadius.registerTickets();
        ConfigStore.register("client", ClientConfig.SPEC);
        ConfigStore.register("server", SurvivalConfig.SPEC);
        ConfigStore.loadAll();
        ConfigMigrations.migrateDefaults();
        ModSounds.init();
        ModItems.init();
        SurvivalNetwork.registerCommon();
        ContrailNetwork.registerCommon();
        FabricServerBridge.initCommon();
    }
}
