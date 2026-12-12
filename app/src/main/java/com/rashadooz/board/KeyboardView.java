package com.rashadooz.board;

import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import java.util.ArrayList;

class KeyboardView extends View {
    private static final int CHAR = 0, CODE = 1, SHIFT = 2, CTRL = 3, ALT = 4, ENTER = 5, TOOL = 6, SUGGEST = 7, CAPS = 8, PAGE = 9;
    private static final int MAX = 10;

    private static class Key {
        String label, upper;
        boolean hint, letter;
        int type, code, row;
        float weight = 1;
        final RectF box = new RectF();
    }

    private final KeyboardService service;
    private final ArrayList<Key> keys = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final RectF oval = new RectF();
    private Key pop; // key showing the long-press bubble
    private long popStart;
    private int rows, shift; // shift: 0 off, 1 once, 2 caps lock
    private boolean ctrl, alt, vibrate, caps, twoPages;
    private int page; // two-page mode: 0 letters, 1 symbols, 2 function keys
    private float scale = 1, textScale = 1;
    // background, key, active, text, hint
    private static final int[][] THEMES = {
        {0xFF111B29, 0xFF22344F, 0xFFC98B3C, 0xFFF3EBDD, 0xFFE8B06A},
        {0xFF0D1117, 0xFF21262D, 0xFF238636, 0xFFE6EDF3, 0xFF8B949E},
        {0xFFD9DDE3, 0xFFFFFFFF, 0xFFFFC773, 0xFF111111, 0xFF666666},
        {0xFF000000, 0xFF06180A, 0xFF0F6B25, 0xFF4CFF72, 0xFF2A9D45},
        {0xFF000000, 0xFF0A0A0A, 0xFF333333, 0xFFFFFFFF, 0xFFBBBBBB}};
    private int[] colors = THEMES[0];

    private final Key[] held = new Key[MAX];
    private final float[] startY = new float[MAX];
    private final Runnable[] timers = new Runnable[MAX];

    KeyboardView(KeyboardService s) {
        super(s);
        service = s;
        dp = getResources().getDisplayMetrics().density;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.MONOSPACE);

