package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.Mao;

///Duração, pausa automática e ritmo pela hora de cada mão (TempoUtil) e recordes de tempo
public class TempoUtilTest {

    static final long MIN = 60000L, LIMITE = 10 * MIN, T1 = 1, T2 = 2;

    /** Mão com id, placar antes e hora em minutos (negativo = sem hora). */
    static Mao mao(long id, long partida, int antes1, int antes2, int pontos, long vencedor, long minuto) {
        Mao m = ViradasUtilTest.mao(partida, antes1, antes2, pontos, 1, vencedor);
        m.PartidaJogadaID = id;
        m.DataHora = minuto < 0 ? 0 : 1_700_000_000_000L + minuto * MIN;
        return m;
    }

    /** Partida 1: mãos de 3 minutos, um café de 30 minutos e uma mão antiga sem hora. */
    static List<Mao> partidaComCafe() {
        return Arrays.asList(
                mao(1, 1, 0, 0, 1, T1, 0),
                mao(2, 1, 1, 0, 1, T1, 3),
                mao(3, 1, 2, 0, 1, T1, 6),
                mao(4, 1, 3, 0, 1, T1, 36),     //café: vale a média (3)
                mao(5, 1, 4, 0, 1, T1, -1),     //sem hora: ignorada
                mao(6, 1, 5, 0, 1, T1, 39));
    }

    @Test
    public void pausaValeAMediaDasMaosNormais() {
        Map<Long, Long> tempos = TempoUtil.temposPorMao(partidaComCafe(), LIMITE);
        assertEquals(3 * MIN, (long) tempos.get(4L));
        assertNull(tempos.get(1L));
        assertNull(tempos.get(5L));
        TempoUtil.Duracao d = TempoUtil.duracao(partidaComCafe(), LIMITE);
        assertEquals(12 * MIN, d.ms);
        assertEquals(4, d.maos);
    }

    @Test
    public void partidaSoComPausaContaZero() {
        List<Mao> maos = Arrays.asList(mao(1, 1, 0, 0, 1, T1, 0), mao(2, 1, 1, 0, 1, T1, 90));
        assertEquals(0, TempoUtil.duracao(maos, LIMITE).ms);
        assertEquals(0, TempoUtil.duracao(Arrays.asList(mao(1, 1, 0, 0, 1, T1, -1)), LIMITE).ms);
    }

    @Test
    public void maosPorHora_soComMeiaHora() {
        TempoUtil.Duracao d = new TempoUtil.Duracao();
        d.ms = 60 * MIN;
        d.maos = 20;
        assertEquals(20, TempoUtil.maosPorHora(d));
        d.ms = 20 * MIN;
        assertEquals(0, TempoUtil.maosPorHora(d));
    }

    @Test
    public void horaDaNoite_madrugadaDepoisDasOnze() {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.DECEMBER, 12, 23, 0);
        long onzeDaNoite = c.getTimeInMillis();
        c.set(2026, Calendar.DECEMBER, 13, 2, 30);
        assertEquals(23 * 60, TempoUtil.horaDaNoite(onzeDaNoite));
        assertTrue(TempoUtil.horaDaNoite(c.getTimeInMillis()) > TempoUtil.horaDaNoite(onzeDaNoite));
    }

    @Test
    public void duracaoDeCadaQueda() {
        List<Mao> maos = Arrays.asList(
                mao(10, 2, 11, 0, 1, T1, 0),    //fecha a 1ª queda na primeira mão: sem tempo
                mao(11, 2, 0, 0, 3, T2, 4),
                mao(12, 2, 0, 3, 9, T2, 7));    //fecha a 2ª queda: 4 + 3 minutos
        List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
        TempoUtil.preencherDuracao(quedas, maos, LIMITE);
        assertEquals(2, quedas.size());
        assertEquals(0, quedas.get(0).duracao);
        assertEquals(7 * MIN, quedas.get(1).duracao);
        assertEquals(quedas.get(1), RecordesUtil.quedaMaisDemorada(quedas));
    }

    @Test
    public void recordes_partidaMaisLongaEAteMaisTarde() {
        List<Mao> maos = new java.util.ArrayList<>(partidaComCafe());   //12 minutos
        maos.add(mao(20, 2, 0, 0, 1, T1, 0));
        maos.add(mao(21, 2, 1, 0, 1, T1, 5));                           //5 minutos
        RecordesUtil.Recorde longa = RecordesUtil.partidaMaisLonga(maos, LIMITE);
        assertEquals(1, longa.PartidaID);
        assertEquals(12, longa.valor);

        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.DECEMBER, 12, 23, 0);
        Mao onze = mao(30, 3, 0, 0, 1, T1, -1);
        onze.DataHora = c.getTimeInMillis();
        c.set(2026, Calendar.DECEMBER, 14, 2, 30);
        Mao madrugada = mao(40, 4, 0, 0, 1, T1, -1);
        madrugada.DataHora = c.getTimeInMillis();
        assertEquals(4, RecordesUtil.ateMaisTarde(Arrays.asList(onze, madrugada)).PartidaID);
        assertNull(RecordesUtil.partidaMaisLonga(Arrays.asList(mao(1, 1, 0, 0, 1, T1, -1)), LIMITE));
    }
}
