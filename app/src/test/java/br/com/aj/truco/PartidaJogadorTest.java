package br.com.aj.truco;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.aj.truco.classe.PartidaJogador;

///Regras de quedas por jogador (PartidaJogador)
public class PartidaJogadorTest {

    private static PartidaJogador jogador(int quedasGanhas, int quedasPerdidas) {
        PartidaJogador p = new PartidaJogador();
        p.setQuedasGanhas(quedasGanhas);
        p.setQuedasPerdidas(quedasPerdidas);
        return p;
    }

    @Test
    public void semTroca_mesmosTimesAPartidaToda() {
        //time 1 ganhou 2 e perdeu 1; time 2 o inverso
        List<PartidaJogador> lista = Arrays.asList(jogador(2, 1), jogador(2, 1), jogador(1, 2), jogador(1, 2));
        assertFalse(PartidaJogador.houveTrocaDeIntegrantes(lista));
    }

    @Test
    public void comTroca_jogadorMudouDeTime() {
        List<PartidaJogador> lista = Arrays.asList(jogador(2, 1), jogador(1, 1), jogador(1, 2), jogador(1, 2));
        assertTrue(PartidaJogador.houveTrocaDeIntegrantes(lista));
    }

    @Test
    public void semTroca_listaVaziaOuNula() {
        assertFalse(PartidaJogador.houveTrocaDeIntegrantes(Collections.emptyList()));
        assertFalse(PartidaJogador.houveTrocaDeIntegrantes(null));
    }

    @Test
    public void temQuedas() {
        assertFalse(PartidaJogador.temQuedas(Arrays.asList(jogador(0, 0), jogador(0, 0))));
        assertTrue(PartidaJogador.temQuedas(Arrays.asList(jogador(0, 0), jogador(0, 1))));
        assertFalse(PartidaJogador.temQuedas(null));
    }

    @Test
    public void saldoQuedas() {
        assertEquals(2, jogador(5, 3).SaldoQuedas());
        assertEquals(-4, jogador(0, 4).SaldoQuedas());
        assertEquals(0, jogador(0, 0).SaldoQuedas());
    }
}
