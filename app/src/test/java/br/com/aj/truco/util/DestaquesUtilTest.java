package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;

///Escolha dos destaques (DestaquesUtil.calcular e selos)
public class DestaquesUtilTest {

    private static PartidaJogador jogador(long id, int vitorias, int derrotas, int quedasGanhas, int quedasPerdidas) {
        PartidaJogador p = new PartidaJogador();
        p.setJogadorID(id);
        p.setVitoria(vitorias);
        p.setDerrota(derrotas);
        p.setQuedasGanhas(quedasGanhas);
        p.setQuedasPerdidas(quedasPerdidas);
        return p;
    }

    private static PedidoTrucoResumo pedidos(long id, int truco, int trucoGanhos) {
        PedidoTrucoResumo p = new PedidoTrucoResumo();
        p.JogadorID = id;
        p.Truco = truco;
        p.TrucoGanhos = trucoGanhos;
        return p;
    }

    /** Jogador com os pontos das mãos em que foi o pé. */
    private static PartidaJogador pe(long id, int pontosGanhos, int pontosPerdidos) {
        PartidaJogador p = jogador(id, 0, 0, 0, 0);
        p.setPontosGanhos(pontosGanhos);
        p.setPontosPerdidos(pontosPerdidos);
        return p;
    }

    @Test
    public void melhorPe_maiorSaldoDePontosEDesempatePorMaisGanhos() {
        PartidaJogador a = pe(1, 10, 4);    //+6
        PartidaJogador b = pe(2, 12, 6);    //+6, ganhou mais
        PartidaJogador c = pe(3, 3, 1);     //+2
        assertSame(b, DestaquesUtil.calcular(Arrays.asList(a, b, c), null, false).melhorPe);
    }

    @Test
    public void piorPe_saldoMaisNegativoEDesempatePorMaisPerdidos() {
        PartidaJogador a = pe(1, 2, 9);     //-7
        PartidaJogador b = pe(2, 5, 12);    //-7, perdeu mais
        PartidaJogador c = pe(3, 6, 1);     //+5
        DestaquesUtil d = DestaquesUtil.calcular(Arrays.asList(a, b, c), null, false);
        assertSame(b, d.piorPe);
        assertSame(c, d.melhorPe);
        //saldo zero não é melhor nem pior
        DestaquesUtil zerado = DestaquesUtil.calcular(Arrays.asList(pe(1, 3, 3)), null, false);
        assertNull(zerado.melhorPe);
        assertNull(zerado.piorPe);
    }

