package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.RankingJogador;

public class JogadoresVisiveisUtilTest {

    private static Jogador jogador(long id, Boolean ativo) {
        Jogador j = new Jogador();
        j.setJogadorID(id);
        j.setAtivo(ativo);
        return j;
    }

    private static RankingJogador linha(long id, long id2) {
        RankingJogador r = new RankingJogador();
        r.JogadorID = id;
        r.Jogador2ID = id2;
        return r;
    }

    private static Set<Long> ids(Long... ids) {
        return new HashSet<>(Arrays.asList(ids));
    }

    private final List<Jogador> jogadores = Arrays.asList(jogador(1, true), jogador(2, true), jogador(3, false), jogador(4, null));

    @Test
    public void todos_naoFiltra() {
        Set<Long> visiveis = JogadoresVisiveisUtil.visiveis(JogadoresVisiveisUtil.TODOS, jogadores, ids(1L));
        assertNull(visiveis);
        assertTrue(JogadoresVisiveisUtil.mostrar(visiveis, 3));
        assertEquals(2, JogadoresVisiveisUtil.filtrar(Arrays.asList(linha(1, 0), linha(3, 4)), visiveis).size());
    }

    @Test
    public void ativos_seguemOCadastro() {
        assertEquals(ids(1L, 2L), JogadoresVisiveisUtil.visiveis(JogadoresVisiveisUtil.ATIVOS, jogadores, ids(3L)));
    }

    @Test
    public void escolhidos_jogadorNovoEExcluidoFicamDeFora() {
        //3 está inativo mas foi marcado; 9 não existe mais; 2 nunca foi marcado
        Set<Long> visiveis = JogadoresVisiveisUtil.visiveis(JogadoresVisiveisUtil.ESCOLHIDOS, jogadores, ids(1L, 3L, 9L));
        assertEquals(ids(1L, 3L), visiveis);
        assertFalse(JogadoresVisiveisUtil.mostrar(visiveis, 2));
    }

    @Test
    public void dupla_precisaDosDois() {
        RankingJogador os2 = linha(1, 2);
        List<RankingJogador> lista = Arrays.asList(linha(1, 3), os2, linha(3, 1));
        assertEquals(Collections.singletonList(os2), JogadoresVisiveisUtil.filtrar(lista, ids(1L, 2L)));
    }
}
