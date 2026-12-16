package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.QuedaFechada;

///Cara a cara entre dois jogadores (CaraACaraUtil)
public class CaraACaraUtilTest {

    private static final long A = 1, B = 2, C = 3;
    private static final long ANA = 10, BIA = 20;

    private static QuedaFechada queda(long partidaID, long vencedor, long perdedor) {
        QuedaFechada q = new QuedaFechada();
        q.PartidaID = partidaID;
        q.TimeVencedorID = vencedor;
        q.TimePerdedorID = perdedor;
        return q;
    }

    private static Map<Long, Long> times(long timeAna, long timeBia) {
        Map<Long, Long> m = new HashMap<>();
        m.put(ANA, timeAna);
        m.put(BIA, timeBia);
        return m;
    }

    @Test
    public void contraEJuntos() {
        Map<Long, Map<Long, Long>> porPartida = new HashMap<>();
        porPartida.put(1L, times(A, B));    //adversárias
        porPartida.put(2L, times(A, A));    //juntas
        porPartida.put(3L, times(B, A));    //adversárias, times trocados
        List<QuedaFechada> quedas = Arrays.asList(
                queda(1, A, B), queda(1, A, B), queda(1, B, A),
                queda(2, A, B), queda(2, B, A),
                queda(3, A, B), queda(3, A, B), queda(3, A, B));

        CaraACaraUtil.Resultado r = CaraACaraUtil.calcular(quedas, porPartida, ANA, BIA);
        assertEquals(2, r.partidasContra);
        assertEquals(2, r.ganhasA);
        assertEquals(4, r.ganhasB);
        assertEquals(2, r.maiorSequenciaA);
        //Bia: 1 na partida 1 e 3 seguidas na 3
        assertEquals(4, r.maiorSequenciaB);
        assertEquals(1, r.partidasJuntos);
        assertEquals(1, r.ganhasJuntos);
        assertEquals(1, r.perdidasJuntos);
    }

    @Test
    public void partidaSemOsDoisOuQuedaDeOutroTimeFicaDeFora() {
        Map<Long, Map<Long, Long>> porPartida = new HashMap<>();
        Map<Long, Long> soAna = new HashMap<>();
        soAna.put(ANA, A);
        porPartida.put(1L, soAna);
        porPartida.put(2L, times(A, C));    //C não jogou a queda (A x B)
        List<QuedaFechada> quedas = Arrays.asList(queda(1, A, B), queda(2, A, B));

        CaraACaraUtil.Resultado r = CaraACaraUtil.calcular(quedas, porPartida, ANA, BIA);
        assertEquals(0, r.partidasContra);
        assertEquals(0, r.partidasJuntos);
    }
}
