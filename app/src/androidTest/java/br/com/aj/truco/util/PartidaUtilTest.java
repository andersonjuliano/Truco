package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Nova partida e troca de time na partida (PartidaUtil) num banco em memória, que não toca
 * o banco do app. Roda somente em emulador (gradlew connectedDebugAndroidTest).
 */
@RunWith(AndroidJUnit4.class)
public class PartidaUtilTest {

    private AppRoomDatabase dbs;
    private Time timeA, timeB, timeC;
    private long ana, bia, caio, davi;

    @Before
    public void criarBanco() {
        dbs = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                AppRoomDatabase.class).allowMainThreadQueries().build();

        timeA = time("Novos", true, 1);
        timeB = time("Velhos", true, 2);
        timeC = time("Reservas", false, 0);

        ana = jogador("Ana", timeA, 1);
        bia = jogador("Bia", timeB, 2);
        caio = jogador("Caio", timeA, 3);
        davi = jogador("Davi", timeA, 0);   //fora da mesa
    }

    @After
    public void fecharBanco() {
        dbs.close();
    }

    private Time time(String nome, boolean ativo, int ordem) {
        Time t = new Time();
        t.setNome(nome);
        t.setAtivo(ativo);
        t.setOrdem(ordem);
        t.setTimeID(dbs.timeDAO().insert(t));
        return t;
    }

    private long jogador(String nome, Time time, int ordem) {
        Jogador j = new Jogador();
        j.setNome(nome);
        j.setTimeID(time.getTimeID());
        j.setOrdem(ordem);
        j.setAtivo(true);
        return dbs.jogadorDAO().insert(j);
    }

    private long mao(long partidaID, Time time, long jogadorID) {
        PartidaJogada m = new PartidaJogada();
        m.setPartidaID(partidaID);
        m.setTimeID(time.getTimeID());
        m.setJogadorID(jogadorID);
        m.setPontos(3);
        long maoID = dbs.partidaJogadaDAO().insert(m);

        PedidoTruco p = new PedidoTruco();
        p.setPartidaJogadaID(maoID);
        p.setPartidaID(partidaID);
        p.setJogadorID(jogadorID);
        p.setTimeID(time.getTimeID());
        p.setPontos(3);
        p.setGanhou(true);
        dbs.pedidoTrucoDAO().insert(p);
        PartidaUtil.gravarMesa(dbs, partidaID, maoID);
        return maoID;
    }

    private Map<Long, Long> timesDosJogadores(long partidaID) {
        Map<Long, Long> times = new HashMap<>();
        for (PartidaJogador p : dbs.partidaJogadorDAO().getByPartida(partidaID))
            times.put(p.getJogadorID(), p.getTimeJogadorID());
        return times;
    }

    @Test
    public void escolherTimes_comPartida_trocaSoOTimeQueSaiu() {
        long id = PartidaUtil.criarPartida(dbs, timeA, timeB);
        long maoA = mao(id, timeA, ana);
        Partida partida = dbs.partidaDAO().getPartida(id);

        //escolhe Reservas e Velhos: Velhos continua como Time 2, Reservas entra no lugar de Novos
        PartidaUtil.trocarTimesNoBanco(dbs, partida, timeC, timeB);

        Partida depois = dbs.partidaDAO().getPartida(id);
        assertEquals((long) timeC.getTimeID(), depois.getTime1ID());
        assertEquals((long) timeB.getTimeID(), depois.getTime2ID());
        assertEquals((long) timeC.getTimeID(), timeDaMao(maoA));
        assertEquals((Object) timeC.getTimeID(), timesDosJogadores(id).get(ana));
        for (PartidaJogadaJogador linha : dbs.partidaJogadaJogadorDAO().getByPartidaJogada(maoA))
            if (linha.getJogadorID() == ana)
                assertEquals((long) timeC.getTimeID(), linha.getTimeID());
        assertEquals(1, dbs.timeDAO().getTime(timeC.getTimeID()).getOrdem());
        assertEquals(2, dbs.timeDAO().getTime(timeB.getTimeID()).getOrdem());
        assertFalse(dbs.timeDAO().getTime(timeA.getTimeID()).isAtivo());
    }

    @Test
    public void escolherTimes_mesmosTimes_naoMudaNada() {
        long id = PartidaUtil.criarPartida(dbs, timeA, timeB);
        Partida partida = dbs.partidaDAO().getPartida(id);

        //mesmos times em outra ordem: cada um fica na posição em que já estava
        PartidaUtil.trocarTimesNoBanco(dbs, partida, timeB, timeA);

        Partida depois = dbs.partidaDAO().getPartida(id);
        assertEquals((long) timeA.getTimeID(), depois.getTime1ID());
        assertEquals((long) timeB.getTimeID(), depois.getTime2ID());
        assertEquals(1, dbs.timeDAO().getTime(timeA.getTimeID()).getOrdem());
        assertEquals((Object) timeA.getTimeID(), timesDosJogadores(id).get(ana));
    }

    @Test
    public void recalcularPe_refazPelasMaosEMantemQuedas() {
        long id = PartidaUtil.criarPartida(dbs, timeA, timeB);
        mao(id, timeA, ana);   //mão perdida de 3 pontos com a Ana no pé

        //estatística fora de sincronia (como ficava após um Desfazer com erro)
        PartidaJogador errado = dbs.partidaJogadorDAO().getByJogadorPartida(ana, id);
        if (errado == null) {
            errado = new PartidaJogador();
            errado.setJogadorID(ana);
            errado.setPartidaID(id);
            errado.setPartidaJogadorID(dbs.partidaJogadorDAO().insert(errado));
        }
        errado.setVitoria(-2);
        errado.setDerrota(5);
        errado.setPontosGanhos(-6);
        errado.setPontosPerdidos(1);
        errado.somarQuedasGanhas();
        dbs.partidaJogadorDAO().update(errado);

        PartidaUtil.recalcularPe(dbs, id, ana);

        PartidaJogador certo = dbs.partidaJogadorDAO().getByJogadorPartida(ana, id);
        assertEquals(0, certo.getVitoria());
        assertEquals(1, certo.getDerrota());
        assertEquals(0, certo.getPontosGanhos());
        assertEquals(3, certo.getPontosPerdidos());
        assertEquals(1, certo.getQuedasGanhas());   //quedas não são recalculadas

        //sem mãos do jogador: tudo zerado
        PartidaUtil.recalcularPe(dbs, id, bia);
        PartidaJogador semMaos = dbs.partidaJogadorDAO().getByJogadorPartida(bia, id);
        assertEquals(0, semMaos.getVitoria() + semMaos.getDerrota() + semMaos.getPontosGanhos() + semMaos.getPontosPerdidos());
    }

    @Test
    public void excluirPartida_apagaSoOQueEDela() {
        long manter = PartidaUtil.criarPartida(dbs, timeA, timeB);
        long maoManter = mao(manter, timeA, ana);
        long excluir = PartidaUtil.criarPartida(dbs, timeA, timeB);
        mao(excluir, timeA, ana);
        mao(excluir, timeB, bia);
        long vazia = PartidaUtil.criarPartida(dbs, timeA, timeB);

        //sem mãos: só a vazia, e nunca a ativa
        assertEquals(java.util.Collections.singletonList(vazia), dbs.partidaDAO().getSemMaos(manter));
        assertTrue(dbs.partidaDAO().getSemMaos(vazia).isEmpty());

        PartidaUtil.excluirNoBanco(dbs, excluir);

        assertEquals(null, dbs.partidaDAO().getPartida(excluir));
        assertEquals(0, dbs.partidaJogadaDAO().contarByPartida(excluir));
        assertTrue(dbs.partidaJogadorDAO().getByPartida(excluir).isEmpty());
        assertTrue(dbs.partidaJogadaJogadorDAO().getByPartida(excluir).isEmpty());
        for (PartidaJogada m : dbs.partidaJogadaDAO().getAll())
            assertTrue(dbs.pedidoTrucoDAO().getByPartidaJogada(m.getPartidaJogadaID()).size() == 1);
        //a outra partida continua inteira
        assertEquals(1, dbs.partidaJogadaDAO().contarByPartida(manter));
        assertEquals(1, dbs.pedidoTrucoDAO().getByPartidaJogada(maoManter).size());
        assertEquals(3, dbs.partidaJogadorDAO().getByPartida(manter).size());
        assertEquals(3, dbs.partidaJogadaJogadorDAO().getByPartidaJogada(maoManter).size());
    }

    @Test
    public void gravarMesa_soQuemEstaNaMesaComOTime() {
        long id = PartidaUtil.criarPartida(dbs, timeA, timeB);
        long maoID = mao(id, timeA, ana);

        Map<Long, Long> mesa = new HashMap<>();
        for (PartidaJogadaJogador linha : dbs.partidaJogadaJogadorDAO().getByPartidaJogada(maoID))
            mesa.put(linha.getJogadorID(), linha.getTimeID());
        assertEquals(3, mesa.size());
        assertFalse(mesa.containsKey(davi));   //fora da mesa
        assertEquals((Object) timeA.getTimeID(), mesa.get(ana));
        assertEquals((Object) timeB.getTimeID(), mesa.get(bia));
    }

    @Test
    public void novaPartida_soJogadoresDaMesaComOTime() {
        long id = PartidaUtil.criarPartida(dbs, timeA, timeB);

        Partida partida = dbs.partidaDAO().getPartida(id);
        assertEquals((long) timeA.getTimeID(), partida.getTime1ID());
        assertEquals("Novos", partida.getNomeTime1());
        assertEquals((long) timeB.getTimeID(), partida.getTime2ID());
        assertEquals("Velhos", partida.getNomeTime2());

        Map<Long, Long> times = timesDosJogadores(id);
        assertEquals(3, times.size());
        assertFalse(times.containsKey(davi));
        assertEquals((Object) timeA.getTimeID(), times.get(ana));
        assertEquals((Object) timeB.getTimeID(), times.get(bia));
        assertEquals((Object) timeA.getTimeID(), times.get(caio));
    }

    @Test
    public void corrigirPartida_trocaOTimeSoNaquelaPartida() {
        //partida antiga, também com o time A, que não pode mudar
        long antiga = PartidaUtil.criarPartida(dbs, timeA, timeB);
        long maoAntiga = mao(antiga, timeA, ana);

        long atualID = PartidaUtil.criarPartida(dbs, timeA, timeB);
        long maoAtual = mao(atualID, timeA, ana);
        Partida atual = dbs.partidaDAO().getPartida(atualID);

        PartidaUtil.trocarTimeNoBanco(dbs, atual, timeA, timeC);

        //partida atual: time, nome, mãos, pedidos e jogadores no time C
        Partida depois = dbs.partidaDAO().getPartida(atualID);
        assertEquals((long) timeC.getTimeID(), depois.getTime1ID());
        assertEquals("Reservas", depois.getNomeTime1());
        assertEquals((long) timeB.getTimeID(), depois.getTime2ID());
        assertEquals((Object) timeC.getTimeID(), timesDosJogadores(atualID).get(ana));
        assertEquals((Object) timeB.getTimeID(), timesDosJogadores(atualID).get(bia));
        assertEquals((long) timeC.getTimeID(), timeDaMao(maoAtual));
        assertEquals((long) timeC.getTimeID(), dbs.pedidoTrucoDAO().getByPartidaJogada(maoAtual).get(0).getTimeID());

        //partida antiga intacta
        assertEquals((long) timeA.getTimeID(), dbs.partidaDAO().getPartida(antiga).getTime1ID());
        assertEquals((Object) timeA.getTimeID(), timesDosJogadores(antiga).get(ana));
        assertEquals((long) timeA.getTimeID(), timeDaMao(maoAntiga));
        assertEquals((long) timeA.getTimeID(), dbs.pedidoTrucoDAO().getByPartidaJogada(maoAntiga).get(0).getTimeID());

        //cadastro: C ativo no lugar do A (mesma posição) e os jogadores do A passam para o C
        Time a = dbs.timeDAO().getTime(timeA.getTimeID());
        Time c = dbs.timeDAO().getTime(timeC.getTimeID());
        assertFalse(a.isAtivo());
        assertEquals(0, a.getOrdem());
        assertTrue(c.isAtivo());
        assertEquals(1, c.getOrdem());
        assertEquals((Object) timeC.getTimeID(), (Long) dbs.jogadorDAO().getJogador(caio).getTimeID());
    }

    private long timeDaMao(long maoID) {
        for (PartidaJogada m : dbs.partidaJogadaDAO().getAll())
            if (m.getPartidaJogadaID() == maoID)
                return m.getTimeID();
        throw new AssertionError("mão " + maoID + " não encontrada");
    }
}
