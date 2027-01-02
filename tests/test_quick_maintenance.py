from pathlib import Path
import tempfile, subprocess

with tempfile.TemporaryDirectory() as d:
    test = Path(d)/'QuickTest.java'
    test.write_text(r'''package io.tvos;
class QuickTest {
    public static void main(String[] args) {
        assert QuickMaintenance.physical("  ZRAM:  5,864K physical used for 34,048K in swap (511,996K total swap)") == 5864L*1024;
        assert QuickMaintenance.physical("ZRAM: 0K physical used") == 0;
        assert QuickMaintenance.physical("Permission denied") == -1;
        assert QuickMaintenance.physical("ZRAM: 9K in swap") == -1;
        for (int mask=0;mask<4;mask++) {
            final int success=mask;
            java.util.List<String> calls=new java.util.ArrayList<>();
            int result=QuickMaintenance.run(cmd->{
                calls.add(cmd);
                if ((success & calls.size())!=0) return "TVOS_OK\r\n";
                if (calls.size()==1) throw new java.io.IOException();
                return "Permission denied";
            },98765L);
            assert result==mask;
            assert calls.equals(java.util.Arrays.asList("pm trim-caches 98765 && echo TVOS_OK","am kill-all && echo TVOS_OK"));
        }
    }
}''')
    subprocess.run(['java','com.sun.tools.javac.Main','-d',d,'app/src/io/tvos/QuickMaintenance.java',str(test)],check=True)
    subprocess.run(['java','-ea','-cp',d,'io.tvos.QuickTest'],check=True)
print('PASS: ZRAM physical memory, missing data and all quick maintenance outcomes')
