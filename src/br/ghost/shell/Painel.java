package br.ghost.shell;

import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Janela flutuante: botao PARAR e pedidos de aprovacao. */
final class Painel {
    private final ServicoTela s;
    private final WindowManager wm;
    private final Handler tela = new Handler(Looper.getMainLooper());
    private LinearLayout caixa;
    private volatile CountDownLatch espera;
    private volatile String resposta;

    Painel(ServicoTela s) {
        this.s = s;
        wm = s.getSystemService(WindowManager.class);
    }

    private enum Modo { AVISO, APROVAR, RESPONDER, SUA_VEZ }

    void status(String texto) { tela.post(() -> mostrar(texto, Modo.AVISO)); }

    /** true so se o dono tocar em APROVAR. Sem resposta em 2 minutos vale como nao. */
    boolean aprovar(String texto) { return esperar(texto, Modo.APROVAR, 2) != null; }

    /** Resposta digitada pelo dono, ou null se ele nao responder. */
    String perguntar(String pergunta) { return esperar(pergunta, Modo.RESPONDER, 5); }

    /** Espera o dono fazer algo no celular e tocar em CONTINUAR. */
    boolean suaVez(String instrucao) { return esperar(instrucao, Modo.SUA_VEZ, 5) != null; }

    private String esperar(String texto, Modo modo, int minutos) {
        resposta = null;
        CountDownLatch l = new CountDownLatch(1);
        espera = l;
        tela.post(() -> mostrar(texto, modo));
        try { l.await(minutos, TimeUnit.MINUTES); } catch (InterruptedException e) { return null; }
        return resposta;
    }

    private void responder(String r) {
        resposta = r;
        CountDownLatch l = espera;
        if (l != null) l.countDown();
    }

    void cancelar() { responder(null); }

    void fechar() {
        tela.post(() -> {
            if (caixa != null) wm.removeView(caixa);
            caixa = null;
        });
    }

    private void mostrar(String texto, Modo modo) {
        if (caixa != null) wm.removeView(caixa);
        caixa = new LinearLayout(s);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setBackgroundColor(Color.argb(235, 20, 20, 20));
        caixa.setPadding(24, 16, 24, 16);
        TextView t = new TextView(s);
        t.setText(texto);
        t.setTextColor(Color.WHITE);
        t.setMaxLines(8);
        caixa.addView(t);
        EditText campo = new EditText(s);
        if (modo == Modo.RESPONDER) {
            campo.setHint("Sua resposta");
            campo.setTextColor(Color.WHITE);
            campo.setHintTextColor(Color.GRAY);
            caixa.addView(campo);
        }
        LinearLayout linha = new LinearLayout(s);
        if (modo == Modo.APROVAR) {
            linha.addView(botao("APROVAR", v -> responder("sim")));
            linha.addView(botao("NEGAR", v -> responder(null)));
        }
        if (modo == Modo.RESPONDER)
            linha.addView(botao("RESPONDER", v -> responder(campo.getText().toString())));
        if (modo == Modo.SUA_VEZ)
            linha.addView(botao("CONTINUAR", v -> responder("sim")));
        linha.addView(botao("PARAR", v -> { Agente.parar(); fechar(); }));
        caixa.addView(linha);
        // So a pergunta precisa receber o teclado.
        int foco = modo == Modo.RESPONDER ? WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, foco, PixelFormat.TRANSLUCENT);
        // No alto quando o dono vai digitar, para nao cobrir teclado nem botoes.
        p.gravity = modo == Modo.AVISO || modo == Modo.APROVAR ? Gravity.BOTTOM : Gravity.TOP;
        wm.addView(caixa, p);
    }

    private Button botao(String nome, View.OnClickListener ao) {
        Button b = new Button(s);
        b.setText(nome);
        b.setOnClickListener(ao);
        // Impede que outro app cubra o botao e roube o toque.
        b.setFilterTouchesWhenObscured(true);
        return b;
    }
}
