package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import br.com.aj.truco.util.NarradorUtil.Fala;

///Regra do que a narração fala depois de cada mão (NarradorUtil.decidir)
public class NarradorDecisaoTest {

    //mão do time 1 que muda o placar de (antes1 x antes2) para (depois1 x antes2), sem fechar queda
    private static Fala maoTime1(String opcao, int antes1, int depois1, int pontos2) {
        return NarradorUtil.decidir(opcao, antes1, pontos2, depois1, pontos2, false, true, 0, 0);
    }

    private static Fala maoTime2(String opcao, int pontos1, int antes2, int depois2) {
        return NarradorUtil.decidir(opcao, pontos1, antes2, pontos1, depois2, false, false, 0, 0);
    }

    @Test
    public void desligado_naoFalaNada() {
        assertEquals(Fala.NADA, NarradorUtil.decidir(SharedPreferencesUtil.NARRAR_DESLIGADO, 9, 0, 0, 0, true, true, 1, 0));
        assertEquals(Fala.NADA, NarradorUtil.decidir(null, 9, 0, 0, 0, true, true, 1, 0));
    }

    @Test
    public void soQuedas_falaSoAQueda() {
        String opcao = SharedPreferencesUtil.NARRAR_QUEDAS;
        assertEquals(Fala.QUEDA, NarradorUtil.decidir(opcao, 9, 4, 0, 0, true, true, 2, 1));
        assertEquals(Fala.QUEDA_EMPATE, NarradorUtil.decidir(opcao, 9, 4, 0, 0, true, true, 2, 2));
        assertEquals(Fala.NADA, maoTime1(opcao, 8, 11, 5));
    }

    @Test
    public void todaMao_falaOPlacar() {
        assertEquals(Fala.PLACAR, maoTime1(SharedPreferencesUtil.NARRAR_TODA_MAO, 1, 2, 0));
        //a queda tem prioridade sobre o placar
        assertEquals(Fala.QUEDA, NarradorUtil.decidir(SharedPreferencesUtil.NARRAR_TODA_MAO, 11, 4, 0, 0, true, true, 1, 0));
    }

    @Test
    public void maoDeOnze_situacoes() {
        String opcao = SharedPreferencesUtil.NARRAR_MAO_DE_ONZE;
        assertEquals(Fala.MAO_DE_ONZE, maoTime1(opcao, 8, 11, 5));
        //time 2 perdendo chega a 9 com o time 1 em 11
        assertEquals(Fala.CHEGOU_A_NOVE, maoTime2(opcao, 11, 6, 9));
        //time 2 também chega a 11
        assertEquals(Fala.ONZE_A_ONZE, maoTime2(opcao, 11, 9, 11));
        //depois do 11 x 9, toda mão é narrada até fechar a queda
        assertEquals(Fala.PLACAR, maoTime2(opcao, 11, 9, 10));
        assertEquals(Fala.ONZE_A_ONZE, maoTime2(opcao, 11, 10, 11));
        //mão comum e 9 sem o outro em 11 não falam
        assertEquals(Fala.NADA, maoTime1(opcao, 2, 5, 0));
        assertEquals(Fala.NADA, maoTime2(opcao, 8, 6, 9));
    }

    @Test
    public void intermediario_passarPelaMarca() {
        String opcao = SharedPreferencesUtil.NARRAR_INTERMEDIARIO;
        //pulo de 2 para 5 passa pelo 3
        assertEquals(Fala.PLACAR, maoTime1(opcao, 2, 5, 0));
        assertEquals(Fala.PLACAR, maoTime1(opcao, 5, 6, 0));
        assertEquals(Fala.NADA, maoTime1(opcao, 6, 8, 0));
        assertEquals(Fala.PLACAR, maoTime1(opcao, 8, 9, 0));
        assertEquals(Fala.MAO_DE_ONZE, maoTime1(opcao, 9, 11, 0));
    }
}
