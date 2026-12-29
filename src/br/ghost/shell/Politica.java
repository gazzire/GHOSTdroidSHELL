package br.ghost.shell;

import java.text.Normalizer;
import java.util.regex.Pattern;

/** Decide o que precisa da aprovacao do dono. Java puro, testado em teste/PoliticaTeste.java. */
public final class Politica {
    private static final Pattern PALAVRAS = Pattern.compile(
        "\\b(enviar|envia|send|pagar|pague|pay|pix|transferir|comprar|buy|finalizar|confirmar|confirm"
        + "|apagar|excluir|deletar|delete|remover|remove|limpar|formatar|redefinir|instalar|install"
        + "|desinstalar|publicar|postar|post|compartilhar|share|assinar|aceitar|concordo|permitir|allow"
        + "|autorizar|ligar|call|bloquear|sair|logout|ok|sim|continuar)\\b");

    private static final Pattern BUSCA = Pattern.compile("pesquis|busc|procur|search|url|endereco");

    private static final String[] PACOTES = {
        "com.android.settings", "permissioncontroller", "packageinstaller", "com.android.vending",
        "bank", "banco", "nubank", "itau", "bradesco", "santander", "caixa", "picpay", "mercadopago"
    };

    static String simples(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    /** true quando a acao so pode acontecer depois do OK do dono. */
    public static boolean precisaAprovar(String acao, String rotulo, String pacote, boolean iaDisseSensivel) {
        if (iaDisseSensivel) return true;
        boolean toque = acao.equals("tocar") || acao.equals("toque_longo");
        // Enter pode enviar mensagem: so passa direto em campo de busca ou endereco.
        if (acao.equals("enter") && !BUSCA.matcher(simples(rotulo)).find()) return true;
        if (!toque && !acao.equals("escrever") && !acao.equals("enter")) return false;
        String p = simples(pacote);
        for (String alvo : PACOTES) if (p.contains(alvo)) return true;
        if (acao.equals("escrever")) return false;
        // Botao sem nome: nao da para saber o que faz, entao pergunta.
        String r = simples(rotulo).trim();
        return r.isEmpty() || PALAVRAS.matcher(r).find();
    }
}
