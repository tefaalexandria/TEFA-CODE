package com.tefa.code;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends Activity {

    private List<Store.Item> items;
    private ListView list;
    private View emptyBox;
    private Adapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        list = findViewById(R.id.listHistory);
        emptyBox = findViewById(R.id.emptyBox);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        adapter = new Adapter();
        list.setAdapter(adapter);

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Store.Item it = items.get(position);
                Intent i = new Intent(HistoryActivity.this, ResultActivity.class);
                i.putExtra(ResultActivity.EXTRA_PAYLOAD, it.payload);
                i.putExtra(ResultActivity.EXTRA_TITLE, it.title);
                i.putExtra(ResultActivity.EXTRA_SAVE, false);
                startActivity(i);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        items = Store.all(this);
        adapter.notifyDataSetChanged();
        boolean empty = items.isEmpty();
        emptyBox.setVisibility(empty ? View.VISIBLE : View.GONE);
        list.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void confirmDelete(final int position) {
        new AlertDialog.Builder(this)
                .setMessage("تحذف الكود ده من السجل؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Store.remove(HistoryActivity.this, position);
                        reload();
                    }
                })
                .show();
    }

    private class Adapter extends BaseAdapter {

        private final SimpleDateFormat fmt =
                new SimpleDateFormat("yyyy/MM/dd - HH:mm", Locale.US);

        @Override
        public int getCount() {
            return items == null ? 0 : items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = getLayoutInflater().inflate(R.layout.item_history, parent, false);
            }
            Store.Item it = items.get(position);

            TextView tvTitle = v.findViewById(R.id.tvItemTitle);
            TextView tvSub = v.findViewById(R.id.tvItemSub);
            View btnDelete = v.findViewById(R.id.btnDelete);

            tvTitle.setText(it.title);
            tvSub.setText(fmt.format(new Date(it.time)));

            btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    confirmDelete(position);
                }
            });

            return v;
        }
    }
}
