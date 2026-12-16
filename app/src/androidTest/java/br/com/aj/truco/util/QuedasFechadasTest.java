package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.QuedaFechada;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Mãos que fecharam queda (PartidaJogadaDAO.getQuedasFechadas) num banco em memória, que não
 * toca o banco do app. Roda somente em emulador (gradlew connectedDebugAndroidTest).
 */
@RunWith(AndroidJUnit4.class)
public class QuedasFechadasTest {

    private static final long TIME1 = 10, TIME2 = 20;

    private AppRoomDatabase dbs;
    private long partidaID;

    @Before
    public void criarBanco() {
        dbs = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                AppRoomDatabase.class).allowMainThreadQueries().build();
        Partida p = new Partida();
        p.setTime1ID(TIME1);
        p.setTime2ID(TIME2);
        partidaID = dbs.partidaDAO().insert(p);
    }

    @After
    public void fecharBanco() {
        dbs.close();
    }

    /** Mão com o placar antes dela; timePe = time do pé, vitoria = o time do pé ganhou. */
    private long mao(long timePe, boolean vitoria, int pontos, int antes1, int antes2) {
        PartidaJogada m = new PartidaJogada();
        m.setPartidaID(partidaID);
        m.setTimeID(timePe);
        m.setJogadorID(1);
        m.setVitoria(vitoria);
        m.setPontos(pontos);
        m.setPontosTime1(antes1);
        m.setPontosTime2(antes2);
        return dbs.partidaJogadaDAO().insert(m);
    }

    @Test
    public void soAsMaosQueFecharamQuedaComOVencedor() {
        mao(TIME1, true, 1, 5, 3);                       //time 1 ganha: 6 x 3, não fecha
        long fecha1 = mao(TIME1, true, 3, 9, 3);         //pé do time 1 ganha: 12, fecha para o time 1
        long fecha2 = mao(TIME1, false, 1, 0, 11);       //pé do time 1 perde: time 2 vai a 12
        mao(TIME2, false, 3, 6, 0);                      //pé do time 2 perde: time 1 vai a 9, não fecha
        long fecha3 = mao(TIME2, true, 6, 9, 8);         //pé do time 2 ganha valendo 6: 14, fecha para o time 2
        mao(0, true, 12, 0, 0);                          //mão antiga sem o time do pé: fora

        List<QuedaFechada> quedas = dbs.partidaJogadaDAO().getQuedasFechadas();
        assertEquals(3, quedas.size());
        assertEquals(fecha1, quedas.get(0).PartidaJogadaID);
        assertEquals(TIME1, quedas.get(0).TimeVencedorID);
        assertEquals(TIME2, quedas.get(0).TimePerdedorID);
        assertEquals(fecha2, quedas.get(1).PartidaJogadaID);
        assertEquals(TIME2, quedas.get(1).TimeVencedorID);
        assertEquals(fecha3, quedas.get(2).PartidaJogadaID);
        assertEquals(TIME2, quedas.get(2).TimeVencedorID);
        assertEquals(TIME1, quedas.get(2).TimePerdedorID);

        assertEquals(3, dbs.partidaJogadaDAO().getQuedasFechadasByPartida(partidaID).size());
        assertEquals(0, dbs.partidaJogadaDAO().getQuedasFechadasByPartida(partidaID + 1).size());
        //as duas últimas quedas foram do time 2
        assertEquals(2, SequenciasUtil.atualDoTime(quedas, TIME2));
    }
}
