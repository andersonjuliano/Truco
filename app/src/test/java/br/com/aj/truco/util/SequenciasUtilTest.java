package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.QuedaFechada;

///Sequências de quedas ganhas seguidas (SequenciasUtil)
public class SequenciasUtilTest {

    private static final long A = 1, B = 2, C = 3;
    private static final long ANA = 10, BIA = 20, CAIO = 30;

    private static QuedaFechada queda(long partidaID, long vencedor, long perdedor) {
        QuedaFechada q = new QuedaFechada();
        q.PartidaID = partidaID;
        q.TimeVencedorID = vencedor;
        q.TimePerdedorID = perdedor;
        return q;
    }

    private static Map<Long, Long> times(long... jogadorTime) {
        Map<Long, Long> m = new HashMap<>();
        for (int i = 0; i < jogadorTime.length; i += 2)
            m.put(jogadorTime[i], jogadorTime[i + 1]);
        return m;
    }

    @Test
    public void quedaPerdidaZeraAAtualEMantemAMaior() {
        Map<Long, Map<Long, Long>> porPartida = new HashMap<>();
        porPartida.put(1L, times(ANA, A, BIA, B));
        List<QuedaFechada> quedas = Arrays.asList(queda(1, A, B), queda(1, A, B), queda(1, A, B), queda(1, B, A), queda(1, A, B));

        Map<Long, SequenciasUtil.Sequencia> r = SequenciasUtil.porJogador(quedas, porPartida);
        assertEquals(3, r.get(ANA).maior);
        assertEquals(1, r.get(ANA).atual);
        assertEquals(1, r.get(BIA).maior);
        assertEquals(0, r.get(BIA).atual);
    }

    @Test
    public void partidaSemOJogadorNaoContaNemZera() {
        Map<Long, Map<Long, Long>> porPartida = new HashMap<>();
        porPartida.put(1L, times(ANA, A, BIA, B));
        porPartida.put(2L, times(BIA, B, CAIO, C));   //Ana não jogou a partida 2
        porPartida.put(3L, times(ANA, A, CAIO, B));
        List<QuedaFechada> quedas = Arrays.asList(queda(1, A, B), queda(2, C, B), queda(3, A, B));

        Map<Long, SequenciasUtil.Sequencia> r = SequenciasUtil.porJogador(quedas, porPartida);
        assertEquals(2, r.get(ANA).atual);
        assertEquals(2, r.get(ANA).maior);
        //Caio trocou de time entre as partidas: ganhou a 2 pelo C e perdeu a 3 pelo B
        assertEquals(1, r.get(CAIO).maior);
        assertEquals(0, r.get(CAIO).atual);
    }

    @Test
    public void jogadorDeOutroTimeOuPartidaSemTimesFicaDeFora() {
        Map<Long, Map<Long, Long>> porPartida = new HashMap<>();
        porPartida.put(1L, times(ANA, A, CAIO, C));   //C não jogou a queda
        List<QuedaFechada> quedas = Arrays.asList(queda(1, A, B), queda(9, A, B));

        Map<Long, SequenciasUtil.Sequencia> r = SequenciasUtil.porJogador(quedas, porPartida);
        assertEquals(1, r.get(ANA).maior);
        assertFalse(r.containsKey(CAIO));
        assertEquals(1, r.size());
    }

    @Test
    public void atualDoTime_contaDoFimParaOComeco() {
        List<QuedaFechada> quedas = new ArrayList<>(Arrays.asList(queda(1, B, A), queda(1, A, B), queda(1, A, B)));
        assertEquals(2, SequenciasUtil.atualDoTime(quedas, A));
        assertEquals(0, SequenciasUtil.atualDoTime(quedas, B));
        assertEquals(0, SequenciasUtil.atualDoTime(new ArrayList<>(), A));
    }
}