        build();
    }

    private void build() {
        cancelAll();
        keys.clear();
        pop = null;
        rows = 0;
        SharedPreferences p = Clips.prefs(getContext());
        boolean ar = p.getBoolean("arabic", false);
        twoPages = p.getBoolean("pages", true);
        if (twoPages) {
            buildPages(p, ar);
            return;
        }
        special("⚙", TOOL, 0, 1);
        special("", TOOL, 1, 1);
        special("Size", TOOL, 2, 1);
        special("", TOOL, 4, 1);
        if (p.getBoolean("suggest", true))
            for (int i = 0; i < 3; i++) special("", SUGGEST, i, 2);
        rows++;
        if (p.getBoolean("fkeys", true)) {
            special("Esc", CODE, KeyEvent.KEYCODE_ESCAPE, 1);
            for (int i = 0; i < 12; i++) special("F" + (i + 1), CODE, KeyEvent.KEYCODE_F1 + i, 1);
            special("Del", CODE, KeyEvent.KEYCODE_FORWARD_DEL, 1);
            rows++;
        }
        String digits = ar && p.getBoolean("arnum", true) ? "١ ٢ ٣ ٤ ٥ ٦ ٧ ٨ ٩ ٠" : "1 2 3 4 5 6 7 8 9 0";
        add((ar ? "ذ " : "` ") + digits + " - =", (ar ? "ّ" : "~") + " ! @ # $ % ^ & * ( ) _ +");
        special("⌫", CODE, KeyEvent.KEYCODE_DEL, 1.7f);
        rows++;
        special("Tab", CODE, KeyEvent.KEYCODE_TAB, 1.4f);
        if (ar) add("ض ص ث ق ف غ ع ه خ ح ج د \\", "َ ً ُ ٌ لإ إ ‘ ÷ × ؛ < > |");
        else add("q w e r t y u i o p [ ] \\", "Q W E R T Y U I O P { } |");
        rows++;
        special("Caps", CAPS, 0, 1.7f);
        if (ar) add("ش س ي ب ل ا ت ن م ك ط", "ِ ٍ ] [ لأ أ ـ ، / : \"");
        else add("a s d f g h j k l ; '", "A S D F G H J K L : \"");
        special("⏎", ENTER, 0, 1.8f);
        rows++;
        special("⇧", SHIFT, 0, 2);
        if (ar) add("ئ ء ؤ ر لا ى ة و ز ظ", "~ ْ } { لآ آ ’ , . ؟");
        else add("z x c v b n m , . /", "Z X C V B N M < > ?");
        special("↑", CODE, KeyEvent.KEYCODE_DPAD_UP, 1);
        special("⇧", SHIFT, 0, 1);
        rows++;
        special("Ctrl", CTRL, 0, 1.3f);
        special(ar ? "EN" : "عربي", TOOL, 3, 1.3f);
        special("", TOOL, 5, 1.2f);
        special("Alt", ALT, 0, 1);
        special("space", CHAR, 0, 5);
        special("PgUp", CODE, KeyEvent.KEYCODE_PAGE_UP, 1);
        special("PgDn", CODE, KeyEvent.KEYCODE_PAGE_DOWN, 1);
        special("Home", CODE, KeyEvent.KEYCODE_MOVE_HOME, 1);
        special("End", CODE, KeyEvent.KEYCODE_MOVE_END, 1);
        special("←", CODE, KeyEvent.KEYCODE_DPAD_LEFT, 1);
        special("↓", CODE, KeyEvent.KEYCODE_DPAD_DOWN, 1);
        special("→", CODE, KeyEvent.KEYCODE_DPAD_RIGHT, 1);
        rows++;
    }

    // Fewer, bigger keys. Every page has 6 rows so the height never jumps
    private void buildPages(SharedPreferences p, boolean ar) {
        if (page == 0) {
            special("⚙", TOOL, 0, 1);
            special("", TOOL, 1, 1);
            special("", TOOL, 4, 1);
            if (p.getBoolean("suggest", true))
                for (int i = 0; i < 3; i++) special("", SUGGEST, i, 2);
            rows++;
            String digits = ar && p.getBoolean("arnum", true) ? "١ ٢ ٣ ٤ ٥ ٦ ٧ ٨ ٩ ٠" : "1 2 3 4 5 6 7 8 9 0";
            chars(digits, "! @ # $ % ^ & * ( )");
            if (ar) {
                chars("ض ص ث ق ف غ ع ه خ ح ج د", "َ ً ُ ٌ لإ إ ‘ ÷ × ؛ < >");
                chars("ش س ي ب ل ا ت ن م ك ط ذ", "ِ ٍ ] [ لأ أ ـ ، / : \" ّ");
                add("ئ ء ؤ ر لا ى ة و ز ظ", "~ ْ } { لآ آ ’ , . ؟");
            } else {
                chars("q w e r t y u i o p", "Q W E R T Y U I O P");
                chars("a s d f g h j k l", "A S D F G H J K L");
                special("⇧", SHIFT, 0, 1.5f);
                add("z x c v b n m", "Z X C V B N M");
            }
            special("⌫", CODE, KeyEvent.KEYCODE_DEL, 1.5f);
            rows++;
        } else {
            special("Esc", CODE, KeyEvent.KEYCODE_ESCAPE, 1);
            special("Tab", CODE, KeyEvent.KEYCODE_TAB, 1);
            special("Alt", ALT, 0, 1);
            special("←", CODE, KeyEvent.KEYCODE_DPAD_LEFT, 1);
            special("↓", CODE, KeyEvent.KEYCODE_DPAD_DOWN, 1);
            special("↑", CODE, KeyEvent.KEYCODE_DPAD_UP, 1);
            special("→", CODE, KeyEvent.KEYCODE_DPAD_RIGHT, 1);
            rows++;
            if (page == 1) {
                String[] lines = {"! @ # $ % ^ & * ( )", "` ~ - _ = + [ ] { }",
                        "\\" + " | ; : ' \" < > / ?"};
                for (String line : lines) chars(line, line);
                special("Fn", PAGE, 2, 1.5f);
            } else {
                for (int i = 0; i < 12; i++) {
                    special("F" + (i + 1), CODE, KeyEvent.KEYCODE_F1 + i, 1);
                    if (i % 6 == 5) rows++;
                }
                special("PgUp", CODE, KeyEvent.KEYCODE_PAGE_UP, 1);
                special("PgDn", CODE, KeyEvent.KEYCODE_PAGE_DOWN, 1);
                special("Size", TOOL, 2, 1);
                special("\\", CHAR, 0, 1);
                rows++;
                special("Sym", PAGE, 1, 1.5f);
            }
            special("Home", CODE, KeyEvent.KEYCODE_MOVE_HOME, 1);
            special("End", CODE, KeyEvent.KEYCODE_MOVE_END, 1);
            special("Del", CODE, KeyEvent.KEYCODE_FORWARD_DEL, 1);
            special("⌫", CODE, KeyEvent.KEYCODE_DEL, 1.5f);
            rows++;
        }
        special(page == 0 ? "?123" : "ABC", PAGE, page == 0 ? 1 : 0, 1.5f);
        special("Ctrl", CTRL, 0, 1.2f);
        special(ar ? "EN" : "عربي", TOOL, 3, 1.2f);
        special("", TOOL, 5, 1.2f);
        add(ar ? "،" : ",", ar ? "؛" : "!");
        special("space", CHAR, 0, 4);
        add(".", ar ? "؟" : "?");
        special("⏎", ENTER, 0, 1.5f);
        rows++;
    }

    private void chars(String main, String shifted) {
        add(main, shifted);
        rows++;
    }

    private String shown(Key k) {
        return shift > 0 || (caps && k.letter) ? k.upper : k.label;
    }

    void suggest(java.util.List<String> words) {
        for (Key k : keys)
            if (k.type == SUGGEST) k.label = k.upper = k.code < words.size() ? words.get(k.code) : "";
        invalidate();
    }

    private Key special(String label, int type, int code, float weight) {
        Key k = new Key();
        k.label = k.upper = label;
        k.type = type;
        k.code = code;
        k.weight = weight;
        k.row = rows;
        keys.add(k);
        return k;
    }

    private void add(String main, String shifted) {
        String[] m = main.split(" "), u = shifted.split(" ");
        for (int i = 0; i < m.length; i++) {
            Key k = special(m[i], CHAR, 0, 1);
            k.upper = u[i];
            char c = m[i].charAt(0);
            k.letter = c >= 'a' && c <= 'z';
            k.hint = !k.letter && !k.upper.equals(k.label);
        }
    }

    void reset() {
        shift = 0;
        ctrl = alt = false;
        cancelAll();
        SharedPreferences p = Clips.prefs(getContext());
        colors = THEMES[p.getInt("theme", 0) % THEMES.length];
        scale = p.getInt("height", 100) / 100f;
        textScale = p.getInt("text", 100) / 100f;
        vibrate = p.getBoolean("vibrate", false);
        page = 0;
        build();
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int screen = getResources().getDisplayMetrics().heightPixels;
        int height = (int) Math.min(rows * (twoPages ? 50 : 44) * dp * scale, screen * 0.8f);
        setMeasuredDimension(MeasureSpec.getSize(w), height);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int w = right - left, h = bottom - top;
        float rowHeight = (float) h / rows;
        for (int r = 0; r < rows; r++) {
            float total = 0, x = 0;
            for (Key k : keys) if (k.row == r) total += k.weight;
            for (Key k : keys) {
                if (k.row != r) continue;
                float width = w * k.weight / total;
                k.box.set(x, r * rowHeight, x + width, (r + 1) * rowHeight);
                x += width;
            }
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(colors[0]);
        float gap = 2 * dp;
        for (int i = 0; i < keys.size(); i++) {
            Key k = keys.get(i);
            boolean active = (k.type == SHIFT && shift > 0) || (k.type == CAPS && caps) || (k.type == CTRL && ctrl)
                    || (k.type == ALT && alt);
            for (Key h : held) if (h == k) active = true;
            paint.setColor(active ? colors[2] : colors[1]);
            c.drawRoundRect(k.box.left + gap, k.box.top + gap, k.box.right - gap,
                    k.box.bottom - gap, 6 * dp, 6 * dp, paint);
            paint.setColor(colors[3]);
            paint.setTextSize(17 * dp * textScale);
            if (k.type == TOOL) {
                if (k.code == 1) drawList(c, k.box);
                else if (k.code == 4) drawKey(c, k.box);
                else if (k.code == 5) drawSmile(c, k.box);
            }
            String label = shown(k);
            float wide = paint.measureText(label), room = k.box.width() - 8 * dp;
            if (wide > room && wide > 0) paint.setTextSize(paint.getTextSize() * room / wide);
            c.drawText(label, k.box.centerX(),
                    k.box.centerY() + 6 * dp, paint);
            if (k.hint) {
                paint.setColor(colors[4]);
                paint.setTextSize(11 * dp * textScale);
                c.drawText(k.upper, k.box.right - 9 * dp, k.box.top + 14 * dp, paint);
            }
        }
        drawPop(c);
    }

    // Clipboard key: three bullets with lines, like a list
    private void drawList(Canvas c, RectF b) {
        float s = b.height() * 0.075f, cx = b.centerX(), cy = b.centerY();
        for (int i = -1; i <= 1; i++) {
            float y = cy + i * s * 2.2f;
            c.drawCircle(cx - 3.4f * s, y, s * 0.6f, paint);
            c.drawRoundRect(cx - 2f * s, y - s * 0.3f, cx + 3.6f * s, y + s * 0.3f, s * 0.3f, s * 0.3f, paint);
        }
    }

    // Emoji key: a smiling face drawn in the theme's text color
    private void drawSmile(Canvas c, RectF b) {
        float r = Math.min(b.width(), b.height()) * 0.26f, cx = b.centerX(), cy = b.centerY();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(r * 0.14f);
        c.drawCircle(cx, cy, r, paint);
        oval.set(cx - r * 0.55f, cy - r * 0.45f, cx + r * 0.55f, cy + r * 0.5f);
        c.drawArc(oval, 25, 130, false, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        c.drawCircle(cx - r * 0.36f, cy - r * 0.28f, r * 0.12f, paint);
        c.drawCircle(cx + r * 0.36f, cy - r * 0.28f, r * 0.12f, paint);
    }

    // Password key: a key with a round head and two teeth
    private void drawKey(Canvas c, RectF b) {
        float u = b.height() * 0.09f, cx = b.centerX() + 0.3f * u, cy = b.centerY();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(u * 0.7f);
        c.drawCircle(cx - 2.3f * u, cy, 1.4f * u, paint);
        paint.setStyle(Paint.Style.FILL);
        c.drawRect(cx - 0.9f * u, cy - 0.35f * u, cx + 3.4f * u, cy + 0.35f * u, paint);
        c.drawRect(cx + 1.9f * u, cy, cx + 2.5f * u, cy + 1.5f * u, paint);
        c.drawRect(cx + 2.9f * u, cy, cx + 3.4f * u, cy + 1.2f * u, paint);
    }

    // The bubble grows for 120 ms, then disappears. Typing never waits for it
    private void drawPop(Canvas c) {
        if (pop == null) return;
        long age = android.os.SystemClock.uptimeMillis() - popStart;
        if (age > 350) {
            pop = null;
            return;
        }
        float size = 0.7f + 0.6f * Math.min(1f, age / 120f);
        float w = Math.max(pop.box.width(), 40 * dp) * size;
        float h = pop.box.height() * size;
        float x = Math.max(w / 2, Math.min(getWidth() - w / 2, pop.box.centerX()));
        float bottom = Math.max(h, pop.box.top);
        paint.setColor(colors[2]);
        c.drawRoundRect(x - w / 2, bottom - h, x + w / 2, bottom, 10 * dp, 10 * dp, paint);
        paint.setColor(colors[3]);
        paint.setTextSize(24 * dp * size);
        c.drawText(pop.upper, x, bottom - h / 2 + 8 * dp * size, paint);
        postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int index = e.getActionIndex();
        int id = e.getPointerId(index);
        if (action == MotionEvent.ACTION_CANCEL) {
            cancelAll();
        } else if (id < MAX) {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                // Fast typing: finish earlier fingers first so letters keep their order
                for (int i = 0; i < MAX; i++) release(i, false);
                press(id, e.getX(index), e.getY(index));
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
                Key k = held[id];
                if (k != null) release(id, e.getY(index) - startY[id] > k.box.height() * 0.5f);
            }
        }
        invalidate();
        return true;
    }

    private void press(int id, float x, float y) {
        for (Key k : keys) {
            if (!k.box.contains(x, y)) continue;
            held[id] = k;
            startY[id] = y;
            if (vibrate) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (k.type == CODE) { // arrows and delete act at once and repeat
                sendCode(k.code);
                timers[id] = new Runnable() {
                    public void run() {
                        sendCode(k.code);
                        postDelayed(this, 50);
                    }
                };
                postDelayed(timers[id], 400);
            } else if (k.type == SUGGEST && !k.label.isEmpty()) { // long press: forget this word
                timers[id] = () -> {
                    held[id] = null;
                    timers[id] = null;
                    service.askForget(k.label);
                    invalidate();
                };
                postDelayed(timers[id], 500);
            } else if (k.type == CHAR && k.upper.length() > 0 && !k.upper.equals(k.label)) {
                timers[id] = () -> {
                    pop = k;
                    popStart = android.os.SystemClock.uptimeMillis();
                    release(id, true);
                    invalidate();
                };
                postDelayed(timers[id], 300);
            }
            return;
        }
    }

    private void release(int id, boolean useAlt) {
        Key k = held[id];
        if (k == null) return;
        held[id] = null;
        if (timers[id] != null) removeCallbacks(timers[id]);
        timers[id] = null;
        if (k.type == SHIFT) shift = 1 - shift;
        else if (k.type == CAPS) caps = !caps;
        else if (k.type == CTRL) ctrl = !ctrl;
        else if (k.type == ALT) alt = !alt;
        else if (k.type == PAGE) {
            page = k.code;
            build();
            requestLayout();
            service.refresh();
        }
        else if (k.type == TOOL) tool(k.code);
        else if (k.type == SUGGEST) service.pick(k.label);
        else if (k.type == ENTER) service.enter();
        else if (k.type == CHAR) {
            if (useAlt && !k.label.equals("space")) service.type(k.upper);
            else typeKey(k);
        }
    }

    private void tool(int which) {
        if (which == 0) service.openSettings();
        else if (which == 1) service.showClips();
        else if (which == 4) service.showVault();
        else if (which == 5) service.showEmoji();
        else if (which == 3) {
            SharedPreferences p = Clips.prefs(getContext());
            p.edit().putBoolean("arabic", !p.getBoolean("arabic", false)).apply();
            build();
            requestLayout();
            service.refresh();
        }
        else { // cycle 80% to 140%
            SharedPreferences p = Clips.prefs(getContext());
            int next = p.getInt("height", 100) + 20;
            if (next > 200) next = 80;
            p.edit().putInt("height", next).apply();
            scale = next / 100f;
            requestLayout();
        }
    }

    private void typeKey(Key k) {
        String text = k.label.equals("space") ? " " : shown(k);
        char c = k.label.charAt(0);
        if ((ctrl || alt) && k.letter) sendCode(KeyEvent.KEYCODE_A + (c - 'a'));
        else service.type(text);
        shift = 0;
    }

    private void sendCode(int code) {
        int meta = 0;
        if (ctrl) meta |= KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
        if (alt) meta |= KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
        if (shift > 0) meta |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
        service.key(code, meta);
        ctrl = alt = false;
    }

    private void cancelAll() {
        for (int i = 0; i < MAX; i++) {
            if (timers[i] != null) removeCallbacks(timers[i]);
            timers[i] = null;
            held[i] = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAll();
        super.onDetachedFromWindow();
    }
}
