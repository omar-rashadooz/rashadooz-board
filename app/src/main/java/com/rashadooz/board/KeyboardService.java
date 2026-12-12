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
    private static Bitmap sheet;
    private static final String[] DRAWN = "😀 😁 😂 🤣 😃 😄 😅 🙂 🤭 🤪 😆 😇 😈 😉 😊 😋 😌 😍 😎 😏 🥰 🤫 😗 😘 😙 😚 😛 😜 😝 🥳 🤮 🙁 😒 😓 😔 ☹️ 😖 😐 😑 😞 😟 😠 😡 😢 😣 😤 😥 😨 🤬 😦 😪 😫 😬 😭 🤯 😮 😰 😱 😲 😳 🙄 🫡 🫢 🫤 🫣 😴 😵 😮‍💨 😩 🫠 🤐 🤑 🤒 🤓 🤔 🤕 🤗 🤧 🤤 🤥 😷 🥱 🥴 🥵 🥶 🥹 🥺 🤢 🤩 🤨".split(" ");
    private static final String[] TAB_NAMES = {"Faces", "Hands", "Hearts", "Nature", "Food", "Objects"};
    private static final String[] TAB_LISTS = {
        "👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤝 🙏 ✍️ 👏 🙌 👐 🤲 💪 🙋 🤷 🤦 🙇 💁 🙆 🙅 👀 🧠 👑",
        "❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 ✨ ⭐ 🌟 💫 ⚡ 🔥 💥 💯 ✅ ❌ ❓ ❗ ⚠️ 🚫 ➕ ➖ ➡️ ⬅️ ⬆️ ⬇️ 🔔 🔒 🔑 ♻️ ✔️ ☪️ 🕌",
        "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🦆 🦉 🐺 🐴 🦄 🐝 🦋 🐢 🐍 🐙 🐬 🐳 🐟 🌵 🌲 🌴 🌸 🌹 🌻 🌞 🌙 ☁️ 🌈 ❄️ 💧 🌊",
        "🍎 🍌 🍉 🍇 🍓 🍒 🍍 🥭 🍅 🥑 🥕 🌽 🍞 🧀 🍳 🥞 🍔 🍟 🍕 🌭 🌮 🍗 🍖 🍝 🍣 🍦 🍩 🍪 🎂 🍫 🍿 ☕ 🍵 🥤 🍺 🍷 🥛",
        "⚽ 🏀 🏈 ⚾ 🎾 🏐 🎮 🎯 🎲 🎵 🎶 🎤 🎧 🎸 🎬 🏆 🥇 🎉 🎊 🎁 🚗 🚕 🚌 🚀 ✈️ 🚲 🏠 🏢 🌍 ⛰️ 🏖️ ⏰ 📱 💻 ⌨️ 🖥️ 📷 💡 🔋 📚 ✏️ 📌 📎 💰 💳"};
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

    void showEmoji() { showEmojiTab(0); }

    private void showEmojiTab(int tab) {
        if (sheet == null) {
            try (java.io.InputStream in = getAssets().open("emoji_sheet.png")) {
                sheet = BitmapFactory.decodeStream(in);
            } catch (java.io.IOException ignored) { }
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout tabs = new LinearLayout(this);
        tabs.addView(button("← ABC", v -> panel.setVisibility(View.GONE)));
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int index = i;
            Button b = button(TAB_NAMES[i], v -> showEmojiTab(index));
            if (i == tab) b.setBackgroundTintList(ColorStateList.valueOf(0xFFC98B3C));
            tabs.addView(b);
        }
        HorizontalScrollView bar = new HorizontalScrollView(this);
        bar.addView(tabs);
        list.addView(bar);
        String[] items = tab == 0 ? DRAWN : TAB_LISTS[tab - 1].split(" ");
        int perRow = tab == 0 ? 6 : 8;
        int cell = getResources().getDisplayMetrics().widthPixels / perRow;
        LinearLayout row = null;
        for (int i = 0; i < items.length; i++) {
            if (i % perRow == 0) {
                row = new LinearLayout(this);
                list.addView(row);
            }
            String emoji = items[i];
            View item;
            if (tab == 0 && sheet != null) {
                item = new Sprite(this, sheet, i);
            } else {
                TextView t = new TextView(this);
                t.setText(emoji);
                t.setTextSize(26);
                t.setGravity(Gravity.CENTER);
                item = t;
            }
            item.setOnClickListener(v -> {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(emoji, 1);
            });
            row.addView(item, new LinearLayout.LayoutParams(cell, cell));
        }
        show(list);
    }

    // One drawing cut from the sprite sheet
    private static class Sprite extends View {
        private final Bitmap sheet;
        private final Rect src, dst = new Rect();

        Sprite(Context c, Bitmap sheet, int i) {
            super(c);
            this.sheet = sheet;
            src = new Rect(i % 10 * 96, i / 10 * 96, i % 10 * 96 + 96, i / 10 * 96 + 96);
        }

        @Override
        protected void onDraw(Canvas c) {
            int pad = getWidth() / 10;
            dst.set(pad, pad, getWidth() - pad, getHeight() - pad);
            c.drawBitmap(sheet, src, dst, null);
        }
    }

    void askForget(String shown) {
        String key = Words.find(this, shown);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(30, 30, 30, 30);
        TextView message = new TextView(this);
        message.setTextColor(0xFFF3EBDD);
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
