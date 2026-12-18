package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.DuplaResumo;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.QuedaFechada;

///Duplas pela mesa de cada mão, com as partidas antigas pelo resumo (DuplasUtil)
public class DuplasUtilTest {

    private static QuedaFechada queda(long partida, long mao, long vencedor) {
        QuedaFechada q = new QuedaFechada();
        q.PartidaID = partida;
        q.PartidaJogadaID = mao;
        q.TimeVencedorID = vencedor;
        q.TimePerdedorID = vencedor == 1 ? 2 : 1;
        return q;
    }

    /** Mesa da mão: pares (jogador, time). */
    private static List<PartidaJogadaJogador> mesa(long mao, long... jogadorTime) {
        List<PartidaJogadaJogador> linhas = new ArrayList<>();
        for (int i = 0; i < jogadorTime.length; i += 2) {
            PartidaJogadaJogador l = new PartidaJogadaJogador();
            l.setPartidaJogadaID(mao);
            l.setJogadorID(jogadorTime[i]);
            l.setTimeID(jogadorTime[i + 1]);
            linhas.add(l);
        }
        return linhas;
    }

    private static DuplaResumo resumo(long partida, long j1, long j2, int ganhas, int perdidas) {
        DuplaResumo d = new DuplaResumo();
        d.PartidaID = partida;
        d.Jogador1ID = j1;
        d.Jogador2ID = j2;
        d.QuedasGanhas = ganhas;
        d.QuedasPerdidas = perdidas;
        return d;
    }

    private static DuplaResumo achar(List<DuplaResumo> duplas, long j1, long j2) {
        for (DuplaResumo d : duplas)
            if (d.Jogador1ID == j1 && d.Jogador2ID == j2)
                return d;
        return null;
    }

    @Test
    public void comMesa_contaPelaDuplaQueEstavaJuntaNaQueda() {
        //partida 1: Ana(1) e Bia(2) no time 1 na 1ª queda; depois Bia troca com Caio(3)
        Map<Long, List<PartidaJogadaJogador>> mesa = new HashMap<>();
        mesa.put(10L, mesa(10, 1, 1, 2, 1, 3, 2, 4, 2));
        mesa.put(20L, mesa(20, 1, 1, 3, 1, 2, 2, 4, 2));
        List<QuedaFechada> quedas = Arrays.asList(queda(1, 10, 1), queda(1, 20, 2));
        //o resumo antigo (pelo time final) diria Ana e Caio juntos nas duas: é ignorado
        List<DuplaResumo> resumo = Collections.singletonList(resumo(1, 1, 3, 1, 1));

        List<DuplaResumo> duplas = DuplasUtil.juntar(resumo, quedas, mesa);

        DuplaResumo anaBia = achar(duplas, 1, 2);
        assertEquals(1, anaBia.QuedasGanhas);
        assertEquals(0, anaBia.QuedasPerdidas);
        DuplaResumo anaCaio = achar(duplas, 1, 3);
        assertEquals(0, anaCaio.QuedasGanhas);
        assertEquals(1, anaCaio.QuedasPerdidas);
        assertEquals(1, anaCaio.Partidas);
    }

    @Test
    public void semMesa_usaOResumoDaPartida() {
        //partida 2 antiga (sem mesa) e partida 3 com uma queda sem mesa: as duas pelo resumo
        Map<Long, List<PartidaJogadaJogador>> mesa = new HashMap<>();
        mesa.put(30L, mesa(30, 1, 1, 2, 1));
        List<QuedaFechada> quedas = Arrays.asList(queda(2, 5, 1), queda(3, 30, 1), queda(3, 31, 2));
        List<DuplaResumo> resumo = Arrays.asList(resumo(2, 1, 2, 2, 1), resumo(3, 1, 2, 1, 1));

        DuplaResumo anaBia = achar(DuplasUtil.juntar(resumo, quedas, mesa), 1, 2);
        assertEquals(3, anaBia.QuedasGanhas);
        assertEquals(2, anaBia.QuedasPerdidas);
        assertEquals(2, anaBia.Partidas);

        //dupla sem quedas não aparece
        assertTrue(DuplasUtil.juntar(Collections.singletonList(resumo(4, 1, 2, 0, 0)),
                new ArrayList<>(), new HashMap<>()).isEmpty());
    }
}
