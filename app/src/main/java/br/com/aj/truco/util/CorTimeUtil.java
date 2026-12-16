package br.com.aj.truco.util;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Time;

///Cores dos times: paleta fixa, escolhida por time (Time.Cor = 1..8)
public final class CorTimeUtil {

    public static final int[] CORES = {
            R.color.time_cor_1,
            R.color.time_cor_2,
            R.color.time_cor_3,
            R.color.time_cor_4,
            R.color.time_cor_5,
            R.color.time_cor_6,
            R.color.time_cor_7,
            R.color.time_cor_8};

    private CorTimeUtil() {
    }

    /**
     * Retorna a cor da posição da paleta (1..8), ou 0 se a posição for inválida.
     */
    public static int getCorPorIndice(Context context, int indice) {
        if (indice < 1 || indice > CORES.length)
            return 0;
        return ContextCompat.getColor(context, CORES[indice - 1]);
    }

    /**
     * Retorna a cor do time: a escolhida; se não escolheu, a padrão pela ordem
     * (time 1 = cor 1, time 2 = cor 2); time inativo sem cor retorna 0 (sem cor).
     */
    public static int getCor(Context context, Time time) {
        if (time == null)
            return 0;
        if (time.getCor() > 0)
            return getCorPorIndice(context, time.getCor());
        if (time.getOrdem() == 1 || time.getOrdem() == 2)
            return getCorPorIndice(context, time.getOrdem());
        return 0;
    }

    /**
     * Aplica o fundo de um quadro do placar: borda de 3dp e cantos de 8dp na cor do time,
     * preenchido ou só a borda; sem cor, volta à borda padrão (textview_border).
     */
    public static void aplicarQuadro(TextView textView, int cor, boolean preenchido) {
        textView.setBackgroundTintList(null);
        if (cor == 0) {
            textView.setBackgroundResource(R.drawable.textview_border);
            return;
        }
        float densidade = textView.getResources().getDisplayMetrics().density;
        GradientDrawable fundo = new GradientDrawable();
        fundo.setShape(GradientDrawable.RECTANGLE);
        fundo.setCornerRadius(8 * densidade);
        fundo.setStroke(Math.round(3 * densidade), cor);
        fundo.setColor(preenchido ? cor : Color.TRANSPARENT);
        textView.setBackground(fundo);
    }

    /**
     * Aplica a etiqueta do time (fundo na cor do time e texto branco); sem cor, volta ao visual padrão.
     */
    public static void aplicarEtiqueta(TextView textView, int cor, ColorStateList corTextoPadrao) {
        if (cor != 0) {
            textView.setBackgroundResource(R.drawable.etiqueta_time);
            textView.setBackgroundTintList(ColorStateList.valueOf(cor));
            textView.setTextColor(ContextCompat.getColor(textView.getContext(), R.color.white));
        } else {
            textView.setBackground(null);
            textView.setTextColor(corTextoPadrao);
        }
    }
}
