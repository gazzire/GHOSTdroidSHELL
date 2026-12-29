package br.ghost.shell;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Historico do que a IA fez, guardado so no aparelho. */
final class Registro {
    private static final String ARQUIVO = "registro.txt";

    static synchronized void anotar(Context c, String linha) {
        String hora = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.ROOT).format(new Date());
        boolean recomecar = new File(c.getFilesDir(), ARQUIVO).length() > 200_000;
        try (FileOutputStream o = c.openFileOutput(ARQUIVO, recomecar ? 0 : Context.MODE_APPEND)) {
            o.write((hora + " " + linha.replace('\n', ' ') + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignorado) { }
    }

    static synchronized String ler(Context c) {
        try {
            byte[] b = Files.readAllBytes(new File(c.getFilesDir(), ARQUIVO).toPath());
            return new String(b, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "(sem registro)";
        }
    }
}
