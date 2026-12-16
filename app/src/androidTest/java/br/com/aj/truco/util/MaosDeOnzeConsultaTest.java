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

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Mãos com 11 (PartidaJogadaDAO.getMaosDeOnze) e partidas por ano (PartidaDAO) num banco em
 * memória, que não toca o banco do app. Roda somente em emulador (gradlew connectedDebugAndroidTest).
 */
@RunWith(AndroidJUnit4.class)
public class MaosDeOnzeConsultaTest {

    private static final long TIME1 = 10, TIME2 = 20;

    private AppRoomDatabase dbs;

    @Before
    public void criarBanco() {
        dbs = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                AppRoomDatabase.class).allowMainThreadQueries().build();
    }

    @After
    public void fecharBanco() {
        dbs.close();
    }

    private long partida(long data) {
        Partida p = new Partida();
        p.setDataPartida(data);
        p.setTime1ID(TIME1);
        p.setTime2ID(TIME2);
        return dbs.partidaDAO().insert(p);
    }

    private long mao(long partidaID, long pe, long timePe, boolean vitoria, int antes1, int antes2) {
        PartidaJogada m = new PartidaJogada();
        m.setPartidaID(partidaID);
        m.setJogadorID(pe);
        m.setTimeID(timePe);
        m.setVitoria(vitoria);
        m.setPontos(3);
        m.setPontosTime1(antes1);
        m.setPontosTime2(antes2);
        return dbs.partidaJogadaDAO().insert(m);
    }

    private static long data(int ano, int mes, int dia) {
        return new GregorianCalendar(ano, mes, dia, 15, 0).getTimeInMillis();
    }

    @Test
    public void maosDeOnze_comPeEVencedor() {
        long id = partida(data(2026, Calendar.MARCH, 1));
        mao(id, 1, TIME1, true, 5, 3);                        //ninguém com 11: fora
        long onze = mao(id, 1, TIME1, true, 11, 3);           //pé do time 1, time 1 ganhou
        long ferro = mao(id, 2, TIME2, false, 11, 11);        //11 a 11: pé do time 2 perdeu

        List<MaoDeOnze> maos = dbs.partidaJogadaDAO().getMaosDeOnze();
        assertEquals(2, maos.size());
        assertEquals(onze, maos.get(0).PartidaJogadaID);
        assertEquals(1, maos.get(0).JogadorID);
        assertEquals(TIME1, maos.get(0).TimePeID);
        assertEquals(TIME1, maos.get(0).TimeVencedorID);
        assertTrue(MaoDeOnzeUtil.fechouQueda(maos.get(0)));
        assertEquals(ferro, maos.get(1).PartidaJogadaID);
        assertEquals(TIME1, maos.get(1).TimeVencedorID);
        assertEquals(TIME2, maos.get(1).TimePerdedorID);
        assertTrue(MaoDeOnzeUtil.onzeAOnze(maos.get(1)));
    }

    @Test
    public void maos_todasEmOrdemComPlacarEVencedor() {
        long id = partida(data(2026, Calendar.MARCH, 1));
        long primeira = mao(id, 1, TIME1, true, 0, 0);
        long segunda = mao(id, 2, TIME2, true, 3, 0);    //pé do time 2 ganhou

        List<Mao> maos = dbs.partidaJogadaDAO().getMaos();
        assertEquals(2, maos.size());
        assertEquals(primeira, maos.get(0).PartidaJogadaID);
        assertEquals(TIME1, maos.get(0).TimeVencedorID);
        assertEquals(segunda, maos.get(1).PartidaJogadaID);
        assertEquals(3, maos.get(1).PontosTime1);
        assertEquals(TIME2, maos.get(1).TimeVencedorID);
        assertEquals(TIME1, maos.get(1).TimePerdedorID);
    }

    @Test
    public void partidasDoAnoEAnosComPartidas() {
        long a2025 = partida(data(2025, Calendar.DECEMBER, 31));
        long a2026 = partida(data(2026, Calendar.JANUARY, 4));
        long b2026 = partida(data(2026, Calendar.DECEMBER, 20));

        List<Long> ids = dbs.partidaDAO().getIDsEntre(
                new GregorianCalendar(2026, Calendar.JANUARY, 1).getTimeInMillis(),
                new GregorianCalendar(2027, Calendar.JANUARY, 1).getTimeInMillis());
        assertEquals(2, ids.size());
        assertTrue(ids.contains(a2026));
        assertTrue(ids.contains(b2026));
        assertTrue(!ids.contains(a2025));

        List<Integer> anos = dbs.partidaDAO().getAnos();
        assertEquals(2, anos.size());
        assertEquals(2026, (int) anos.get(0));
        assertEquals(2025, (int) anos.get(1));
    }
}
