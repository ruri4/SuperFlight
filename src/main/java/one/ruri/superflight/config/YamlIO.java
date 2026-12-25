package one.ruri.superflight.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

final class YamlIO {
    private static final String INDENT = "  ";

    private YamlIO() {}

    static Map<String, Object> read(Path file) throws IOException {
        Map<String, Object> flat = new LinkedHashMap<>();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        Deque<Frame> stack = new ArrayDeque<>();

        for (String rawLine : lines) {
            String stripped = stripBom(rawLine);
            int indent = countLeadingSpaces(stripped);
            String trimmed = stripped.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.equals("---") || trimmed.equals("...")) {
                continue;
            }

            int colon = findKeySeparator(trimmed);
            if (colon <= 0) {
                continue;
            }

            String key = unquoteKey(trimmed.substring(0, colon).trim());
            if (key.isEmpty()) {
                continue;
            }

            while (!stack.isEmpty() && stack.peek().indent >= indent) {
                stack.pop();
            }

            String valuePart = stripInlineComment(trimmed.substring(colon + 1)).trim();
            if (valuePart.isEmpty()) {
                stack.push(new Frame(indent, key));
                continue;
            }

            String fullPath = composePath(stack, key);
            flat.put(fullPath, YamlScalars.parseScalar(valuePart));
        }
        return flat;
    }

    static String write(Map<String, ConfigSpec> sections) {
        StringBuilder out = new StringBuilder(8192);
        out.append("# Superflight configuration\n");
        boolean firstRoot = true;
        for (Map.Entry<String, ConfigSpec> entry : sections.entrySet()) {
            if (!firstRoot) {
                out.append('\n');
            }
            firstRoot = false;
            out.append(entry.getKey()).append(":\n");
            writeNodes(out, entry.getValue().roots(), 1);
        }
        return out.toString();
    }

    private static void writeNodes(StringBuilder out, List<ConfigSpec.Node> nodes, int depth) {
        String prefix = INDENT.repeat(depth);
        for (int i = 0; i < nodes.size(); i++) {
            ConfigSpec.Node node = nodes.get(i);
            if (node instanceof ConfigSpec.Section section) {
                if (i > 0) {
                    out.append('\n');
                }
                writeComments(out, section.comments, prefix);
                out.append(prefix).append(section.name).append(":\n");
                writeNodes(out, section.children, depth + 1);
            } else if (node instanceof ConfigValue<?> value) {
                writeComments(out, value.comments, prefix);
                if (value instanceof IntValue iv) {
                    out.append(prefix)
                            .append("# Range: ")
                            .append(iv.min())
                            .append(" .. ")
                            .append(iv.max())
                            .append('\n');
                } else if (value instanceof DoubleValue dv) {
                    out.append(prefix)
                            .append("# Range: ")
                            .append(dv.min())
                            .append(" .. ")
                            .append(dv.max())
                            .append('\n');
                } else if (value instanceof EnumValue<?> ev) {
                    out.append(prefix)
                            .append("# Allowed: ")
                            .append(ev.allowedValuesText())
                            .append('\n');
                }
                out.append(prefix)
                        .append(value.name)
                        .append(": ")
                        .append(YamlScalars.formatScalar(value.stored()))
                        .append('\n');
            }
        }
    }

    private static void writeComments(StringBuilder out, List<String> comments, String prefix) {
        for (String comment : comments) {
            for (String line : comment.split("\\R", -1)) {
                out.append(prefix).append("# ");
                out.append(line);
                out.append('\n');
            }
        }
    }

    private static String stripInlineComment(String text) {
        boolean inSingle = false;
        boolean inDouble = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && inDouble) {
                i++;
                continue;
            }
            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
            } else if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
            } else if (c == '#' && !inSingle && !inDouble && (i == 0 || Character.isWhitespace(text.charAt(i - 1)))) {
                return text.substring(0, i);
            }
        }
        return text;
    }

    private static int findKeySeparator(String line) {
        boolean inSingle = false;
        boolean inDouble = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\\' && inDouble) {
                i++;
                continue;
            }
            if (c == '"' && !inSingle) {
                inDouble = !inDouble;
            } else if (c == '\'' && !inDouble) {
                inSingle = !inSingle;
            } else if (c == ':' && !inSingle && !inDouble) {
                if (i + 1 == line.length() || Character.isWhitespace(line.charAt(i + 1))) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static String unquoteKey(String key) {
        if (key.length() >= 2 && key.startsWith("\"") && key.endsWith("\"")) {
            return YamlScalars.unescapeDoubleQuoted(key.substring(1, key.length() - 1));
        }
        if (key.length() >= 2 && key.startsWith("'") && key.endsWith("'")) {
            return key.substring(1, key.length() - 1).replace("''", "'");
        }
        return key;
    }

    private static int countLeadingSpaces(String line) {
        int count = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == ' ') {
                count++;
            } else if (c == '\t') {
                count += 2;
            } else {
                break;
            }
        }
        return count;
    }

    private static String stripBom(String line) {
        return !line.isEmpty() && line.charAt(0) == '\uFEFF' ? line.substring(1) : line;
    }

    private static String composePath(Deque<Frame> stack, String key) {
        if (stack.isEmpty()) {
            return key;
        }
        StringBuilder sb = new StringBuilder();
        var it = stack.descendingIterator();
        while (it.hasNext()) {
            if (!sb.isEmpty()) {
                sb.append('.');
            }
            sb.append(it.next().key);
        }
        sb.append('.').append(key);
        return sb.toString();
    }

    private record Frame(int indent, String key) {}
}
