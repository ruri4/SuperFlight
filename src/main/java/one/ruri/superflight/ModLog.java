package one.ruri.superflight;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ModLog {
    private static final String ROOT = "Superflight";
    private static final Logger ROOT_LOG = LoggerFactory.getLogger(ROOT);

    private ModLog() {}

    public static Logger root() {
        return ROOT_LOG;
    }

    public static Logger forScope(String scope) {
        if (scope == null || scope.isBlank()) {
            return ROOT_LOG;
        }
        return LoggerFactory.getLogger(ROOT + "/" + scope);
    }

    public static Logger forClass(Class<?> type) {
        return forScope(type == null ? "" : type.getSimpleName());
    }
}
