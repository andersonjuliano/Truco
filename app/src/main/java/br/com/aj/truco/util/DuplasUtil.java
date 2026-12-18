package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.classe.DuplaResumo;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.QuedaFechada;

/** Quedas de cada dupla, pela mesa gravada em cada mão quando existe (sem Android: testável). */
public class DuplasUtil {

    private DuplasUtil() {
    }

    /**
     * Junta as duplas das partidas. Na partida em que todas as quedas têm a mesa gravada, conta
     * pela dupla que estava junta na mão que fechou cada queda; nas outras (antigas), usa o
     * resumo da partida.
     *
     * @param porPartida  duplas de cada partida pelo time gravado (getDuplasPorPartida)
     * @param quedas      quedas fechadas das mesmas partidas
     * @param mesaPorMao  mesa de cada mão, pelo ID da mão
     */
    public static List<DuplaResumo> juntar(List<DuplaResumo> porPartida, List<QuedaFechada> quedas,
                                           Map<Long, List<PartidaJogadaJogador>> mesaPorMao) {
        //partida coberta: todas as quedas fechadas dela têm a mesa gravada
        Map<Long, Boolean> coberta = new HashMap<>();
        for (QuedaFechada q : quedas)
            coberta.merge(q.PartidaID, mesaPorMao.containsKey(q.PartidaJogadaID), Boolean::logicalAnd);

        Map<String, DuplaResumo> duplas = new LinkedHashMap<>();
        Map<String, Set<Long>> partidas = new HashMap<>();
        for (QuedaFechada q : quedas) {
            if (!coberta.get(q.PartidaID))
                continue;
            List<PartidaJogadaJogador> mesa = mesaPorMao.get(q.PartidaJogadaID);
            for (int i = 0; i < mesa.size(); i++)
                for (int j = i + 1; j < mesa.size(); j++) {
                    PartidaJogadaJogador a = mesa.get(i), b = mesa.get(j);
                    if (a.getTimeID() != b.getTimeID())
                        continue;
                    DuplaResumo d = dupla(duplas, partidas, a.getJogadorID(), b.getJogadorID(), q.PartidaID);
                    d.TimeID = a.getTimeID();
                    if (a.getTimeID() == q.TimeVencedorID)
                        d.QuedasGanhas++;
                    else
                        d.QuedasPerdidas++;
                }
        }
        for (DuplaResumo r : porPartida) {
            if (Boolean.TRUE.equals(coberta.get(r.PartidaID)))
                continue;
            DuplaResumo d = dupla(duplas, partidas, r.Jogador1ID, r.Jogador2ID, r.PartidaID);
            d.QuedasGanhas += r.QuedasGanhas;
            d.QuedasPerdidas += r.QuedasPerdidas;
            if (r.TimeID > 0)
                d.TimeID = r.TimeID;
        }

        List<DuplaResumo> resultado = new ArrayList<>();
        for (Map.Entry<String, DuplaResumo> e : duplas.entrySet()) {
            DuplaResumo d = e.getValue();
            if (d.QuedasGanhas + d.QuedasPerdidas == 0)
                continue;
            d.Partidas = partidas.get(e.getKey()).size();
            resultado.add(d);
        }
        return resultado;
    }

    private static DuplaResumo dupla(Map<String, DuplaResumo> duplas, Map<String, Set<Long>> partidas,
                                     long jogadorA, long jogadorB, long partidaID) {
        long j1 = Math.min(jogadorA, jogadorB), j2 = Math.max(jogadorA, jogadorB);
        String chave = j1 + "-" + j2;
        partidas.computeIfAbsent(chave, k -> new HashSet<>()).add(partidaID);
        return duplas.computeIfAbsent(chave, k -> {
            DuplaResumo d = new DuplaResumo();
            d.Jogador1ID = j1;
            d.Jogador2ID = j2;
            return d;
        });
    }
}
