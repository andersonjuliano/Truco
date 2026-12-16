package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.PedidoTruco;
import br.com.aj.truco.classe.QuedaFechada;

/**
 * Recordes de todos os tempos (sem Android: testável). Em caso de empate fica quem fez
 * primeiro, como num recorde de verdade; nas mãos de 12, que é um total, ficam todos os empatados.
 */
public class RecordesUtil {

    /** Recorde de um jogador (ou de uma partida, com JogadorID = 0). */
    public static class Recorde {
        public long JogadorID;
        public long PartidaID;
        public int valor;
    }

    /** Mais mãos de 12 ganhas como pé, com os empatados. */
    public static class MaosDe12 {
        public final List<Long> jogadores = new ArrayList<>();
        public int valor;
        //partida da última mão de 12 ganha pelos recordistas
        public long ultimaPartidaID;
    }

    private RecordesUtil() {
    }

    /** Maior sequência de quedas ganhas seguidas (mesma regra do Ranking: partida sem ele não zera). */
    public static Recorde maiorSequencia(List<? extends QuedaFechada> quedas, Map<Long, Map<Long, Long>> timesPorPartida) {
        Recorde recorde = null;
        Map<Long, Integer> atual = new HashMap<>();
        for (QuedaFechada q : quedas) {
            Map<Long, Long> times = timesPorPartida.get(q.PartidaID);
            if (times == null)
                continue;
            for (Map.Entry<Long, Long> jogador : new TreeMap<>(times).entrySet()) {
                long time = jogador.getValue();
                if (time == q.TimePerdedorID)
                    atual.put(jogador.getKey(), 0);
                if (time != q.TimeVencedorID)
                    continue;
                int seguidas = atual.merge(jogador.getKey(), 1, Integer::sum);
                if (recorde == null || seguidas > recorde.valor)
                    recorde = novo(jogador.getKey(), q.PartidaID, seguidas);
            }
        }
        return recorde;
    }

    /** Partida com mais quedas (JogadorID = 0). */
    public static Recorde partidaComMaisQuedas(List<? extends QuedaFechada> quedas) {
        Map<Long, Integer> porPartida = new HashMap<>();
        Recorde recorde = null;
        for (QuedaFechada q : quedas) {
            int total = porPartida.merge(q.PartidaID, 1, Integer::sum);
            if (recorde == null || total > recorde.valor)
                recorde = novo(0, q.PartidaID, total);
        }
        return recorde;
    }

    /** Maior virada (null se nenhuma queda foi virada). */
    public static ViradasUtil.Queda maiorVirada(List<ViradasUtil.Queda> quedas, int desvantagemMinima) {
        ViradasUtil.Queda maior = null;
        for (ViradasUtil.Queda q : quedas)
            if (q.virada(desvantagemMinima) && (maior == null || q.maiorDesvantagem > maior.maiorDesvantagem))
                maior = q;
        return maior;
    }

    /** Queda fechada com menos mãos. */
    public static ViradasUtil.Queda maisRapida(List<ViradasUtil.Queda> quedas) {
        ViradasUtil.Queda rapida = null;
        for (ViradasUtil.Queda q : quedas)
            if (rapida == null || q.maos < rapida.maos)
                rapida = q;
        return rapida;
    }

    /** Queda fechada com mais mãos. */
    public static ViradasUtil.Queda maisLonga(List<ViradasUtil.Queda> quedas) {
        ViradasUtil.Queda longa = null;
        for (ViradasUtil.Queda q : quedas)
            if (longa == null || q.maos > longa.maos)
                longa = q;
        return longa;
    }

    /** Jogador com mais pedidos de seis, nove ou doze numa mesma partida. */
    public static Recorde maisSeisNumaPartida(List<PedidoTruco> pedidos) {
        Map<String, Integer> contagem = new HashMap<>();
        Recorde recorde = null;
        for (PedidoTruco p : pedidos) {
            if (p.getPontos() < 6)
                continue;
            int total = contagem.merge(p.getPartidaID() + "-" + p.getJogadorID(), 1, Integer::sum);
            if (recorde == null || total > recorde.valor)
                recorde = novo(p.getJogadorID(), p.getPartidaID(), total);
        }
        return recorde;
    }

    /** Mais mãos de 12 ganhas como pé (null se ninguém ganhou uma). */
    public static MaosDe12 maosDe12(List<? extends Mao> maos) {
        Map<Long, Integer> porPe = new HashMap<>();
        Map<Long, Long> ultima = new HashMap<>();
        for (Mao m : maos) {
            if (m.Pontos < 12 || m.TimePeID != m.TimeVencedorID)
                continue;
            porPe.merge(m.JogadorID, 1, Integer::sum);
            ultima.put(m.JogadorID, m.PartidaID);
        }
        if (porPe.isEmpty())
            return null;
        MaosDe12 r = new MaosDe12();
        for (Map.Entry<Long, Integer> e : new TreeMap<>(porPe).entrySet()) {
            if (e.getValue() > r.valor) {
                r.jogadores.clear();
                r.valor = e.getValue();
            }
            if (e.getValue() == r.valor)
                r.jogadores.add(e.getKey());
        }
        //a última de todas entre os recordistas (as mãos vêm em ordem, então a maior partida)
        for (long jogador : r.jogadores)
            r.ultimaPartidaID = Math.max(r.ultimaPartidaID, ultima.get(jogador));
        return r;
    }

    private static Recorde novo(long jogadorID, long partidaID, int valor) {
        Recorde r = new Recorde();
        r.JogadorID = jogadorID;
        r.PartidaID = partidaID;
        r.valor = valor;
        return r;
    }
}
