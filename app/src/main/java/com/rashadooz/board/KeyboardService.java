package com.rashadooz.board;

import android.content.*;
import android.graphics.*;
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
    private static final String[] GROUP_ICONS = {"😀", "👋", "🐶", "🍎", "🚗", "⚽", "💡", "❤️", "🏁"};
    private static String[] groups; // one line of emoji per group, loaded from assets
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

    void showEmoji() {
        showEmojiTab(Clips.prefs(this).getString("recent", "").isEmpty() ? 0 : -1);
    }

    private void showEmojiTab(int tab) {
        if (groups == null) {
            java.util.ArrayList<String> lines = new java.util.ArrayList<>();
            try (java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(getAssets().open("emoji.txt"), "UTF-8"))) {
                for (String line; (line = r.readLine()) != null; ) lines.add(line);
            } catch (java.io.IOException ignored) { }
            groups = lines.toArray(new String[0]);
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout tabs = new LinearLayout(this);
        tabs.addView(button("← ABC", v -> panel.setVisibility(View.GONE)));
        for (int i = -1; i < Math.min(groups.length, GROUP_ICONS.length); i++) {
            int index = i;
            Button b = button(i < 0 ? "Recent" : GROUP_ICONS[i], v -> showEmojiTab(index));
            if (i == tab) b.setBackgroundTintList(ColorStateList.valueOf(Theme.get(this)[2]));
            tabs.addView(b);
        }
        HorizontalScrollView bar = new HorizontalScrollView(this);
        bar.addView(tabs);
        list.addView(bar);
        String source = tab < 0 ? Clips.prefs(this).getString("recent", "")
                : tab < groups.length ? groups[tab] : "";
        int cell = getResources().getDisplayMetrics().widthPixels / 8, count = 0;
        Paint probe = new Paint();
        LinearLayout row = null;
        for (String emoji : source.split(" ")) {
            // Skip emoji this phone's font cannot draw yet
            if (emoji.isEmpty() || !probe.hasGlyph(emoji)) continue;
            if (count++ % 8 == 0) {
                row = new LinearLayout(this);
                list.addView(row);
            }
            TextView t = new TextView(this);
            t.setText(emoji);
            t.setTextSize(26);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(emoji, 1);
                remember(emoji);
            });
            row.addView(t, new LinearLayout.LayoutParams(cell, cell));
        }
        show(list);
    }

    // The 32 emoji used most recently
    private void remember(String emoji) {
        StringBuilder out = new StringBuilder(emoji);
        int kept = 1;
        for (String e : Clips.prefs(this).getString("recent", "").split(" "))
            if (!e.isEmpty() && !e.equals(emoji) && kept++ < 32) out.append(' ').append(e);
        Clips.prefs(this).edit().putString("recent", out.toString()).apply();
    }

    void askForget(String shown) {
        String key = Words.find(this, shown);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(30, 30, 30, 30);
        TextView message = new TextView(this);
        message.setTextColor(Theme.get(this)[3]);
        message.setTextSize(18);
        box.addView(message);
        if (key == null) {
            message.setText("\"" + shown + "\" is a built-in suggestion, not one of your learned words.");
            box.addView(button("OK", v -> panel.setVisibility(View.GONE)));
        } else {
            message.setText("Delete \"" + key + "\" from your learned words?");
            box.addView(button("Delete", v -> {
                Words.remove(this, key);
                panel.setVisibility(View.GONE);
                refresh();
            }));
            box.addView(button("Cancel", v -> panel.setVisibility(View.GONE)));
        }
        show(box);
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
        panel.setBackgroundColor(Theme.get(this)[0]);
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
        title.setTextColor(Theme.get(this)[3]);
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
        b.setTextColor(Theme.get(this)[3]);
        b.setTextSize(16);
        b.setBackgroundTintList(ColorStateList.valueOf(Theme.get(this)[5]));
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
        if (text.length() == 1 && open >= 0 && Clips.prefs(this).getBoolean("autopair", false)) {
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

    private void learnNow() {
        if (secret || filled || !Clips.prefs(this).getBoolean("suggest", true)) return;
        String current = word();
        Words.learn(this, current);
        Words.pair(this, before(current.length()), current);
    }

    // The last whole word before the cursor, ignoring the last "skip" characters
    private String before(int skip) {
        InputConnection ic = getCurrentInputConnection();
        CharSequence text = ic == null ? null : ic.getTextBeforeCursor(80, 0);
        if (text == null || text.length() < skip) return "";
        return Words.lastWord(text.subSequence(0, text.length() - skip).toString());
    }

    void refresh() {
        try {
            refreshNow();
        } catch (RuntimeException ignored) { }
    }

    private void learn() {
        try {
            learnNow();
        } catch (RuntimeException ignored) { }
    }

    private void refreshNow() {
        if (view == null) return;
        boolean on = !secret && Clips.prefs(this).getBoolean("suggest", true);
        String current = on ? word() : "";
        if (!current.isEmpty()) view.suggest(Words.match(this, current));
        else if (on && Clips.prefs(this).getBoolean("nextword", true)) view.suggest(Words.next(this, before(0)));
        else view.suggest(java.util.Collections.emptyList());
    }

    void pick(String choice) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || choice.isEmpty()) return;
        String current = word();
        String previous = before(current.length());
        ic.beginBatchEdit();
        ic.deleteSurroundingText(current.length(), 0);
        boolean space = Clips.prefs(this).getBoolean("spaceafter", true);
        ic.commitText(space ? choice + " " : choice, 1);
        if (!secret) {
            Words.learn(this, choice);
            Words.pair(this, previous, choice);
        }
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
