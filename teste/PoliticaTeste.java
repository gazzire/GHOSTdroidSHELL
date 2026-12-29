import br.ghost.shell.Politica;

public class PoliticaTeste {
    static int falhas = 0;

    static void ver(boolean esperado, String acao, String rotulo, String pacote, boolean ia) {
        if (Politica.precisaAprovar(acao, rotulo, pacote, ia) != esperado) {
            falhas++;
            System.out.println("FALHOU: " + acao + " / " + rotulo + " / " + pacote);
        }
    }

    public static void main(String[] args) {
        ver(true, "tocar", "Enviar", "com.whatsapp", false);
        ver(true, "tocar", "EXCLUIR conversa", "com.whatsapp", false);
        ver(true, "tocar", "Pagar com Pix", "app.loja", false);
        ver(true, "tocar", "", "app.qualquer", false);
        ver(true, "tocar", "Ajuda", "com.nu.production.nubank", false);
        ver(true, "escrever", "Mensagem", "com.android.settings", false);
        ver(true, "rolar", "", "app.qualquer", true);
        ver(false, "tocar", "Pesquisar", "com.whatsapp", false);
        ver(false, "tocar", "Postagens salvas", "app.qualquer", false);
        ver(false, "escrever", "Mensagem", "com.whatsapp", false);
        ver(false, "rolar", "", "com.android.settings", false);
        ver(true, "toque_longo", "Apagar", "app.qualquer", false);
        ver(true, "enter", "Mensagem", "com.whatsapp", false);
        ver(true, "enter", "", "app.qualquer", false);
        ver(false, "enter", "Pesquisar no YouTube", "com.google.android.youtube", false);
        ver(false, "esperar", "", "com.android.settings", false);
        System.out.println(falhas == 0 ? "Politica: 16 testes OK" : falhas + " falha(s)");
        System.exit(falhas);
    }
}
