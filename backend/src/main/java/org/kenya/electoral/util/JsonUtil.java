package org.kenya.electoral.util;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight, zero-dependency JSON serializer and parser for Java 21.
 * Ensures the platform compiles and executes immediately without external jar dependencies.
 */
public class JsonUtil {

    /**
     * Escapes special characters for JSON string output.
     */
    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (ch < ' ') {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }

    /**
     * Serializes a Map<String, Object> to a JSON string.
     */
    public static String toJson(Map<String, Object> map) {
        if (map == null) return "null";
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(entry.getKey())).append("\":");
            sb.append(valueToJson(entry.getValue()));
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * Serializes a List of items to a JSON array string.
     */
    public static String toJson(List<?> list) {
        if (list == null) return "null";
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Object item : list) {
            if (!first) sb.append(",");
            first = false;
            sb.append(valueToJson(item));
        }
        sb.append("]");
        return sb.toString();
    }

    private static String valueToJson(Object val) {
        if (val == null) return "null";
        if (val instanceof String) {
            return "\"" + escape((String) val) + "\"";
        } else if (val instanceof Number || val instanceof Boolean) {
            return String.valueOf(val);
        } else if (val instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) val;
            return toJson(m);
        } else if (val instanceof List) {
            return toJson((List<?>) val);
        } else if (val instanceof Enum) {
            return "\"" + escape(((Enum<?>) val).name()) + "\"";
        } else {
            return "\"" + escape(val.toString()) + "\"";
        }
    }

    /**
     * Parses a simple flat JSON object into a Map of String key-value pairs.
     */
    public static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null || json.trim().isEmpty()) return result;
        String trimmed = json.trim();
        if (trimmed.startsWith("{")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}")) trimmed = trimmed.substring(0, trimmed.length() - 1);

        Pattern pattern = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(\"[^\"]*\"|true|false|null|-?\\d+(?:\\.\\d+)?|\\[[^\\]]*\\]|\\{[^\\}]*\\})");
        Matcher matcher = pattern.matcher(trimmed);
        while (matcher.find()) {
            String key = matcher.group(1);
            String rawVal = matcher.group(2).trim();
            if (rawVal.startsWith("\"") && rawVal.endsWith("\"")) {
                rawVal = unescape(rawVal.substring(1, rawVal.length() - 1));
            }
            result.put(key, rawVal);
        }
        return result;
    }

    private static String unescape(String s) {
        if (s == null) return "";
        return s.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }
}
