package br.com.aj.truco.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import java.util.Locale;
import java.util.Random;

import br.com.aj.truco.R;

/**
 * Narra o placar com o leitor de voz do Android (TextToSpeech), conforme a opção
 * "Narrar placar" das Configurações. A regra do que falar fica toda em narrarMao().
 */
public class NarradorUtil {

    private static boolean avisouSemVoz = false;   //avisa só uma vez por abertura do app
    private static int ultimaFraseSeteAUm = -1;    //para não repetir a mesma frase em seguida

    private final Context context;
    private volatile TextToSpeech tts;
    private volatile boolean pronto = false;
    private volatile boolean encerrado = false;

    public NarradorUtil(Context context) {
        this.context = context.getApplicationContext();
        tts = new TextToSpeech(this.context, status -> {
            //a voz pode responder depois que a tela foi fechada: não há mais o que preparar
            TextToSpeech atual = tts;
            if (encerrado)
                return;
            if (status == TextToSpeech.SUCCESS && atual != null) {
                int resultado = atual.setLanguage(new Locale("pt", "BR"));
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
        encerrado = true;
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

    /** Tipo da frase a falar depois de uma mão. */
    public enum Fala { NADA, QUEDA, QUEDA_EMPATE, QUEDA_SETE_A_UM, SETE_A_UM, PLACAR, MAO_DE_ONZE, CHEGOU_A_NOVE, ONZE_A_ONZE }

    /**
     * Narra o placar depois de uma mão (a decisão fica em decidir()).
     *
     * @param opcao         valor de KEY_NARRAR_PLACAR
     * @param antes1        pontos do time 1 antes da mão (antes2: time 2)
     * @param depois1       pontos do time 1 depois da mão (0 x 0 quando a queda fechou)
     * @param fechouQueda   a mão levou um time a 12
     * @param vencedorTime1 quem ganhou a mão foi o time 1
     * @param quedas1       quedas do time 1 depois da mão (quedas2: time 2)
     * @param morreuNaPraia o perdedor buscou do 6 ou menos até os dois terem 10 ou 11 e perdeu a queda
     */
    public void narrarMao(String opcao, String nome1, String nome2, int antes1, int antes2, int depois1, int depois2,
                          boolean fechouQueda, boolean vencedorTime1, int quedas1, int quedas2, boolean morreuNaPraia) {
        String nomeX = vencedorTime1 ? nome1 : nome2;
        String praia = morreuNaPraia ? context.getString(R.string.narrar_morreu_na_praia) + " " : "";
        switch (decidir(opcao, antes1, antes2, depois1, depois2, fechouQueda, vencedorTime1, quedas1, quedas2)) {
            case QUEDA:
                falar(praia + context.getString(R.string.narrar_queda, nomeX, nome1, quedas1, nome2, quedas2));
                break;
            case QUEDA_EMPATE:
                falar(praia + context.getString(R.string.narrar_queda_empate, nomeX, quedas1));
                break;
            case QUEDA_SETE_A_UM:
                falar(praia + context.getString(R.string.narrar_queda_sete_a_um, nomeX));
                break;
            case SETE_A_UM:
                String[] frases = context.getResources().getStringArray(R.array.narrar_sete_a_um);
                ultimaFraseSeteAUm = sortear(frases.length, ultimaFraseSeteAUm, new Random());
                falar(frases[ultimaFraseSeteAUm]);
                break;
            case PLACAR:
                falar(context.getString(R.string.narrar_mao, nome1, depois1, nome2, depois2));
                break;
            case MAO_DE_ONZE:
                falar(context.getString(R.string.narrar_onze, nomeX, nome1, depois1, nome2, depois2));
                break;
            case CHEGOU_A_NOVE:
                falar(context.getString(R.string.narrar_nove, nomeX, nome1, depois1, nome2, depois2));
                break;
            case ONZE_A_ONZE:
                falar(context.getString(R.string.narrar_onze_a_onze));
                break;
            default:
                break;
        }
    }

    /** Regra do que falar depois de uma mão, conforme a opção "Narrar placar" (sem Android: testável). */
    public static Fala decidir(String opcao, int antes1, int antes2, int depois1, int depois2,
                               boolean fechouQueda, boolean vencedorTime1, int quedas1, int quedas2) {
        if (opcao == null || SharedPreferencesUtil.NARRAR_DESLIGADO.equals(opcao))
            return Fala.NADA;

        //queda: avisada em todas as opções (menos desligado)
        if (fechouQueda)
            return quedas1 == quedas2 ? Fala.QUEDA_EMPATE
                    : seteAUm(quedas1, quedas2) ? Fala.QUEDA_SETE_A_UM : Fala.QUEDA;
        if (SharedPreferencesUtil.NARRAR_QUEDAS.equals(opcao))
            return Fala.NADA;
        if (seteAUm(depois1, depois2))
            return Fala.SETE_A_UM;
        if (SharedPreferencesUtil.NARRAR_TODA_MAO.equals(opcao))
            return Fala.PLACAR;

        //time que marcou a mão (X) e o outro (Y)
        int antesX = vencedorTime1 ? antes1 : antes2;
        int depoisX = vencedorTime1 ? depois1 : depois2;
        int depoisY = vencedorTime1 ? depois2 : depois1;

        if (passou(antesX, depoisX, 11))
            return depoisY == 11 ? Fala.ONZE_A_ONZE : Fala.MAO_DE_ONZE;
        //o time que está perdendo chegou a 9 com o outro na mão de onze
        if (depoisY == 11 && passou(antesX, depoisX, 9))
            return Fala.CHEGOU_A_NOVE;
        //depois do 11 x 9, narra toda mão até fechar a queda (11 x 10)
        if (depoisY == 11 && depoisX >= 9)
            return Fala.PLACAR;
        if (SharedPreferencesUtil.NARRAR_INTERMEDIARIO.equals(opcao)
                && (passou(antesX, depoisX, 3) || passou(antesX, depoisX, 6) || passou(antesX, depoisX, 9)))
            return Fala.PLACAR;
        return Fala.NADA;
    }

    /** Placar de 7 x 1 para qualquer um dos times (pontos ou quedas): a brincadeira do Brasil x Alemanha. */
    public static boolean seteAUm(int time1, int time2) {
        return (time1 == 7 && time2 == 1) || (time1 == 1 && time2 == 7);
    }

    /** Sorteia uma frase (0 a quantidade - 1) diferente da última falada; ultima = -1 se ainda não houve. */
    static int sortear(int quantidade, int ultima, Random random) {
        if (quantidade <= 1 || ultima < 0 || ultima >= quantidade)
            return random.nextInt(quantidade);
        int sorteada = random.nextInt(quantidade - 1);
        return sorteada >= ultima ? sorteada + 1 : sorteada;
    }

    /** O placar passou pela marca nesta mão (podia estar abaixo e pular por cima dela). */
    private static boolean passou(int antes, int depois, int marca) {
        return antes < marca && depois >= marca;
    }
}
