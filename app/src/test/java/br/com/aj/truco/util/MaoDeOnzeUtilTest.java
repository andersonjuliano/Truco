package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.MaoDeOnze;

///Mão de onze, Rei do 11 e 11 a 11 (MaoDeOnzeUtil)
public class MaoDeOnzeUtilTest {

    private static final long T1 = 1, T2 = 2;
    private static final long ANA = 10, BIA = 20, CAIO = 30, DUDA = 40;

    /** Mão com o placar antes dela, o pé (jogador e time) e o time que ganhou. */
    private static MaoDeOnze mao(int antes1, int antes2, int pontos, long pe, long timePe, long vencedor) {
        MaoDeOnze m = new MaoDeOnze();
        m.PartidaID = 1;
        m.Time1ID = T1;
        m.Time2ID = T2;
        m.PontosTime1 = antes1;
        m.PontosTime2 = antes2;
        m.Pontos = pontos;
        m.JogadorID = pe;
        m.TimePeID = timePe;
        m.TimeVencedorID = vencedor;
        m.TimePerdedorID = vencedor == T1 ? T2 : T1;
        return m;
    }

    private static Map<Long, Map<Long, Long>> mesa() {
        Map<Long, Long> times = new HashMap<>();
        times.put(ANA, T1);
        times.put(CAIO, T1);
        times.put(BIA, T2);
        times.put(DUDA, T2);
        Map<Long, Map<Long, Long>> porPartida = new HashMap<>();
        porPartida.put(1L, times);
        return porPartida;
    }

    @Test
    public void fechouQueda_peloPlacarDoVencedor() {
        assertTrue(MaoDeOnzeUtil.fechouQueda(mao(11, 5, 3, ANA, T1, T1)));
        //o time sem 11 ganhou a mão mas não chegou a 12
        assertFalse(MaoDeOnzeUtil.fechouQueda(mao(11, 5, 3, BIA, T2, T2)));
        assertTrue(MaoDeOnzeUtil.fechouQueda(mao(11, 9, 3, BIA, T2, T2)));
    }

    @Test
    public void maoDeOnze_porJogadorDoTimeCom11() {
        List<MaoDeOnze> maos = Arrays.asList(
                mao(11, 5, 3, ANA, T1, T1),     //time 1 com 11 ganhou
                mao(11, 5, 3, BIA, T2, T2),     //time 1 com 11 perdeu
                mao(11, 11, 3, CAIO, T1, T2));  //11 a 11: conta para os dois
        Map<Long, MaoDeOnzeUtil.Placar> r = MaoDeOnzeUtil.porJogador(maos, mesa());
        assertEquals(1, r.get(ANA).ganhas);
        assertEquals(2, r.get(ANA).perdidas);
        assertEquals(1, r.get(BIA).ganhas);
        assertEquals(0, r.get(BIA).perdidas);
    }

    @Test
    public void reiDo11_soQuedasFechadasPeloTimeDoPe() {
        List<MaoDeOnze> maos = Arrays.asList(
                mao(11, 5, 3, ANA, T1, T1),     //Ana deu as cartas e o time dela fechou: conta
                mao(5, 11, 3, ANA, T1, T2),     //Ana deu, o adversário com 11 fechou: não conta
                mao(9, 11, 3, ANA, T1, T1),     //Ana deu, o time dela foi de 9 a 12 com o outro em 11: conta
                mao(11, 5, 3, BIA, T2, T2));    //Bia deu, o time dela ganhou mas não fechou
        Map<Long, MaoDeOnzeUtil.Placar> r = MaoDeOnzeUtil.reiDo11(maos);
        assertEquals(2, r.get(ANA).ganhas);
        assertEquals(3, r.get(ANA).total());
        assertEquals(0, r.get(BIA).ganhas);
        assertEquals(1, r.get(BIA).total());
    }

    @Test
    public void onzeAOnze_porTimeEPeloPe() {
        List<MaoDeOnze> maos = Arrays.asList(
                mao(11, 11, 3, ANA, T1, T1),
                mao(11, 11, 3, BIA, T2, T1),    //Bia deu as cartas e o time dela perdeu: pé frio
                mao(11, 11, 3, CAIO, T1, T2),
                mao(11, 5, 3, DUDA, T2, T1));   //não é 11 a 11
        Map<Long, MaoDeOnzeUtil.Placar> times = MaoDeOnzeUtil.onzeAOnzeTimes(maos);
        assertEquals(2, times.get(T1).ganhas);
        assertEquals(1, times.get(T1).perdidas);
        assertEquals(1, times.get(T2).ganhas);
        assertEquals(2, times.get(T2).perdidas);

        Map<Long, MaoDeOnzeUtil.Placar> pe = MaoDeOnzeUtil.onzeAOnzePe(maos);
        assertEquals(1, pe.get(ANA).ganhas);
        assertEquals(1, pe.get(BIA).perdidas);
        assertEquals(1, pe.get(CAIO).perdidas);
        assertFalse(pe.containsKey(DUDA));
    }
}
