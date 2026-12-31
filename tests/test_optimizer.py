"""Exercise the real shell argument and AppOps parser without Android or a TV."""
from pathlib import Path
import subprocess
import tempfile

source = Path("app/src/io/tvos/OptimizerPolicy.java")
with tempfile.TemporaryDirectory() as temp:
    test = Path(temp) / "OptimizerTest.java"
    test.write_text(r'''package io.tvos;
public class OptimizerTest {
    public static void main(String[] args) {
        assert OptimizerPolicy.mode("No operations.\r\nDefault mode: allow").equals("allow");
        assert OptimizerPolicy.mode("No operations.\nDefault mode: ignore").isEmpty();
        assert OptimizerPolicy.mode("No operations.\r\n").equals("allow");
        assert OptimizerPolicy.mode("RUN_ANY_IN_BACKGROUND: ignore; time=+5s").equals("ignore");
        assert OptimizerPolicy.mode("RUN_ANY_IN_BACKGROUND: allow").equals("allow");
        for (String s : new String[]{"", "Permission denied", "RUN_ANY_IN_BACKGROUND: deny",
                "Uid mode: RUN_ANY_IN_BACKGROUND: ignore\nRUN_ANY_IN_BACKGROUND: allow",
                "RUN_ANY_IN_BACKGROUND: ignore\nRUN_ANY_IN_BACKGROUND: allow"})
            assert OptimizerPolicy.mode(s).isEmpty() : s;
        assert OptimizerPolicy.target(10, "tv.test_app").equals(" --user 10 tv.test_app RUN_ANY_IN_BACKGROUND");
        for (String pkg : new String[]{"io.tvos", "android", "a.b;id", "a.b\n", "a.b c", null}) {
            try { OptimizerPolicy.target(0, pkg); throw new AssertionError(pkg); }
            catch (IllegalArgumentException expected) { }
        }
    }
}''')
    subprocess.run(["javac", "-d", temp, str(source), str(test)], check=True)
    subprocess.run(["java", "-ea", "-cp", temp, "io.tvos.OptimizerTest"], check=True)
print("PASS: optimizer app-op modes and shell targets")
