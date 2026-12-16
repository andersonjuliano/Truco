package br.com.aj.truco.util;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Destaques dos jogadores (mais mãos como pé, melhor nos pedidos, melhor saldo de quedas),
 * usados no Compartilhar placar e na tela de Estatística.
 */
public class DestaquesUtil {

    public static final String SELO_PE = "👑";
    public static final String SELO_PEDIDOS = "🎯";
    public static final String SELO_QUEDAS = "⬆";

    public PartidaJogador melhorPe;
    public PedidoTrucoResumo melhorPedido;
    public int pedidosGanhos, pedidosTotal;
    public PartidaJogador melhorSaldo;

    /**
     * @param considerarQuedas inclui o saldo de quedas (só faz sentido quando houve troca de
     *                         integrantes ou com várias partidas)
     */
    public static DestaquesUtil calcular(List<PartidaJogador> estatisticas, List<PedidoTrucoResumo> pedidos, boolean considerarQuedas) {
        DestaquesUtil d = new DestaquesUtil();
        if (estatisticas == null)
            estatisticas = new ArrayList<>();

        //mais mãos ganhas como pé (empate: menos derrotas)
        for (PartidaJogador p : estatisticas) {
            if (p.getVitoria() == 0)
                continue;
            if (d.melhorPe == null || p.getVitoria() > d.melhorPe.getVitoria()
                    || (p.getVitoria() == d.melhorPe.getVitoria() && p.getDerrota() < d.melhorPe.getDerrota()))
                d.melhorPe = p;
        }

        //mais pedidos ganhos (empate: menos pedidos feitos)
        if (pedidos != null) {
            for (PedidoTrucoResumo p : pedidos) {
                int ganhos = p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos;
                int total = p.Truco + p.Seis + p.Nove + p.Doze;
                if (ganhos == 0)
                    continue;
                if (d.melhorPedido == null || ganhos > d.pedidosGanhos || (ganhos == d.pedidosGanhos && total < d.pedidosTotal)) {
                    d.melhorPedido = p;
                    d.pedidosGanhos = ganhos;
                    d.pedidosTotal = total;
                }
            }
        }

        if (considerarQuedas) {
            for (PartidaJogador p : estatisticas) {
                if (d.melhorSaldo == null || p.SaldoQuedas() > d.melhorSaldo.SaldoQuedas())
                    d.melhorSaldo = p;
            }
            if (d.melhorSaldo != null && d.melhorSaldo.SaldoQuedas() <= 0)
                d.melhorSaldo = null;
        }
        return d;
    }

    /** Linhas de texto dos destaques ("• Melhor nos pedidos: ..."); vazia se não houver. */
    public List<String> linhas(Context context) {
        return linhas(context, false);
    }

    /**
     * @param comSelos troca o "•" do início pelo selo do destaque (👑 🎯 ⬆), o mesmo mostrado
     *                 no card do jogador
     */
    public List<String> linhas(Context context, boolean comSelos) {
        AppRoomDatabase dbs = AppRoomDatabase.getDatabase(context);
        List<String> linhas = new ArrayList<>();
        if (melhorPe != null)
            linhas.add(selo(comSelos, SELO_PE, context.getString(R.string.compartilhar_destaque_maos, nomeJogador(context, dbs, melhorPe.getJogadorID()), melhorPe.getVitoria())));
        if (melhorPedido != null)
            linhas.add(selo(comSelos, SELO_PEDIDOS, context.getString(R.string.compartilhar_destaque_pedidos, nomeJogador(context, dbs, melhorPedido.JogadorID), pedidosGanhos, pedidosTotal)));
        if (melhorSaldo != null)
            linhas.add(selo(comSelos, SELO_QUEDAS, context.getString(R.string.compartilhar_destaque_quedas, nomeJogador(context, dbs, melhorSaldo.getJogadorID()), melhorSaldo.SaldoQuedas())));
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
        if (melhorPedido != null && melhorPedido.JogadorID == jogadorID)
            s.append(SELO_PEDIDOS).append(' ');
        if (melhorSaldo != null && melhorSaldo.getJogadorID() == jogadorID)
            s.append(SELO_QUEDAS).append(' ');
        return s.toString().trim();
    }

    private static String nomeJogador(Context context, AppRoomDatabase dbs, long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return (jogador != null) ? jogador.getNome() : context.getString(R.string.jogador_excluido);
    }
}
