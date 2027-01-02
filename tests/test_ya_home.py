from pathlib import Path
import subprocess, tempfile

with tempfile.TemporaryDirectory() as d:
    test = Path(d)/'YaTest.java'
    test.write_text("""package io.tvos;
class YaTest implements YaHome.Shell {
    String home = "io.tvos/.HomeActivity";
    boolean disabled, lose;
    public String run(String cmd) {
        if(cmd.contains("query-activities")) return YaHome.STOCK+"/.NewHome";
        if(cmd.contains("resolve-activity")) return home;
        if(cmd.startsWith("pm enable")) disabled=false;
        if(cmd.startsWith("pm disable-user")) {
            disabled=true;
            if(lose)home="android/.ResolverActivity";
            return "new state: disabled-user";
        }
        if(cmd.contains("set-home-activity")&&cmd.contains(".NewHome")) home=YaHome.STOCK+"/.NewHome";
        return "Success";
    }
    public static void main(String[] args)throws Exception {
        YaTest tv=new YaTest();
        assert YaHome.discover(tv,"io.tvos").equals(YaHome.STOCK+"/.NewHome");
        assert YaHome.disable(tv,"io.tvos","disable-user")&&tv.disabled;
        assert YaHome.restore(tv,YaHome.STOCK+"/.OldHome")&&!tv.disabled;
        assert !YaHome.disable(tv,"io.tvos","disable-user")&&!tv.disabled;
        tv.home="io.tvos/.HomeActivity";tv.lose=true;
        assert !YaHome.disable(tv,"io.tvos","disable-user")&&!tv.disabled;
        assert YaHome.component("com.yandex.tv.home.fake/.Home", YaHome.STOCK).isEmpty();
    }
}
""")
    subprocess.run(['java','com.sun.tools.javac.Main','-d',d,'app/src/io/tvos/YaHome.java',str(test)], check=True)
    subprocess.run(['java','-ea','-cp',d,'io.tvos.YaTest'],check=True)
print('PASS: YaOS verified HOME handoff, rollback and renamed factory activity')
