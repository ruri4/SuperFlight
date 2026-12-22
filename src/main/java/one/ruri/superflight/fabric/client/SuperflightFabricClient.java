package one.ruri.superflight.fabric.client;

import one.ruri.superflight.ModLog;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;

public final class SuperflightFabricClient implements ClientModInitializer {
    private static final Logger LOG = ModLog.forClass(SuperflightFabricClient.class);

    @Override
    public void onInitializeClient() {
        LOG.info("Initializing Superflight client entrypoint");
        FabricClientBridge.initClient();
    }
}
