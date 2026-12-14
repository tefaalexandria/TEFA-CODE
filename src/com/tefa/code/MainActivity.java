package com.tefa.code;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int MODE_TEXT = 0;
    private static final int MODE_CONTACT = 1;
    private static final int MODE_WIFI = 2;

    private int mode = MODE_TEXT;

    private TextView chipText, chipContact, chipWifi;
    private LinearLayout formText, formContact, formWifi;

    private EditText etText;
    private EditText etName, etPhone, etEmail, etCompany, etAddress, etNote;
    private EditText etSsid, etPass;
    private Spinner spEnc;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        chipText = findViewById(R.id.chipText);
        chipContact = findViewById(R.id.chipContact);
        chipWifi = findViewById(R.id.chipWifi);

        formText = findViewById(R.id.formText);
        formContact = findViewById(R.id.formContact);
        formWifi = findViewById(R.id.formWifi);

        etText = findViewById(R.id.etText);

        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etCompany = findViewById(R.id.etCompany);
        etAddress = findViewById(R.id.etAddress);
        etNote = findViewById(R.id.etNote);

        etSsid = findViewById(R.id.etSsid);
        etPass = findViewById(R.id.etPass);
        spEnc = findViewById(R.id.spEnc);

        ArrayAdapter<String> encAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"WPA / WPA2 / WPA3", "WEP", "شبكة مفتوحة"});
        encAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEnc.setAdapter(encAdapter);

        chipText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_TEXT);
            }
        });
        chipContact.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_CONTACT);
            }
        });
        chipWifi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(MODE_WIFI);
            }
        });

        findViewById(R.id.btnGenerate).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                generate();
            }
        });

        findViewById(R.id.btnHistory).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });

        setMode(MODE_TEXT);
    }

    private void setMode(int newMode) {
        mode = newMode;
        formText.setVisibility(newMode == MODE_TEXT ? View.VISIBLE : View.GONE);
        formContact.setVisibility(newMode == MODE_CONTACT ? View.VISIBLE : View.GONE);
        formWifi.setVisibility(newMode == MODE_WIFI ? View.VISIBLE : View.GONE);

        styleChip(chipText, newMode == MODE_TEXT);
        styleChip(chipContact, newMode == MODE_CONTACT);
        styleChip(chipWifi, newMode == MODE_WIFI);
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip);
        chip.setTextColor(active ? Color.WHITE : getResources().getColor(R.color.muted));
    }

    private String val(EditText et) {
        return et.getText().toString().trim();
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace("\n", "\\n");
    }

    private static String wifiEsc(String s) {
        return s.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace(",", "\\,")
                .replace(":", "\\:")
                .replace("\"", "\\\"");
    }

    private void generate() {
        String payload;
        String title;

        if (mode == MODE_TEXT) {
            String t = val(etText);
            if (t.isEmpty()) {
                toast("اكتب البيانات الأول ✍️");
                return;
            }
            payload = t;
            title = t.length() > 30 ? t.substring(0, 30) + "…" : t;

        } else if (mode == MODE_CONTACT) {
            String name = val(etName);
            String phone = val(etPhone);
            String email = val(etEmail);
            String company = val(etCompany);
            String address = val(etAddress);
            String note = val(etNote);

            if (name.isEmpty() && phone.isEmpty() && email.isEmpty()) {
                toast("اكتب الاسم أو الموبايل على الأقل");
                return;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("BEGIN:VCARD\n");
            sb.append("VERSION:3.0\n");
            sb.append("N:").append(esc(name)).append(";;;;\n");
            sb.append("FN:").append(esc(name)).append('\n');
            if (!company.isEmpty()) {
                sb.append("ORG:").append(esc(company)).append('\n');
            }
            if (!phone.isEmpty()) {
                sb.append("TEL;TYPE=CELL:").append(esc(phone)).append('\n');
            }
            if (!email.isEmpty()) {
                sb.append("EMAIL;TYPE=INTERNET:").append(esc(email)).append('\n');
            }
            if (!address.isEmpty()) {
                sb.append("ADR;TYPE=WORK:;;").append(esc(address)).append(";;;;\n");
            }
            if (!note.isEmpty()) {
                sb.append("NOTE:").append(esc(note)).append('\n');
            }
            sb.append("END:VCARD");
            payload = sb.toString();
            title = name.isEmpty() ? "جهة اتصال" : name;

        } else {
            String ssid = val(etSsid);
            String pass = etPass.getText().toString();
            if (ssid.isEmpty()) {
                toast("اكتب اسم شبكة الواي فاي");
                return;
            }
            int pos = spEnc.getSelectedItemPosition();
            String enc = pos == 0 ? "WPA" : (pos == 1 ? "WEP" : "nopass");
            payload = "WIFI:T:" + enc + ";S:" + wifiEsc(ssid) + ";P:" + wifiEsc(pass) + ";;";
            title = "واي فاي: " + ssid;
        }

        Intent i = new Intent(this, ResultActivity.class);
        i.putExtra(ResultActivity.EXTRA_PAYLOAD, payload);
        i.putExtra(ResultActivity.EXTRA_TITLE, title);
        i.putExtra(ResultActivity.EXTRA_SAVE, true);
        startActivity(i);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
