package com.molido.eamanager;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

/* loaded from: classes.dex */
public class AlertReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        final Context applicationContext = context.getApplicationContext();
        final BroadcastReceiver.PendingResult pendingResultGoAsync = goAsync();
        PowerManager powerManager = (PowerManager) applicationContext.getSystemService("power");
        final PowerManager.WakeLock wakeLockNewWakeLock = powerManager != null ? powerManager.newWakeLock(1, "eamanager:alert-check") : null;
        if (wakeLockNewWakeLock != null) {
            wakeLockNewWakeLock.acquire(60000L);
        }
        new Thread(new Runnable() { // from class: com.molido.eamanager.AlertReceiver$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                AlertReceiver.lambda$onReceive$0(applicationContext, wakeLockNewWakeLock, pendingResultGoAsync);
            }
        }).start();
    }

    static /* synthetic */ void lambda$onReceive$0(Context context, PowerManager.WakeLock wakeLock, BroadcastReceiver.PendingResult pendingResult) {
        try {
            AlertEngine.check(context);
        } finally {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
            pendingResult.finish();
        }
    }
}
