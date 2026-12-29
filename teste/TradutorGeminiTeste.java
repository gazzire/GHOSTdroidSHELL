import br.ghost.shell.TradutorGemini;
import org.json.JSONArray;
import org.json.JSONObject;

public class TradutorGeminiTeste {
    static int feitos;

    static void ver(Object esperado, Object veio) {
        if (!esperado.equals(veio)) throw new AssertionError("esperado " + esperado + ", veio " + veio);
        feitos++;
    }

    static JSONObject o(Object... pares) throws Exception {
        JSONObject x = new JSONObject();
        for (int i = 0; i < pares.length; i += 2) x.put((String) pares[i], pares[i + 1]);
        return x;
    }

    static JSONArray a(Object... itens) {
        JSONArray x = new JSONArray();
        for (Object i : itens) x.put(i);
        return x;
    }

    public static void main(String[] args) throws Exception {
        JSONObject pensamento = o("type", "thought", "signature", "abc");
        JSONObject c1 = o("type", "function_call", "id", "1", "name", "tocar", "arguments", o("id", "3"));
        JSONObject c2 = o("type", "function_call", "id", "2", "name", "voltar");
        JSONObject r = TradutorGemini.resposta(o("status", "requires_action", "steps", a(pensamento, c1, c2)));
        ver("tool_use", r.getString("stop_reason"));
        JSONArray conteudo = r.getJSONArray("content");
        ver(2, conteudo.length());
        ver("tocar", conteudo.getJSONObject(1).getString("name"));

        JSONArray ferramentas = a(o("name", "tocar", "description", "d",
            "input_schema", o("properties", o(), "required", a())));
        JSONArray mensagens = a(
            o("role", "user", "content", a(o("type", "text", "text", "abra"))),
            o("role", "assistant", "content", conteudo),
            o("role", "user", "content", a(o("type", "tool_result", "tool_use_id", "1", "content", "Feito."))));
        JSONObject p = TradutorGemini.pedido("m", "s", ferramentas, mensagens);
        ver("function", p.getJSONArray("tools").getJSONObject(0).getString("type"));
        JSONArray e = p.getJSONArray("input");
        ver(6, e.length());
        ver("user_input", e.getJSONObject(0).getString("type"));
        ver(pensamento, e.getJSONObject(1));
        ver("1", e.getJSONObject(4).getString("call_id"));
        ver("tocar", e.getJSONObject(4).getString("name"));
        ver("2", e.getJSONObject(5).getString("call_id"));

        JSONObject fim = TradutorGemini.resposta(o("status", "completed", "steps",
            a(o("type", "model_output", "content", a(o("type", "text", "text", "pronto"))))));
        ver("end_turn", fim.getString("stop_reason"));
        ver("pronto", fim.getJSONArray("content").getJSONObject(1).getString("text"));
        ver("failed", TradutorGemini.resposta(o("status", "failed")).getString("stop_reason"));
        System.out.println("TradutorGemini: " + feitos + " testes OK");
    }
}
