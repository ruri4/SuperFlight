package one.ruri.superflight.client.render;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Appends diagnostic lines for remote player synchronization. */
public final class RemoteSyncLog {
    private static final Logger LOG = ModLog.forClass(RemoteSyncLog.class);
    private static final long SYNC_PID = ProcessHandle.current().pid();

    private RemoteSyncLog() {}

    public static void syncLog(String message) {
        try {
            String side = Minecraft.getInstance().getSingleplayerServer() != null ? "HOST" : "GUEST";
            String line = "[" + System.currentTimeMillis() + "] pid=" + SYNC_PID + " " + side + " " + message
                    + System.lineSeparator();
            Files.writeString(
                    Paths.get("logs", "superflight-sync.log"),
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException error) {
            LOG.debug("contrail sync log append failed", error);
        }
    }
}
