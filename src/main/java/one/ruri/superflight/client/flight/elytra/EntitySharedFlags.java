package one.ruri.superflight.client.flight.elytra;

import net.minecraft.world.entity.Entity;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.mixin.EntitySharedFlagInvoker;
import org.slf4j.Logger;

public final class EntitySharedFlags {
    private static final Logger LOG = ModLog.forClass(EntitySharedFlags.class);

    public static void setFallFlying(Entity entity, boolean flying) {
        try {
            EntitySharedFlagInvoker invoker = (EntitySharedFlagInvoker) entity;
            invoker.superflight$setSharedFlag(7, flying);
        } catch (RuntimeException error) {
            LOG.debug("could not set the fall-flying shared flag: {}", error.toString());
        }
    }

    private EntitySharedFlags() {}
}
