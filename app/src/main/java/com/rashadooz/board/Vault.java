package com.rashadooz.board;

import android.content.Context;
import android.os.SystemClock;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import java.util.ArrayList;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONArray;

// Entries are {platform, user, password}, encrypted with a key held by Android Keystore
class Vault {
    private static long until;

    static void unlock() { until = SystemClock.elapsedRealtime() + 120_000; }
    static boolean unlocked() { return SystemClock.elapsedRealtime() < until; }

    private static SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (!store.containsAlias("vault")) {
            KeyGenerator gen = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder("vault",
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            gen.generateKey();
        }
        return (SecretKey) store.getKey("vault", null);
    }

    static ArrayList<String[]> load(Context c) {
        ArrayList<String[]> list = new ArrayList<>();
        String saved = Clips.prefs(c).getString("vault", null);
        if (saved == null) return list;
        try {
            String[] part = saved.split(":");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(),
                    new GCMParameterSpec(128, Base64.decode(part[0], Base64.NO_WRAP)));
            JSONArray a = new JSONArray(new String(
                    cipher.doFinal(Base64.decode(part[1], Base64.NO_WRAP)), "UTF-8"));
            for (int i = 0; i < a.length(); i++) {
                JSONArray e = a.getJSONArray(i);
                list.add(new String[]{e.getString(0), e.getString(1), e.getString(2)});
            }
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read the vault", e);
        }
        return list;
    }

    static void save(Context c, ArrayList<String[]> list) {
        try {
            JSONArray a = new JSONArray();
            for (String[] e : list) a.put(new JSONArray().put(e[0]).put(e[1]).put(e[2]));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());
            byte[] data = cipher.doFinal(a.toString().getBytes("UTF-8"));
            Clips.prefs(c).edit().putString("vault",
                    Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":"
                    + Base64.encodeToString(data, Base64.NO_WRAP)).apply();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot save the vault", e);
        }
    }
}
