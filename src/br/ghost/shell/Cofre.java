package br.ghost.shell;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Guarda uma chave por IA, cifrada pelo Keystore do Android, e qual IA usar. */
final class Cofre {
    static final String CLAUDE = "claude", GEMINI = "gemini";

    private static SecretKey segredo() throws Exception {
        KeyStore k = KeyStore.getInstance("AndroidKeyStore");
        k.load(null);
        if (!k.containsAlias("ghostdroid")) {
            KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            g.init(new KeyGenParameterSpec.Builder("ghostdroid",
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            g.generateKey();
        }
        return (SecretKey) k.getKey("ghostdroid", null);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("cofre", Context.MODE_PRIVATE);
    }

    static String escolhida(Context c) { return prefs(c).getString("ia", CLAUDE); }

    static void escolher(Context c, String ia) { prefs(c).edit().putString("ia", ia).apply(); }

    /** O Claude mantem os nomes antigos, para nao perder a chave ja guardada. */
    private static String sufixo(String ia) { return ia.equals(CLAUDE) ? "" : "_" + ia; }

    static void guardar(Context c, String ia, String chave) throws Exception {
        Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
        x.init(Cipher.ENCRYPT_MODE, segredo());
        byte[] cifrado = x.doFinal(chave.getBytes(StandardCharsets.UTF_8));
        prefs(c).edit()
            .putString("iv" + sufixo(ia), Base64.encodeToString(x.getIV(), Base64.NO_WRAP))
            .putString("dado" + sufixo(ia), Base64.encodeToString(cifrado, Base64.NO_WRAP)).apply();
    }

    static String ler(Context c, String ia) {
        try {
            String iv = prefs(c).getString("iv" + sufixo(ia), null),
                dado = prefs(c).getString("dado" + sufixo(ia), null);
            if (iv == null || dado == null) return "";
            Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
            x.init(Cipher.DECRYPT_MODE, segredo(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(x.doFinal(Base64.decode(dado, Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
