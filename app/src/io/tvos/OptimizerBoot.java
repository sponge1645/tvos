package io.tvos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class OptimizerBoot extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        DeviceTuning tuning = new DeviceTuning(context);
        if (!tuning.configured()) return;
        PendingResult pending = goAsync();
        OsOptimizer.WORK.execute(() -> {
            try { tuning.reapply(); }
            finally { pending.finish(); }
        });
    }
}
