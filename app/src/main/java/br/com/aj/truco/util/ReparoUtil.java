package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.classe.Partida;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Recria as mãos apagadas junto com um jogador excluído (versões antigas apagavam as mãos em que
 * ele era o pé). Cada mão guarda o placar de antes dela: a mão seguinte mostra quem ganhou a que
 * sumiu e quanto valeu; o time do pé vem da alternância dos times na mesa.
 */
public class ReparoUtil {

    /** Pé das mãos recriadas: não existe no cadastro, então aparece como "Jogador excluído". */
    public static final long JOGADOR_EXCLUIDO_ID = 999_999_999L;

    private static final int[] VALORES = {1, 3, 6, 9, 12};

    public static class Resultado {
        //mãos a recriar, por partida
        public final Map<Long, List<PartidaJogada>> maos = new LinkedHashMap<>();
        //falhas no placar que não dá para deduzir com segurança
        public int semSolucao;

        public int total() {
            int total = 0;
            for (List<PartidaJogada> lista : maos.values())
                total += lista.size();
            return total;
        }
    }

    /** Placar e quedas num ponto da partida. */
    private static class Estado {
        final int pontos1, pontos2, quedas1, quedas2;

        Estado(int pontos1, int pontos2, int quedas1, int quedas2) {
            this.pontos1 = pontos1;
            this.pontos2 = pontos2;
            this.quedas1 = quedas1;
            this.quedas2 = quedas2;
        }

        static Estado antes(PartidaJogada m) {
            return new Estado(m.getPontosTime1(), m.getPontosTime2(), m.getVitoriasTime1(), m.getVitoriasTime2());
        }

        /** Depois de uma mão: quem chega a 12 ganha a queda e o placar zera. */
        Estado depois(boolean venceuTime1, int pontos) {
            int p1 = pontos1 + (venceuTime1 ? pontos : 0), p2 = pontos2 + (venceuTime1 ? 0 : pontos);
            if (p1 >= 12)
                return new Estado(0, 0, quedas1 + 1, quedas2);
            if (p2 >= 12)
                return new Estado(0, 0, quedas1, quedas2 + 1);
            return new Estado(p1, p2, quedas1, quedas2);
        }

        boolean igual(Estado e) {
            return pontos1 == e.pontos1 && pontos2 == e.pontos2 && quedas1 == e.quedas1 && quedas2 == e.quedas2;
        }
    }

    private ReparoUtil() {
    }

    public static Resultado analisar(AppRoomDatabase dbs, long partidaAtivaID) {
        return analisar(dbs.partidaDAO().getAll(), dbs.partidaJogadaDAO().getAll(), partidaAtivaID);
    }

    /** Grava as mãos recriadas e soma as estatísticas do "Jogador excluído"; tudo ou nada. */
    public static void gravar(AppRoomDatabase dbs, Resultado resultado) {
        dbs.runInTransaction(() -> {
            for (Map.Entry<Long, List<PartidaJogada>> e : resultado.maos.entrySet()) {
                for (PartidaJogada m : e.getValue())
                    dbs.partidaJogadaDAO().insert(m);
                PartidaUtil.recalcularPe(dbs, e.getKey(), JOGADOR_EXCLUIDO_ID);
            }
        });
    }

    /**
     * @param partidaAtivaID o fim desta partida não é conferido: o placar pode ter sido editado
     */
    static Resultado analisar(List<Partida> partidas, List<PartidaJogada> todas, long partidaAtivaID) {
        List<PartidaJogada> ordenadas = new ArrayList<>(todas);
        ordenadas.sort(Comparator.comparingLong(PartidaJogada::getPartidaJogadaID));
        Map<Long, List<PartidaJogada>> porPartida = new HashMap<>();
        //número da mão seguinte e da anterior em todo o banco: só há mão apagada onde sobra número
        Map<Long, Long> anterior = new HashMap<>(), seguinte = new HashMap<>();
        long ultimo = 0;
        for (PartidaJogada m : ordenadas) {
            porPartida.computeIfAbsent(m.getPartidaID(), k -> new ArrayList<>()).add(m);
            anterior.put(m.getPartidaJogadaID(), ultimo);
            seguinte.put(ultimo, m.getPartidaJogadaID());
            ultimo = m.getPartidaJogadaID();
        }

        Resultado resultado = new Resultado();
        for (Partida p : partidas) {
            List<PartidaJogada> maos = porPartida.get(p.getPartidaID());
            if (maos == null)
                continue;
            List<PartidaJogada> novas = new ArrayList<>();
            Estado estado = new Estado(0, 0, 0, 0);
            PartidaJogada antes = null;
            for (PartidaJogada m : maos) {
                if (m.getTimeID() == null || m.getTimeID() <= 0) {
                    //mão muito antiga, sem o time: não dá para saber quem ganhou
                    novas.clear();
                    antes = null;
                    break;
                }
                conferir(p, estado, Estado.antes(m), antes, m,
                        (antes == null ? anterior.get(m.getPartidaJogadaID()) : antes.getPartidaJogadaID()) + 1,
                        m.getPartidaJogadaID(), novas, resultado);
                estado = Estado.antes(m).depois(m.isVitoria() == (m.getTimeID() == p.getTime1ID()), m.getPontos());
                antes = m;
            }
            if (antes != null && p.getPartidaID() != partidaAtivaID) {
                Estado fim = new Estado(p.getPontosTime1(), p.getPontosTime2(), p.getVitoriaTime1(), p.getVitoriaTime2());
                Long limite = seguinte.get(antes.getPartidaJogadaID());
                conferir(p, estado, fim, antes, null, antes.getPartidaJogadaID() + 1,
                        limite == null ? Long.MAX_VALUE : limite, novas, resultado);
            }
            if (!novas.isEmpty())
                resultado.maos.put(p.getPartidaID(), novas);
        }
        return resultado;
    }

