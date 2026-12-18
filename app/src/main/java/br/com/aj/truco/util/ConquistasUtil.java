package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.QuedaFechada;

/** Conquistas acumuladas por jogador: medalhas (bronze, prata e ouro) e coleção de selos (sem Android: testável). */
public class ConquistasUtil {

    public static final int NENHUM = 0, BRONZE = 1, PRATA = 2, OURO = 3;
    public static final String[] EMOJI_NIVEL = {"", "🥉", "🥈", "🥇"};

    /** Uma medalha: o que conta e os valores de bronze, prata e ouro. */
    public static class Regra {
        public final String emoji;
        public final int nome;
        public final int[] alvos;

        Regra(String emoji, int nome, int bronze, int prata, int ouro) {
            this.emoji = emoji;
            this.nome = nome;
            this.alvos = new int[]{bronze, prata, ouro};
        }
    }

    //posição de cada medalha nos valores do jogador
    public static final int QUEDAS = 0, MAOS_PE = 1, PARTIDAS = 2, PEDIDOS = 3, DOZE = 4,
            SEQUENCIA = 5, VIRADAS = 6, CARRASCO = 7, DOZE_A_ZERO = 8;

    public static final List<Regra> REGRAS = Arrays.asList(
            new Regra("🏆", R.string.conquista_quedas, 10, 50, 100),
            new Regra("🃏", R.string.conquista_maos_pe, 50, 200, 500),
            new Regra("🎲", R.string.conquista_partidas, 10, 50, 100),
            new Regra("🗣️", R.string.conquista_pedidos, 10, 50, 100),
            new Regra("💣", R.string.conquista_doze, 1, 5, 10),
            new Regra("🔥", R.string.conquista_sequencia, 3, 5, 10),
            new Regra("⚔️", R.string.conquista_viradas, 1, 5, 10),
            new Regra("🪓", R.string.conquista_carrasco, 10, 50, 100),
            new Regra("🦆", R.string.conquista_doze_a_zero, 1, 5, 10));

    /** Medalha alcançada: nível e, se não for ouro, o próximo nível e o valor que falta alcançar. */
    public static class Medalha {
        public Regra regra;
        public int valor;
        public int nivel;
        public int proximoNivel;
        public int proximoAlvo;
    }

    /** Conquistas de um jogador. */
    public static class Conquistas {
        public long JogadorID;
        public final List<Medalha> medalhas = new ArrayList<>();
        //selo → vezes, do mais ganho para o menos
        public final Map<String, Integer> selos = new LinkedHashMap<>();
        public int ouros, pratas, bronzes;

        public boolean vazia() {
            return medalhas.isEmpty() && selos.isEmpty();
        }
    }

    private ConquistasUtil() {
    }

    public static int nivel(int valor, Regra regra) {
        int nivel = NENHUM;
        for (int i = 0; i < regra.alvos.length; i++)
            if (valor >= regra.alvos[i])
                nivel = i + 1;
        return nivel;
    }

