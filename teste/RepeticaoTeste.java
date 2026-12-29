import br.ghost.shell.Repeticao;
import br.ghost.shell.Repeticao.Nivel;

public class RepeticaoTeste {
    static void ver(Nivel esperado, Nivel veio) {
        if (veio != esperado) throw new AssertionError("esperado " + esperado + ", veio " + veio);
    }

    public static void main(String[] args) {
        Repeticao r = new Repeticao();
        ver(Nivel.LIVRE, r.ver("tocar|1", "tela 10:01"));
        ver(Nivel.LIVRE, r.ver("tocar|1", "tela 10:02"));
        ver(Nivel.AVISAR, r.ver("tocar|1", "tela 10:03"));
        ver(Nivel.LIVRE, r.ver("tocar|2", "tela 10:03"));
        ver(Nivel.LIVRE, r.ver("tocar|1", "outra tela"));
        ver(Nivel.AVISAR, r.ver("tocar|1", "tela 10:04"));
        ver(Nivel.PARAR, r.ver("tocar|1", "tela 10:05"));
        System.out.println("Repeticao: 7 testes OK");
    }
}
