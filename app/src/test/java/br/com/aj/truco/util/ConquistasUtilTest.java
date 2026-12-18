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

import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;

///Medalhas e coleção de selos (ConquistasUtil)
public class ConquistasUtilTest {

    private static final long ANA = 10, BIA = 20, T1 = 1, T2 = 2;

    private static PartidaJogador linha(long jogador, long partida, int maosGanhas, int quedasGanhas) {
        PartidaJogador p = new PartidaJogador();
        p.setJogadorID(jogador);
        p.setPartidaID(partida);
        p.setVitoria(maosGanhas);
        p.setQuedasGanhas(quedasGanhas);
        return p;
    }

    private static ViradasUtil.Queda queda(long partida, long vencedor, boolean virada, int perdedorFinal, long pe) {
        ViradasUtil.Queda q = new ViradasUtil.Queda();
        q.PartidaID = partida;
        q.TimeVencedorID = vencedor;
        q.TimePerdedorID = vencedor == T1 ? T2 : T1;
        q.maiorDesvantagem = virada ? 8 : 0;
        q.perdedorFinal = perdedorFinal;
        q.PeID = pe;
        q.peVenceu = pe > 0;
        return q;
    }

    @Test
    public void nivel_nosLimites() {
        ConquistasUtil.Regra quedas = ConquistasUtil.REGRAS.get(ConquistasUtil.QUEDAS);
        assertEquals(ConquistasUtil.NENHUM, ConquistasUtil.nivel(9, quedas));
        assertEquals(ConquistasUtil.BRONZE, ConquistasUtil.nivel(10, quedas));
        assertEquals(ConquistasUtil.PRATA, ConquistasUtil.nivel(50, quedas));
        assertEquals(ConquistasUtil.OURO, ConquistasUtil.nivel(500, quedas));
    }

    @Test
    public void valores_somamEstatisticasPedidosEQuedas() {
        List<PartidaJogador> linhas = Arrays.asList(linha(ANA, 1, 30, 6), linha(ANA, 2, 25, 5),
                linha(BIA, 1, 0, 0));   //sem nada na partida: não conta como jogada
        PedidoTrucoResumo pedidos = new PedidoTrucoResumo();
        pedidos.JogadorID = ANA;
        pedidos.TrucoGanhos = 8;
        pedidos.DozeGanhos = 2;
        pedidos.Corridas = 3;

        Map<Long, Long> times = new HashMap<>();
        times.put(ANA, T1);
        times.put(BIA, T2);
        Map<Long, Map<Long, Long>> timesPorPartida = new HashMap<>();
        timesPorPartida.put(1L, times);
        List<ViradasUtil.Queda> quedas = Arrays.asList(
                queda(1, T1, true, 0, ANA),
                queda(1, T1, false, 5, ANA),
                queda(1, T2, false, 3, BIA));

        Map<Long, int[]> v = ConquistasUtil.valores(linhas, Collections.singletonList(pedidos), quedas, timesPorPartida, 6);
        int[] ana = v.get(ANA);
        assertEquals(11, ana[ConquistasUtil.QUEDAS]);
        assertEquals(55, ana[ConquistasUtil.MAOS_PE]);
        assertEquals(2, ana[ConquistasUtil.PARTIDAS]);
        assertEquals(7, ana[ConquistasUtil.PEDIDOS]);
        assertEquals(2, ana[ConquistasUtil.DOZE]);
        assertEquals(2, ana[ConquistasUtil.SEQUENCIA]);
        assertEquals(1, ana[ConquistasUtil.VIRADAS]);
        assertEquals(2, ana[ConquistasUtil.CARRASCO]);
        assertEquals(1, ana[ConquistasUtil.DOZE_A_ZERO]);
        assertEquals(0, v.get(BIA)[ConquistasUtil.PARTIDAS]);
        assertEquals(1, v.get(BIA)[ConquistasUtil.CARRASCO]);
    }

    @Test
    public void montar_niveisProximoAlvoESelos() {
        int[] valores = new int[ConquistasUtil.REGRAS.size()];
        valores[ConquistasUtil.QUEDAS] = 63;    //prata, ouro em 100
        valores[ConquistasUtil.DOZE] = 12;      //ouro
        valores[ConquistasUtil.VIRADAS] = 0;    //nada: não aparece
        Map<Long, Map<String, Integer>> colecao = new HashMap<>();
        ConquistasUtil.somarSelos(colecao, ANA, "🪓 👑");
        ConquistasUtil.somarSelos(colecao, ANA, "👑");
        ConquistasUtil.somarSelos(colecao, ANA, "");

        ConquistasUtil.Conquistas c = ConquistasUtil.montar(ANA, valores, colecao.get(ANA));

        assertEquals(2, c.medalhas.size());
        assertEquals(ConquistasUtil.OURO, c.medalhas.get(0).nivel);           //ouro primeiro
        ConquistasUtil.Medalha quedas = c.medalhas.get(1);
        assertEquals(ConquistasUtil.PRATA, quedas.nivel);
        assertEquals(ConquistasUtil.OURO, quedas.proximoNivel);
        assertEquals(100, quedas.proximoAlvo);
        assertEquals(1, c.ouros);
        assertEquals(1, c.pratas);
        assertEquals(Arrays.asList("👑", "🪓"), new ArrayList<>(c.selos.keySet()));
        assertEquals(2, (int) c.selos.get("👑"));
    }

    @Test
    public void ordenar_maisOurosPrimeiroEVazioSemNada() {
        int[] umOuro = new int[ConquistasUtil.REGRAS.size()];
        umOuro[ConquistasUtil.DOZE] = 10;
        int[] duasPratas = new int[ConquistasUtil.REGRAS.size()];
        duasPratas[ConquistasUtil.DOZE] = 5;
        duasPratas[ConquistasUtil.VIRADAS] = 5;
        List<ConquistasUtil.Conquistas> ordem = ConquistasUtil.ordenar(Arrays.asList(
                ConquistasUtil.montar(BIA, duasPratas, null), ConquistasUtil.montar(ANA, umOuro, null)));
        assertEquals(ANA, ordem.get(0).JogadorID);

        assertTrue(ConquistasUtil.montar(BIA, null, null).vazia());
    }
}
