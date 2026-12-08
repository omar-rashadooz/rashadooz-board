package com.rashadooz.board;

import android.app.Activity;
import android.content.Intent;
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
        setContentView(box);
    }
}
