package br.com.aj.truco.util;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Mao;

/**
 * Duração e ritmo a partir da hora em que cada mão foi marcada (Mao.DataHora; 0 = mão antiga,
 * sem hora). O tempo de uma mão é o intervalo desde a mão anterior com hora; um intervalo acima
 * do limite de pausa (café, jantar, outro dia) conta como a média das mãos normais da partida.
 */
public class TempoUtil {

    /** Limite de pausa padrão (minutos). */
    public static final int PAUSA_PADRAO_MINUTOS = 10;
    /** Tempo mínimo de jogo para mostrar mãos por hora. */
    public static final long MINIMO_RITMO = 30 * 60 * 1000L;
    /** Até esta hora da manhã ainda é a "mesma noite". */
    public static final int FIM_DA_NOITE = 6;

    /** Duração e quantas mãos tiveram o tempo medido. */
    public static class Duracao {
        public long ms;
        public int maos;
    }

    private TempoUtil() {
    }

    /**
     * Tempo de cada mão (PartidaJogadaID → ms), em ordem. Mãos sem hora ou a primeira com hora
     * da partida ficam de fora; pausas valem a média das mãos normais da partida (0 sem média).
     */
    public static Map<Long, Long> temposPorMao(List<? extends Mao> maos, long limitePausa) {
        Map<Long, Long> resultado = new LinkedHashMap<>();
        List<Mao> partida = new ArrayList<>();
        for (Mao m : maos) {
            if (!partida.isEmpty() && partida.get(0).PartidaID != m.PartidaID) {
                temposDaPartida(partida, limitePausa, resultado);
                partida.clear();
            }
            partida.add(m);
        }
        temposDaPartida(partida, limitePausa, resultado);
        return resultado;
    }

    private static void temposDaPartida(List<Mao> maos, long limitePausa, Map<Long, Long> resultado) {
        Map<Long, Long> intervalos = new LinkedHashMap<>();
        long anterior = 0, somaNormal = 0;
        int normais = 0;
        for (Mao m : maos) {
            if (m.DataHora <= 0)
                continue;
            if (anterior > 0 && m.DataHora > anterior) {
                long intervalo = m.DataHora - anterior;
                intervalos.put(m.PartidaJogadaID, intervalo);
                if (intervalo <= limitePausa) {
                    somaNormal += intervalo;
                    normais++;
                }
            }
            anterior = m.DataHora;
        }
        long media = normais > 0 ? somaNormal / normais : 0;
        for (Map.Entry<Long, Long> e : intervalos.entrySet()) {
            long tempo = e.getValue() <= limitePausa ? e.getValue() : media;
            if (tempo > 0)
                resultado.put(e.getKey(), tempo);
        }
    }

    /** Duração de cada partida, com as pausas trocadas pela mão média. */
    public static Map<Long, Duracao> porPartida(List<? extends Mao> maos, long limitePausa) {
        Map<Long, Long> tempos = temposPorMao(maos, limitePausa);
        Map<Long, Duracao> resultado = new LinkedHashMap<>();
        for (Mao m : maos) {
            Long tempo = tempos.get(m.PartidaJogadaID);
            if (tempo == null)
                continue;
            Duracao d = resultado.computeIfAbsent(m.PartidaID, k -> new Duracao());
            d.ms += tempo;
            d.maos++;
        }
        return resultado;
    }

    /** Duração das mãos (zerada se nenhuma tem hora). */
    public static Duracao duracao(List<? extends Mao> maos, long limitePausa) {
        Duracao total = new Duracao();
        for (Duracao d : porPartida(maos, limitePausa).values()) {
            total.ms += d.ms;
            total.maos += d.maos;
        }
        return total;
    }

    /** Preenche a duração de cada queda: soma das mãos desde a queda anterior da partida. */
    public static void preencherDuracao(List<ViradasUtil.Queda> quedas, List<? extends Mao> maos, long limitePausa) {
        Map<Long, Long> tempos = temposPorMao(maos, limitePausa);
        Map<Long, ViradasUtil.Queda> porMaoFinal = new HashMap<>();
        for (ViradasUtil.Queda q : quedas)
            porMaoFinal.put(q.PartidaJogadaID, q);
        long partida = -1, acumulado = 0;
        for (Mao m : maos) {
            if (m.PartidaID != partida) {
                partida = m.PartidaID;
                acumulado = 0;
            }
            acumulado += tempos.getOrDefault(m.PartidaJogadaID, 0L);
            ViradasUtil.Queda q = porMaoFinal.get(m.PartidaJogadaID);
            if (q != null) {
                q.duracao = acumulado;
                acumulado = 0;
            }
        }
    }

    /** Mãos por hora; 0 com menos de meia hora de jogo. */
    public static int maosPorHora(Duracao d) {
        if (d.ms < MINIMO_RITMO)
            return 0;
        return Math.round(d.maos * 3_600_000f / d.ms);
    }

    /** Minutos desde a meia-noite, com a madrugada (antes das 6h) depois das 23h59. */
    public static int horaDaNoite(long dataHora) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dataHora);
        int hora = c.get(Calendar.HOUR_OF_DAY);
        if (hora < FIM_DA_NOITE)
            hora += 24;
        return hora * 60 + c.get(Calendar.MINUTE);
    }

    /** "2h 05min" ou "52min". */
    public static String formatar(Context context, long ms) {
        long minutos = Math.max(1, Math.round(ms / 60000.0));
        if (minutos < 60)
            return context.getString(R.string.duracao_minutos, (int) minutos);
        return context.getString(R.string.duracao_horas, (int) (minutos / 60), (int) (minutos % 60));
    }

    /** Linha "⏱️ 2h 15min de jogo · 18 mãos por hora"; null se a partida não tem mãos com hora. */
    public static String linhaPartida(Context context, List<? extends Mao> maos, long limitePausa) {
        Duracao d = duracao(maos, limitePausa);
        if (d.ms == 0)
            return null;
        int ritmo = maosPorHora(d);
        return ritmo > 0
                ? context.getString(R.string.tempo_partida_ritmo, formatar(context, d.ms), ritmo)
                : context.getString(R.string.tempo_partida, formatar(context, d.ms));
    }
}
