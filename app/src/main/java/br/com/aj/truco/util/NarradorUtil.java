package br.com.aj.truco.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import java.util.Locale;

import br.com.aj.truco.R;

/**
 * Narra o placar com o leitor de voz do Android (TextToSpeech), conforme a opção
 * "Narrar placar" das Configurações. A regra do que falar fica toda em narrarMao().
 */
public class NarradorUtil {

    private static boolean avisouSemVoz = false;   //avisa só uma vez por abertura do app

    private final Context context;
    private TextToSpeech tts;
    private boolean pronto = false;

    public NarradorUtil(Context context) {
        this.context = context.getApplicationContext();
        tts = new TextToSpeech(this.context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int resultado = tts.setLanguage(new Locale("pt", "BR"));
                pronto = resultado != TextToSpeech.LANG_MISSING_DATA && resultado != TextToSpeech.LANG_NOT_SUPPORTED;
            }
            if (!pronto)
                avisarSemVoz();
        });
    }

    private void avisarSemVoz() {
        if (avisouSemVoz)
            return;
        avisouSemVoz = true;
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(context, R.string.narrar_sem_voz, Toast.LENGTH_LONG).show());
    }

    public void encerrar() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }

    private void falar(String texto) {
        if (pronto && tts != null && texto != null)
            tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "placar");
    }

    /**
     * Decide o que falar depois de uma mão.
     *
     * @param opcao       valor de KEY_NARRAR_PLACAR
     * @param antes1      pontos do time 1 antes da mão (antes2: time 2)
     * @param depois1     pontos do time 1 depois da mão (0 x 0 quando a queda fechou)
     * @param fechouQueda a mão levou um time a 12
     * @param vencedorTime1 quem ganhou a mão foi o time 1
     * @param quedas1     quedas do time 1 depois da mão (quedas2: time 2)
     */
    public void narrarMao(String opcao, String nome1, String nome2, int antes1, int antes2, int depois1, int depois2,
                          boolean fechouQueda, boolean vencedorTime1, int quedas1, int quedas2) {
        if (opcao == null || SharedPreferencesUtil.NARRAR_DESLIGADO.equals(opcao))
            return;

        //queda: avisada em todas as opções (menos desligado)
        if (fechouQueda) {
            String vencedor = vencedorTime1 ? nome1 : nome2;
            if (quedas1 == quedas2)
                falar(context.getString(R.string.narrar_queda_empate, vencedor, quedas1));
            else
                falar(context.getString(R.string.narrar_queda, vencedor, nome1, quedas1, nome2, quedas2));
            return;
        }
        if (SharedPreferencesUtil.NARRAR_QUEDAS.equals(opcao))
            return;

        if (SharedPreferencesUtil.NARRAR_TODA_MAO.equals(opcao)) {
            falar(context.getString(R.string.narrar_mao, nome1, depois1, nome2, depois2));
            return;
        }

        //time que marcou a mão (X) e o outro (Y)
        String nomeX = vencedorTime1 ? nome1 : nome2;
        int antesX = vencedorTime1 ? antes1 : antes2;
        int depoisX = vencedorTime1 ? depois1 : depois2;
        int depoisY = vencedorTime1 ? depois2 : depois1;
        boolean intermediario = SharedPreferencesUtil.NARRAR_INTERMEDIARIO.equals(opcao);

        if (passou(antesX, depoisX, 11)) {
            if (depoisY == 11)
                falar(context.getString(R.string.narrar_onze_a_onze));
            else
                falar(context.getString(R.string.narrar_onze, nomeX, nome1, depois1, nome2, depois2));
        } else if (depoisY == 11 && passou(antesX, depoisX, 9)) {
            //o time que está perdendo chegou a 9 com o outro na mão de onze
            falar(context.getString(R.string.narrar_nove, nomeX, nome1, depois1, nome2, depois2));
        } else if (intermediario && (passou(antesX, depoisX, 3) || passou(antesX, depoisX, 6) || passou(antesX, depoisX, 9))) {
            falar(context.getString(R.string.narrar_mao, nome1, depois1, nome2, depois2));
        }
    }

    /** O placar passou pela marca nesta mão (podia estar abaixo e pular por cima dela). */
    private static boolean passou(int antes, int depois, int marca) {
        return antes < marca && depois >= marca;
    }
}
