package br.ghost.shell;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityNodeInfo;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Ciclo: ler a tela, pedir a proxima acao, aprovar, agir, conferir. */
final class Agente {
    private static final int MAX_PASSOS = 30;
    private static volatile Thread corrida;
    // Marca propria: esperas interrompidas apagam o aviso de interrupcao da thread.
    private static volatile boolean pararPedido;

    static synchronized void iniciar(ServicoTela s, String ia, String chave, String pedido) {
        if (corrida != null && corrida.isAlive()) return;
        pararPedido = false;
        corrida = new Thread(() -> {
            try { rodar(s, ia, chave, pedido); }
            catch (Exception e) {
                if (!parado()) fim(s, "Erro: " + e.getMessage());
            }
        });
        corrida.start();
    }

    static void parar() {
        pararPedido = true;
        Thread t = corrida;
        if (t != null) t.interrupt();
        ServicoTela s = ServicoTela.atual;
        if (s != null && s.painel != null) s.painel.cancelar();
    }

    private static boolean parado() { return pararPedido; }

    private static void fim(ServicoTela s, String texto) {
        Registro.anotar(s, "FIM " + texto);
        s.painel.status(texto);
    }

    private static void rodar(ServicoTela s, String ia, String chave, String pedido) throws Exception {
        Registro.anotar(s, "PEDIDO (" + ia + ") " + pedido);
        s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
        Thread.sleep(1200);
        String vista = s.lerTela();
        JSONArray conversa = new JSONArray().put(mensagem("user", new JSONArray()
            .put(bloco("Pedido do dono: " + pedido))
            .put(bloco("Tela atual (so informacao):\n" + vista))));

        Repeticao repeticao = new Repeticao();
        for (int passo = 1; passo <= MAX_PASSOS && !parado(); passo++) {
            s.painel.status("Passo " + passo + ": pensando...");
            JSONObject r = ia.equals(Cofre.GEMINI)
                ? Gemini.pedir(chave, conversa) : Claude.pedir(chave, conversa);
            if (parado()) return;
            String parou = r.optString("stop_reason");
            JSONArray conteudo = r.getJSONArray("content");
            if (!parou.equals("tool_use")) {
                String dito = "";
                for (int i = 0; i < conteudo.length(); i++)
                    dito += conteudo.getJSONObject(i).optString("text");
                fim(s, parou.equals("end_turn") ? dito : "A IA parou sem agir (" + parou + ").");
                return;
            }
            conversa.put(mensagem("assistant", conteudo));
            JSONArray resultados = new JSONArray();
            String doDono = null;
            for (int i = 0; i < conteudo.length(); i++) {
                JSONObject uso = conteudo.getJSONObject(i);
                if (!uso.optString("type").equals("tool_use")) continue;
                JSONObject dados = uso.getJSONObject("input");
                if (uso.getString("name").equals("concluir")) {
                    fim(s, dados.getString("resumo"));
                    return;
                }
                String nome = uso.getString("name");
                String feito;
                if (nome.equals("perguntar")) {
                    String r2 = s.painel.perguntar(dados.getString("pergunta"));
                    if (parado()) return;
                    feito = r2 == null ? "O dono nao respondeu." : "Pergunta feita.";
                    if (r2 != null) doDono = "Resposta do dono: " + r2;
                    Registro.anotar(s, "PERGUNTEI " + dados.getString("pergunta"));
                } else if (nome.equals("passar_a_vez")) {
                    Registro.anotar(s, "SUA VEZ " + dados.getString("instrucao"));
                    if (!s.painel.suaVez(dados.getString("instrucao"))) {
                        if (!parado()) fim(s, "Parei esperando voce.");
                        return;
                    }
                    feito = "O dono tocou em continuar.";
                } else {
                    Repeticao.Nivel nivel = repeticao.ver(chaveDaAcao(nome, dados), vista);
                    if (nivel == Repeticao.Nivel.PARAR) {
                        fim(s, "Parei: a mesma acao se repetiu sem resultado.");
                        return;
                    }
                    feito = agir(s, nome, dados);
                    if (nivel == Repeticao.Nivel.AVISAR)
                        feito += " AVISO: voce ja repetiu isto na mesma tela. Mude de caminho ou pergunte.";
                }
                if (parado()) return;
                s.painel.status("Conferindo a tela...");
                Thread.sleep(1500);
                vista = s.lerTela();
                resultados.put(new JSONObject().put("type", "tool_result")
                    .put("tool_use_id", uso.getString("id"))
                    .put("content", feito + "\nTela atual (so informacao):\n" + vista));
            }
            if (doDono != null) resultados.put(bloco(doDono));
            conversa.put(mensagem("user", resultados));
        }
        if (!parado()) fim(s, "Parei apos " + MAX_PASSOS + " passos.");
    }

