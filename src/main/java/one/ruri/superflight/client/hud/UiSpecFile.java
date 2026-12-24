package one.ruri.superflight.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/**
 * File path resolution, saving, default extraction, and backup for the UI spec.
 */
public final class UiSpecFile {
    private static final Logger LOG = ModLog.forClass(UiSpecFile.class);
    private static Path path;

    private UiSpecFile() {}

    public static Path path() {
        if (path == null) {
            path = FabricLoader.getInstance().getConfigDir().resolve("superflight-ui.json");
        }

        return path;
    }

    public static void saveNow() {
        Path file = path();

        try {
            if (!Files.exists(file)) {
                save();
                return;
            }

            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            JsonArray array = root.getAsJsonArray("elements");
            if (array == null) {
                save();
                return;
            }

            int count = Math.min(array.size(), UiSpec.elements.size());

            for (int i = 0; i < count; i++) {
                JsonObject object = array.get(i).getAsJsonObject();
                UiSpec.Element element = UiSpec.elements.get(i);
                object.addProperty("marginX", element.marginX);
                object.addProperty("marginY", element.marginY);
                object.addProperty("size", element.size);
                object.addProperty("visible", element.visible);
            }

            Files.writeString(file, root.toString(), StandardCharsets.UTF_8);
            UiSpec.lastModified = Files.getLastModifiedTime(file).toMillis();
        } catch (IOException | RuntimeException error) {
            LOG.debug("could not update the ui spec, rewriting the whole file: {}", error.toString());
            save();
        }
    }

    static boolean writeBundledDefault() {
        try (InputStream in = UiSpec.class.getResourceAsStream("/superflight-ui-default.json")) {
            if (in == null) {
                return false;
            } else {
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                List<UiSpec.Element> parsed = UiSpecReader.parseElements(text);
                if (parsed != null && !parsed.isEmpty() && UiSpecReader.hasCurrentWidgets(parsed)) {
                    Files.writeString(path(), text, StandardCharsets.UTF_8);
                    UiSpec.lastModified = Files.getLastModifiedTime(path()).toMillis();
                    UiSpec.elements = parsed;
                    UiSpec.captureBase();
                    return true;
                } else {
                    return false;
                }
            }
        } catch (IOException | RuntimeException error) {
            LOG.debug("bundled ui spec write failed: {}", error.toString());
            return false;
        }
    }

    static void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("version", 2);
            JsonArray array = new JsonArray();

            for (UiSpec.Element e : UiSpec.elements) {
                JsonObject o = new JsonObject();
                o.addProperty("type", e.type);
                o.addProperty("bind", e.bind);
                o.addProperty("text", e.text);
                o.addProperty("font", e.font);
                o.addProperty("size", e.size);
                o.addProperty("anchor", e.anchor);
                o.addProperty("marginX", e.marginX);
                o.addProperty("marginY", e.marginY);
                o.addProperty("align", e.align);
                o.addProperty("color", e.color);
                o.addProperty("width", e.width);
                o.addProperty("visible", e.visible);
                o.addProperty("suffix", e.suffix);
                o.addProperty("suffixSize", e.suffixSize);
                o.addProperty("suffixColor", e.suffixColor);
                o.addProperty("effect", e.effect);
                o.addProperty("effectThreshold", e.effectThreshold);
                o.addProperty("effectSpeedScale", e.effectSpeedScale);
                o.addProperty("name", e.name);
                o.addProperty("ringThickness", e.ringThickness);
                o.addProperty("ringRadius", e.ringRadius);
                o.addProperty("ringSpeed", e.ringSpeed);
                o.addProperty("ringTail", e.ringTail);
                o.addProperty("ringColor", e.ringColor);
                o.addProperty("dashCount", e.dashCount);
                o.addProperty("shape", e.shape);
                array.add(o);
            }

            root.add("elements", array);
            Files.writeString(path(), root.toString(), StandardCharsets.UTF_8);
            UiSpec.lastModified = Files.getLastModifiedTime(path()).toMillis();
        } catch (IOException error) {
            LOG.debug("ui spec save failed: {}", error.toString());
        }
    }

    static void backupLegacySpec() {
        try {
            Path file = path();
            if (Files.exists(file)) {
                Files.copy(
                        file, file.resolveSibling("superflight-ui.legacy.json"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            LOG.debug("legacy ui spec backup failed: {}", error.toString());
        }
    }
}
