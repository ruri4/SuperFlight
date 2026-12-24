package one.ruri.superflight.client.render;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Monitors client tick stalls and writes thread dumps to disk. */
final class HangWatchdog {
    private static final Logger LOG = ModLog.forClass(HangWatchdog.class);
    static volatile long lastClientTickMs = System.currentTimeMillis();
    private static volatile long lastHangDumpMs;

    static {
        Thread watchdog = new Thread(
                () -> {
                    while (true) {
                        try {
                            Thread.sleep(2000L);
                        } catch (InterruptedException interrupted) {
                            return;
                        }

                        long now = System.currentTimeMillis();
                        if (now - lastClientTickMs >= 8000L && now - lastHangDumpMs >= 60000L) {
                            lastHangDumpMs = now;
                            writeHangDump(now - lastClientTickMs);
                        }
                    }
                },
                "superflight-hang-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private HangWatchdog() {}

    private static void writeHangDump(long stalledMs) {
        try {
            StringBuilder out = new StringBuilder(65536);
            out.append("=== superflight hang dump ")
                    .append(LocalDateTime.now())
                    .append(" stalled_ms=")
                    .append(stalledMs)
                    .append(" ===\n");
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                out.append("player=")
                        .append(mc.player.getX())
                        .append(',')
                        .append(mc.player.getY())
                        .append(',')
                        .append(mc.player.getZ())
                        .append(" level=")
                        .append(mc.level == null ? "null" : "ok")
                        .append(" screen=")
                        .append(
                                mc.gui.screen() == null
                                        ? "none"
                                        : mc.gui.screen().getClass().getName())
                        .append('\n');
            }

            for (Entry<Thread, StackTraceElement[]> entry :
                    Thread.getAllStackTraces().entrySet()) {
                Thread thread = entry.getKey();
                out.append('\n')
                        .append('"')
                        .append(thread.getName())
                        .append("\" id=")
                        .append(thread.getId())
                        .append(" state=")
                        .append(thread.getState())
                        .append('\n');

                for (StackTraceElement frame : entry.getValue()) {
                    out.append("    at ").append(frame).append('\n');
                }
            }

            Files.writeString(
                    Paths.get("logs", "superflight-hang.txt"),
                    out.toString(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException error) {
            LOG.debug("contrail hang dump write failed", error);
        }
    }
}
