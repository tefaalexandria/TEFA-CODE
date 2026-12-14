package com.tefa.code;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.media.MediaScannerConnection;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ResultActivity extends Activity {

    public static final String EXTRA_PAYLOAD = "extra_payload";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_SAVE = "extra_save";

    private static final int REQ_WRITE = 101;

    private static final int QR_COLOR = 0xFF0A1224;
    private static final int QR_BG = 0xFFFFFFFF;

    private String payload = "";
    private String title = "";
    private Bitmap qr;

    private boolean pendingSave = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        payload = getIntent().getStringExtra(EXTRA_PAYLOAD);
        if (payload == null) {
            payload = "";
        }
        title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title == null || title.isEmpty()) {
            title = "كود QR";
        }

        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvData = findViewById(R.id.tvData);
        ImageView ivQr = findViewById(R.id.ivQr);

        tvTitle.setText(title);
        tvData.setText(payload);

        qr = QRUtil.encode(payload, 1080, QR_COLOR, QR_BG);
        if (qr != null) {
            ivQr.setImageBitmap(qr);
        }

        if (getIntent().getBooleanExtra(EXTRA_SAVE, false)) {
            Store.add(this, title, payload);
        }

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveToGallery();
            }
        });

        findViewById(R.id.btnShare).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareQr();
            }
        });

        findViewById(R.id.btnCopy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyPayload();
            }
        });
    }

    // ------------------------------------------------------------------ save

    private void saveToGallery() {
        if (qr == null) {
            toast("معلش، الكود محتاج بيانات أولاً");
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 29
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = true;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE);
            return;
        }
        writeGallery();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_WRITE) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                writeGallery();
            } else {
                pendingSave = false;
                toast("من غير إذن التخزين مش هقدر أحفظ الصورة");
            }
        }
    }

    private void writeGallery() {
        pendingSave = false;
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String fileName = "TEFA_" + stamp + ".png";

        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/TEFA CODE");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);

                Uri uri = getContentResolver()
                        .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    throw new IllegalStateException("media store returned null");
                }

                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os == null) {
                    throw new IllegalStateException("no output stream");
                }
                qr.compress(Bitmap.CompressFormat.PNG, 100, os);
                os.flush();
                os.close();

                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, done, null, null);

            } else {
                File dir = new File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "TEFA CODE");
                if (!dir.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    dir.mkdirs();
                }
                File target = new File(dir, fileName);
                FileOutputStream fos = new FileOutputStream(target);
                qr.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
                fos.close();

                MediaScannerConnection.scanFile(this,
                        new String[]{target.getAbsolutePath()},
                        new String[]{"image/png"}, null);
            }

            toast("تم الحفظ في الصور ✅");
        } catch (Exception e) {
            toast("معلش، الحفظ فشل. جرب تاني");
        }
    }

    // ----------------------------------------------------------------- share

    private void shareQr() {
        if (qr == null) {
            toast("معلش، الكود محتاج بيانات أولاً");
            return;
        }
        try {
            File dir = new File(getCacheDir(), "shared");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File out = new File(dir, "tefa_qr.png");
            FileOutputStream fos = new FileOutputStream(out);
            qr.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            fos.close();

            Uri uri = SimpleFileProvider.uriFor(this, out);

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/png");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_TEXT, payload);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "مشاركة الكود"));
        } catch (Exception e) {
            toast("معلش، المشاركة مش اشتغلت. جرب تحفظه وتشيره");
        }
    }

    private void copyPayload() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("TEFA CODE", payload));
                toast("تم نسخ البيانات ✅");
            }
        } catch (Exception e) {
            toast("معلش، النسخ فشل");
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
