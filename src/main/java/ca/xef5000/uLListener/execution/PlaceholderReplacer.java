package ca.xef5000.uLListener.execution;

import ca.xef5000.ultimateLogger.api.LogData;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces {@code {field}} tokens in a command template with values from a {@link LogData} payload.
 * <p>
 * UltimateLogger itself has no placeholder system, so this defines one: any {@code {key}} resolves
 * to the matching UltimateLogger data field via {@link LogData#getString(String)}, with the built-ins
 * {@code {log_type}} and {@code {log_id}}. Missing values resolve to an empty string. Replacement
 * values are passed through {@link Matcher#quoteReplacement(String)} so values containing {@code $}
 * or {@code \} cannot corrupt the result.
 */
public final class PlaceholderReplacer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z0-9_]+)}");

    private PlaceholderReplacer() {
    }

    /**
     * @return the template with all {@code {field}} tokens resolved; never {@code null}.
     */
    public static String replace(String template, String logType, LogData data) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value;
            if ("log_type".equals(key)) {
                value = logType == null ? "" : logType;
            } else if ("log_id".equals(key)) {
                value = Long.toString(data.getId());
            } else {
                String resolved = data.getString(key);
                value = resolved == null ? "" : resolved;
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
