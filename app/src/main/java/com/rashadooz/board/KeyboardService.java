package com.rashadooz.board;

import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.os.PersistableBundle;
import android.widget.*;
import android.os.SystemClock;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

public class KeyboardService extends InputMethodService {
    private KeyboardView view;
    private ScrollView panel;
    private ClipboardManager clipboard;
    private final ClipboardManager.OnPrimaryClipChangedListener listener = () -> capture(true);

    @Override
    public View onCreateInputView() {
        view = new KeyboardView(this);
        panel = new ScrollView(this);
        panel.setBackgroundColor(0xFF111B29);
        panel.setVisibility(View.GONE);
        FrameLayout root = new FrameLayout(this);
        root.addView(view);
        root.addView(panel, new FrameLayout.LayoutParams(-1, 0));
        return root;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        clipboard = getSystemService(ClipboardManager.class);
        clipboard.addPrimaryClipChangedListener(listener);
    }

    @Override
    public void onDestroy() {
        clipboard.removePrimaryClipChangedListener(listener);
        super.onDestroy();
    }

    void openSettings() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    void showClips() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.addView(button("← Back to keyboard", v -> panel.setVisibility(View.GONE)));
        for (Clips.Item item : Clips.load(this)) {
            LinearLayout row = new LinearLayout(this);
            Button paste = button(item.text, v -> {
                type(item.text);
                panel.setVisibility(View.GONE);
            });
            paste.setMaxLines(2);
            row.addView(paste, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(button(item.pinned ? "Unpin" : "Pin", v -> {
                Clips.pin(this, item.text);
                showClips();
            }));
            row.addView(button("✕", v -> {
                Clips.remove(this, item.text);
                showClips();
            }));
            list.addView(row);
        }
        panel.removeAllViews();
        panel.addView(list);
        panel.getLayoutParams().height = view.getHeight();
        panel.setVisibility(View.VISIBLE);
        panel.requestLayout();
    }

    private Button button(String text, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setOnClickListener(click);
        return b;
    }

    private void capture(boolean fresh) {
        if (!Clips.prefs(this).getBoolean("history", true)) return;
        ClipData data = clipboard.getPrimaryClip();
        if (data == null || data.getItemCount() == 0) return;
        PersistableBundle extras = data.getDescription().getExtras();
        // Skip text that apps mark as sensitive, such as passwords
        if (extras != null && extras.getBoolean("android.content.extra.IS_SENSITIVE")) return;
        CharSequence text = data.getItemAt(0).getText();
        if (text != null) Clips.add(this, text.toString(), fresh);
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        capture(false);
        if (view != null) {
            view.reset();
            panel.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onEvaluateFullscreenMode() { return false; }

    void type(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(text, 1);
    }

    void enter() { sendKeyChar('\n'); }

    void key(int code, int meta) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long t = SystemClock.uptimeMillis();
        int flags = KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE;
        ic.sendKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0, meta,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags));
        ic.sendKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0, meta,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags));
    }
}