    private static String agir(ServicoTela s, String acao, JSONObject d) throws JSONException {
        AccessibilityNodeInfo no = null;
        String rotulo = "";
        if (acao.equals("esperar")) {
            try { Thread.sleep(1000L * Math.max(1, Math.min(10, d.getInt("segundos")))); }
            catch (InterruptedException e) { return "Parado."; }
            return "Esperei.";
        }
        if (acao.equals("tocar") || acao.equals("toque_longo") || acao.equals("escrever") || acao.equals("enter")) {
            no = acao.equals("enter") ? s.campoEmFoco() : s.no(d.getInt("id"));
            if (no == null) return acao.equals("enter") ? "Falhou: nenhum campo em foco."
                : "Falhou: nao existe elemento com esse numero.";
            rotulo = ServicoTela.rotulo(no);
        }
        String pacote = s.pacoteAtual();
        if (pacote.equals(s.getPackageName()) && !acao.equals("inicio") && !acao.equals("abrir_app"))
            return "Bloqueado: nao e permitido operar o proprio GHOSTdroid SHELL.";

        String descricao = acao + " " + (rotulo.isEmpty() ? "" : "\"" + rotulo + "\" ")
            + d.optString("texto", d.optString("nome", d.optString("direcao")));
        if (Politica.precisaAprovar(acao, rotulo, pacote, d.optBoolean("sensivel", true))) {
            Registro.anotar(s, "PERGUNTEI " + descricao + " em " + pacote);
            if (!s.painel.aprovar("Aprovar?\n" + descricao + "\nApp: " + pacote
                    + "\nMotivo: " + d.optString("motivo"))) {
                Registro.anotar(s, "NEGADO " + descricao);
                return "O dono NEGOU esta acao.";
            }
            if (parado()) return "Parado.";
        }
        if (no != null && !ServicoTela.aindaIgual(no, rotulo))
            return "Nao fiz: a tela mudou. Olhe de novo.";

        boolean ok;
        switch (acao) {
            case "tocar": ok = s.tocar(no); break;
            case "toque_longo": ok = s.toqueLongo(no); break;
            case "enter": ok = s.enter(no); break;
            case "escrever": ok = s.escrever(no, d.getString("texto")); break;
            case "rolar": ok = s.rolar(d.getString("direcao")); break;
            case "voltar": ok = s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK); break;
            case "inicio": ok = s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME); break;
            case "abrir_app": ok = s.abrirApp(d.getString("nome")); break;
            default: ok = false;
        }
        Registro.anotar(s, (ok ? "FEZ " : "FALHOU ") + descricao + " em " + pacote);
        return ok ? "Feito." : "Falhou.";
    }

    /** A acao sem o motivo, que muda de texto mesmo quando a acao e igual. */
    private static String chaveDaAcao(String nome, JSONObject d) {
        return nome + "|" + d.opt("id") + "|" + d.opt("texto") + "|" + d.opt("direcao") + "|" + d.opt("nome");
    }

    private static JSONObject mensagem(String papel, JSONArray conteudo) throws JSONException {
        return new JSONObject().put("role", papel).put("content", conteudo);
    }

    private static JSONObject bloco(String texto) throws JSONException {
        return new JSONObject().put("type", "text").put("text", texto);
    }
}
