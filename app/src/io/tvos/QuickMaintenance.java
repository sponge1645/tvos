package io.tvos;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class QuickMaintenance {
    private QuickMaintenance() {}
    interface Shell { String run(String command) throws IOException; }
    static final int CACHE = 1, PROCESSES = 2;

    static int run(Shell shell, long total) {
        int result = 0;
        if (total > 0 && accepted(shell, "pm trim-caches " + total)) result |= CACHE;
        if (accepted(shell, "am kill-all")) result |= PROCESSES;
        return result;
    }

    private static boolean accepted(Shell shell, String command) {
        try {
            return "TVOS_OK".equals(shell.run(command + " && echo TVOS_OK").trim());
        } catch (IOException | RuntimeException rejected) { return false; }
    }

    // Android meminfo reports physical usage in KiB, separately from logical swap.
    private static final Pattern PHYSICAL = Pattern.compile(
            "(?m)^\\s*ZRAM:\\s*([0-9]+(?:,[0-9]{3})*)K\\s+physical used\\b");
    static long physical(String report) {
        Matcher match = PHYSICAL.matcher(report);
        if (!match.find()) return -1;
        try { return Math.multiplyExact(Long.parseLong(match.group(1).replace(",", "")), 1024L); }
        catch (ArithmeticException | NumberFormatException invalid) { return -1; }
    }
}
