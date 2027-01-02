package br.com.aj.truco.util;

import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.QuedaFechada;

/** Quedas com o histórico do placar, para viradas e recordes (sem Android: testável). */
public class ViradasUtil {

    /** Desvantagem mínima padrão (em pontos) para a queda ser uma virada; configurável de 6 a 11. */
    public static final int DESVANTAGEM_PADRAO = 6;

    /** Queda fechada, com quantas mãos durou e a maior desvantagem que o vencedor teve. */
    public static class Queda extends QuedaFechada {
        public int maos;
        public int maiorDesvantagem;
        //placar no momento da maior desvantagem (vencedor x perdedor)
        public int vencedorNaDesvantagem, perdedorNaDesvantagem;
        //pontos do perdedor quando a queda fechou
        public int perdedorFinal;
        //pé da mão que fechou a queda e se foi o time dele que ganhou
        public long PeID;
        public boolean peVenceu;
        //o perdedor estava com 6 ou menos contra 10 ou 11, buscou até os dois terem 10 ou 11 e perdeu: morreu na praia
        public boolean morreuNaPraia;
        //tempo da queda (milissegundos; TempoUtil.preencherDuracao); 0 = mãos sem hora
        public long duracao;

        /** @param desvantagemMinima pontos atrás que o vencedor precisa ter superado */
        public boolean virada(int desvantagemMinima) {
            return maiorDesvantagem >= desvantagemMinima;
        }
    }

    private ViradasUtil() {
    }

    /**
     * Quedas fechadas a partir das mãos. A queda fecha quando o vencedor da mão chega a 12; a
     * queda que estava em andamento quando a partida mudou fica de fora.
     *
     * @param maos mãos em ordem, com o placar antes de cada uma
     */
    public static List<Queda> quedas(List<? extends Mao> maos) {
        List<Queda> quedas = new ArrayList<>();
        long partida = -1;
        int qtde = 0;
        //maior desvantagem de cada time (1 e 2) e o placar naquele momento
        int desv1 = 0, desv1Time1 = 0, desv1Time2 = 0;
        int desv2 = 0, desv2Time1 = 0, desv2Time2 = 0;
        //time 1 ou 2 esteve com 6 ou menos contra 10 ou 11 ("nadando") e os dois chegaram a 10 ou 11
        boolean nadou1 = false, nadou2 = false, doisNoFim = false;
        for (Mao m : maos) {
            if (m.PartidaID != partida) {
                partida = m.PartidaID;
                qtde = desv1 = desv2 = 0;
                nadou1 = nadou2 = doisNoFim = false;
            }
            qtde++;
            if (m.PontosTime1 >= 10 && m.PontosTime2 <= 6)
                nadou2 = true;
            if (m.PontosTime2 >= 10 && m.PontosTime1 <= 6)
                nadou1 = true;
            if (m.PontosTime1 >= 10 && m.PontosTime2 >= 10)
                doisNoFim = true;
            int diferenca = m.PontosTime2 - m.PontosTime1;
            if (diferenca > desv1) {
                desv1 = diferenca;
                desv1Time1 = m.PontosTime1;
                desv1Time2 = m.PontosTime2;
            }
            if (-diferenca > desv2) {
                desv2 = -diferenca;
                desv2Time1 = m.PontosTime1;
                desv2Time2 = m.PontosTime2;
            }
            boolean venceuTime1 = m.TimeVencedorID == m.Time1ID;
            if ((venceuTime1 ? m.PontosTime1 : m.PontosTime2) + m.Pontos < 12)
                continue;

            Queda q = new Queda();
            q.PartidaID = m.PartidaID;
            q.PartidaJogadaID = m.PartidaJogadaID;
            q.TimeVencedorID = m.TimeVencedorID;
            q.TimePerdedorID = m.TimePerdedorID;
            q.maos = qtde;
            q.PeID = m.JogadorID;
            q.peVenceu = m.TimePeID == m.TimeVencedorID;
            q.morreuNaPraia = doisNoFim && (venceuTime1 ? nadou2 : nadou1);
            if (venceuTime1) {
                q.maiorDesvantagem = desv1;
                q.vencedorNaDesvantagem = desv1Time1;
                q.perdedorNaDesvantagem = desv1Time2;
                q.perdedorFinal = m.PontosTime2;
            } else {
                q.maiorDesvantagem = desv2;
                q.vencedorNaDesvantagem = desv2Time2;
                q.perdedorNaDesvantagem = desv2Time1;
                q.perdedorFinal = m.PontosTime1;
            }
            quedas.add(q);
            qtde = desv1 = desv2 = 0;
            nadou1 = nadou2 = doisNoFim = false;
        }
        return quedas;
    }
}
