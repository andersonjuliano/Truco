package br.com.aj.truco.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.PartidaJogadaJogador;

/** Corridas (de pedido ou da mão de 11) por jogador, por time e no cara a cara (sem Android: testável). */
public class CorridasUtil {

    private CorridasUtil() {
    }

    /**
     * Vezes em que o time do jogador correu com ele na mesa (mesa gravada na mão; sem mesa, o
     * time do jogador na partida).
     */
    public static Map<Long, Integer> porJogador(List<Corrida> corridas, Map<Long, List<PartidaJogadaJogador>> mesaPorMao,
                                                Map<Long, Map<Long, Long>> timesPorPartida) {
        Map<Long, Integer> resultado = new HashMap<>();
        for (Corrida c : corridas) {
            List<PartidaJogadaJogador> mesa = mesaPorMao.get(c.PartidaJogadaID);
            if (mesa != null) {
                for (PartidaJogadaJogador linha : mesa)
                    if (linha.getTimeID() == c.TimeID)
                        resultado.merge(linha.getJogadorID(), 1, Integer::sum);
                continue;
            }
            Map<Long, Long> times = timesPorPartida.get(c.PartidaID);
            if (times != null)
                for (Map.Entry<Long, Long> jogador : times.entrySet())
                    if (jogador.getValue() == c.TimeID)
                        resultado.merge(jogador.getKey(), 1, Integer::sum);
        }
        return resultado;
    }

    /** Vezes em que cada time correu. */
    public static Map<Long, Integer> porTime(List<Corrida> corridas) {
        Map<Long, Integer> resultado = new HashMap<>();
        for (Corrida c : corridas)
            resultado.merge(c.TimeID, 1, Integer::sum);
        return resultado;
    }

    /**
     * Cara a cara: {vezes que o time de A correu, vezes que o time de B correu}, só nas mãos em
     * que os dois estavam na mesa, em times opostos.
     */
    public static int[] caraACara(List<Corrida> corridas, Map<Long, List<PartidaJogadaJogador>> mesaPorMao, long a, long b) {
        int[] resultado = new int[2];
        for (Corrida c : corridas) {
            List<PartidaJogadaJogador> mesa = mesaPorMao.get(c.PartidaJogadaID);
            if (mesa == null)
                continue;
            Long timeA = null, timeB = null;
            for (PartidaJogadaJogador linha : mesa) {
                if (linha.getJogadorID() == a)
                    timeA = linha.getTimeID();
                else if (linha.getJogadorID() == b)
                    timeB = linha.getTimeID();
            }
            if (timeA == null || timeB == null || timeA.equals(timeB))
                continue;
            if (timeA == c.TimeID)
                resultado[0]++;
            else if (timeB == c.TimeID)
                resultado[1]++;
        }
        return resultado;
    }
}
