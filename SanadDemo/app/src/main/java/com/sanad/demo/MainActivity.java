package com.sanad.demo;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_PHOTO = 1;
    private ImageView preview; private TextView title, details; private Button alarmBtn, testBtn;
    private File photo; private TextToSpeech tts; private Db db; private Matcher.Result last;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new Db(this);
        tts = new TextToSpeech(this, s -> { if (s == TextToSpeech.SUCCESS) tts.setLanguage(Locale.US); });
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(40, 60, 40, 40);
        TextView h = new TextView(this); h.setText("Sanad | سند  - Medication check"); h.setTextSize(22);
        Button scan = new Button(this); scan.setText("Scan medicine package");
        preview = new ImageView(this); preview.setAdjustViewBounds(true); preview.setMaxHeight(700);
        title = new TextView(this); title.setTextSize(24); title.setGravity(Gravity.CENTER); title.setPadding(0, 30, 0, 10);
        details = new TextView(this); details.setTextSize(17);
        alarmBtn = new Button(this); alarmBtn.setVisibility(Button.GONE);
        testBtn = new Button(this); testBtn.setText("Demo: ring alarm in 20 seconds"); testBtn.setVisibility(Button.GONE);
        for (android.view.View v : new android.view.View[]{h, scan, preview, title, details, alarmBtn, testBtn}) root.addView(v);
        setContentView(new ScrollView(this) {{ addView(root); }});

        scan.setOnClickListener(v -> {
            photo = new File(getCacheDir(), "scan.jpg");
            Uri uri = FileProvider.getUriForFile(this, "com.sanad.demo.fp", photo);
            startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    .putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION), REQ_PHOTO);
        });
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != REQ_PHOTO || res != RESULT_OK) return;
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
        Bitmap bmp = BitmapFactory.decodeFile(photo.getPath(), o);
        preview.setImageBitmap(bmp);
        show("Reading package...", "", Color.DKGRAY);
        try {
            InputImage img = InputImage.fromFilePath(this, Uri.fromFile(photo));
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(img)
                    .addOnSuccessListener(t -> decide(t.getText()))
                    .addOnFailureListener(e -> show("Could not read the image", "Please rescan.", Color.GRAY));
        } catch (Exception e) { show("Error", e.getMessage(), Color.GRAY); }
    }

    private void decide(String ocr) {
        last = Matcher.match(ocr, db.prescriptions());
        Rx rx = last.rx; String mg = last.scannedMg == null ? "?" : trim(last.scannedMg);
        alarmBtn.setVisibility(Button.GONE); testBtn.setVisibility(Button.GONE);
        switch (last.status) {
            case MATCH:
                show("✓ Medication matched", last.scannedDrug + " " + mg + " mg (" + rx.form + ")\n\n" +
                        "Found in your prescription.\nDose: " + rx.dose + "\nSchedule: " + rx.notes +
                        "\n\nYou can take it as prescribed.", Color.rgb(20, 140, 80));
                alarmBtn.setText("Taken - remind me in " + rx.intervalHours + " h");
                alarmBtn.setOnClickListener(v -> schedule(rx.intervalHours * 3600_000L, "Take " + rx.drug + " " + rx.dose));
                testBtn.setOnClickListener(v -> schedule(20_000L, "Take " + rx.drug + " " + rx.dose));
                alarmBtn.setVisibility(Button.VISIBLE); testBtn.setVisibility(Button.VISIBLE);
                break;
            case STRENGTH_MISMATCH:
                show("! Strength mismatch", "Scanned: " + last.scannedDrug + " " + mg + " mg\nPrescribed: " +
                        rx.drug + " " + trim(rx.strengthMg) + " mg\n\nDo NOT take it yet. Double-check the name and " +
                        "strength and consult your pharmacist.", Color.rgb(200, 40, 40)); break;
            case NOT_PRESCRIBED:
                show("! Not in your prescription", last.scannedDrug + " was recognized but is not prescribed to you.\n\n" +
                        "Ask your pharmacist or doctor before taking it.", Color.rgb(200, 40, 40)); break;
            default:
                show("I am not sure", "I could not read the name and strength clearly. Please rescan " +
                        "(good light, flat package).", Color.GRAY);
        }
    }

    private void schedule(long delayMs, String msg) {
        AlarmManager am = getSystemService(AlarmManager.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, (int) (System.currentTimeMillis() % 100000),
                new Intent(this, AlarmReceiver.class).putExtra("msg", msg),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        long at = System.currentTimeMillis() + delayMs;
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        Toast.makeText(this, "Reminder set", Toast.LENGTH_SHORT).show();
    }

    private void show(String t, String d, int color) {
        title.setText(t); title.setTextColor(color); details.setText(d);
        if (!d.isEmpty() && tts != null) tts.speak(t.replaceAll("[✓!]", "") + ". " + d, TextToSpeech.QUEUE_FLUSH, null, "r");
    }
    private static String trim(double d) { return d == (long) d ? String.valueOf((long) d) : String.valueOf(d); }
    @Override protected void onDestroy() { if (tts != null) tts.shutdown(); super.onDestroy(); }
}
