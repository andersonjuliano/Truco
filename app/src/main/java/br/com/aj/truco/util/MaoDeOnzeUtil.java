package br.com.aj.truco.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.MaoDeOnze;

/** Mão de onze, Rei do 11 e 11 a 11 (sem Android: testável). */
public class MaoDeOnzeUtil {

    /** Contagem de ganhas e perdidas. */
    public static class Placar {
        public int ganhas;
        public int perdidas;

        public int total() {
            return ganhas + perdidas;
        }
    }

    private MaoDeOnzeUtil() {
    }

    /** A mão levou o vencedor a 12 (fechou a queda). */
    public static boolean fechouQueda(MaoDeOnze m) {
        int antes = m.TimeVencedorID == m.Time1ID ? m.PontosTime1 : m.PontosTime2;
        return antes + m.Pontos >= 12;
    }

    public static boolean onzeAOnze(MaoDeOnze m) {
        return m.PontosTime1 == 11 && m.PontosTime2 == 11;
    }

    /**
     * Mãos de onze por jogador: o time do jogador estava com 11 e ganhou ou perdeu a mão
     * (no 11 a 11 conta para os dois times).
     *
     * @param timesPorPartida partidaID → (jogadorID → timeID do jogador naquela partida)
     */
    public static Map<Long, Placar> porJogador(List<MaoDeOnze> maos, Map<Long, Map<Long, Long>> timesPorPartida) {
        Map<Long, Placar> resultado = new HashMap<>();
        for (MaoDeOnze m : maos) {
            Map<Long, Long> times = timesPorPartida.get(m.PartidaID);
            if (times == null)
                continue;
            for (Map.Entry<Long, Long> jogador : times.entrySet()) {
                long time = jogador.getValue();
                boolean comOnze = (time == m.Time1ID && m.PontosTime1 == 11) || (time == m.Time2ID && m.PontosTime2 == 11);
                if (comOnze)
                    somar(resultado, jogador.getKey(), time == m.TimeVencedorID);
            }
        }
        return resultado;
    }

    /**
     * Rei do 11, por pé: ganhas = quedas que o time do pé fechou com algum time em 11;
     * perdidas = as outras mãos com 11 em que ele deu as cartas.
     */
    public static Map<Long, Placar> reiDo11(List<MaoDeOnze> maos) {
        Map<Long, Placar> resultado = new HashMap<>();
        for (MaoDeOnze m : maos)
            somar(resultado, m.JogadorID, m.TimePeID == m.TimeVencedorID && fechouQueda(m));
        return resultado;
    }

    /** Quedas decididas no 11 a 11, por time. */
    public static Map<Long, Placar> onzeAOnzeTimes(List<MaoDeOnze> maos) {
        Map<Long, Placar> resultado = new HashMap<>();
        for (MaoDeOnze m : maos) {
            if (!onzeAOnze(m))
                continue;
            somar(resultado, m.TimeVencedorID, true);
            somar(resultado, m.TimePerdedorID, false);
        }
        return resultado;
    }

    /** Quedas decididas no 11 a 11, pelo pé: o time de quem deu as cartas ganhou ou perdeu. */
    public static Map<Long, Placar> onzeAOnzePe(List<MaoDeOnze> maos) {
        Map<Long, Placar> resultado = new HashMap<>();
        for (MaoDeOnze m : maos)
            if (onzeAOnze(m))
                somar(resultado, m.JogadorID, m.TimePeID == m.TimeVencedorID);
        return resultado;
    }

    private static void somar(Map<Long, Placar> mapa, long chave, boolean ganhou) {
        Placar p = mapa.computeIfAbsent(chave, k -> new Placar());
        if (ganhou)
            p.ganhas++;
        else
            p.perdidas++;
    }
}
