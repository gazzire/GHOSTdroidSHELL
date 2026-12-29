package br.ghost.shell;

import java.util.HashMap;
import java.util.Map;

/** Percebe quando o agente insiste na mesma acao sobre a mesma tela. Java puro. */
public final class Repeticao {
    public enum Nivel { LIVRE, AVISAR, PARAR }

    private final Map<String, Integer> vezes = new HashMap<>();

    public Nivel ver(String acao, String tela) {
        // Relogios mudam sozinhos e esconderiam a repeticao.
        String chave = acao + "\n" + tela.replaceAll("\\d{1,2}:\\d{2}(:\\d{2})?", "h");
        int n = vezes.merge(chave, 1, Integer::sum);
        return n >= 5 ? Nivel.PARAR : n >= 3 ? Nivel.AVISAR : Nivel.LIVRE;
    }
}
