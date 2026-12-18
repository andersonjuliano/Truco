package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.com.aj.truco.classe.Corrida;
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
        //recordes de time (recordes dos destaques); 0 nos de jogador
        public long TimeID;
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

    /** Partida com mais tempo de jogo (valor em minutos; null se nenhuma mão tem hora). */
    public static Recorde partidaMaisLonga(List<? extends Mao> maos, long limitePausa) {
        Recorde recorde = null;
        for (Map.Entry<Long, TempoUtil.Duracao> e : TempoUtil.porPartida(maos, limitePausa).entrySet()) {
            int minutos = (int) (e.getValue().ms / 60000);
            if (minutos > 0 && (recorde == null || minutos > recorde.valor))
                recorde = novo(0, e.getKey(), minutos);
        }
        return recorde;
    }

    /** Queda com mais tempo de jogo (duração preenchida por TempoUtil; null se nenhuma tem hora). */
    public static ViradasUtil.Queda quedaMaisDemorada(List<ViradasUtil.Queda> quedas) {
        ViradasUtil.Queda demorada = null;
        for (ViradasUtil.Queda q : quedas)
            if (q.duracao > 0 && (demorada == null || q.duracao > demorada.duracao))
                demorada = q;
        return demorada;
    }

    /** Última mão (com hora) mais tarde da noite, a madrugada contando depois da meia-noite. */
    public static Mao ateMaisTarde(List<? extends Mao> maos) {
        Map<Long, Mao> ultima = new LinkedHashMap<>();
        for (Mao m : maos)
            if (m.DataHora > 0)
                ultima.put(m.PartidaID, m);
        Mao recorde = null;
        for (Mao m : ultima.values())
            if (recorde == null || TempoUtil.horaDaNoite(m.DataHora) > TempoUtil.horaDaNoite(recorde.DataHora))
                recorde = m;
        return recorde;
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

    // ===== Recordes dos destaques: o maior valor de cada destaque numa mesma partida =====

    /** ⚔️ Time com mais viradas numa partida. */
    public static Recorde maisViradas(List<ViradasUtil.Queda> quedas, int desvantagemMinima) {
        List<long[]> eventos = new ArrayList<>();
        for (ViradasUtil.Queda q : quedas)
            if (q.virada(desvantagemMinima))
                eventos.add(new long[]{q.PartidaID, q.TimeVencedorID});
        return maiorNumaPartida(eventos, 1, true);
    }

    /** 🫠 Time que mais sofreu viradas numa partida. */
    public static Recorde maisViradasSofridas(List<ViradasUtil.Queda> quedas, int desvantagemMinima) {
        List<long[]> eventos = new ArrayList<>();
        for (ViradasUtil.Queda q : quedas)
            if (q.virada(desvantagemMinima))
                eventos.add(new long[]{q.PartidaID, q.TimePerdedorID});
        return maiorNumaPartida(eventos, 1, true);
    }

    /** 🏖️ Time que mais morreu na praia numa partida. */
    public static Recorde maisMorreuNaPraia(List<ViradasUtil.Queda> quedas) {
        List<long[]> eventos = new ArrayList<>();
        for (ViradasUtil.Queda q : quedas)
            if (q.morreuNaPraia)
                eventos.add(new long[]{q.PartidaID, q.TimePerdedorID});
        return maiorNumaPartida(eventos, 1, true);
    }

    /** 🦆 Time que mais levou 12 x 0 numa partida. */
    public static Recorde maisDozeAZero(List<ViradasUtil.Queda> quedas) {
        List<long[]> eventos = new ArrayList<>();
        for (ViradasUtil.Queda q : quedas)
            if (q.perdedorFinal == 0)
                eventos.add(new long[]{q.PartidaID, q.TimePerdedorID});
        return maiorNumaPartida(eventos, 1, true);
    }

    /** 🪓 Jogador que mais fechou quedas como pé (o time dele venceu) numa partida; mínimo 2. */
    public static Recorde maiorCarrasco(List<ViradasUtil.Queda> quedas) {
        List<long[]> eventos = new ArrayList<>();
        for (ViradasUtil.Queda q : quedas)
            if (q.peVenceu && q.PeID > 0)
                eventos.add(new long[]{q.PartidaID, q.PeID});
        return maiorNumaPartida(eventos, 2, false);
    }

    /** 🐔 Time que mais correu de pedidos numa partida. */
    public static Recorde maisCorridas(List<Corrida> corridas) {
        List<long[]> eventos = new ArrayList<>();
        for (Corrida c : corridas)
            eventos.add(new long[]{c.PartidaID, c.TimeID});
        return maiorNumaPartida(eventos, 1, true);
    }

    /** 🛒 Maior sequência de quedas perdidas seguidas por um time (zera a cada partida); mínimo 2. */
    public static Recorde maiorFregues(List<? extends QuedaFechada> quedas) {
        Map<Long, Integer> seguidas = new HashMap<>();
        long partida = -1;
        Recorde recorde = null;
        for (QuedaFechada q : quedas) {
            if (q.PartidaID != partida) {
                partida = q.PartidaID;
                seguidas.clear();
            }
            seguidas.put(q.TimeVencedorID, 0);
            int perdidas = seguidas.merge(q.TimePerdedorID, 1, Integer::sum);
            if (perdidas >= 2 && (recorde == null || perdidas > recorde.valor)) {
                recorde = novo(0, q.PartidaID, perdidas);
                recorde.TimeID = q.TimePerdedorID;
            }
        }
        return recorde;
    }

    /**
     * Conta os eventos de cada um (time ou jogador) por partida e fica com o primeiro que chegou
     * ao maior valor.
     *
     * @param eventos {PartidaID, TimeID ou JogadorID}, em ordem
     */
    private static Recorde maiorNumaPartida(List<long[]> eventos, int minimo, boolean deTime) {
        Map<String, Integer> contagem = new HashMap<>();
        Recorde recorde = null;
        for (long[] e : eventos) {
            int total = contagem.merge(e[0] + "-" + e[1], 1, Integer::sum);
            if (total >= minimo && (recorde == null || total > recorde.valor)) {
                recorde = novo(deTime ? 0 : e[1], e[0], total);
                if (deTime)
                    recorde.TimeID = e[1];
            }
        }
        return recorde;
    }

    private static Recorde novo(long jogadorID, long partidaID, int valor) {
        Recorde r = new Recorde();
        r.JogadorID = jogadorID;
        r.PartidaID = partidaID;
        r.valor = valor;
        return r;
    }
}
