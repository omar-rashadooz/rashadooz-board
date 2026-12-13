package com.rashadooz.board;

import android.content.Context;

// One place for the colors, so the keyboard, its panels and the app screens always match
class Theme {
    static final int DEFAULT = 4; // Style Dark
    // background, key, pressed, text, hint, panel button
    static final int[][] ALL = {
        {0xFF111B29, 0xFF22344F, 0xFFC98B3C, 0xFFF3EBDD, 0xFFE8B06A, 0xFF2E466B}, // Navy
        {0xFF0D1117, 0xFF21262D, 0xFF238636, 0xFFE6EDF3, 0xFF8B949E, 0xFF30363D}, // Dark
        {0xFFD9DDE3, 0xFFFFFFFF, 0xFFFFC773, 0xFF111111, 0xFF666666, 0xFFFFFFFF}, // Light
        {0xFF000000, 0xFF06180A, 0xFF0F6B25, 0xFF4CFF72, 0xFF2A9D45, 0xFF0B2B12}, // Matrix
        {0xFF000000, 0xFF0A0A0A, 0xFF333333, 0xFFFFFFFF, 0xFFBBBBBB, 0xFF1E1E1E}}; // Style Dark

    static int[] get(Context c) {
        return ALL[Clips.prefs(c).getInt("theme", DEFAULT) % ALL.length];
    }
}
