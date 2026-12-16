package com.zi.phoneguard;
import android.Manifest;
import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.*;
public class MainActivity extends Activity {
    private EditText emailInput, pwInput;
    private TextView status;
    protected void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = 48; root.setPadding(pad, pad, pad, pad);
        TextView title = new TextView(this);
        title.setText("Zi Phone Guard\nስልክዎን ለመክፈት 2 ጊዜ የተሳሳተ ሙከራ ሲደረግ የፊትና የኋላ ካሜራ ፎቶ ወደ ኢሜይልዎ ይላካል።");
        title.setTextSize(18); root.addView(title);
        Prefs prefs = new Prefs(this);
        emailInput = new EditText(this); emailInput.setHint("Gmail address"); emailInput.setText(prefs.email());
        root.addView(emailInput);
        pwInput = new EditText(this); pwInput.setHint("Gmail App Password (16 letters)");
        pwInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pwInput.setText(prefs.pw()); root.addView(pwInput);
        Button save = new Button(this); save.setText("1. Save email");
        save.setOnClickListener(v -> { prefs.save(emailInput.getText().toString(), pwInput.getText().toString()); refresh(); });
        root.addView(save);
        Button perm = new Button(this); perm.setText("2. Allow camera");
        perm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33)
                requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.POST_NOTIFICATIONS}, 1);
            else requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
        });
        root.addView(perm);
        Button admin = new Button(this); admin.setText("3. Enable device admin");
        admin.setOnClickListener(v -> {
            Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, new ComponentName(this, AdminReceiver.class));
            i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Detect wrong unlock attempts and photograph the person.");
            startActivity(i);
        });
        root.addView(admin);
        Button test = new Button(this); test.setText("4. Test: take photos + send email");
        test.setOnClickListener(v -> {
            Intent svc = new Intent(this, CaptureService.class); svc.putExtra("attempts", 0);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
            Toast.makeText(this, "Test started. Check your email in 1 minute.", Toast.LENGTH_LONG).show();
        });
        root.addView(test);
        status = new TextView(this); root.addView(status);
        setContentView(root);
        refresh();
    }
    protected void onResume(){ super.onResume(); refresh(); }
    private void refresh(){
        if (status == null) return;
        Prefs prefs = new Prefs(this);
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        boolean admin = dpm != null && dpm.isAdminActive(new ComponentName(this, AdminReceiver.class));
        boolean cam = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        status.setText("\nEmail saved: " + (prefs.ready() ? "YES" : "NO") +
            "\nCamera allowed: " + (cam ? "YES" : "NO") +
            "\nDevice admin: " + (admin ? "YES" : "NO") +
            (prefs.last().isEmpty() ? "" : "\n\nLast test:\n" + prefs.last()));
    }
}
