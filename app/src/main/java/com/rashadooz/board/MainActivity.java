package com.rashadooz.board;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 40, 40, 40);
        Button enable = new Button(this);
        enable.setText("1. Enable keyboard");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        Button choose = new Button(this);
        choose.setText("2. Choose keyboard");
        choose.setOnClickListener(v -> getSystemService(InputMethodManager.class).showInputMethodPicker());
        EditText test = new EditText(this);
        test.setHint("3. Test here");
        box.addView(enable);
        box.addView(choose);
        box.addView(test);

        SharedPreferences p = Clips.prefs(this);
        String[] names = {"Navy", "Dark", "Light", "Matrix", "Style Dark"};
        Button theme = new Button(this);
        theme.setText("Theme: " + names[p.getInt("theme", Theme.DEFAULT)]);
        theme.setOnClickListener(v -> {
            int next = (p.getInt("theme", Theme.DEFAULT) + 1) % names.length;
            p.edit().putInt("theme", next).apply();
            theme.setText("Theme: " + names[next]);
        });
        box.addView(theme);
        slider(box, p, "height", "Keyboard height");
        slider(box, p, "text", "Text size");
        toggle(box, p, "vibrate", "Vibrate on key press", false);
        toggle(box, p, "history", "Save clipboard history (72 hours)", true);
        toggle(box, p, "suggest", "Word suggestions", true);
        toggle(box, p, "autopair", "Auto close ( [ {", false);
        toggle(box, p, "pages", "Two pages (easier on phones)", true);
        toggle(box, p, "fkeys", "F1-F12 row (one page mode)", true);
        toggle(box, p, "autopin", "Pin everything I copy", false);
        toggle(box, p, "arnum", "Arabic numbers in Arabic layout", true);
        Button vault = new Button(this);
        vault.setText("Password manager");
        vault.setOnClickListener(v -> startActivity(new Intent(this, VaultActivity.class)));
        box.addView(vault);
        toggle(box, p, "spaceafter", "Add a space after a suggestion", true);
        toggle(box, p, "nextword", "Predict the next word from my writing", true);
        Button manage = new Button(this);
        manage.setText("Learned words (edit, remove, add)");
        manage.setOnClickListener(v -> startActivity(new Intent(this, WordsActivity.class)));
        box.addView(manage);
        Button forget = new Button(this);
        forget.setText("Forget learned words");
        forget.setOnClickListener(v -> Words.clear(this));
        box.addView(forget);
        Button clear = new Button(this);
        clear.setText("Clear unpinned clips");
        clear.setOnClickListener(v -> Clips.clearUnpinned(this));
        box.addView(clear);

        // More room between the settings so each one is easy to tap
        float gap = getResources().getDisplayMetrics().density;
        for (int i = 0; i < box.getChildCount(); i++) {
            View child = box.getChildAt(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            if (child instanceof SeekBar) lp.topMargin = (int) (4 * gap);
            else if (child instanceof Switch) lp.topMargin = (int) (16 * gap);
            else if (child instanceof TextView && !(child instanceof Button)) lp.topMargin = (int) (26 * gap);
            else lp.topMargin = (int) (20 * gap);
            child.setLayoutParams(lp);
            if (child instanceof Switch) child.setPadding(0, (int) (10 * gap), 0, (int) (10 * gap));
            if (child instanceof Button) child.setMinimumHeight((int) (56 * gap));
        }
        box.setBackgroundColor(0xD0000000);
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.background);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        FrameLayout root = new FrameLayout(this);
        root.addView(image);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        column.addView(footer());
        root.addView(column);
        setContentView(root);
    }

    private View footer() {
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(30, 24, 30, 24);
        footer.setBackgroundColor(0xE6000000);

        LinearLayout row = new LinearLayout(this);
        row.addView(link("Developer profile", "https://github.com/omar-rashadooz"),
                new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(link("Source code", "https://github.com/omar-rashadooz/rashadooz-board"),
                new LinearLayout.LayoutParams(0, -2, 1));
        footer.addView(row);

        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) { }
        TextView info = new TextView(this);
        info.setText("RASHADOOZ BOARD  |  Version " + version + "  |  MIT License");
        info.setTextColor(0xFF9AA4B2);
        info.setTextSize(12);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, 16, 0, 0);
        footer.addView(info);
        TextView by = new TextView(this);
        by.setText("Made by Omar (omar-rashadooz)");
        by.setTextColor(0xFFE8B06A);
        by.setTextSize(12);
        by.setGravity(Gravity.CENTER);
        footer.addView(by);
        return footer;
    }

    private Button link(String label, String url) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextColor(0xFFF3EBDD);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0x33C98B3C);
        shape.setCornerRadius(80);
        shape.setStroke(3, 0xFFC98B3C);
        b.setBackground(shape);
        b.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
        return b;
    }

    // 80% to 200%
    private void slider(LinearLayout box, SharedPreferences p, String key, String name) {
        TextView label = new TextView(this);
        label.setText(name + ": " + p.getInt(key, 100) + "%");
        SeekBar bar = new SeekBar(this);
        bar.setMax(120);
        bar.setProgress(p.getInt(key, 100) - 80);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int value, boolean user) {
                p.edit().putInt(key, value + 80).apply();
                label.setText(name + ": " + (value + 80) + "%");
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        box.addView(label);
        box.addView(bar);
    }

    private void toggle(LinearLayout box, SharedPreferences p, String key, String name, boolean def) {
        Switch s = new Switch(this);
        s.setText(name);
        s.setChecked(p.getBoolean(key, def));
        s.setOnCheckedChangeListener((v, on) -> p.edit().putBoolean(key, on).apply());
        box.addView(s);
    }
}
