package br.ghost.shell;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

/** Tela unica: chave, pedido (texto ou voz), executar, parar e registro. */
public class MainActivity extends Activity {
    private EditText chave, pedido;
    private TextView registro;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(32, 32, 32, 32);
        l.setFitsSystemWindows(true);

        chave = campo(l, "Chave da API do Claude");
        chave.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        botao(l, "Guardar chave", v -> guardar());
        botao(l, "Ligar acessibilidade", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        pedido = campo(l, "O que devo fazer?");
        botao(l, "Falar", v -> ouvir());
        botao(l, "Executar", v -> executar());
        botao(l, "Parar", v -> Agente.parar());
        botao(l, "Atualizar registro", v -> registro.setText(Registro.ler(this)));
        registro = new TextView(this);
        l.addView(registro);

        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
    }

    @Override protected void onResume() {
        super.onResume();
        registro.setText(Registro.ler(this));
    }

    private EditText campo(LinearLayout l, String dica) {
        EditText e = new EditText(this);
        e.setHint(dica);
        l.addView(e);
        return e;
    }

    private void botao(LinearLayout l, String nome, View.OnClickListener ao) {
        Button b = new Button(this);
        b.setText(nome);
        b.setOnClickListener(ao);
        l.addView(b);
    }

    private void aviso(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    private void guardar() {
        try {
            Cofre.guardar(this, chave.getText().toString().trim());
            chave.setText("");
            aviso("Chave guardada");
        } catch (Exception e) {
            aviso("Nao consegui guardar: " + e.getMessage());
        }
    }

    private void ouvir() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        try { startActivityForResult(i, 1); }
        catch (Exception e) { aviso("Este aparelho nao tem reconhecimento de voz"); }
    }

    /** A voz so preenche o campo; o dono confere e toca em Executar. */
    @Override protected void onActivityResult(int codigo, int resultado, Intent dados) {
        if (codigo != 1 || resultado != RESULT_OK || dados == null) return;
        ArrayList<String> frases = dados.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (frases != null && !frases.isEmpty()) pedido.setText(frases.get(0));
    }

    private void executar() {
        String k = Cofre.ler(this), p = pedido.getText().toString().trim();
        if (k.isEmpty()) aviso("Guarde a chave da API primeiro");
        else if (ServicoTela.atual == null) aviso("Ligue a acessibilidade do GHOSTdroid SHELL");
        else if (!p.isEmpty()) Agente.iniciar(ServicoTela.atual, k, p);
    }
}
