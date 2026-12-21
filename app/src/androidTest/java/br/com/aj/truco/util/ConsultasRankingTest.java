package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.aj.truco.classe.DuplaResumo;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Consultas do Ranking (duplas, time mais frequente, períodos e evolução) num banco em memória,
 * que não toca o banco do app. Roda somente em emulador (gradlew connectedDebugAndroidTest).
 */
@RunWith(AndroidJUnit4.class)
public class ConsultasRankingTest {

    private static final long TIME_A = 10, TIME_B = 20, TIME_C = 30;

    private AppRoomDatabase dbs;
    private long partida1, partida2, partida3;

    @Before
    public void criarBanco() {
        dbs = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                AppRoomDatabase.class).allowMainThreadQueries().build();

        partida1 = partida(1000);
        jogador(partida1, 1, TIME_A, 3, 1);
        jogador(partida1, 2, TIME_A, 2, 1);
        jogador(partida1, 3, TIME_B, 1, 3);
        jogador(partida1, 4, 0, 2, 2);      //sem time gravado: fica fora das duplas
        jogador(partida1, 5, TIME_B, 1, 3);

        partida2 = partida(2000);
        jogador(partida2, 1, TIME_A, 1, 0);
        jogador(partida2, 2, TIME_A, 1, 2);
        jogador(partida2, 3, TIME_B, 1, 1);
        jogador(partida2, 5, TIME_C, 1, 1);
        jogador(partida2, 6, TIME_C, 0, 0); //sem queda: fora do gráfico de evolução

