package br.com.aj.truco.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.QuedaFechada;

/** Sequências de quedas ganhas seguidas (sem Android: testável). */
public class SequenciasUtil {

    /** Maior sequência e sequência atual (em andamento) de quedas ganhas seguidas. */
    public static class Sequencia {
        public int maior;
        public int atual;
    }

    private SequenciasUtil() {
    }

    /**
     * Sequências por jogador. Conta só as quedas das partidas em que o jogador estava num dos times:
     * queda ganha soma, queda perdida zera a atual; partida sem o jogador não conta nem zera.
     *
     * @param quedas           quedas fechadas, em ordem
     * @param timesPorPartida  partidaID → (jogadorID → timeID do jogador naquela partida)
     */
    public static Map<Long, Sequencia> porJogador(List<QuedaFechada> quedas, Map<Long, Map<Long, Long>> timesPorPartida) {
        Map<Long, Sequencia> resultado = new HashMap<>();
        for (QuedaFechada queda : quedas) {
            Map<Long, Long> times = timesPorPartida.get(queda.PartidaID);
            if (times == null)
                continue;
            for (Map.Entry<Long, Long> jogador : times.entrySet()) {
                long time = jogador.getValue();
                if (time != queda.TimeVencedorID && time != queda.TimePerdedorID)
                    continue;
                Sequencia s = resultado.computeIfAbsent(jogador.getKey(), k -> new Sequencia());
                if (time == queda.TimeVencedorID) {
                    s.atual++;
                    s.maior = Math.max(s.maior, s.atual);
                } else {
                    s.atual = 0;
                }
            }
        }
        return resultado;
    }

    /** Quedas seguidas que o time ganhou até a última da lista (0 se a última não foi dele). */
    public static int atualDoTime(List<QuedaFechada> quedas, long timeID) {
        int seguidas = 0;
        for (int i = quedas.size() - 1; i >= 0 && quedas.get(i).TimeVencedorID == timeID; i--)
            seguidas++;
        return seguidas;
    }
}