    @Test
    public void truqueiros_comPesoTruco1Seis2Nove3() {
        //A: 3 trucos ganhos = 3 pontos; B: 1 seis e 1 nove ganhos = 5 pontos, perdeu 2 noves = 6 pontos
        PedidoTrucoResumo a = pedidos(1, 3, 3);
        PedidoTrucoResumo b = new PedidoTrucoResumo();
        b.JogadorID = 2;
        b.Seis = 1;
        b.SeisGanhos = 1;
        b.Nove = 3;
        b.NoveGanhos = 1;
        PedidoTrucoResumo c = pedidos(3, 4, 1);   //perdeu 3 trucos = 3 pontos
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), Arrays.asList(a, b, c), false);
        assertSame(b, d.melhorPedido);
        assertEquals(5, d.pontosGanhos);
        assertEquals(2, d.pedidosGanhos);
        assertEquals(4, d.pedidosTotal);
        assertSame(b, d.piorPedido);
        assertEquals(6, d.pontosPerdidos);
        assertEquals(2, d.pedidosPerdidos);
    }

    @Test
    public void reiDo11_maisQuedasDandoAsCartas() {
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), null,
                Arrays.asList(maoDeOnze(7, true), maoDeOnze(7, true), maoDeOnze(8, true), maoDeOnze(8, false)), false);
        assertEquals(Collections.singletonList(7L), d.reisDo11);
        assertEquals(2, d.reiDo11Quedas);
        assertEquals(DestaquesUtil.SELO_REI_DO_11, d.selos(7));
    }

    @Test
    public void reiDo11_desempatePorMenosMaosEDepoisTodosOsEmpatados() {
        //7 e 8: 1 queda em 1 mão; 9: 1 queda em 2 mãos
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), null,
                Arrays.asList(maoDeOnze(9, true), maoDeOnze(9, false), maoDeOnze(8, true), maoDeOnze(7, true)), false);
        assertEquals(Arrays.asList(7L, 8L), d.reisDo11);
        assertEquals("", d.selos(9));
    }

    /** Mão com o time 1 em 11; ganhou = o time do pé (time 1) fechou a queda. */
    private static MaoDeOnze maoDeOnze(long pe, boolean ganhou) {
        MaoDeOnze m = new MaoDeOnze();
        m.JogadorID = pe;
        m.Time1ID = 1;
        m.Time2ID = 2;
        m.TimePeID = 1;
        m.PontosTime1 = 11;
        m.PontosTime2 = 4;
        m.Pontos = 1;
        m.TimeVencedorID = ganhou ? 1 : 2;
        m.TimePerdedorID = ganhou ? 2 : 1;
        return m;
    }

    @Test
    public void melhorPedido_desempatePorMenosPedidos() {
        PedidoTrucoResumo a = pedidos(1, 6, 3);
        PedidoTrucoResumo b = pedidos(2, 4, 3);
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), Arrays.asList(a, b), false);
        assertSame(b, d.melhorPedido);
        assertEquals(3, d.pedidosGanhos);
        assertEquals(4, d.pedidosTotal);
    }

    @Test
    public void saldoDeQuedas_soQuandoPedidoEPositivo() {
        List<PartidaJogador> lista = Arrays.asList(jogador(1, 0, 0, 3, 1), jogador(2, 0, 0, 1, 3));
        assertTrue(DestaquesUtil.calcular(lista, null, false).melhoresSaldo.isEmpty());
        assertEquals(1, DestaquesUtil.calcular(lista, null, true).melhoresSaldo.get(0).getJogadorID());
        //ninguém com saldo positivo: sem destaque
        List<PartidaJogador> zerados = Arrays.asList(jogador(1, 0, 0, 2, 2), jogador(2, 0, 0, 2, 2));
        assertTrue(DestaquesUtil.calcular(zerados, null, true).melhoresSaldo.isEmpty());
    }

    @Test
    public void saldoDeQuedas_desempatePorGanhasEDepoisTodosOsEmpatados() {
        PartidaJogador a = jogador(1, 0, 0, 5, 2);
        PartidaJogador b = jogador(2, 0, 0, 4, 1);
        PartidaJogador c = jogador(3, 0, 0, 5, 2);
        List<PartidaJogador> melhores = DestaquesUtil.calcular(Arrays.asList(b, a, c), null, true).melhoresSaldo;
        assertEquals(2, melhores.size());
        assertTrue(melhores.contains(a) && melhores.contains(c));
    }

    @Test
    public void semDados_semDestaques() {
        DestaquesUtil d = DestaquesUtil.calcular(null, null, true);
        assertNull(d.melhorPe);
        assertNull(d.melhorPedido);
        assertTrue(d.melhoresSaldo.isEmpty());
        assertNull(d.piorPe);
        assertNull(d.piorPedido);
    }

    @Test
    public void selos_doJogadorDestacado() {
        List<PartidaJogador> lista = Arrays.asList(jogador(1, 5, 1, 3, 1), jogador(2, 2, 4, 1, 3));
        lista.get(0).setPontosGanhos(8);
        lista.get(1).setPontosPerdidos(5);
        DestaquesUtil d = DestaquesUtil.calcular(lista, Collections.singletonList(pedidos(1, 2, 2)), true);
        assertEquals(DestaquesUtil.SELO_PE + " " + DestaquesUtil.SELO_PEDIDOS + " " + DestaquesUtil.SELO_QUEDAS, d.selos(1));
        assertEquals(DestaquesUtil.SELO_PIOR_PE, d.selos(2));
    }
}
