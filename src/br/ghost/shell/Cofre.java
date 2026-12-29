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

/** Guarda a chave da API cifrada pelo Keystore do Android. */
final class Cofre {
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

    static void guardar(Context c, String chave) throws Exception {
        Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
        x.init(Cipher.ENCRYPT_MODE, segredo());
        byte[] cifrado = x.doFinal(chave.getBytes(StandardCharsets.UTF_8));
        prefs(c).edit()
            .putString("iv", Base64.encodeToString(x.getIV(), Base64.NO_WRAP))
            .putString("dado", Base64.encodeToString(cifrado, Base64.NO_WRAP)).apply();
    }

    static String ler(Context c) {
        try {
            String iv = prefs(c).getString("iv", null), dado = prefs(c).getString("dado", null);
            if (iv == null || dado == null) return "";
            Cipher x = Cipher.getInstance("AES/GCM/NoPadding");
            x.init(Cipher.DECRYPT_MODE, segredo(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(x.doFinal(Base64.decode(dado, Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
