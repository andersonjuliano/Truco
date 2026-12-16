package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Sorteio das duplas e conferência da ordem da mesa (sem Android: testável). */
public class SorteioUtil {

    private SorteioUtil() {
    }

    /** Quantidades aceitas no sorteio: 4 ou 6 jogadores. */
    public static boolean quantidadeValida(int quantidade) {
        return quantidade == 4 || quantidade == 6;
    }

    /** Divide os jogadores ao acaso em dois times do mesmo tamanho (posição 0 e 1 da lista). */
    public static <T> List<List<T>> dividir(List<T> jogadores, Random random) {
        List<T> embaralhados = new ArrayList<>(jogadores);
        Collections.shuffle(embaralhados, random);
        int metade = embaralhados.size() / 2;
        List<List<T>> times = new ArrayList<>();
        times.add(new ArrayList<>(embaralhados.subList(0, metade)));
        times.add(new ArrayList<>(embaralhados.subList(metade, embaralhados.size())));
        return times;
    }

    /**
     * Na mesa os times se alternam: o próximo a sentar tem que ser do outro time.
     *
     * @param timeAnterior time de quem sentou antes; 0 = ninguém ainda (qualquer time)
     */
    public static boolean podeSentar(long timeAnterior, long timeDoJogador) {
        return timeAnterior == 0 || timeAnterior != timeDoJogador;
    }
}
