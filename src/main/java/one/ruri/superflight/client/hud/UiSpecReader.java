package one.ruri.superflight.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses and validates HUD element definitions from UI spec JSON.
 */
final class UiSpecReader {
    private UiSpecReader() {}

    static List<UiSpec.Element> parseElements(String json) {
        JsonArray array = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("elements");
        List<UiSpec.Element> parsed = new ArrayList<>();

        for (int i = 0; i < array.size(); i++) {
            JsonObject o = array.get(i).getAsJsonObject();
            UiSpec.Element e = new UiSpec.Element();
            if (o.has("type")) {
                e.type = o.get("type").getAsString();
            }

            if (o.has("name")) {
                e.name = o.get("name").getAsString();
            }

            if (o.has("bind")) {
                e.bind = o.get("bind").getAsString();
            }

            if (o.has("text")) {
                e.text = o.get("text").getAsString();
            }

            if (o.has("font")) {
                e.font = o.get("font").getAsString();
            }

            if (o.has("size")) {
                e.size = o.get("size").getAsFloat();
            }

            if (o.has("anchor")) {
                e.anchor = o.get("anchor").getAsString();
            }

            if (o.has("marginX")) {
                e.marginX = o.get("marginX").getAsFloat();
            }

            if (o.has("marginY")) {
                e.marginY = o.get("marginY").getAsFloat();
            }

            if (o.has("align")) {
                e.align = o.get("align").getAsString();
            }

            if (o.has("color")) {
                e.color = o.get("color").getAsInt();
            }

            if (o.has("width")) {
                e.width = o.get("width").getAsFloat();
            }

            if (o.has("visible")) {
                e.visible = o.get("visible").getAsBoolean();
            }

            if (o.has("suffix")) {
                e.suffix = o.get("suffix").getAsString();
            }

            if (o.has("suffixSize")) {
                e.suffixSize = o.get("suffixSize").getAsFloat();
            }

            if (o.has("suffixColor")) {
                e.suffixColor = o.get("suffixColor").getAsInt();
            }

            if (o.has("suffixOffsetX")) {
                e.suffixOffsetX = o.get("suffixOffsetX").getAsFloat();
            }

            if (o.has("suffixOffsetY")) {
                e.suffixOffsetY = o.get("suffixOffsetY").getAsFloat();
            }

            if (o.has("gradientTop")) {
                e.gradientTop = o.get("gradientTop").getAsInt();
            }

            if (o.has("gradientBottom")) {
                e.gradientBottom = o.get("gradientBottom").getAsInt();
            }

            if (o.has("borderColor")) {
                e.borderColor = o.get("borderColor").getAsInt();
            }

            if (o.has("borderWidth")) {
                e.borderWidth = o.get("borderWidth").getAsFloat();
            }

            if (o.has("glowColor")) {
                e.glowColor = o.get("glowColor").getAsInt();
            }

            if (o.has("glowRadius")) {
                e.glowRadius = o.get("glowRadius").getAsFloat();
            }

            if (o.has("pulse")) {
                e.pulse = o.get("pulse").getAsBoolean();
            }

            if (o.has("pulseSpeed")) {
                e.pulseSpeed = o.get("pulseSpeed").getAsFloat();
            }

            if (o.has("gradientMid")) {
                e.gradientMid = o.get("gradientMid").getAsInt();
            }

            if (o.has("shimmer")) {
                e.shimmer = o.get("shimmer").getAsBoolean();
            }

            if (o.has("shimmerSpeed")) {
                e.shimmerSpeed = o.get("shimmerSpeed").getAsFloat();
            }

            if (o.has("effect")) {
                e.effect = o.get("effect").getAsString();
            }

            if (o.has("bakeTag")) {
                e.bakeTag = o.get("bakeTag").getAsString();
            }

            if (o.has("ringThickness")) {
                e.ringThickness = o.get("ringThickness").getAsFloat();
            }

            if (o.has("ringAlpha")) {
                e.ringAlpha = o.get("ringAlpha").getAsFloat();
            }

            if (o.has("ringRadius")) {
                e.ringRadius = o.get("ringRadius").getAsFloat();
            }

            if (o.has("ringSpeed")) {
                e.ringSpeed = o.get("ringSpeed").getAsFloat();
            }

            if (o.has("ringTail")) {
                e.ringTail = o.get("ringTail").getAsFloat();
            }

            if (o.has("ringColor")) {
                e.ringColor = o.get("ringColor").getAsInt();
            }

            if (o.has("dashCount")) {
                e.dashCount = o.get("dashCount").getAsFloat();
            }

            if (o.has("shape")) {
                e.shape = o.get("shape").getAsString();
            }

            if (o.has("ringDebug")) {
                e.ringDebug = o.get("ringDebug").getAsFloat();
            }

            if (o.has("fillColor")) {
                e.fillColor = o.get("fillColor").getAsInt();
            }

            if (o.has("strokeColor")) {
                e.strokeColor = o.get("strokeColor").getAsInt();
            }

            if (o.has("glowColor")) {
                e.glowColor = o.get("glowColor").getAsInt();
            }

            if (o.has("strokeThickness")) {
                e.strokeThickness = o.get("strokeThickness").getAsFloat();
            }

            if (o.has("glowWidth")) {
                e.glowWidth = o.get("glowWidth").getAsFloat();
            }

            if (o.has("progress")) {
                e.progress = o.get("progress").getAsFloat();
            }

            if (o.has("progressBind")) {
                e.progressBind = o.get("progressBind").getAsString();
            }

            if (o.has("progressMax")) {
                e.progressMax = o.get("progressMax").getAsFloat();
            }

            if (o.has("sweepAmount")) {
                e.sweepAmount = o.get("sweepAmount").getAsFloat();
            }

            if (o.has("effectThreshold")) {
                e.effectThreshold = o.get("effectThreshold").getAsFloat();
            }

            if (o.has("effectSpeedScale")) {
                e.effectSpeedScale = o.get("effectSpeedScale").getAsFloat();
            }

            parsed.add(e);
        }

        return parsed;
    }

    static boolean hasCurrentWidgets(List<UiSpec.Element> parsed) {
        boolean speed = false;
        boolean altitude = false;
        boolean stick = false;
        boolean fuel = false;
        boolean attitude = false;
        boolean odBar = false;

        for (UiSpec.Element e : parsed) {
            if ("speed.kmh".equals(e.bind)) {
                speed = true;
            } else if ("altitude.radar".equals(e.bind)) {
                altitude = true;
            } else if ("stick".equals(e.name)) {
                stick = true;
            } else if ("fuel".equals(e.name)) {
                fuel = true;
            } else if ("attitude".equals(e.name)) {
                attitude = true;
            } else if ("od_bar".equals(e.name) || "od".equals(e.type)) {
                odBar = true;
            }
        }

        return speed && altitude && stick && fuel && attitude && odBar;
    }
}
