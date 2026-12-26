package dev.phonebridge.legacy;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Context;
import android.content.pm.PackageManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.telephony.TelephonyManager;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private TextView output;
    private String report = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 18);
        TextView title = new TextView(this);
        title.setText("PhoneBridge Legacy — בדיקת תאימות");
        title.setTextSize(21);
        root.addView(title);
        Button scan = new Button(this);
        scan.setText("בדוק את המכשיר");
        root.addView(scan);
        Button save = new Button(this);
        save.setText("שמור דוח");
        root.addView(save);
        output = new TextView(this);
        output.setTextSize(14);
        output.setText("לחץ על בדיקת המכשיר כדי לאסוף נתוני תאימות.\n");
        ScrollView scroll = new ScrollView(this);
        scroll.addView(output);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        scan.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { runDiagnostics(); }});
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { saveReport(); }});
    }

    private void add(String key, Object value) { report += key + ": " + String.valueOf(value) + "\n"; }

    private void runDiagnostics() {
        report = "";
        add("App", "PhoneBridge Legacy 0.1.0");
        add("Timestamp", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date()));
        add("Manufacturer", Build.MANUFACTURER);
        add("Brand", Build.BRAND);
        add("Model", Build.MODEL);
        add("Device", Build.DEVICE);
        add("Product", Build.PRODUCT);
        add("Android release", Build.VERSION.RELEASE);
        add("SDK", Build.VERSION.SDK_INT);
        add("Build fingerprint", Build.FINGERPRINT);
        add("Permission RECORD_AUDIO", permission("android.permission.RECORD_AUDIO"));
        add("Permission READ_PHONE_STATE", permission("android.permission.READ_PHONE_STATE"));

        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        add("Bluetooth hardware", adapter != null);
        if (adapter != null) {
            add("Bluetooth enabled", adapter.isEnabled());
            add("Bluetooth address", safeAddress(adapter));
            Set<BluetoothDevice> paired = adapter.getBondedDevices();
            add("Paired device count", paired == null ? 0 : paired.size());
            if (paired != null) for (BluetoothDevice d : paired)
                add("Paired device", d.getName() + " [" + d.getAddress() + "] bond=" + d.getBondState());
        }

        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (audio != null) {
            add("Audio mode", audio.getMode());
            add("Speakerphone on", audio.isSpeakerphoneOn());
            add("Bluetooth SCO on", audio.isBluetoothScoOn());
            add("Bluetooth SCO available off-call", audio.isBluetoothScoAvailableOffCall());
            add("Microphone mute", audio.isMicrophoneMute());
            add("Music active", audio.isMusicActive());
        }
        TelephonyManager telephony = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (telephony != null) {
            try { add("Call state", telephony.getCallState()); }
            catch (SecurityException e) { add("Call state", "Permission denied"); }
        }
        testVoiceCallCapture();
        add("Bluetooth role note", "Public Android BluetoothHeadset APIs normally expose the phone as a headset client, not as an HFP Audio Gateway server for a Mac.");
        output.setText(report);
    }

    private String permission(String p) {
        return checkCallingOrSelfPermission(p) == PackageManager.PERMISSION_GRANTED ? "granted" : "denied";
    }
    private String safeAddress(BluetoothAdapter a) {
        try { return a.getAddress(); } catch (Exception e) { return "unavailable: " + e.getClass().getSimpleName(); }
    }
    private void testVoiceCallCapture() {
        int min = AudioRecord.getMinBufferSize(8000, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT);
        add("VOICE_CALL min buffer", min);
        if (min <= 0) { add("VOICE_CALL AudioRecord", "unsupported (min buffer error)"); return; }
        AudioRecord recorder = null;
        try {
            recorder = new AudioRecord(MediaRecorder.AudioSource.VOICE_CALL, 8000,
                android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 4096));
            add("VOICE_CALL recorder state", recorder.getState() == AudioRecord.STATE_INITIALIZED ? "INITIALIZED" : "NOT_INITIALIZED");
        } catch (Throwable t) {
            add("VOICE_CALL AudioRecord", "FAILED: " + t.getClass().getName() + ": " + t.getMessage());
        } finally { if (recorder != null) try { recorder.release(); } catch (Exception ignored) {} }
        add("Audio note", "Initialization alone does not prove call audio can be captured; no audio is recorded or transmitted.");
    }
    private void saveReport() {
        if (report.length() == 0) runDiagnostics();
        try {
            File file = new File(getExternalFilesDir(null), "phonebridge-legacy-diagnostic.txt");
            FileOutputStream out = new FileOutputStream(file);
            out.write(report.getBytes("UTF-8"));
            out.close();
            output.setText(report + "\nSaved: " + file.getAbsolutePath());
        } catch (Exception e) { output.setText(report + "\nSave failed: " + e.getMessage()); }
    }
}
