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
    public void amigoDaOnca_maisPontosEEmpatePorMaisPedidos() {
        PedidoTrucoResumo a = pedidos(1, 3, 1);
        a.PerdidosNoPeDoParceiro = 1;
        a.PontosPerdidosNoPeDoParceiro = 2;    //um seis
        PedidoTrucoResumo b = pedidos(2, 3, 1);
        b.PerdidosNoPeDoParceiro = 2;
        b.PontosPerdidosNoPeDoParceiro = 2;    //dois trucos: mesmo peso, mais pedidos
        PedidoTrucoResumo c = pedidos(3, 2, 0);
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), Arrays.asList(a, b, c), false);
        assertSame(b, d.amigoDaOnca);
        assertEquals(2, d.amigoDaOncaPontos);
        assertEquals(2, d.amigoDaOncaPedidos);
        assertTrue(d.presentes().contains(DestaquesUtil.AMIGO_DA_ONCA));
        assertEquals(DestaquesUtil.SELO_AMIGO_DA_ONCA, d.selos(2).trim());

        DestaquesUtil ninguem = DestaquesUtil.calcular(Collections.emptyList(), Arrays.asList(c), false);
        assertNull(ninguem.amigoDaOnca);
    }

    @Test
    public void soNoGrito_totalContaSoOsAceitos() {
        PedidoTrucoResumo p = pedidos(1, 10, 5);    //10 trucos: 4 corridos, 1 ganho e 5 perdidos
        p.Corridas = 4;
        p.PontosCorridos = 4;
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), Arrays.asList(p), false);
        assertSame(p, d.piorPedido);
        assertEquals(5, d.pontosPerdidos);
        assertEquals(5, d.pedidosPerdidos);
        assertEquals(6, d.pedidosTotalPior);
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

    /** Mão de 11 do time 1 (11 x 4) com a marca e o vencedor. */
    private static br.com.aj.truco.classe.Mao maoDeOnze(long id, int marca, long vencedor) {
        br.com.aj.truco.classe.Mao m = ViradasUtilTest.mao(1, 11, 4, 3, 1, vencedor);
        m.PartidaJogadaID = id;
        m.MaoDeOnze = marca;
        return m;
    }

    @Test
    public void sangueFrio_timeQueJogouAMaoDeOnzeEGanhou() {
        int jogou = br.com.aj.truco.classe.PartidaJogada.MAO_DE_ONZE_JOGOU;
        List<br.com.aj.truco.classe.Mao> maos = Arrays.asList(
                maoDeOnze(1, jogou, ViradasUtilTest.T1),
                maoDeOnze(2, jogou, ViradasUtilTest.T2),     //jogou e perdeu: não conta
                maoDeOnze(3, 0, ViradasUtilTest.T1));        //mão antiga, sem marca: não conta

        DestaquesUtil d = DestaquesUtil.calcular(null, null, null, maos, 6, false);
        assertEquals(Collections.singletonList(ViradasUtilTest.T1), d.sanguesFrios);
        assertEquals(1, d.sangueFrioGanhas);

        //selo nos jogadores do time 1 na mão 1
        java.util.Map<Long, List<br.com.aj.truco.classe.PartidaJogadaJogador>> mesa = new java.util.HashMap<>();
        List<br.com.aj.truco.classe.PartidaJogadaJogador> linhas = new java.util.ArrayList<>();
        for (long[] jt : new long[][]{{1, ViradasUtilTest.T1}, {2, ViradasUtilTest.T2}}) {
            br.com.aj.truco.classe.PartidaJogadaJogador l = new br.com.aj.truco.classe.PartidaJogadaJogador();
            l.setPartidaJogadaID(1);
            l.setJogadorID(jt[0]);
            l.setTimeID(jt[1]);
            linhas.add(l);
        }
        mesa.put(1L, linhas);
        d.comMesa(mesa);
        assertTrue(d.selos(1).contains(DestaquesUtil.SELO_SANGUE_FRIO));
        assertTrue(!d.selos(2).contains(DestaquesUtil.SELO_SANGUE_FRIO));
    }

    @Test
    public void sangueFrio_empateNaoAparece() {
        int jogou = br.com.aj.truco.classe.PartidaJogada.MAO_DE_ONZE_JOGOU;
        br.com.aj.truco.classe.Mao doTime2 = ViradasUtilTest.mao(1, 4, 11, 3, 2, ViradasUtilTest.T2);
        doTime2.MaoDeOnze = jogou;
        DestaquesUtil d = DestaquesUtil.calcular(null, null, null,
                Arrays.asList(maoDeOnze(1, jogou, ViradasUtilTest.T1), doTime2), 6, false);
        assertTrue(d.sanguesFrios.isEmpty());
    }

    @Test
    public void gargantaDeOuro_corridaNaoConta() {
        PedidoTrucoResumo ana = pedidos(1, 2, 2);   //2 trucos, o adversário correu dos dois
        ana.Corridas = 2;
        ana.PontosCorridos = 2;
        PedidoTrucoResumo bia = pedidos(2, 1, 1);   //1 truco aceito e ganho

        DestaquesUtil d = DestaquesUtil.calcular(null, Arrays.asList(ana, bia), false);

        assertSame(bia, d.melhorPedido);
        assertEquals(1, d.pontosGanhos);
        assertEquals(1, d.pedidosGanhos);
        assertEquals(1, d.pedidosTotal);
        //só corridas: ninguém é Garganta de Ouro
        assertNull(DestaquesUtil.calcular(null, Collections.singletonList(ana), false).melhorPedido);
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

    @Test
    public void maoDeVaca_saldoPositivoPedindoMenosQueAMedia() {
        PartidaJogador quieto = pe(1, 10, 2);     //+8, nenhum pedido
        PartidaJogador gritao = pe(2, 6, 1);      //+5, 4 pedidos
        PartidaJogador frio = pe(3, 1, 6);        //-5, 2 pedidos
        List<PartidaJogador> lista = Arrays.asList(quieto, gritao, frio);
        DestaquesUtil d = DestaquesUtil.calcular(lista, Arrays.asList(pedidos(2, 4, 2), pedidos(3, 2, 0)), false);
        assertSame(quieto, d.maoDeVaca);
        assertEquals(0, d.maoDeVacaPedidos);
        assertTrue(d.selos(1).contains(DestaquesUtil.SELO_MAO_DE_VACA));

        //sem pedidos marcados não há como saber quem pede menos
        assertNull(DestaquesUtil.calcular(lista, Collections.emptyList(), false).maoDeVaca);
    }

    @Test
    public void coracaoDeLeao_contaPedidoNaoAceito() {
        PedidoTrucoResumo corridos = pedidos(1, 0, 0);    //um 9 e um 12, e correram dos dois
        corridos.Nove = 1;
        corridos.NoveGanhos = 1;
        corridos.Doze = 1;
        corridos.DozeGanhos = 1;
        corridos.Corridas = 2;
        PedidoTrucoResumo aceito = pedidos(2, 0, 0);
        aceito.Nove = 1;
        aceito.NoveGanhos = 1;
        DestaquesUtil d = DestaquesUtil.calcular(null, Arrays.asList(aceito, corridos), false);
        assertSame(corridos, d.coracaoDeLeao);
        assertEquals(2, d.coracaoDeLeaoPedidos);
    }

    @Test
    public void coracaoDeLeao_maisPedidosDe9Ou12EDesempatePorGanhos() {
        PedidoTrucoResumo a = pedidos(1, 5, 5);
        a.Nove = 2;
        PedidoTrucoResumo b = pedidos(2, 0, 0);
        b.Nove = 1;
        b.Doze = 1;
        b.DozeGanhos = 1;
        DestaquesUtil d = DestaquesUtil.calcular(null, Arrays.asList(a, b), false);
        assertSame(b, d.coracaoDeLeao);
        assertEquals(2, d.coracaoDeLeaoPedidos);

        //só truco não dá Coração de Leão
        assertNull(DestaquesUtil.calcular(null, Collections.singletonList(pedidos(1, 9, 9)), false).coracaoDeLeao);
    }

    /** Partida com virada do time 1, duas quedas de 12 a 0 do time 2 e o pé 7 fechando 2 quedas para o próprio time. */
    private static DestaquesUtil quedasDosTimes() {
        long t1 = ViradasUtilTest.T1, t2 = ViradasUtilTest.T2;
        List<br.com.aj.truco.classe.Mao> maos = new java.util.ArrayList<>(ViradasUtilTest.viradaDe0x9(1)); //T1 vira, pé 7
        maos.add(ViradasUtilTest.mao(1, 0, 0, 12, 8, t2));   //T1 perde de 12 a 0
        maos.add(ViradasUtilTest.mao(1, 0, 0, 12, 7, t2));   //T1 perde de 12 a 0 de novo (pé 7 do time 1)
        maos.add(ViradasUtilTest.mao(1, 0, 0, 12, 7, t1));   //pé 7 fecha para o time 1; T2 perde de 12 a 0
        return DestaquesUtil.calcular(null, null, null, maos, 6, false);
    }

    @Test
    public void carrasco_peQueMaisFechouQuedasParaOProprioTime() {
        DestaquesUtil d = quedasDosTimes();
        assertEquals(Collections.singletonList(7L), d.carrascos);
        assertEquals(2, d.carrascoQuedas);
        assertEquals(DestaquesUtil.SELO_CARRASCO + " " + DestaquesUtil.SELO_VIRADA, d.selos(7));
    }

    @Test
    public void destaquesDosTimes_marrecoFreguesEMaoDeSabao() {
        DestaquesUtil d = quedasDosTimes();
        assertEquals(Collections.singletonList(ViradasUtilTest.T1), d.reisDoMarreco);
        assertEquals(2, d.reiDoMarrecoQuedas);
        assertEquals(Collections.singletonList(ViradasUtilTest.T1), d.fregueses);
        assertEquals(2, d.freguesSeguidas);
        assertEquals(Collections.singletonList(ViradasUtilTest.T2), d.maosDeSabao);
        assertEquals(1, d.maoDeSabaoViradas);
    }

    @Test
    public void morreuNaPraia_timeQueBuscouAte11x11EPerdeu() {
        DestaquesUtil d = DestaquesUtil.calcular(null, null, null, ViradasUtilTest.buscaAte11x11(1, ViradasUtilTest.T1), 6, false);
        assertEquals(Collections.singletonList(ViradasUtilTest.T2), d.morreuNaPraia);
        assertEquals(1, d.morreuNaPraiaQuedas);
        assertTrue(d.presentes().contains(DestaquesUtil.MORREU_NA_PRAIA));
    }

    private static br.com.aj.truco.classe.Corrida corrida(long mao, long timeQueCorreu) {
        br.com.aj.truco.classe.Corrida c = new br.com.aj.truco.classe.Corrida();
        c.PartidaID = 1;
        c.PartidaJogadaID = mao;
        c.TimeID = timeQueCorreu;
        return c;
    }

    @Test
    public void arregao_timeQueMaisCorreuSemEmpate() {
        DestaquesUtil d = DestaquesUtil.calcular(null, null, false)
                .comCorridas(Arrays.asList(corrida(1, 20), corrida(2, 10), corrida(3, 20)));
        assertEquals(Collections.singletonList(20L), d.arregoes);
        assertEquals(2, d.arregaoCorridas);
        assertTrue(d.presentes().contains(DestaquesUtil.ARREGAO));

        //empate: nenhum time
        DestaquesUtil empate = DestaquesUtil.calcular(null, null, false)
                .comCorridas(Arrays.asList(corrida(1, 20), corrida(2, 10)));
        assertTrue(empate.arregoes.isEmpty());
        assertTrue(!empate.presentes().contains(DestaquesUtil.ARREGAO));
    }

    @Test
    public void arregao_seloNosJogadoresDoTimeQueCorreu() {
        java.util.Map<Long, List<br.com.aj.truco.classe.PartidaJogadaJogador>> mesa = new java.util.HashMap<>();
        List<br.com.aj.truco.classe.PartidaJogadaJogador> linhas = new java.util.ArrayList<>();
        for (long[] jt : new long[][]{{1, 10}, {2, 20}, {3, 10}, {4, 20}}) {
            br.com.aj.truco.classe.PartidaJogadaJogador l = new br.com.aj.truco.classe.PartidaJogadaJogador();
            l.setPartidaJogadaID(5);
            l.setJogadorID(jt[0]);
            l.setTimeID(jt[1]);
            linhas.add(l);
        }
        mesa.put(5L, linhas);

        DestaquesUtil d = DestaquesUtil.calcular(null, null, false)
                .comCorridas(Collections.singletonList(corrida(5, 20)))
                .comMesa(mesa);

        assertTrue(d.selos(2).contains(DestaquesUtil.SELO_ARREGAO));
        assertTrue(d.selos(4).contains(DestaquesUtil.SELO_ARREGAO));
        assertTrue(!d.selos(1).contains(DestaquesUtil.SELO_ARREGAO));
    }

    @Test
    public void comMesa_seloDeTimeNosJogadoresQueEstavamNoTime() {
        List<br.com.aj.truco.classe.Mao> maos = ViradasUtilTest.buscaAte11x11(1, ViradasUtilTest.T1);
        long ultimaMao = 77;
        maos.get(maos.size() - 1).PartidaJogadaID = ultimaMao;
        DestaquesUtil d = DestaquesUtil.calcular(null, null, null, maos, 6, false);

        //na mão que fechou a queda: jogadores 2 e 4 no time 2 (que morreu na praia), 1 e 3 no time 1
        java.util.Map<Long, List<br.com.aj.truco.classe.PartidaJogadaJogador>> mesa = new java.util.HashMap<>();
        List<br.com.aj.truco.classe.PartidaJogadaJogador> linhas = new java.util.ArrayList<>();
        for (long[] jt : new long[][]{{1, 1}, {2, 2}, {3, 1}, {4, 2}}) {
            br.com.aj.truco.classe.PartidaJogadaJogador l = new br.com.aj.truco.classe.PartidaJogadaJogador();
            l.setPartidaJogadaID(ultimaMao);
            l.setJogadorID(jt[0]);
            l.setTimeID(jt[1]);
            linhas.add(l);
        }
        mesa.put(ultimaMao, linhas);
        d.comMesa(mesa);

        assertTrue(d.selos(2).contains(DestaquesUtil.SELO_MORREU_NA_PRAIA));
        assertTrue(d.selos(4).contains(DestaquesUtil.SELO_MORREU_NA_PRAIA));
        assertTrue(!d.selos(1).contains(DestaquesUtil.SELO_MORREU_NA_PRAIA));
    }

    @Test
    public void destaquesDosTimes_comEmpateNaoAparecem() {
        //cada time perde uma queda de 12 a 0: empate, sem Rei do Marreco
        List<br.com.aj.truco.classe.Mao> maos = Arrays.asList(
                ViradasUtilTest.mao(1, 0, 0, 12, 1, ViradasUtilTest.T1),
                ViradasUtilTest.mao(1, 0, 0, 12, 2, ViradasUtilTest.T2));
        DestaquesUtil d = DestaquesUtil.calcular(null, null, null, maos, 6, false);
        assertTrue(d.reisDoMarreco.isEmpty());
        assertEquals(0, d.reiDoMarrecoQuedas);
        assertTrue(d.fregueses.isEmpty());
        assertTrue(DestaquesUtil.unico(java.util.Collections.singletonMap(5L, 3), 1).contains(5L));
    }

    @Test
    public void presentes_soOsDestaquesQueApareceram() {
        assertEquals(Arrays.asList(DestaquesUtil.CARRASCO, DestaquesUtil.CORACAO_VALENTE, DestaquesUtil.MAO_DE_SABAO,
                DestaquesUtil.REI_DO_MARRECO, DestaquesUtil.FREGUES), quedasDosTimes().presentes());
        assertTrue(DestaquesUtil.calcular(null, null, false).presentes().isEmpty());
    }

    @Test
    public void maiores_todosOsEmpatadosEmOrdemEComMinimo() {
        java.util.Map<Long, Integer> valores = new java.util.HashMap<>();
        valores.put(3L, 2);
        valores.put(1L, 2);
        valores.put(2L, 1);
        assertEquals(Arrays.asList(1L, 3L), DestaquesUtil.maiores(valores, 2));
        assertTrue(DestaquesUtil.maiores(valores, 3).isEmpty());
    }
}