        partida3 = partida(3000);
        jogador(partida3, 3, TIME_C, 0, 1);
    }

    @After
    public void fecharBanco() {
        dbs.close();
    }

    private long partida(long data) {
        Partida p = new Partida();
        p.setDataPartida(data);
        return dbs.partidaDAO().insert(p);
    }

    private void jogador(long partidaID, long jogadorID, long timeID, int quedasGanhas, int quedasPerdidas) {
        PartidaJogador p = new PartidaJogador();
        p.setPartidaID(partidaID);
        p.setJogadorID(jogadorID);
        p.setTimeJogadorID(timeID);
        p.setQuedasGanhas(quedasGanhas);
        p.setQuedasPerdidas(quedasPerdidas);
        dbs.partidaJogadorDAO().insert(p);
    }

    private static DuplaResumo dupla(List<DuplaResumo> duplas, long jogador1, long jogador2) {
        for (DuplaResumo d : duplas)
            if (d.Jogador1ID == jogador1 && d.Jogador2ID == jogador2)
                return d;
        throw new AssertionError("dupla " + jogador1 + "/" + jogador2 + " não encontrada em " + duplas.size());
    }

    @Test
    public void corridas_timeQueCorreuEOAdversarioDeQuemPediu() {
        Partida p = new Partida();
        p.setDataPartida(4000);
        p.setTime1ID(TIME_A);
        p.setTime2ID(TIME_B);
        long partida = dbs.partidaDAO().insert(p);
        pedido(partida, 101, TIME_A, true);    //A pediu e B correu
        pedido(partida, 102, TIME_B, true);    //B pediu e A correu
        pedido(partida, 103, TIME_A, false);   //não correu: fora

        //mão de 11: o time B, com 11, correu
        br.com.aj.truco.classe.PartidaJogada mao = new br.com.aj.truco.classe.PartidaJogada();
        mao.setPartidaID(partida);
        mao.setTimeID(TIME_A);
        mao.setJogadorID(1);
        mao.setPontos(1);
        mao.setPontosTime1(5);
        mao.setPontosTime2(11);
        mao.setVitoria(true);
        mao.setMaoDeOnze(br.com.aj.truco.classe.PartidaJogada.MAO_DE_ONZE_CORREU);
        long maoID = dbs.partidaJogadaDAO().insert(mao);

        //em ordem de mão: a mão de 11 (ID 1) e depois os pedidos (101 e 102)
        List<br.com.aj.truco.classe.Corrida> corridas = dbs.pedidoTrucoDAO().getCorridas();
        assertEquals(3, corridas.size());
        assertEquals(maoID, corridas.get(0).PartidaJogadaID);
        assertEquals(TIME_B, corridas.get(0).TimeID);
        assertEquals(101, corridas.get(1).PartidaJogadaID);
        assertEquals(TIME_B, corridas.get(1).TimeID);
        assertEquals(TIME_A, corridas.get(2).TimeID);
        assertEquals(partida, corridas.get(2).PartidaID);
    }

    /** Amigo da Onça: só o pedido perdido do parceiro do pé, com peso. */
    @Test
    public void amigoDaOnca_pedidoPerdidoComOParceiroNoPe() {
        Partida p = new Partida();
        p.setDataPartida(5000);
        p.setTime1ID(TIME_A);
        p.setTime2ID(TIME_B);
        long partida = dbs.partidaDAO().insert(p);
        br.com.aj.truco.classe.PartidaJogada mao = new br.com.aj.truco.classe.PartidaJogada();
        mao.setPartidaID(partida);
        mao.setTimeID(TIME_A);
        mao.setJogadorID(1);   //Ana dá as cartas pelo time A
        mao.setPontos(6);
        long maoID = dbs.partidaJogadaDAO().insert(mao);

        pedidoNaMao(partida, maoID, 2, TIME_A, br.com.aj.truco.classe.PedidoTruco.TRUCO, false);   //parceiro perdeu: conta 1
        pedidoNaMao(partida, maoID, 2, TIME_A, br.com.aj.truco.classe.PedidoTruco.SEIS, false);    //seis perdido: conta 2
        pedidoNaMao(partida, maoID, 2, TIME_A, br.com.aj.truco.classe.PedidoTruco.TRUCO, true);    //ganhou: fora
        pedidoNaMao(partida, maoID, 1, TIME_A, br.com.aj.truco.classe.PedidoTruco.TRUCO, false);   //o próprio pé: fora
        pedidoNaMao(partida, maoID, 3, TIME_B, br.com.aj.truco.classe.PedidoTruco.TRUCO, false);   //adversário do pé: fora

        for (br.com.aj.truco.classe.PedidoTrucoResumo r : dbs.pedidoTrucoDAO().getResumoByPartida(partida)) {
            if (r.JogadorID == 2) {
                assertEquals(2, r.PerdidosNoPeDoParceiro);
                assertEquals(3, r.PontosPerdidosNoPeDoParceiro);
            } else {
                assertEquals(0, r.PerdidosNoPeDoParceiro);
                assertEquals(0, r.PontosPerdidosNoPeDoParceiro);
            }
        }
    }

    /** Corridas por tipo de pedido no resumo (para mostrar só os aceitos). */
    @Test
    public void resumo_corridasPorTipo() {
        Partida p = new Partida();
        p.setDataPartida(6000);
        p.setTime1ID(TIME_A);
        p.setTime2ID(TIME_B);
        long partida = dbs.partidaDAO().insert(p);
        pedido(partida, 201, TIME_A, true);    //truco corrido
        pedido(partida, 202, TIME_A, false);   //truco aceito e ganho
        br.com.aj.truco.classe.PedidoTruco seis = new br.com.aj.truco.classe.PedidoTruco();
        seis.setPartidaID(partida);
        seis.setPartidaJogadaID(203);
        seis.setJogadorID(1);
        seis.setTimeID(TIME_A);
        seis.setPontos(br.com.aj.truco.classe.PedidoTruco.SEIS);
        seis.setGanhou(true);
        seis.setCorreu(true);
        dbs.pedidoTrucoDAO().insert(seis);

        br.com.aj.truco.classe.PedidoTrucoResumo r = dbs.pedidoTrucoDAO().getResumoByPartida(partida).get(0);
        assertEquals(2, r.Truco);
        assertEquals(1, r.TrucoCorridos);
        assertEquals(1, r.SeisCorridos);
        assertEquals(0, r.NoveCorridos);
        assertEquals(1, r.aceitos());
        assertEquals(1, r.aceitosGanhos());
    }

    private void pedidoNaMao(long partidaID, long maoID, long jogadorID, long timeID, int pontos, boolean ganhou) {
        br.com.aj.truco.classe.PedidoTruco pedido = new br.com.aj.truco.classe.PedidoTruco();
        pedido.setPartidaID(partidaID);
        pedido.setPartidaJogadaID(maoID);
        pedido.setJogadorID(jogadorID);
        pedido.setTimeID(timeID);
        pedido.setPontos(pontos);
        pedido.setGanhou(ganhou);
        dbs.pedidoTrucoDAO().insert(pedido);
    }

    private void pedido(long partidaID, long maoID, long timeID, boolean correu) {
        br.com.aj.truco.classe.PedidoTruco pedido = new br.com.aj.truco.classe.PedidoTruco();
        pedido.setPartidaID(partidaID);
        pedido.setPartidaJogadaID(maoID);
        pedido.setJogadorID(1);
        pedido.setTimeID(timeID);
        pedido.setPontos(br.com.aj.truco.classe.PedidoTruco.TRUCO);
        pedido.setGanhou(true);
        pedido.setCorreu(correu);
        dbs.pedidoTrucoDAO().insert(pedido);
    }

    @Test
    public void duplas_todasAsPartidas_somaOMinimoDosDois() {
        List<DuplaResumo> duplas = dbs.partidaJogadorDAO().getDuplas();
        //1+2 (time A nas partidas 1 e 2) e 3+5 (time B na partida 1); o 4, sem time, não entra
        assertEquals(2, duplas.size());
        DuplaResumo d = dupla(duplas, 1, 2);
        assertEquals(2, d.Partidas);
        assertEquals(2 + 1, d.QuedasGanhas);
        assertEquals(1 + 0, d.QuedasPerdidas);
        assertEquals(0, d.TimeID);
    }

    @Test
    public void duplas_umaPartida_comOTime() {
        List<DuplaResumo> duplas = dbs.partidaJogadorDAO().getDuplasByPartida(partida2);
        //5+6 do time C não fizeram queda juntos (o 6 não tem queda): fora
        assertEquals(1, duplas.size());
        DuplaResumo d = dupla(duplas, 1, 2);
        assertEquals(TIME_A, d.TimeID);
        assertEquals(1, d.QuedasGanhas);
        assertEquals(0, d.QuedasPerdidas);
    }

    @Test
    public void duplas_listaDePartidas() {
        List<DuplaResumo> duplas = dbs.partidaJogadorDAO().getDuplasByPartidas(Collections.singletonList(partida1));
        assertEquals(2, duplas.size());
        DuplaResumo d = dupla(duplas, 1, 2);
        assertEquals(1, d.Partidas);
        assertEquals(2, d.QuedasGanhas);
        assertEquals(1, d.QuedasPerdidas);
        assertEquals(0, d.TimeID);
    }

    @Test
    public void timeMaisFrequente_eDesempatePelaMaisRecente() {
        //jogador 3: B nas partidas 1 e 2, C na 3
        assertEquals(TIME_B, dbs.partidaJogadorDAO().getTimeMaisFrequente(3));
        //jogador 5: B na partida 1 e C na 2: empate, vale a mais recente
        assertEquals(TIME_C, dbs.partidaJogadorDAO().getTimeMaisFrequente(5));
        //jogador 4 só jogou sem time gravado
        assertEquals(0, dbs.partidaJogadorDAO().getTimeMaisFrequente(4));
    }

    @Test
    public void partidasAPartirDeUmaData() {
        List<Long> ids = dbs.partidaDAO().getIDsDesde(2000);
        assertEquals(2, ids.size());
        assertTrue(ids.containsAll(Arrays.asList(partida2, partida3)));
        assertTrue(dbs.partidaDAO().getIDsDesde(5000).isEmpty());
    }

    @Test
    public void evolucao_soComQuedasEEmOrdemDePartida() {
        List<PartidaJogador> lista = dbs.partidaJogadorDAO().getComQuedas();
        //11 registros, menos o jogador 6 da partida 2 (sem queda)
        assertEquals(10, lista.size());
        long anterior = 0;
        for (PartidaJogador p : lista) {
            assertTrue(p.getPartidaID() >= anterior);
            assertTrue(p.getQuedasGanhas() + p.getQuedasPerdidas() > 0);
            anterior = p.getPartidaID();
        }
    }
}
