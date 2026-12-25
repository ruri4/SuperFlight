package one.ruri.superflight.config;

import java.util.Locale;

/** Formats and parses scalar YAML values. */
final class YamlScalars {
    private YamlScalars() {}

    static String formatScalar(Object value) {
        if (value == null) {
            return "\"\"";
        }
        if (value instanceof Boolean || value instanceof Integer || value instanceof Long) {
            return String.valueOf(value);
        }
        if (value instanceof Double d) {
            if (Double.isNaN(d) || Double.isInfinite(d)) {
                return "0.0";
            }
            return Double.toString(d);
        }
        if (value instanceof Enum<?> e) {
            return e.name();
        }
        return formatString(String.valueOf(value));
    }

    private static String formatString(String text) {
        if (needsQuoting(text)) {
            StringBuilder sb = new StringBuilder(text.length() + 4);
            sb.append('"');
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                switch (c) {
                    case '\\' -> sb.append("\\\\");
                    case '"' -> sb.append("\\\"");
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> sb.append(c);
                }
            }
            sb.append('"');
            return sb.toString();
        }
        return text;
    }

    private static boolean needsQuoting(String text) {
        if (text.isEmpty()) {
            return true;
        }
        if (Character.isWhitespace(text.charAt(0)) || Character.isWhitespace(text.charAt(text.length() - 1))) {
            return true;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.equals("true")
                || lower.equals("false")
                || lower.equals("null")
                || lower.equals("~")
                || lower.equals("yes")
                || lower.equals("no")
                || lower.equals("on")
                || lower.equals("off")) {
            return true;
        }
        char first = text.charAt(0);
        if (first == '-'
                || first == '?'
                || first == ':'
                || first == '['
                || first == ']'
                || first == '{'
                || first == '}'
                || first == '#'
                || first == '&'
                || first == '*'
                || first == '!'
                || first == '|'
                || first == '>'
                || first == '\''
                || first == '"'
                || first == '%'
                || first == '@'
                || first == '`') {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ':' || c == '#' || c == '\n' || c == '\r' || c == '\t' || c == '"' || c == '\\') {
                return true;
            }
        }
        return looksNumeric(text);
    }

    private static boolean looksNumeric(String text) {
        try {
            Double.parseDouble(text);
            return true;
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    static Object parseScalar(String text) {
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return unescapeDoubleQuoted(text.substring(1, text.length() - 1));
        }
        if (text.length() >= 2 && text.startsWith("'") && text.endsWith("'")) {
            return text.substring(1, text.length() - 1).replace("''", "'");
        }
        if ("true".equalsIgnoreCase(text)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(text)) {
            return Boolean.FALSE;
        }
        if ("null".equalsIgnoreCase(text) || "~".equals(text)) {
            return null;
        }
        try {
            if (!text.contains(".") && !text.contains("e") && !text.contains("E")) {
                return Integer.parseInt(text.replace("_", ""));
            }
        } catch (NumberFormatException ignored) {
            // Fall through to double/string parsing.
        }
        try {
            return Double.parseDouble(text.replace("_", ""));
        } catch (NumberFormatException ignored) {
            return text;
        }
    }

    static String unescapeDoubleQuoted(String inner) {
        StringBuilder sb = new StringBuilder(inner.length());
        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);
            if (c == '\\' && i + 1 < inner.length()) {
                char next = inner.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> sb.append(next);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
