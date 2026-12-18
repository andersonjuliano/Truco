package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.QuedaFechada;

///Recordes de todos os tempos (RecordesUtil)
public class RecordesUtilTest {

    private static final long A = 1, B = 2;
    private static final long ANA = 10, BIA = 20;

    private static QuedaFechada queda(long partida, long vencedor) {
        QuedaFechada q = new QuedaFechada();
        q.PartidaID = partida;
        q.TimeVencedorID = vencedor;
        q.TimePerdedorID = vencedor == A ? B : A;
        return q;
    }

    private static Map<Long, Map<Long, Long>> anaNoAeBiaNoB(long... partidas) {
        Map<Long, Map<Long, Long>> r = new HashMap<>();
        for (long p : partidas) {
            Map<Long, Long> times = new HashMap<>();
            times.put(ANA, A);
            times.put(BIA, B);
            r.put(p, times);
        }
        return r;
    }

    @Test
    public void maiorSequencia_ficaQuemFezPrimeiro() {
        //Ana faz 3 seguidas na partida 1; Bia empata com 3 na partida 2: fica a Ana
        List<QuedaFechada> quedas = Arrays.asList(queda(1, A), queda(1, A), queda(1, A), queda(1, B),
                queda(2, B), queda(2, B));
        RecordesUtil.Recorde r = RecordesUtil.maiorSequencia(quedas, anaNoAeBiaNoB(1, 2));
        assertEquals(ANA, r.JogadorID);
        assertEquals(3, r.valor);
        assertEquals(1, r.PartidaID);
    }

    @Test
    public void partidaComMaisQuedas() {
        List<QuedaFechada> quedas = Arrays.asList(queda(1, A), queda(1, B), queda(2, A), queda(2, A), queda(2, B), queda(3, A));
        RecordesUtil.Recorde r = RecordesUtil.partidaComMaisQuedas(quedas);
        assertEquals(2, r.PartidaID);
        assertEquals(3, r.valor);
    }

    @Test
    public void viradaRapidaELonga() {
        List<Mao> maos = new ArrayList<>(ViradasUtilTest.viradaDe0x9(1));
        maos.add(ViradasUtilTest.mao(1, 0, 0, 12, 2, ViradasUtilTest.T2));
        maos.add(ViradasUtilTest.mao(1, 0, 0, 12, 3, ViradasUtilTest.T1));   //empata em rapidez: fica a anterior
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        assertEquals(9, RecordesUtil.maiorVirada(quedas, 6).maiorDesvantagem);
        assertNull(RecordesUtil.maiorVirada(quedas, 10));
        assertEquals(ViradasUtilTest.T2, RecordesUtil.maisRapida(quedas).TimeVencedorID);
        assertEquals(9, RecordesUtil.maisLonga(quedas).maos);
    }

    private static PedidoTruco pedido(long partida, long jogador, int pontos) {
        PedidoTruco p = new PedidoTruco();
        p.setPartidaID(partida);
        p.setJogadorID(jogador);
        p.setPontos(pontos);
        return p;
    }

    @Test
    public void maisSeisNumaPartida_trucoNaoConta() {
        List<PedidoTruco> pedidos = Arrays.asList(pedido(1, ANA, 6), pedido(1, ANA, 9), pedido(1, ANA, 3),
                pedido(2, BIA, 6), pedido(2, BIA, 12), pedido(1, BIA, 6));
        RecordesUtil.Recorde r = RecordesUtil.maisSeisNumaPartida(pedidos);
        assertEquals(ANA, r.JogadorID);
        assertEquals(2, r.valor);
        assertEquals(1, r.PartidaID);
    }

    @Test
    public void maosDe12_soGanhasPeloTimeDoPeComEmpatados() {
        List<Mao> maos = Arrays.asList(
                ViradasUtilTest.mao(1, 0, 0, 12, 1, ViradasUtilTest.T1),   //pé 1 (time 1) ganhou
                ViradasUtilTest.mao(2, 0, 0, 12, 2, ViradasUtilTest.T2),   //pé 2 (time 2) ganhou
                ViradasUtilTest.mao(3, 0, 0, 12, 3, ViradasUtilTest.T2),   //pé 3 (time 1) perdeu: não conta
                ViradasUtilTest.mao(3, 0, 0, 3, 1, ViradasUtilTest.T1));   //não é de 12
        RecordesUtil.MaosDe12 r = RecordesUtil.maosDe12(maos);
        assertEquals(Arrays.asList(1L, 2L), r.jogadores);
        assertEquals(1, r.valor);
        assertEquals(2, r.ultimaPartidaID);
        assertNull(RecordesUtil.maosDe12(maos.subList(2, 4)));
    }

