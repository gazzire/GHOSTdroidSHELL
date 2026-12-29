package br.ghost.shell;

import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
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
    private volatile boolean aprovado;

    Painel(ServicoTela s) {
        this.s = s;
        wm = s.getSystemService(WindowManager.class);
    }

    void status(String texto) { tela.post(() -> mostrar(texto, false)); }

    /** Trava o agente ate o dono responder. Sem resposta em 2 minutos vale como nao. */
    boolean perguntar(String texto) {
        aprovado = false;
        CountDownLatch l = new CountDownLatch(1);
        espera = l;
        tela.post(() -> mostrar(texto, true));
        try { l.await(2, TimeUnit.MINUTES); } catch (InterruptedException e) { return false; }
        return aprovado;
    }

    void cancelar() {
        aprovado = false;
        CountDownLatch l = espera;
        if (l != null) l.countDown();
    }

    void fechar() {
        tela.post(() -> {
            if (caixa != null) wm.removeView(caixa);
            caixa = null;
        });
    }

    private void mostrar(String texto, boolean pedeOk) {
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
        LinearLayout linha = new LinearLayout(s);
        if (pedeOk) {
            linha.addView(botao("APROVAR", v -> { aprovado = true; espera.countDown(); }));
            linha.addView(botao("NEGAR", v -> espera.countDown()));
        }
        linha.addView(botao("PARAR", v -> { Agente.parar(); fechar(); }));
        caixa.addView(linha);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM;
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
