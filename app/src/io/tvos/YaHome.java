package io.tvos;

import java.io.IOException;

/** YaOS can acknowledge set-home-activity yet keep resolving HOME to its own launcher. */
final class YaHome {
    static final String STOCK = "com.yandex.tv.home";
    private static final String HOME = " --brief --user 0 -a android.intent.action.MAIN -c android.intent.category.HOME";
    interface Shell { String run(String command) throws IOException; }
    private YaHome() {}

    static String component(String output, String pkg) {
        for (String line : output.split("\n")) {
            String value = line.trim();
            if (value.startsWith(pkg + "/") && value.matches("[a-zA-Z][\\w.]*/[\\w.$]+")) return value;
        }
        return "";
    }

    static boolean resolves(Shell shell, String pkg) throws IOException {
        return !component(shell.run("cmd package resolve-activity" + HOME), pkg).isEmpty();
    }

    static String discover(Shell shell, String launcher) throws IOException {
        String stock = component(shell.run("cmd package query-activities" + HOME), STOCK);
        if (!stock.isEmpty() && (resolves(shell, STOCK) || resolves(shell, launcher))) return stock;
        return "";
    }

    static boolean disable(Shell shell, String launcher, String operation) throws IOException {
        if (!"disable-user".equals(operation) && !"disable".equals(operation)) return false;
        if (!resolves(shell, launcher)) return false;
        boolean verified = false;
        try {
            String result = shell.run("pm " + operation + " --user 0 " + STOCK);
            verified = result.contains("disabled") && resolves(shell, launcher);
            return verified;
        } finally {
            if (!verified) shell.run("pm enable --user 0 " + STOCK);
        }
    }

    static boolean restore(Shell shell, String original) throws IOException {
        shell.run("pm enable --user 0 " + STOCK);
        String found = component(shell.run("cmd package query-activities" + HOME), STOCK);
        if (found.isEmpty()) return false;
        String target = component(original, STOCK);
        if (!target.isEmpty()) shell.run("cmd package set-home-activity '" + target + "'");
        if (!resolves(shell, STOCK) && !found.equals(target))
            shell.run("cmd package set-home-activity '" + found + "'");
        return resolves(shell, STOCK);
    }
}