    /** Compara o placar esperado com o encontrado e acrescenta as mãos que faltam entre os dois. */
    private static void conferir(Partida p, Estado de, Estado ate, PartidaJogada antes, PartidaJogada depois,
                                 long primeiroID, long limiteID, List<PartidaJogada> novas, Resultado resultado) {
        if (de.igual(ate))
            return;
        List<PartidaJogada> maos = deduzir(p, de, ate, antes, depois, primeiroID, limiteID);
        if (maos == null)
            resultado.semSolucao++;
        else
            novas.addAll(maos);
    }

    /** Uma mão, ou duas de 1 ponto do mesmo time; null se não dá para deduzir. */
    private static List<PartidaJogada> deduzir(Partida p, Estado de, Estado ate, PartidaJogada antes, PartidaJogada depois,
                                               long primeiroID, long limiteID) {
        int ganho1 = ate.pontos1 - de.pontos1, ganho2 = ate.pontos2 - de.pontos2;
        int quedas1 = ate.quedas1 - de.quedas1, quedas2 = ate.quedas2 - de.quedas2;
        boolean venceuTime1;
        int pontos, quantidade = 1;
        if (quedas1 == 0 && quedas2 == 0) {
            if (ganho1 < 0 || ganho2 < 0 || (ganho1 > 0) == (ganho2 > 0))
                return null;
            venceuTime1 = ganho1 > 0;
            pontos = venceuTime1 ? ganho1 : ganho2;
            if (pontos == 2) {
                pontos = 1;
                quantidade = 2;
            } else if (menorValor(pontos) != pontos)
                return null;
        } else {
            //a mão que sumiu fechou a queda: o valor é o menor que leva o vencedor a 12
            if (quedas1 < 0 || quedas2 < 0 || quedas1 + quedas2 != 1 || ate.pontos1 != 0 || ate.pontos2 != 0)
                return null;
            venceuTime1 = quedas1 == 1;
            pontos = menorValor(12 - (venceuTime1 ? de.pontos1 : de.pontos2));
        }
        //cabe na numeração e respeita a alternância dos times no pé
        if (limiteID - primeiroID < quantidade)
            return null;
        if (antes != null && depois != null
                && antes.getTimeID().equals(depois.getTimeID()) != (quantidade == 1))
            return null;

        List<PartidaJogada> maos = new ArrayList<>();
        long timePe = antes != null ? outroTime(p, antes.getTimeID())
                : quantidade == 1 ? outroTime(p, depois.getTimeID()) : depois.getTimeID();
        Estado estado = de;
        for (int i = 0; i < quantidade; i++) {
            PartidaJogada m = new PartidaJogada();
            m.setPartidaJogadaID(primeiroID + i);
            m.setPartidaID(p.getPartidaID());
            m.setJogadorID(JOGADOR_EXCLUIDO_ID);
            m.setTimeID(timePe);
            m.setPontos(pontos);
            m.setPontosTime1(estado.pontos1);
            m.setPontosTime2(estado.pontos2);
            m.setVitoriasTime1(estado.quedas1);
            m.setVitoriasTime2(estado.quedas2);
            m.setVitoria(venceuTime1 == (timePe == p.getTime1ID()));
            maos.add(m);
            estado = estado.depois(venceuTime1, pontos);
            timePe = outroTime(p, timePe);
        }
        return maos;
    }

    private static long outroTime(Partida p, long timeID) {
        return timeID == p.getTime1ID() ? p.getTime2ID() : p.getTime1ID();
    }

    /** Menor valor de mão (1, 3, 6, 9, 12) que alcança os pontos. */
    private static int menorValor(int pontos) {
        for (int valor : VALORES)
            if (valor >= pontos)
                return valor;
        return 12;
    }
}
