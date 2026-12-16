package br.com.aj.truco.util;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Destaques dos jogadores (melhor e pior pé, melhor e pior truqueiro, Rei do 11, melhor saldo
 * de quedas), usados no Compartilhar placar e na tela de Estatística.
 */
public class DestaquesUtil {

    public static final String SELO_PE = "👑";
    public static final String SELO_PIOR_PE = "🥶";
    public static final String SELO_PEDIDOS = "🎯";
    public static final String SELO_PIOR_PEDIDOS = "🐔";
    public static final String SELO_REI_DO_11 = "🤴";
    public static final String SELO_QUEDAS = "⬆";

    public PartidaJogador melhorPe;
    public PartidaJogador piorPe;
    //truqueiros: pontos com peso (truco 1, seis 2, nove 3, doze 4) e quantidades para o texto
    public PedidoTrucoResumo melhorPedido;
    public int pontosGanhos, pedidosGanhos, pedidosTotal;
    public PedidoTrucoResumo piorPedido;
    public int pontosPerdidos, pedidosPerdidos, pedidosTotalPior;
    public long reiDo11JogadorID;
    public int reiDo11Quedas;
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

        //Rei do 11: mais quedas fechadas dando as cartas com 11 na mesa (empate: menos mãos)
        if (maosDeOnze != null) {
            int menosMaos = 0;
            for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : MaoDeOnzeUtil.reiDo11(maosDeOnze).entrySet()) {
                MaoDeOnzeUtil.Placar p = e.getValue();
                if (p.ganhas > 0 && (p.ganhas > d.reiDo11Quedas || (p.ganhas == d.reiDo11Quedas && p.total() < menosMaos))) {
                    d.reiDo11JogadorID = e.getKey();
                    d.reiDo11Quedas = p.ganhas;
                    menosMaos = p.total();
                }
            }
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
        if (reiDo11Quedas > 0)
            linhas.add(selo(comSelos, SELO_REI_DO_11, context.getString(R.string.compartilhar_destaque_rei_do_11,
                    nomeJogador(context, dbs, reiDo11JogadorID),
                    context.getResources().getQuantityString(R.plurals.qtde_quedas, reiDo11Quedas, reiDo11Quedas))));
        if (!melhoresSaldo.isEmpty()) {
            StringBuilder nomes = new StringBuilder();
            for (int i = 0; i < melhoresSaldo.size(); i++) {
                if (i > 0)
                    nomes.append(context.getString(i == melhoresSaldo.size() - 1 ? R.string.retro_e : R.string.separador_nomes));
                nomes.append(nomeJogador(context, dbs, melhoresSaldo.get(i).getJogadorID()));
            }
            linhas.add(selo(comSelos, SELO_QUEDAS, context.getString(R.string.compartilhar_destaque_quedas,
                    nomes.toString(), melhoresSaldo.get(0).SaldoQuedas())));
        }
        return linhas;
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
        if (reiDo11Quedas > 0 && reiDo11JogadorID == jogadorID)
            s.append(SELO_REI_DO_11).append(' ');
        for (PartidaJogador p : melhoresSaldo)
            if (p.getJogadorID() == jogadorID)
                s.append(SELO_QUEDAS).append(' ');
        return s.toString().trim();
    }

    private static String nomeJogador(Context context, AppRoomDatabase dbs, long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return (jogador != null) ? jogador.getNome() : context.getString(R.string.jogador_excluido);
    }
}
