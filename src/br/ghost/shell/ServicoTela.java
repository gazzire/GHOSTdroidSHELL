package br.ghost.shell;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

/** Olhos e maos: le a tela e executa toques, digitacao e rolagem. */
public class ServicoTela extends AccessibilityService {
    static volatile ServicoTela atual;
    Painel painel;
    private final List<AccessibilityNodeInfo> nos = new ArrayList<>();

    @Override protected void onServiceConnected() {
        atual = this;
        painel = new Painel(this);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { Agente.parar(); }

    @Override public boolean onUnbind(Intent i) {
        Agente.parar();
        if (painel != null) painel.fechar();
        atual = null;
        return super.onUnbind(i);
    }

    String pacoteAtual() {
        AccessibilityNodeInfo r = getRootInActiveWindow();
        return r == null || r.getPackageName() == null ? "" : r.getPackageName().toString();
    }

    /** Tela em texto, uma linha por elemento, com um numero para a IA apontar. */
    synchronized String lerTela() {
        nos.clear();
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null) return "(tela vazia ou protegida)";
        StringBuilder s = new StringBuilder("app: " + raiz.getPackageName() + "\n");
        varrer(raiz, s, 0);
        return s.toString();
    }

    private void varrer(AccessibilityNodeInfo n, StringBuilder s, int fundo) {
        if (n == null || fundo > 40 || nos.size() >= 250) return;
        String texto = rotuloProprio(n);
        boolean usavel = n.isClickable() || n.isEditable() || n.isScrollable() || n.isCheckable();
        if (n.isVisibleToUser() && (usavel || !texto.isEmpty())) {
            s.append('[').append(nos.size()).append("] ").append(tipo(n));
            String t = texto.isEmpty() && usavel ? rotulo(n) : texto;
            if (!t.isEmpty()) s.append(" \"").append(cortar(t, 160)).append('"');
            if (n.isClickable()) s.append(" (tocavel)");
            if (n.isEditable()) s.append(" (campo)");
            if (n.isScrollable()) s.append(" (rola)");
            if (n.isCheckable()) s.append(n.isChecked() ? " (marcado)" : " (desmarcado)");
            s.append('\n');
            nos.add(n);
        }
        for (int i = 0; i < n.getChildCount(); i++) varrer(n.getChild(i), s, fundo + 1);
    }

    private static String tipo(AccessibilityNodeInfo n) {
        String c = String.valueOf(n.getClassName());
        return c.substring(c.lastIndexOf('.') + 1);
    }

    private static String cortar(String t, int max) {
        t = t.replace('\n', ' ');
        return t.length() > max ? t.substring(0, max) + "..." : t;
    }

    private static String rotuloProprio(AccessibilityNodeInfo n) {
        if (n.isPassword()) return "campo de senha";
        if (n.getText() != null && n.getText().length() > 0) return n.getText().toString();
        if (n.getContentDescription() != null) return n.getContentDescription().toString();
        return n.getHintText() != null ? n.getHintText().toString() : "";
    }

    /** Nome do elemento, buscando nos filhos quando o botao em si nao tem texto. */
    static String rotulo(AccessibilityNodeInfo n) {
        String t = rotuloProprio(n);
        for (int i = 0; t.isEmpty() && i < n.getChildCount(); i++) {
            AccessibilityNodeInfo f = n.getChild(i);
            if (f != null) t = rotulo(f);
        }
        return t;
    }

    synchronized AccessibilityNodeInfo no(int id) {
        return id >= 0 && id < nos.size() ? nos.get(id) : null;
    }

    /** O elemento continua na tela e com o mesmo nome? */
    static boolean aindaIgual(AccessibilityNodeInfo n, String rotuloAntes) {
        return n.refresh() && n.isVisibleToUser() && rotulo(n).equals(rotuloAntes);
    }

    boolean tocar(AccessibilityNodeInfo n) {
        for (AccessibilityNodeInfo a = n; a != null; a = a.getParent())
            if (a.isClickable()) return a.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        return gesto(r.exactCenterX(), r.exactCenterY(), r.exactCenterX(), r.exactCenterY(), 60);
    }

    boolean toqueLongo(AccessibilityNodeInfo n) {
        for (AccessibilityNodeInfo a = n; a != null; a = a.getParent())
            if (a.isLongClickable()) return a.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK);
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        return gesto(r.exactCenterX(), r.exactCenterY(), r.exactCenterX(), r.exactCenterY(), 800);
    }

    AccessibilityNodeInfo campoEmFoco() {
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        return raiz == null ? null : raiz.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
    }

    /** A tecla Enter so existe para a acessibilidade a partir do Android 11. */
    boolean enter(AccessibilityNodeInfo n) {
        if (Build.VERSION.SDK_INT < 30) return false;
        return n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
    }

    boolean escrever(AccessibilityNodeInfo n, String texto) {
        if (n.isPassword()) return false;
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, texto);
        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    boolean rolar(String direcao) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        float x = m.widthPixels / 2f, alto = m.heightPixels * 0.3f, baixo = m.heightPixels * 0.7f;
        return direcao.equals("cima") ? gesto(x, alto, x, baixo, 300) : gesto(x, baixo, x, alto, 300);
    }

    private boolean gesto(float x1, float y1, float x2, float y2, long ms) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        return dispatchGesture(new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(p, 0, ms)).build(), null, null);
    }

    boolean abrirApp(String nome) {
        Intent busca = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String quero = Politica.simples(nome), parcial = null;
        for (ResolveInfo r : getPackageManager().queryIntentActivities(busca, 0)) {
            String tem = Politica.simples(r.loadLabel(getPackageManager()).toString());
            if (tem.equals(quero)) return abrirPacote(r.activityInfo.packageName);
            if (parcial == null && tem.contains(quero)) parcial = r.activityInfo.packageName;
        }
        return parcial != null && abrirPacote(parcial);
    }

    private boolean abrirPacote(String pacote) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pacote);
        if (i == null) return false;
        startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return true;
    }
}