    // ===== Recordes dos destaques =====

    /** Queda com virada (desvantagem 8), morreu na praia ou 12 x 0, e o pé que fechou. */
    private static ViradasUtil.Queda q(long partida, long vencedor, boolean virada, boolean praia, int perdedorFinal,
                                       long pe, boolean peVenceu) {
        ViradasUtil.Queda q = new ViradasUtil.Queda();
        q.PartidaID = partida;
        q.TimeVencedorID = vencedor;
        q.TimePerdedorID = vencedor == A ? B : A;
        q.maiorDesvantagem = virada ? 8 : 0;
        q.morreuNaPraia = praia;
        q.perdedorFinal = perdedorFinal;
        q.PeID = pe;
        q.peVenceu = peVenceu;
        return q;
    }

    @Test
    public void viradas_maiorNumaPartidaEEmpateFicaComOPrimeiro() {
        List<ViradasUtil.Queda> quedas = Arrays.asList(
                q(1, A, true, false, 5, ANA, true),
                q(1, A, true, false, 5, ANA, true),
                q(2, B, true, false, 5, BIA, true),
                q(2, B, true, false, 5, BIA, true));   //empata com a partida 1: fica a 1

        RecordesUtil.Recorde feitas = RecordesUtil.maisViradas(quedas, 6);
        assertEquals(A, feitas.TimeID);
        assertEquals(1, feitas.PartidaID);
        assertEquals(2, feitas.valor);
        assertEquals(B, RecordesUtil.maisViradasSofridas(quedas, 6).TimeID);
        //desvantagem maior que 8: nenhuma virada
        assertNull(RecordesUtil.maisViradas(quedas, 9));
    }

    @Test
    public void praiaDozeAZeroECarrasco() {
        List<ViradasUtil.Queda> quedas = Arrays.asList(
                q(1, A, false, true, 11, ANA, true),
                q(1, B, false, false, 0, BIA, true),
                q(2, A, false, false, 0, ANA, true),
                q(2, A, false, false, 0, ANA, true),
                q(2, A, false, false, 7, BIA, false));

        RecordesUtil.Recorde praia = RecordesUtil.maisMorreuNaPraia(quedas);
        assertEquals(B, praia.TimeID);
        assertEquals(1, praia.valor);

        RecordesUtil.Recorde marreco = RecordesUtil.maisDozeAZero(quedas);
        assertEquals(B, marreco.TimeID);
        assertEquals(2, marreco.PartidaID);
        assertEquals(2, marreco.valor);

        RecordesUtil.Recorde carrasco = RecordesUtil.maiorCarrasco(quedas);
        assertEquals(ANA, carrasco.JogadorID);
        assertEquals(2, carrasco.PartidaID);
        assertEquals(2, carrasco.valor);
        //só 1 queda como pé: abaixo do mínimo
        assertNull(RecordesUtil.maiorCarrasco(quedas.subList(0, 2)));
    }

    @Test
    public void fregues_zeraNaTrocaDePartidaEPedeDuasSeguidas() {
        List<QuedaFechada> quedas = Arrays.asList(
                queda(1, A), queda(1, A),            //B perde 2
                queda(2, A), queda(2, B), queda(2, B), queda(2, B));   //A perde 3 seguidas
        RecordesUtil.Recorde fregues = RecordesUtil.maiorFregues(quedas);
        assertEquals(A, fregues.TimeID);
        assertEquals(2, fregues.PartidaID);
        assertEquals(3, fregues.valor);

        assertNull(RecordesUtil.maiorFregues(Arrays.asList(queda(1, A), queda(2, A))));
    }

    @Test
    public void corridas_timeQueMaisCorreuNumaPartida() {
        List<br.com.aj.truco.classe.Corrida> corridas = new ArrayList<>();
        for (long[] pt : new long[][]{{1, A}, {1, B}, {2, B}, {2, B}}) {
            br.com.aj.truco.classe.Corrida c = new br.com.aj.truco.classe.Corrida();
            c.PartidaID = pt[0];
            c.TimeID = pt[1];
            corridas.add(c);
        }
        RecordesUtil.Recorde r = RecordesUtil.maisCorridas(corridas);
        assertEquals(B, r.TimeID);
        assertEquals(2, r.PartidaID);
        assertEquals(2, r.valor);
    }
}
