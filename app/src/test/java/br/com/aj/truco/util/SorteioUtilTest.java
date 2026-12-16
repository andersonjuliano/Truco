package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

///Sorteio das duplas e alternância da mesa (SorteioUtil)
public class SorteioUtilTest {

    @Test
    public void dividir_metadesIguaisComCadaJogadorUmaVez() {
        List<String> jogadores = Arrays.asList("Ana", "Bia", "Caio", "Duda", "Eder", "Fabi");
        for (int semente = 0; semente < 20; semente++) {
            List<List<String>> times = SorteioUtil.dividir(jogadores, new Random(semente));
            assertEquals(3, times.get(0).size());
            assertEquals(3, times.get(1).size());
            Set<String> todos = new HashSet<>(times.get(0));
            todos.addAll(times.get(1));
            assertEquals(new HashSet<>(jogadores), todos);
        }
    }

    @Test
    public void dividir_sorteiaCombinacoesDiferentes() {
        List<String> jogadores = Arrays.asList("Ana", "Bia", "Caio", "Duda");
        Set<Set<String>> combinacoes = new HashSet<>();
        for (int semente = 0; semente < 50; semente++)
            combinacoes.add(new HashSet<>(SorteioUtil.dividir(jogadores, new Random(semente)).get(0)));
        assertTrue(combinacoes.size() > 1);
    }

    @Test
    public void quantidadeValida_soQuatroOuSeis() {
        assertTrue(SorteioUtil.quantidadeValida(4));
        assertTrue(SorteioUtil.quantidadeValida(6));
        assertFalse(SorteioUtil.quantidadeValida(3));
        assertFalse(SorteioUtil.quantidadeValida(5));
        assertFalse(SorteioUtil.quantidadeValida(8));
    }

    @Test
    public void podeSentar_timesSeAlternam() {
        assertTrue(SorteioUtil.podeSentar(0, 1));
        assertTrue(SorteioUtil.podeSentar(1, 2));
        assertFalse(SorteioUtil.podeSentar(2, 2));
    }
}
