package com.rashadooz.board;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import java.util.ArrayList;

public class VaultActivity extends Activity {
    private boolean asking;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Vault.unlocked()) { draw(); return; }
        setContentView(new View(this));
        if (asking) return;
        Intent ask = getSystemService(KeyguardManager.class)
                .createConfirmDeviceCredentialIntent("Password manager", "Unlock your passwords");
        if (ask == null) {
            Toast.makeText(this, "Set a screen lock first", Toast.LENGTH_LONG).show();
            finish();
        } else {
            asking = true;
            startActivityForResult(ask, 1);
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        asking = false;
        if (result == RESULT_OK) Vault.unlock();
        else finish();
    }

    private void draw() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 40, 40, 40);
        EditText platform = field(box, "Platform", InputType.TYPE_CLASS_TEXT);
        EditText user = field(box, "Username or email", 0x21);
        EditText pass = field(box, "Password", 0x81);
        Button add = new Button(this);
        add.setText("Save");
        add.setOnClickListener(v -> {
            if (platform.length() == 0 || pass.length() == 0) return;
            ArrayList<String[]> list = Vault.load(this);
            list.add(new String[]{platform.getText().toString(), user.getText().toString(),
                    pass.getText().toString()});
            Vault.save(this, list);
            draw();
        });
        box.addView(add);
        ArrayList<String[]> list = Vault.load(this);
        for (int i = 0; i < list.size(); i++) {
            int index = i;
            Button item = new Button(this);
            item.setAllCaps(false);
            item.setText(list.get(i)[0] + "  |  " + list.get(i)[1] + "   (tap to delete)");
            item.setOnClickListener(v -> {
                if (!item.getText().toString().startsWith("Tap again")) {
                    item.setText("Tap again to delete " + list.get(index)[0]);
                    return;
                }
                list.remove(index);
                Vault.save(this, list);
                draw();
            });
            box.addView(item);
        }
        int[] colors = Theme.get(this);
        for (int i = 0; i < box.getChildCount(); i++) {
            View child = box.getChildAt(i);
            if (child instanceof EditText) {
                ((EditText) child).setTextColor(colors[3]);
                ((EditText) child).setHintTextColor(colors[4]);
            }
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(colors[0]);
        scroll.addView(box);
        setContentView(scroll);
    }

    private EditText field(LinearLayout box, String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        box.addView(e);
        return e;
    }
}
