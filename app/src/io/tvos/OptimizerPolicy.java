package io.tvos;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fail closed on unknown vendor output and never reset unrelated app ops. */
final class OptimizerPolicy {
    private OptimizerPolicy() {}
    private static final Pattern MODE = Pattern.compile(
            "(?m)^\\s*RUN_ANY_IN_BACKGROUND:\\s*(allow|ignore)(?:;[^\\r\\n]*)?\\s*$");

    static String mode(String output) {
        if (output.contains("Uid mode") || output.contains("Exception")) return "";
        Matcher match = MODE.matcher(output);
        if (match.find()) {
            String value = match.group(1);
            return match.find() ? "" : value;
        }
        // RUN_ANY_IN_BACKGROUND defaults to allow on Android 9+.
        String reply = output.replace("\r", "").trim();
        return reply.equals("No operations.") || reply.equals("No operations.\nDefault mode: allow")
                ? "allow" : "";
    }

    static String target(int user, String pkg) {
        if (user < 0 || pkg == null || pkg.equals("io.tvos")
                || !pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(?:\\.[a-zA-Z][a-zA-Z0-9_]*)+"))
            throw new IllegalArgumentException();
        return " --user " + user + " " + pkg + " RUN_ANY_IN_BACKGROUND";
    }
}
