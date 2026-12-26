package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;

public class ReparoUtilTest {

    private final List<PartidaJogada> maos = new ArrayList<>();
    private Partida partida;
    private int p1, p2, q1, q2;
    private long id, time;

    @Before
    public void preparar() {
        partida = new Partida();
        partida.setPartidaID(16);
        partida.setTime1ID(3);
        partida.setTime2ID(4);
        time = 3;
    }

    /** Joga uma mão (os times alternam no pé) e devolve o registro dela. */
    private PartidaJogada mao(int vencedor, int pontos) {
        PartidaJogada m = new PartidaJogada();
        m.setPartidaJogadaID(++id);
        m.setPartidaID(16);
        m.setJogadorID(time);
        m.setTimeID(time);
        m.setPontos(pontos);
        m.setPontosTime1(p1);
        m.setPontosTime2(p2);
        m.setVitoriasTime1(q1);
        m.setVitoriasTime2(q2);
        m.setVitoria((vencedor == 1) == (time == 3));
        maos.add(m);
        if (vencedor == 1) p1 += pontos;
        else p2 += pontos;
        if (p1 >= 12 || p2 >= 12) {
            if (p1 >= 12) q1++;
            else q2++;
            p1 = p2 = 0;
        }
        time = time == 3 ? 4 : 3;
        return m;
    }

    private ReparoUtil.Resultado analisar(long ativa) {
        partida.setPontosTime1(p1);
        partida.setPontosTime2(p2);
        partida.setVitoriaTime1(q1);
        partida.setVitoriaTime2(q2);
        return ReparoUtil.analisar(Collections.singletonList(partida), maos, ativa);
    }

    /** Apaga as mãos, repara e confere que voltaram iguais (menos o jogador). */
    private void apagarEConferir(PartidaJogada... apagadas) {
        for (PartidaJogada m : apagadas)
            maos.remove(m);
        ReparoUtil.Resultado r = analisar(0);
        assertEquals(0, r.semSolucao);
        assertEquals(apagadas.length, r.total());
        for (int i = 0; i < apagadas.length; i++) {
            PartidaJogada certa = apagadas[i], nova = r.maos.get(16L).get(i);
            assertEquals(ReparoUtil.JOGADOR_EXCLUIDO_ID, nova.getJogadorID());
            assertEquals(certa.getPartidaJogadaID(), nova.getPartidaJogadaID());
            assertEquals(certa.getTimeID(), nova.getTimeID());
            assertEquals(certa.isVitoria(), nova.isVitoria());
            assertEquals(certa.getPontos(), nova.getPontos());
            assertEquals(certa.getPontosTime1(), nova.getPontosTime1());
            assertEquals(certa.getPontosTime2(), nova.getPontosTime2());
            assertEquals(certa.getVitoriasTime1(), nova.getVitoriasTime1());
            assertEquals(certa.getVitoriasTime2(), nova.getVitoriasTime2());
        }
    }

    @Test
    public void historicoCompleto_nadaAFazer() {
        mao(1, 1);
        mao(2, 3);
        id++;    //número pulado pelo Desfazer: o placar continua certo
        mao(1, 1);
        assertTrue(analisar(0).maos.isEmpty());
        assertEquals(0, analisar(0).semSolucao);
    }

    @Test
    public void maoNoMeio_ePrimeiraMao() {
        PartidaJogada primeira = mao(2, 1);
        mao(1, 1);
        PartidaJogada meio = mao(2, 3);
        mao(1, 1);
        apagarEConferir(primeira, meio);
    }

    @Test
    public void duasSeguidasDoMesmoTime() {
        mao(1, 1);
        PartidaJogada a = mao(1, 1), b = mao(1, 1);
        mao(2, 1);
        apagarEConferir(a, b);
    }

    @Test
    public void maoQueFechouQueda_noMeioENoFim() {
        mao(1, 9);
        mao(1, 1);
        mao(1, 1);
        PartidaJogada fechou = mao(1, 1);
        mao(2, 9);
        mao(2, 1);
        mao(2, 1);
        PartidaJogada ultima = mao(2, 1);
        apagarEConferir(fechou, ultima);
    }

    @Test
    public void semDeducaoSegura_ficaComoEsta() {
        mao(1, 1);
        PartidaJogada a = mao(1, 1), b = mao(2, 1);    //um ponto para cada time: a ordem é desconhecida
        mao(1, 1);
        maos.remove(a);
        maos.remove(b);
        ReparoUtil.Resultado r = analisar(0);
        assertTrue(r.maos.isEmpty());
        assertEquals(1, r.semSolucao);
    }

    @Test
    public void placarEditado_naoCriaMao() {
        mao(1, 1);
        p1 = 4;    //editado no placar, sem número sobrando
        mao(2, 1);
        assertTrue(analisar(0).maos.isEmpty());
        //na partida ativa o fim não é conferido
        p1 = 5;
        assertFalse(analisar(0).maos.isEmpty());
        assertTrue(analisar(16).maos.isEmpty());
    }
}
