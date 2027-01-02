package io.rudycity.tvbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Dedicated preferences store for MCP & RTunnel settings, kept separate from browser profiles.
 * Custom bearer secrets are encrypted with an Android Keystore AES-256-GCM key (API 23+).
 */
final class McpSettingsStore {
    private static final String PREFS_NAME = "mcp_settings";
    private static final String KEY_TOKEN_ENC = "custom_token_gcm";
    private static final String KEY_KEEP_ALIVE = "keep_alive_on_pause";
    private static final String KEY_AUTO_TUNNEL = "auto_start_tunnel";
    private static final String KEYSTORE_ALIAS = "rudy_mcp_secret_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    private final SharedPreferences prefs;

    McpSettingsStore(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    boolean supportsEncryptedSecrets() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M;
    }

    boolean hasCustomToken() {
        return supportsEncryptedSecrets() && !prefs.getString(KEY_TOKEN_ENC, "").isEmpty();
    }

    /** Returns the saved custom token, or "" when unset or unreadable (fail closed). */
    String customToken() {
        if (!supportsEncryptedSecrets()) return "";
        String encoded = prefs.getString(KEY_TOKEN_ENC, "");
        if (encoded.isEmpty()) return "";
        try {
            byte[] combined = Base64.decode(encoded, Base64.NO_WRAP);
            if (combined.length <= GCM_IV_BYTES) {
                clearCustomToken();
                return "";
            }
            byte[] iv = new byte[GCM_IV_BYTES];
            byte[] ciphertext = new byte[combined.length - GCM_IV_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_BYTES);
            System.arraycopy(combined, GCM_IV_BYTES, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            String value = new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
            String normalized = McpConfigPolicy.normalizeToken(value);
            if (normalized == null || normalized.isEmpty()) {
                clearCustomToken();
                return "";
            }
            return normalized;
        } catch (Exception unreadable) {
            clearCustomToken();
            return "";
        }
    }

    /** Encrypts and stores a validated token, or clears it when blank. Returns false on failure. */
    boolean saveCustomToken(String rawInput) {
        String normalized = McpConfigPolicy.normalizeToken(rawInput);
        if (normalized == null) return false;
        if (normalized.isEmpty()) {
            clearCustomToken();
            return true;
        }
        if (!supportsEncryptedSecrets()) return false;
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(normalized.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            prefs.edit().putString(KEY_TOKEN_ENC, Base64.encodeToString(combined, Base64.NO_WRAP)).apply();
            return true;
        } catch (Exception failed) {
            return false;
        }
    }

    void clearCustomToken() {
        prefs.edit().remove(KEY_TOKEN_ENC).apply();
    }

    boolean keepAliveOnPause() {
        return prefs.getBoolean(KEY_KEEP_ALIVE, true);
    }

    void setKeepAliveOnPause(boolean enabled) {
        prefs.edit().putBoolean(KEY_KEEP_ALIVE, enabled).apply();
    }

    boolean autoStartTunnel() {
        return prefs.getBoolean(KEY_AUTO_TUNNEL, false);
    }

    void setAutoStartTunnel(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_TUNNEL, enabled).apply();
    }

    private SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEYSTORE_ALIAS)) {
            KeyStore.Entry entry = ks.getEntry(KEYSTORE_ALIAS, null);
            if (entry instanceof KeyStore.SecretKeyEntry) {
                return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
            }
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }
}
