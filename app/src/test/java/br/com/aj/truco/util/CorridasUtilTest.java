package br.com.aj.truco.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.PartidaJogadaJogador;

///Corridas por jogador, por time e no cara a cara (CorridasUtil)
public class CorridasUtilTest {

    private static final long T1 = 1, T2 = 2, ANA = 10, BIA = 20, CAIO = 30, DAVI = 40;

    private static Corrida corrida(long partida, long mao, long timeQueCorreu) {
        Corrida c = new Corrida();
        c.PartidaID = partida;
        c.PartidaJogadaID = mao;
        c.TimeID = timeQueCorreu;
        return c;
    }

    /** Mesa da mão: pares (jogador, time). */
    private static List<PartidaJogadaJogador> mesa(long mao, long... jogadorTime) {
        List<PartidaJogadaJogador> linhas = new ArrayList<>();
        for (int i = 0; i < jogadorTime.length; i += 2) {
            PartidaJogadaJogador l = new PartidaJogadaJogador();
            l.setPartidaJogadaID(mao);
            l.setJogadorID(jogadorTime[i]);
            l.setTimeID(jogadorTime[i + 1]);
            linhas.add(l);
        }
        return linhas;
    }

    @Test
    public void porJogador_pelaMesaESemMesaPeloTimeNaPartida() {
        Map<Long, List<PartidaJogadaJogador>> mesas = new HashMap<>();
        mesas.put(1L, mesa(1, ANA, T1, BIA, T2, CAIO, T1));
        Map<Long, Long> times = new HashMap<>();
        times.put(ANA, T1);
        times.put(DAVI, T2);
        Map<Long, Map<Long, Long>> timesPorPartida = new HashMap<>();
        timesPorPartida.put(5L, times);

        Map<Long, Integer> r = CorridasUtil.porJogador(Arrays.asList(
                corrida(5, 1, T1),       //mesa gravada: Ana e Caio correram
                corrida(5, 2, T2)),      //sem mesa: Davi, pelo time na partida
                mesas, timesPorPartida);

        assertEquals(1, (int) r.get(ANA));
        assertEquals(1, (int) r.get(CAIO));
        assertEquals(1, (int) r.get(DAVI));
        assertNull(r.get(BIA));
        assertEquals(2, (int) CorridasUtil.porTime(Arrays.asList(corrida(5, 1, T1), corrida(5, 3, T1), corrida(5, 2, T2))).get(T1));
    }

    @Test
    public void caraACara_soComOsDoisNaMesaEmTimesOpostos() {
        Map<Long, List<PartidaJogadaJogador>> mesas = new HashMap<>();
        mesas.put(1L, mesa(1, ANA, T1, BIA, T2));
        mesas.put(2L, mesa(2, ANA, T1, BIA, T2));
        mesas.put(3L, mesa(3, ANA, T1, BIA, T1));   //juntos: não conta
        mesas.put(4L, mesa(4, ANA, T1, CAIO, T2));  //Bia fora da mesa: não conta
        List<Corrida> corridas = Arrays.asList(corrida(1, 1, T1), corrida(1, 2, T2), corrida(1, 1, T2),
                corrida(1, 3, T1), corrida(1, 4, T1), corrida(1, 9, T1));   //9: sem mesa

        assertArrayEquals(new int[]{1, 2}, CorridasUtil.caraACara(corridas, mesas, ANA, BIA));
    }
}
