package br.ghost.shell;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Chamada direta a Interactions API do Gemini, sem guardar a conversa no Google. */
final class Gemini {
    static final String MODELO = "gemini-3.8-flash";

    static JSONObject pedir(String chave, JSONArray mensagens) throws IOException, JSONException {
        byte[] dados = TradutorGemini.pedido(MODELO, Claude.SISTEMA, Claude.ferramentas(), mensagens)
            .toString().getBytes(StandardCharsets.UTF_8);
        for (int tentativa = 1; ; tentativa++) {
            HttpURLConnection c = (HttpURLConnection)
                new URL("https://generativelanguage.googleapis.com/v1beta/interactions").openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(180000);
            c.setDoOutput(true);
            c.setRequestProperty("content-type", "application/json");
            c.setRequestProperty("x-goog-api-key", chave);
            try {
                try (OutputStream o = c.getOutputStream()) { o.write(dados); }
                int codigo = c.getResponseCode();
                if (codigo == 200)
                    return TradutorGemini.resposta(new JSONObject(Claude.texto(c.getInputStream())));
                if ((codigo == 429 || codigo >= 500) && tentativa < 3) {
                    try { Thread.sleep(3000L * tentativa); }
                    catch (InterruptedException e) { throw new IOException("parado"); }
                    continue;
                }
                throw new IOException("API " + codigo + ": " + Claude.texto(c.getErrorStream()));
            } finally {
                c.disconnect();
            }
        }
    }
}
