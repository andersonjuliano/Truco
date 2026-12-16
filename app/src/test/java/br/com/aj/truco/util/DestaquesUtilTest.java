package br.com.aj.truco.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;

///Escolha dos destaques (DestaquesUtil.calcular e selos)
public class DestaquesUtilTest {

    private static PartidaJogador jogador(long id, int vitorias, int derrotas, int quedasGanhas, int quedasPerdidas) {
        PartidaJogador p = new PartidaJogador();
        p.setJogadorID(id);
        p.setVitoria(vitorias);
        p.setDerrota(derrotas);
        p.setQuedasGanhas(quedasGanhas);
        p.setQuedasPerdidas(quedasPerdidas);
        return p;
    }

    private static PedidoTrucoResumo pedidos(long id, int truco, int trucoGanhos) {
        PedidoTrucoResumo p = new PedidoTrucoResumo();
        p.JogadorID = id;
        p.Truco = truco;
        p.TrucoGanhos = trucoGanhos;
        return p;
    }

    @Test
    public void melhorPe_desempatePorMenosDerrotas() {
        PartidaJogador a = jogador(1, 5, 4, 0, 0);
        PartidaJogador b = jogador(2, 5, 2, 0, 0);
        DestaquesUtil d = DestaquesUtil.calcular(Arrays.asList(a, b), null, false);
        assertSame(b, d.melhorPe);
    }

    @Test
    public void melhorPedido_desempatePorMenosPedidos() {
        PedidoTrucoResumo a = pedidos(1, 6, 3);
        PedidoTrucoResumo b = pedidos(2, 4, 3);
        DestaquesUtil d = DestaquesUtil.calcular(Collections.emptyList(), Arrays.asList(a, b), false);
        assertSame(b, d.melhorPedido);
        assertEquals(3, d.pedidosGanhos);
        assertEquals(4, d.pedidosTotal);
    }

    @Test
    public void saldoDeQuedas_soQuandoPedidoEPositivo() {
        List<PartidaJogador> lista = Arrays.asList(jogador(1, 0, 0, 3, 1), jogador(2, 0, 0, 1, 3));
        assertNull(DestaquesUtil.calcular(lista, null, false).melhorSaldo);
        assertEquals(1, DestaquesUtil.calcular(lista, null, true).melhorSaldo.getJogadorID());
        //ninguém com saldo positivo: sem destaque
        List<PartidaJogador> empatados = Arrays.asList(jogador(1, 0, 0, 2, 2), jogador(2, 0, 0, 2, 2));
        assertNull(DestaquesUtil.calcular(empatados, null, true).melhorSaldo);
    }

    @Test
    public void semDados_semDestaques() {
        DestaquesUtil d = DestaquesUtil.calcular(null, null, true);
        assertNull(d.melhorPe);
        assertNull(d.melhorPedido);
        assertNull(d.melhorSaldo);
    }

    @Test
    public void selos_doJogadorDestacado() {
        List<PartidaJogador> lista = Arrays.asList(jogador(1, 5, 1, 3, 1), jogador(2, 2, 4, 1, 3));
        DestaquesUtil d = DestaquesUtil.calcular(lista, Collections.singletonList(pedidos(1, 2, 2)), true);
        assertEquals(DestaquesUtil.SELO_PE + " " + DestaquesUtil.SELO_PEDIDOS + " " + DestaquesUtil.SELO_QUEDAS, d.selos(1));
        assertEquals("", d.selos(2));
    }
}