    /**
     * Valores de cada medalha por jogador.
     *
     * @param estatisticas    todas as linhas de PartidaJogador (uma por jogador e partida)
     * @param pedidos         resumo dos pedidos de todas as partidas, por jogador
     * @param quedas          quedas fechadas de todas as partidas, em ordem
     * @param timesPorPartida partidaID → (jogadorID → timeID do jogador naquela partida)
     */
    public static Map<Long, int[]> valores(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos,
                                           List<ViradasUtil.Queda> quedas, Map<Long, Map<Long, Long>> timesPorPartida,
                                           int desvantagemMinima) {
        Map<Long, int[]> valores = new HashMap<>();
        for (PartidaJogador p : estatisticas) {
            if (p.getVitoria() + p.getDerrota() + p.getQuedasGanhas() + p.getQuedasPerdidas() == 0)
                continue;
            int[] v = de(valores, p.getJogadorID());
            v[QUEDAS] += p.getQuedasGanhas();
            v[MAOS_PE] += p.getVitoria();
            v[PARTIDAS]++;
        }
        for (PedidoTrucoResumo p : pedidos) {
            int[] v = de(valores, p.JogadorID);
            //só pedido aceito: a corrida conta como ganho no resumo
            v[PEDIDOS] += p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos - p.Corridas;
            v[DOZE] += p.DozeGanhos;
        }
        for (Map.Entry<Long, SequenciasUtil.Sequencia> e
                : SequenciasUtil.porJogador(new ArrayList<QuedaFechada>(quedas), timesPorPartida).entrySet())
            de(valores, e.getKey())[SEQUENCIA] = e.getValue().maior;
        for (ViradasUtil.Queda q : quedas) {
            if (q.peVenceu && q.PeID > 0)
                de(valores, q.PeID)[CARRASCO]++;
            Map<Long, Long> times = timesPorPartida.get(q.PartidaID);
            if (times == null)
                continue;
            for (Map.Entry<Long, Long> jogador : times.entrySet()) {
                if (jogador.getValue() != q.TimeVencedorID)
                    continue;
                int[] v = de(valores, jogador.getKey());
                if (q.virada(desvantagemMinima))
                    v[VIRADAS]++;
                if (q.perdedorFinal == 0)
                    v[DOZE_A_ZERO]++;
            }
        }
        return valores;
    }

    private static int[] de(Map<Long, int[]> valores, long jogadorID) {
        return valores.computeIfAbsent(jogadorID, k -> new int[REGRAS.size()]);
    }

    /** Soma os selos de uma partida ("👑 🪓") na coleção do jogador. */
    public static void somarSelos(Map<Long, Map<String, Integer>> colecao, long jogadorID, String selos) {
        if (selos == null || selos.trim().isEmpty())
            return;
        Map<String, Integer> doJogador = colecao.computeIfAbsent(jogadorID, k -> new LinkedHashMap<>());
        for (String selo : selos.trim().split("\\s+"))
            doJogador.merge(selo, 1, Integer::sum);
    }

    /** Conquistas de um jogador a partir dos valores e da coleção de selos (null = nada). */
    public static Conquistas montar(long jogadorID, int[] valores, Map<String, Integer> selos) {
        Conquistas c = new Conquistas();
        c.JogadorID = jogadorID;
        if (valores != null)
            for (int i = 0; i < REGRAS.size(); i++) {
                Regra regra = REGRAS.get(i);
                int nivel = nivel(valores[i], regra);
                if (nivel == NENHUM)
                    continue;
                Medalha m = new Medalha();
                m.regra = regra;
                m.valor = valores[i];
                m.nivel = nivel;
                if (nivel < OURO) {
                    m.proximoNivel = nivel + 1;
                    m.proximoAlvo = regra.alvos[nivel];
                }
                c.medalhas.add(m);
                if (nivel == OURO)
                    c.ouros++;
                else if (nivel == PRATA)
                    c.pratas++;
                else
                    c.bronzes++;
            }
        //medalhas de nível mais alto primeiro (empate: na ordem das regras)
        c.medalhas.sort(Comparator.comparingInt((Medalha m) -> m.nivel).reversed());
        if (selos != null) {
            List<Map.Entry<String, Integer>> lista = new ArrayList<>(selos.entrySet());
            lista.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
            for (Map.Entry<String, Integer> e : lista)
                c.selos.put(e.getKey(), e.getValue());
        }
        return c;
    }

    /** Mais ouros primeiro, depois pratas, bronzes e quantidade de selos. */
    public static List<Conquistas> ordenar(Collection<Conquistas> conquistas) {
        List<Conquistas> lista = new ArrayList<>(conquistas);
        lista.sort(Comparator.comparingInt((Conquistas c) -> c.ouros)
                .thenComparingInt(c -> c.pratas)
                .thenComparingInt(c -> c.bronzes)
                .thenComparingInt(c -> c.selos.values().stream().mapToInt(Integer::intValue).sum())
                .reversed());
        return lista;
    }
}
