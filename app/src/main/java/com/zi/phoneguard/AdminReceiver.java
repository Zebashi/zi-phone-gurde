package com.zi.phoneguard;
import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
public class AdminReceiver extends DeviceAdminReceiver {
    @Override public void onPasswordFailed(Context context, Intent intent) {
        DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
        int attempts = dpm != null ? dpm.getCurrentFailedPasswordAttempts() : 0;
        if (attempts >= 2) {
            Intent svc = new Intent(context, CaptureService.class);
            svc.putExtra("attempts", attempts);
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
            else context.startService(svc);
        }
    }
}
