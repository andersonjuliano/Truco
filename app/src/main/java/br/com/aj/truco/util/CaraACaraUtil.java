package br.com.aj.truco.util;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.classe.QuedaFechada;

/** Cara a cara entre dois jogadores (sem Android: testável). */
public class CaraACaraUtil {

    public static class Resultado {
        //em times opostos
        public int partidasContra;
        public int ganhasA;
        public int ganhasB;
        public int maiorSequenciaA;
        public int maiorSequenciaB;
        //no mesmo time
        public int partidasJuntos;
        public int ganhasJuntos;
        public int perdidasJuntos;
    }

    private CaraACaraUtil() {
    }

    /**
     * @param quedas          quedas fechadas, em ordem
     * @param timesPorPartida partidaID → (jogadorID → timeID do jogador naquela partida)
     */
    public static Resultado calcular(List<QuedaFechada> quedas, Map<Long, Map<Long, Long>> timesPorPartida, long jogadorA, long jogadorB) {
        Resultado r = new Resultado();
        Set<Long> contra = new HashSet<>(), juntos = new HashSet<>();
        int seqA = 0, seqB = 0;
        for (QuedaFechada q : quedas) {
            Map<Long, Long> times = timesPorPartida.get(q.PartidaID);
            if (times == null || !times.containsKey(jogadorA) || !times.containsKey(jogadorB))
                continue;
            long timeA = times.get(jogadorA), timeB = times.get(jogadorB);
            boolean aJogou = timeA == q.TimeVencedorID || timeA == q.TimePerdedorID;
            boolean bJogou = timeB == q.TimeVencedorID || timeB == q.TimePerdedorID;
            if (!aJogou || !bJogou)
                continue;
            if (timeA == timeB) {
                juntos.add(q.PartidaID);
                if (timeA == q.TimeVencedorID)
                    r.ganhasJuntos++;
                else
                    r.perdidasJuntos++;
            } else {
                contra.add(q.PartidaID);
                if (timeA == q.TimeVencedorID) {
                    r.ganhasA++;
                    seqA++;
                    seqB = 0;
                } else {
                    r.ganhasB++;
                    seqB++;
                    seqA = 0;
                }
                r.maiorSequenciaA = Math.max(r.maiorSequenciaA, seqA);
                r.maiorSequenciaB = Math.max(r.maiorSequenciaB, seqB);
            }
        }
        r.partidasContra = contra.size();
        r.partidasJuntos = juntos.size();
        return r;
    }
}
