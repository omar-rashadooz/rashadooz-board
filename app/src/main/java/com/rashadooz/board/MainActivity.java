package com.rashadooz.board;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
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
        theme.setText("Theme: " + names[p.getInt("theme", 0)]);
        theme.setOnClickListener(v -> {
            int next = (p.getInt("theme", 0) + 1) % names.length;
            p.edit().putInt("theme", next).apply();
            theme.setText("Theme: " + names[next]);
        });
        box.addView(theme);
        slider(box, p, "height", "Keyboard height");
        slider(box, p, "text", "Text size");
        toggle(box, p, "vibrate", "Vibrate on key press", false);
        toggle(box, p, "history", "Save clipboard history (72 hours)", true);
        toggle(box, p, "suggest", "Word suggestions", true);
        toggle(box, p, "pairs", "Auto close ( [ {", false);
        toggle(box, p, "pages", "Two pages (easier on phones)", true);
        toggle(box, p, "fkeys", "F1-F12 row (one page mode)", true);
        toggle(box, p, "autopin", "Pin everything I copy", false);
        toggle(box, p, "arnum", "Arabic numbers in Arabic layout", true);
        Button vault = new Button(this);
        vault.setText("Password manager");
        vault.setOnClickListener(v -> startActivity(new Intent(this, VaultActivity.class)));
        box.addView(vault);
        toggle(box, p, "spaceafter", "Add a space after a suggestion", true);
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

        box.setBackgroundColor(0xB0000000);
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.background);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        FrameLayout root = new FrameLayout(this);
        root.addView(image);
        root.addView(scroll);
        setContentView(root);
    }

    // 80% to 140%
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
