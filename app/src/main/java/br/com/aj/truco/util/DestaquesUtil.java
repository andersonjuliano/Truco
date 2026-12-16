package br.com.aj.truco.util;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.Mao;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Destaques dos jogadores (melhor e pior pé, melhor e pior truqueiro, Rei do 11, viradas, melhor
 * saldo de quedas), usados no Compartilhar placar e na tela de Estatística.
 */
public class DestaquesUtil {

    public static final String SELO_PE = "👑";
    public static final String SELO_PIOR_PE = "🥶";
    public static final String SELO_PEDIDOS = "🎯";
    public static final String SELO_PIOR_PEDIDOS = "🐔";
    public static final String SELO_REI_DO_11 = "🤴";
    public static final String SELO_QUEDAS = "⬆";
    public static final String SELO_VIRADA = "🔄";

    public PartidaJogador melhorPe;
    public PartidaJogador piorPe;
    //truqueiros: pontos com peso (truco 1, seis 2, nove 3, doze 4) e quantidades para o texto
    public PedidoTrucoResumo melhorPedido;
    public int pontosGanhos, pedidosGanhos, pedidosTotal;
    public PedidoTrucoResumo piorPedido;
    public int pontosPerdidos, pedidosPerdidos, pedidosTotalPior;
    //empatados no Rei do 11 (mesmas quedas e mesmas mãos de 11 dando as cartas)
    public final List<Long> reisDo11 = new ArrayList<>();
    public int reiDo11Quedas;
    //viradas por time vencedor, times envolvidos nelas e a maior virada
    public final Map<Long, Integer> viradasPorTime = new HashMap<>();
    public final Set<Long> timesNasViradas = new LinkedHashSet<>();
    public ViradasUtil.Queda maiorVirada;
    //empatados no melhor saldo (mesmo saldo e mesmas quedas ganhas)
    public final List<PartidaJogador> melhoresSaldo = new ArrayList<>();

    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos, boolean considerarQuedas) {
        return calcular(estatisticas, pedidos, null, considerarQuedas);
    }

    /**
     * @param maosDeOnze       mãos com algum time em 11 das partidas mostradas (Rei do 11); null = sem
     * @param considerarQuedas inclui o saldo de quedas (só faz sentido quando houve troca de
     *                         integrantes ou com várias partidas)
     */
    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos,
                                         List<MaoDeOnze> maosDeOnze, boolean considerarQuedas) {
        return calcular(estatisticas, pedidos, maosDeOnze, null, 0, considerarQuedas);
    }

    /**
     * @param maos              todas as mãos das partidas mostradas, em ordem (viradas); null = sem
     * @param desvantagemMinima pontos atrás para a queda ser uma virada
     */
    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos,
                                         List<MaoDeOnze> maosDeOnze, List<Mao> maos, int desvantagemMinima,
                                         boolean considerarQuedas) {
        DestaquesUtil d = new DestaquesUtil();
        if (estatisticas == null)
            estatisticas = new ArrayList<>();

        //saldo de pontos das mãos em que o jogador era o pé (ganhos - perdidos)
        //melhor pé: maior saldo positivo (empate: mais pontos ganhos)
        //pior pé: saldo mais negativo (empate: mais pontos perdidos)
        for (PartidaJogador p : estatisticas) {
            int saldo = p.SaldoPontos();
            if (saldo > 0 && (d.melhorPe == null || saldo > d.melhorPe.SaldoPontos()
                    || (saldo == d.melhorPe.SaldoPontos() && p.getPontosGanhos() > d.melhorPe.getPontosGanhos())))
                d.melhorPe = p;
            if (saldo < 0 && (d.piorPe == null || saldo < d.piorPe.SaldoPontos()
                    || (saldo == d.piorPe.SaldoPontos() && p.getPontosPerdidos() > d.piorPe.getPontosPerdidos())))
                d.piorPe = p;
        }

        //melhor truqueiro: mais pontos ganhos (empate: menos pontos pedidos)
        //pior truqueiro: mais pontos perdidos (empate: menos pontos ganhos)
        if (pedidos != null) {
            int pedidosMelhor = 0, ganhosPior = 0;
            for (PedidoTrucoResumo p : pedidos) {
                int ganhos = pontosGanhos(p), pedidosPontos = pontosPedidos(p), perdidos = pedidosPontos - ganhos;
                if (ganhos > 0 && (d.melhorPedido == null || ganhos > d.pontosGanhos
                        || (ganhos == d.pontosGanhos && pedidosPontos < pedidosMelhor))) {
                    d.melhorPedido = p;
                    d.pontosGanhos = ganhos;
                    pedidosMelhor = pedidosPontos;
                    d.pedidosGanhos = p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos;
                    d.pedidosTotal = p.Truco + p.Seis + p.Nove + p.Doze;
                }
                if (perdidos > 0 && (d.piorPedido == null || perdidos > d.pontosPerdidos
                        || (perdidos == d.pontosPerdidos && ganhos < ganhosPior))) {
                    d.piorPedido = p;
                    d.pontosPerdidos = perdidos;
                    ganhosPior = ganhos;
                    d.pedidosTotalPior = p.Truco + p.Seis + p.Nove + p.Doze;
                    d.pedidosPerdidos = d.pedidosTotalPior - (p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos);
                }
            }
        }

        //Rei do 11: mais quedas fechadas dando as cartas com 11 na mesa
        //(empate: menos mãos; persistindo, todos os empatados)
        if (maosDeOnze != null) {
            int menosMaos = 0;
            List<Map.Entry<Long, MaoDeOnzeUtil.Placar>> placares = new ArrayList<>(MaoDeOnzeUtil.reiDo11(maosDeOnze).entrySet());
            placares.sort(Map.Entry.comparingByKey());   //ordem estável dos nomes
            for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : placares) {
                MaoDeOnzeUtil.Placar p = e.getValue();
                if (p.ganhas == 0)
                    continue;
                int comparacao = d.reisDo11.isEmpty() ? 1 : p.ganhas != d.reiDo11Quedas
                        ? Integer.compare(p.ganhas, d.reiDo11Quedas)
                        : Integer.compare(menosMaos, p.total());
                if (comparacao > 0) {
                    d.reisDo11.clear();
                    d.reiDo11Quedas = p.ganhas;
                    menosMaos = p.total();
                }
                if (comparacao >= 0)
                    d.reisDo11.add(e.getKey());
            }
        }

        //viradas: quantas cada time fez e a maior (empate: a primeira)
        if (maos != null) {
            List<ViradasUtil.Queda> quedas = ViradasUtil.quedas(maos);
            for (ViradasUtil.Queda q : quedas) {
                if (!q.virada(desvantagemMinima))
                    continue;
                d.viradasPorTime.merge(q.TimeVencedorID, 1, Integer::sum);
                d.timesNasViradas.add(q.TimeVencedorID);
                d.timesNasViradas.add(q.TimePerdedorID);
            }
            d.maiorVirada = RecordesUtil.maiorVirada(quedas, desvantagemMinima);
        }

        //melhor saldo de quedas (empate: mais quedas ganhas; persistindo, todos os empatados)
        if (considerarQuedas) {
            for (PartidaJogador p : estatisticas) {
                if (p.SaldoQuedas() <= 0)
                    continue;
                PartidaJogador lider = d.melhoresSaldo.isEmpty() ? null : d.melhoresSaldo.get(0);
                int comparacao = lider == null ? 1 : p.SaldoQuedas() != lider.SaldoQuedas()
                        ? Integer.compare(p.SaldoQuedas(), lider.SaldoQuedas())
                        : Integer.compare(p.getQuedasGanhas(), lider.getQuedasGanhas());
                if (comparacao > 0)
                    d.melhoresSaldo.clear();
                if (comparacao >= 0)
                    d.melhoresSaldo.add(p);
            }
        }
        return d;
    }

    /** Pontos dos pedidos ganhos, com peso: truco 1, seis 2, nove 3, doze 4. */
    public static int pontosGanhos(PedidoTrucoResumo p) {
        return p.TrucoGanhos + 2 * p.SeisGanhos + 3 * p.NoveGanhos + 4 * p.DozeGanhos;
    }

    /** Pontos de todos os pedidos feitos, com o mesmo peso. */
    public static int pontosPedidos(PedidoTrucoResumo p) {
        return p.Truco + 2 * p.Seis + 3 * p.Nove + 4 * p.Doze;
    }

    /** Linhas de texto dos destaques ("• Melhor pé: ..."); vazia se não houver. */
    public List<String> linhas(Context context) {
        return linhas(context, false);
    }

    /**
     * @param comSelos troca o "•" do início pelo selo do destaque, o mesmo mostrado no card do jogador
     */
    public List<String> linhas(Context context, boolean comSelos) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        List<String> linhas = new ArrayList<>();
        if (melhorPe != null)
            linhas.add(selo(comSelos, SELO_PE, context.getString(R.string.compartilhar_destaque_maos,
                    nomeJogador(context, dbs, melhorPe.getJogadorID()), melhorPe.SaldoPontos())));
        if (piorPe != null)
            linhas.add(selo(comSelos, SELO_PIOR_PE, context.getString(R.string.compartilhar_destaque_pior_pe,
                    nomeJogador(context, dbs, piorPe.getJogadorID()), -piorPe.SaldoPontos())));
        if (melhorPedido != null)
            linhas.add(selo(comSelos, SELO_PEDIDOS, context.getString(R.string.compartilhar_destaque_pedidos,
                    nomeJogador(context, dbs, melhorPedido.JogadorID), pontosGanhos, pedidosGanhos, pedidosTotal)));
        if (piorPedido != null)
            linhas.add(selo(comSelos, SELO_PIOR_PEDIDOS, context.getString(R.string.compartilhar_destaque_pior_pedidos,
                    nomeJogador(context, dbs, piorPedido.JogadorID), pontosPerdidos, pedidosPerdidos, pedidosTotalPior)));
        if (!reisDo11.isEmpty())
            linhas.add(selo(comSelos, SELO_REI_DO_11, context.getString(R.string.compartilhar_destaque_rei_do_11,
                    nomes(context, dbs, reisDo11),
                    context.getResources().getQuantityString(R.plurals.qtde_quedas, reiDo11Quedas, reiDo11Quedas))));
        if (maiorVirada != null) {
            //times com mais viradas primeiro; dois times: "Novos 2 x 1 Velhos"
            List<Long> times = new ArrayList<>(timesNasViradas);
            times.sort((a, b) -> viradas(b) - viradas(a));
            String placar;
            if (times.size() == 2) {
                placar = context.getString(R.string.placar_times, nomeTime(context, dbs, times.get(0)), viradas(times.get(0)),
                        viradas(times.get(1)), nomeTime(context, dbs, times.get(1)));
            } else {
                List<String> partes = new ArrayList<>();
                for (long time : times)
                    partes.add(context.getString(R.string.viradas_time, nomeTime(context, dbs, time), viradas(time)));
                placar = String.join(context.getString(R.string.separador_ponto), partes);
            }
            linhas.add(selo(comSelos, SELO_VIRADA, context.getString(R.string.compartilhar_destaque_viradas, placar)));
            linhas.add(selo(comSelos, SELO_VIRADA, context.getString(R.string.compartilhar_destaque_maior_virada,
                    nomeTime(context, dbs, maiorVirada.TimeVencedorID), maiorVirada.vencedorNaDesvantagem,
                    maiorVirada.perdedorNaDesvantagem, maiorVirada.perdedorFinal, nomeJogador(context, dbs, maiorVirada.PeID))));
        }
        if (!melhoresSaldo.isEmpty()) {
            List<Long> ids = new ArrayList<>();
            for (PartidaJogador p : melhoresSaldo)
                ids.add(p.getJogadorID());
            linhas.add(selo(comSelos, SELO_QUEDAS, context.getString(R.string.compartilhar_destaque_quedas,
                    nomes(context, dbs, ids), melhoresSaldo.get(0).SaldoQuedas())));
        }
        return linhas;
    }

    /** Nomes dos empatados: "Ana", "Ana e Bia", "Ana, Bia e Caio". */
    private static String nomes(Context context, AppRoomDatabase dbs, List<Long> jogadores) {
        StringBuilder nomes = new StringBuilder();
        for (int i = 0; i < jogadores.size(); i++) {
            if (i > 0)
                nomes.append(context.getString(i == jogadores.size() - 1 ? R.string.retro_e : R.string.separador_nomes));
            nomes.append(nomeJogador(context, dbs, jogadores.get(i)));
        }
        return nomes.toString();
    }

    private int viradas(long timeID) {
        Integer qtde = viradasPorTime.get(timeID);
        return qtde == null ? 0 : qtde;
    }

    private static String nomeTime(Context context, AppRoomDatabase dbs, long timeID) {
        Time time = dbs.timeDAO().getTime(timeID);
        return time != null ? time.getNome() : context.getString(R.string.time_excluido);
    }

    private static String selo(boolean comSelos, String selo, String linha) {
        return comSelos && linha.startsWith("• ") ? selo + " " + linha.substring(2) : linha;
    }

    /** Selos do jogador (ex.: "👑 🎯"); vazio se ele não tiver destaque. */
    public String selos(long jogadorID) {
        StringBuilder s = new StringBuilder();
        if (melhorPe != null && melhorPe.getJogadorID() == jogadorID)
            s.append(SELO_PE).append(' ');
        if (piorPe != null && piorPe.getJogadorID() == jogadorID)
            s.append(SELO_PIOR_PE).append(' ');
        if (melhorPedido != null && melhorPedido.JogadorID == jogadorID)
            s.append(SELO_PEDIDOS).append(' ');
        if (piorPedido != null && piorPedido.JogadorID == jogadorID)
            s.append(SELO_PIOR_PEDIDOS).append(' ');
        if (reisDo11.contains(jogadorID))
            s.append(SELO_REI_DO_11).append(' ');
        for (PartidaJogador p : melhoresSaldo)
            if (p.getJogadorID() == jogadorID)
                s.append(SELO_QUEDAS).append(' ');
        if (maiorVirada != null && maiorVirada.PeID == jogadorID)
            s.append(SELO_VIRADA).append(' ');
        return s.toString().trim();
    }

    private static String nomeJogador(Context context, AppRoomDatabase dbs, long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return (jogador != null) ? jogador.getNome() : context.getString(R.string.jogador_excluido);
    }
}
