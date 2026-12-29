package br.ghost.shell;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Converte a conversa do agente (formato do Claude) para a Interactions API do Gemini e a
 * resposta de volta. Java puro: nao usa rede nem Android.
 */
public final class TradutorGemini {
    /** Bloco que guarda os passos do modelo exatamente como vieram, para reenviar. */
    private static final String PASSOS = "gemini_steps";

    public static JSONObject pedido(String modelo, String sistema, JSONArray ferramentas, JSONArray mensagens)
            throws JSONException {
        JSONArray tools = new JSONArray();
        for (int i = 0; i < ferramentas.length(); i++) {
            JSONObject f = ferramentas.getJSONObject(i);
            JSONObject esquema = f.getJSONObject("input_schema");
            tools.put(new JSONObject().put("type", "function")
                .put("name", f.getString("name"))
                .put("description", f.getString("description"))
                .put("parameters", new JSONObject().put("type", "object")
                    .put("properties", esquema.getJSONObject("properties"))
                    .put("required", esquema.getJSONArray("required"))));
        }
        return new JSONObject().put("model", modelo).put("store", false)
            .put("system_instruction", sistema)
            .put("generation_config", new JSONObject().put("thinking_level", "medium"))
            .put("tools", tools)
            .put("input", entrada(mensagens));
    }

    private static JSONArray entrada(JSONArray mensagens) throws JSONException {
        JSONArray entrada = new JSONArray();
        Map<String, String> pendentes = new LinkedHashMap<>();
        Map<String, String> nomes = new HashMap<>();
        for (int m = 0; m < mensagens.length(); m++) {
            JSONObject msg = mensagens.getJSONObject(m);
            JSONArray blocos = msg.getJSONArray("content");
            if (msg.getString("role").equals("assistant")) {
                for (int i = 0; i < blocos.length(); i++) {
                    JSONObject b = blocos.getJSONObject(i);
                    if (!b.optString("type").equals(PASSOS)) continue;
                    JSONArray passos = b.getJSONArray("steps");
                    for (int p = 0; p < passos.length(); p++) {
                        JSONObject passo = passos.getJSONObject(p);
                        entrada.put(passo);
                        if (passo.optString("type").equals("function_call")) {
                            pendentes.put(passo.getString("id"), passo.getString("name"));
                            nomes.put(passo.getString("id"), passo.getString("name"));
                        }
                    }
                }
                continue;
            }
            JSONArray textos = new JSONArray();
            for (int i = 0; i < blocos.length(); i++) {
                JSONObject b = blocos.getJSONObject(i);
                if (b.optString("type").equals("tool_result")) {
                    String id = b.getString("tool_use_id");
                    pendentes.remove(id);
                    entrada.put(resultado(nomes.get(id), id, b.getString("content")));
                } else {
                    textos.put(new JSONObject().put("type", "text").put("text", b.getString("text")));
                }
            }
            // O agente faz so a primeira acao; as outras chamadas precisam de resposta mesmo assim.
            for (Map.Entry<String, String> e : pendentes.entrySet())
                entrada.put(resultado(e.getValue(), e.getKey(), "Nao executei: uma acao por vez."));
            pendentes.clear();
            if (textos.length() > 0)
                entrada.put(new JSONObject().put("type", "user_input").put("content", textos));
        }
        return entrada;
    }

    private static JSONObject resultado(String nome, String id, String texto) throws JSONException {
        return new JSONObject().put("type", "function_result").put("name", nome).put("call_id", id)
            .put("result", new JSONArray().put(new JSONObject().put("type", "text").put("text", texto)));
    }

    /** Devolve {stop_reason, content} como o Claude devolveria, com no maximo uma acao. */
    public static JSONObject resposta(JSONObject r) throws JSONException {
        JSONArray passos = r.optJSONArray("steps");
        JSONArray guardados = new JSONArray();
        JSONObject chamada = null;
        StringBuilder dito = new StringBuilder();
        for (int i = 0; passos != null && i < passos.length(); i++) {
            JSONObject p = passos.getJSONObject(i);
            String tipo = p.optString("type");
            if (tipo.equals("user_input") || tipo.equals("system_input") || tipo.equals("function_result"))
                continue;
            guardados.put(p);
            if (tipo.equals("function_call") && chamada == null) chamada = p;
            JSONArray partes = tipo.equals("model_output") ? p.optJSONArray("content") : null;
            for (int j = 0; partes != null && j < partes.length(); j++)
                dito.append(partes.getJSONObject(j).optString("text"));
        }
        JSONArray conteudo = new JSONArray()
            .put(new JSONObject().put("type", PASSOS).put("steps", guardados));
        if (chamada != null) {
            JSONObject dados = chamada.optJSONObject("arguments");
            conteudo.put(new JSONObject().put("type", "tool_use")
                .put("id", chamada.getString("id")).put("name", chamada.getString("name"))
                .put("input", dados == null ? new JSONObject() : dados));
            return new JSONObject().put("stop_reason", "tool_use").put("content", conteudo);
        }
        conteudo.put(new JSONObject().put("type", "text").put("text", dito.toString()));
        String status = r.optString("status");
        boolean terminou = status.equals("completed") && dito.length() > 0;
        return new JSONObject().put("stop_reason", terminou ? "end_turn" : status).put("content", conteudo);
    }
}
