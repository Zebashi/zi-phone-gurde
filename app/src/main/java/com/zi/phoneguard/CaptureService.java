package com.zi.phoneguard;
import android.app.*;
import android.content.Intent;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.util.concurrent.*;
@SuppressWarnings("deprecation")
public class CaptureService extends Service {
    private static final String TAG = "ZiPhoneGuard";
    public IBinder onBind(Intent i){ return null; }
    public int onStartCommand(Intent intent, int flags, int startId){
        int attempts = intent != null ? intent.getIntExtra("attempts", 0) : 0;
        startForeground(1, notification());
        new Thread(() -> {
            File front = capture(Camera.CameraInfo.CAMERA_FACING_FRONT, "front");
            File back = capture(Camera.CameraInfo.CAMERA_FACING_BACK, "back");
            Prefs prefs = new Prefs(this);
            String result = "Photos: front " + (front != null ? "YES" : "NO")
                    + ", back " + (back != null ? "YES" : "NO") + ". ";
            if (prefs.ready()) {
                try {
                    MailSender.send(prefs.email(), prefs.pw(), attempts, front, back);
                    result += "Email: SENT to " + prefs.email();
                } catch (Exception e){
                    Log.e(TAG, "mail failed", e);
                    result += "Email ERROR: " + e.getMessage();
                }
            } else {
                result += "Email not saved.";
            }
            prefs.setLast(result + "\n" + new java.util.Date());
            final String toast = result;
            new Handler(Looper.getMainLooper()).post(() ->
                    android.widget.Toast.makeText(this, toast, android.widget.Toast.LENGTH_LONG).show());
            stopForeground(true); stopSelf();
        }).start();
        return START_NOT_STICKY;
    }
    private Notification notification(){
        String ch = "guard";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(ch, "Phone Guard", NotificationManager.IMPORTANCE_LOW));
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
        return b.setContentTitle("Zi Phone Guard").setContentText("Checking phone security...")
                .setSmallIcon(android.R.drawable.ic_lock_lock).build();
    }
    private File capture(int facing, String name){
        int camId = -1;
        for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
            Camera.CameraInfo info = new Camera.CameraInfo();
            Camera.getCameraInfo(i, info);
            if (info.facing == facing) { camId = i; break; }
        }
        if (camId < 0) return null;
        Camera cam = null;
        try {
            cam = Camera.open(camId);
            cam.setPreviewTexture(new SurfaceTexture(10));
            Camera.Parameters params = cam.getParameters();
            params.setJpegQuality(80);
            cam.setParameters(params);
            cam.startPreview();
            Thread.sleep(600);
            CountDownLatch latch = new CountDownLatch(1);
            final File[] out = new File[1];
            cam.takePicture(null, null, (data, camera) -> {
                try {
                    File dir = new File(getFilesDir(), "photos"); dir.mkdirs();
                    File f = new File(dir, name + "-" + System.currentTimeMillis() + ".jpg");
                    try (FileOutputStream fos = new FileOutputStream(f)) { fos.write(data); }
                    out[0] = f;
                } catch (Exception e){ Log.e(TAG, "save failed", e); }
                latch.countDown();
            });
            latch.await(8, TimeUnit.SECONDS);
            return out[0];
        } catch (Exception e){
            Log.e(TAG, "capture failed " + name, e); return null;
        } finally {
            if (cam != null) { try { cam.stopPreview(); } catch (Exception ignored){} cam.release(); }
        }
    }
}
