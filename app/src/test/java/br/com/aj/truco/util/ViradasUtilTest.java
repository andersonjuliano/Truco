package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.classe.Mao;

///Quedas com histórico do placar e viradas (ViradasUtil)
public class ViradasUtilTest {

    static final long T1 = 1, T2 = 2;

    /** Mão com o placar antes dela, o valor, o pé e quem ganhou (time 1 ou 2). */
    static Mao mao(long partida, int antes1, int antes2, int pontos, long pe, long vencedor) {
        Mao m = new Mao();
        m.PartidaID = partida;
        m.Time1ID = T1;
        m.Time2ID = T2;
        m.PontosTime1 = antes1;
        m.PontosTime2 = antes2;
        m.Pontos = pontos;
        m.JogadorID = pe;
        m.TimePeID = pe % 2 == 1 ? T1 : T2;
        m.TimeVencedorID = vencedor;
        m.TimePerdedorID = vencedor == T1 ? T2 : T1;
        return m;
    }

    /** Time 1 vira de 0 x 9 (pior momento) para 12 x 11 em 9 mãos; a última com o Juliano (7) dando as cartas. */
    static List<Mao> viradaDe0x9(long partida) {
        List<Mao> maos = new ArrayList<>();
        maos.add(mao(partida, 0, 0, 3, 2, T2));
        maos.add(mao(partida, 0, 3, 3, 3, T2));
        maos.add(mao(partida, 0, 6, 3, 4, T2));
        maos.add(mao(partida, 0, 9, 3, 5, T1));
        maos.add(mao(partida, 3, 9, 1, 6, T2));
        maos.add(mao(partida, 3, 10, 1, 1, T2));
        maos.add(mao(partida, 3, 11, 3, 2, T1));
        maos.add(mao(partida, 6, 11, 3, 3, T1));
        maos.add(mao(partida, 9, 11, 3, 7, T1));
        return maos;
    }

    @Test
    public void virada_maiorDesvantagemEPlacarFinal() {
        List<Mao> maos = viradaDe0x9(1);
        maos.add(mao(1, 0, 0, 12, 8, T2));    //queda numa mão só, sem virada
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        assertEquals(2, quedas.size());

        ViradasUtil.Queda virada = quedas.get(0);
        assertEquals(T1, virada.TimeVencedorID);
        assertEquals(9, virada.maos);
        assertEquals(9, virada.maiorDesvantagem);
        assertEquals(0, virada.vencedorNaDesvantagem);
        assertEquals(9, virada.perdedorNaDesvantagem);
        assertEquals(11, virada.perdedorFinal);
        assertEquals(7, virada.PeID);
        assertTrue(virada.peVenceu);
        assertTrue(virada.virada(6));
        assertTrue(virada.virada(9));
        assertFalse(virada.virada(10));

        ViradasUtil.Queda rapida = quedas.get(1);
        assertEquals(T2, rapida.TimeVencedorID);
        assertEquals(1, rapida.maos);
        assertEquals(0, rapida.maiorDesvantagem);
        assertFalse(rapida.virada(6));
    }

    @Test
    public void peVenceu_soQuandoOTimeDoPeFechaAQueda() {
        List<Mao> maos = new ArrayList<>();
        maos.add(mao(1, 0, 0, 12, 1, T2));    //pé do time 1, quem fechou foi o time 2
        assertFalse(ViradasUtil.quedas(maos).get(0).peVenceu);
    }

    /** Time 1 faz 11 x 0; o time 2 busca ponto a ponto até o 11 x 11; a última mão é de quem vencer. */
    static List<Mao> buscaAte11x11(long partida, long vencedorFinal) {
        List<Mao> maos = new ArrayList<>();
        maos.add(mao(partida, 0, 0, 11, 1, T1));
        maos.add(mao(partida, 11, 0, 3, 2, T2));
        maos.add(mao(partida, 11, 3, 3, 4, T2));
        maos.add(mao(partida, 11, 6, 3, 2, T2));
        maos.add(mao(partida, 11, 9, 1, 4, T2));
        maos.add(mao(partida, 11, 10, 1, 2, T2));
        maos.add(mao(partida, 11, 11, 3, 1, vencedorFinal));
        return maos;
    }

    /** Time 1 vai a pontos1 com o time 2 em 6; o time 2 busca até pontos2 e o time 1 fecha a queda. */
    private static boolean praia(int pontos1, int pontos2) {
        List<Mao> maos = new ArrayList<>();
        maos.add(mao(1, 0, 6, pontos1, 1, T1));
        maos.add(mao(1, pontos1, 6, pontos2 - 6, 2, T2));
        maos.add(mao(1, pontos1, pontos2, 3, 1, T1));
        return ViradasUtil.quedas(maos).get(0).morreuNaPraia;
    }

    @Test
    public void morreuNaPraia_valeComOsDoisEm10Ou11() {
        assertTrue(praia(10, 10));
        assertTrue(praia(10, 11));
        assertTrue(praia(11, 10));
        assertTrue(praia(11, 11));
        //o adversário só tinha 9 quando estava atrás, ou a busca parou no 9
        assertFalse(praia(9, 11));
        assertFalse(praia(11, 9));
        assertFalse(praia(10, 9));
    }

    @Test
    public void morreuNaPraia_buscouAte11x11EPerdeu() {
        assertTrue(ViradasUtil.quedas(buscaAte11x11(1, T1)).get(0).morreuNaPraia);
        //se o time 2 ganha, é virada, não morreu na praia
        assertFalse(ViradasUtil.quedas(buscaAte11x11(1, T2)).get(0).morreuNaPraia);

        //com 7 contra 11 não estava "nadando"
        List<Mao> maos = new ArrayList<>();
        maos.add(mao(1, 0, 7, 11, 1, T1));
        maos.add(mao(1, 11, 7, 4, 2, T2));
        maos.add(mao(1, 11, 11, 3, 1, T1));
        assertFalse(ViradasUtil.quedas(maos).get(0).morreuNaPraia);

        //sem buscar até o 10 também não
        maos = new ArrayList<>();
        maos.add(mao(1, 0, 0, 11, 1, T1));
        maos.add(mao(1, 11, 0, 6, 2, T2));
        maos.add(mao(1, 11, 6, 3, 1, T1));
        assertFalse(ViradasUtil.quedas(maos).get(0).morreuNaPraia);
    }

    @Test
    public void quedaEmAndamentoNaTrocaDePartidaFicaDeFora() {
        List<Mao> maos = new ArrayList<>();
        maos.add(mao(1, 0, 0, 3, 1, T2));
        maos.add(mao(1, 0, 3, 3, 2, T2));     //partida 1 termina em 0 x 6, sem fechar
        maos.addAll(viradaDe0x9(2));
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        assertEquals(1, quedas.size());
        assertEquals(2, quedas.get(0).PartidaID);
        //a desvantagem da partida 1 não passa para a 2
        assertEquals(9, quedas.get(0).maiorDesvantagem);
        assertEquals(9, quedas.get(0).maos);
    }
}
