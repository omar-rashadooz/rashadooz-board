package com.rashadooz.board;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.*;
import java.util.List;

public class WordsActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        draw();
    }

    private void draw() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(30, 30, 30, 30);

        LinearLayout top = new LinearLayout(this);
        EditText input = new EditText(this);
        input.setHint("Add a word");
        input.setSingleLine();
        top.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        Button add = new Button(this);
        add.setText("Add");
        add.setOnClickListener(v -> {
            if (Words.add(this, input.getText().toString())) draw();
            else Toast.makeText(this, "One word, up to 30 characters", Toast.LENGTH_SHORT).show();
        });
        top.addView(add);
        box.addView(top);

        List<String[]> list = Words.all(this);
        TextView count = new TextView(this);
        count.setText(list.size() + " learned words, most used first");
        box.addView(count);
        for (String[] item : list) {
            LinearLayout row = new LinearLayout(this);
            TextView label = new TextView(this);
            label.setText(item[0] + "  (" + item[1] + ")");
            label.setTextSize(17);
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            Button edit = new Button(this);
            edit.setText("Edit");
            edit.setOnClickListener(v -> {
                EditText field = new EditText(this);
                field.setText(item[0]);
                new AlertDialog.Builder(this).setTitle("Edit word").setView(field)
                        .setPositiveButton("Save", (d, w) -> {
                            Words.rename(this, item[0], field.getText().toString());
                            draw();
                        }).setNegativeButton("Cancel", null).show();
            });
            Button remove = new Button(this);
            remove.setText("✕");
            remove.setOnClickListener(v -> {
                Words.remove(this, item[0]);
                draw();
            });
            row.addView(edit);
            row.addView(remove);
            box.addView(row);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        setContentView(scroll);
    }
}
