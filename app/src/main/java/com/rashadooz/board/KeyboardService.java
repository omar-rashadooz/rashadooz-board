package com.rashadooz.board;

import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.os.PersistableBundle;
import android.text.InputType;
import android.content.res.ColorStateList;
import android.widget.*;
import android.os.SystemClock;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

public class KeyboardService extends InputMethodService {
    private KeyboardView view;
    private ScrollView panel;
    private boolean secret, filled;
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

    void showVault() {
        if (!Vault.unlocked()) {
            startActivity(new Intent(this, VaultActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.addView(button("← Back to keyboard", v -> panel.setVisibility(View.GONE)));
        for (String[] e : Vault.load(this)) {
            LinearLayout row = new LinearLayout(this);
            row.addView(button(e[0] + "  |  " + e[1], v -> fill(e[1])), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(button("Password", v -> fill(e[2])));
            list.addView(row);
        }
        show(list);
    }

    // Typed directly, so it is never learned or auto-paired
    private void fill(String value) {
        InputConnection ic = getCurrentInputConnection();
        filled = true;
        if (ic != null) ic.commitText(value, 1);
        panel.setVisibility(View.GONE);
    }

    private void show(View content) {
        panel.removeAllViews();
        panel.addView(content);
        panel.getLayoutParams().height = view.getHeight();
        panel.setVisibility(View.VISIBLE);
        panel.requestLayout();
    }

    void showClips() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        header.addView(logo, new LinearLayout.LayoutParams(96, 96));
        TextView title = new TextView(this);
        title.setText("  RASHADOOZ BOARD");
        title.setTextColor(0xFFF3EBDD);
        title.setTextSize(18);
        header.addView(title);
        list.addView(header);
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
        show(list);
    }

    private Button button(String text, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(0xFFF3EBDD);
        b.setTextSize(16);
        b.setBackgroundTintList(ColorStateList.valueOf(0xFF2E466B));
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
        // Never learn or suggest in password fields or private mode
        int variation = info.inputType & (InputType.TYPE_MASK_CLASS | InputType.TYPE_MASK_VARIATION);
        secret = variation == 0x81 || variation == 0x91 || variation == 0xe1 || variation == 0x12
                || (info.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0;
        filled = false;
        capture(false);
        if (view != null) {
            view.reset();
            panel.setVisibility(View.GONE);
            refresh();
        }
    }

    @Override
    public boolean onEvaluateFullscreenMode() { return false; }

    void type(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (text.length() > 0 && !Words.part(text.charAt(0))) learn();
        int open = "([{".indexOf(text);
        if (text.length() == 1 && open >= 0 && Clips.prefs(this).getBoolean("pairs", false)) {
            ic.beginBatchEdit();
            ic.commitText(text, 1);
            ic.commitText(")]}".substring(open, open + 1), 0); // cursor stays inside
            ic.endBatchEdit();
        } else ic.commitText(text, 1);
    }

    // The word just before the cursor
    private String word() {
        InputConnection ic = getCurrentInputConnection();
        CharSequence before = ic == null ? null : ic.getTextBeforeCursor(40, 0);
        if (before == null) return "";
        int start = before.length();
        while (start > 0 && Words.part(before.charAt(start - 1))) start--;
        return before.subSequence(start, before.length()).toString();
    }

    private void learn() {
        if (!secret && !filled && Clips.prefs(this).getBoolean("suggest", true)) Words.learn(this, word());
    }

    void refresh() {
        if (view == null) return;
        boolean on = !secret && Clips.prefs(this).getBoolean("suggest", true);
        view.suggest(Words.match(this, on ? word() : ""));
    }

    void pick(String choice) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || choice.isEmpty()) return;
        ic.beginBatchEdit();
        ic.deleteSurroundingText(word().length(), 0);
        boolean space = Clips.prefs(this).getBoolean("spaceafter", true);
        ic.commitText(space ? choice + " " : choice, 1);
        if (!secret) Words.learn(this, choice);
        ic.endBatchEdit();
    }

    @Override
    public void onUpdateSelection(int a, int b, int c, int d, int e, int f) {
        super.onUpdateSelection(a, b, c, d, e, f);
        refresh();
    }

    void enter() {
        learn();
        sendKeyChar('\n');
    }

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
