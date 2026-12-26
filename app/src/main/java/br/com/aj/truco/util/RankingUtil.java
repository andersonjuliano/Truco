package br.com.aj.truco.util;

import android.content.Context;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.aj.truco.R;
import br.com.aj.truco.classe.Corrida;
import br.com.aj.truco.classe.DuplaResumo;
import br.com.aj.truco.classe.PartidaJogadaJogador;
import br.com.aj.truco.classe.Jogador;
import br.com.aj.truco.classe.MaoDeOnze;
import br.com.aj.truco.classe.PartidaJogada;
import br.com.aj.truco.classe.PartidaJogador;
import br.com.aj.truco.classe.PedidoTrucoResumo;
import br.com.aj.truco.classe.QuedaFechada;
import br.com.aj.truco.classe.RankingJogador;
import br.com.aj.truco.classe.Time;
import br.com.aj.truco.dao.AppRoomDatabase;

/**
 * Cálculos do Ranking num período (partida atual, lista de partidas ou todas), usados pelo
 * Ranking e pela Retrospectiva. As listas saem sem ordem: use ordenar().
 */
public class RankingUtil {

    private final Context context;
    private final AppRoomDatabase dbs;
    private final long partidaAtualID;
    private final List<Long> partidas;
    //null = todas as partidas
    private final Set<Long> filtro;
    //cor do card: time atual (partida atual) ou o time em que o jogador mais jogou
    private final boolean usarTimeAtual;

    /** Resumo dos pedidos do último pedidos() (para o gráfico do Ranking). */
    public List<PedidoTrucoResumo> pedidosResumo;

    /**
     * @param partidaAtualID maior que 0: só esta partida
     * @param partidas       partidas do período (quando não é a partida atual); null = todas
     */
    public RankingUtil(Context context, AppRoomDatabase dbs, long partidaAtualID, List<Long> partidas) {
        this.context = context;
        this.dbs = dbs;
        this.partidaAtualID = partidaAtualID;
        this.partidas = partidaAtualID > 0 ? Collections.singletonList(partidaAtualID) : partidas;
        this.filtro = this.partidas == null ? null : new HashSet<>(this.partidas);
        this.usarTimeAtual = partidaAtualID > 0;
    }

    /** Maior valor primeiro; empate: maior desempate. */
    public static void ordenar(List<RankingJogador> ranking) {
        ranking.sort(Comparator.comparingInt((RankingJogador r) -> r.Valor).thenComparingInt(r -> r.Desempate).reversed());
    }

    private boolean noPeriodo(long partidaID) {
        return filtro == null || filtro.contains(partidaID);
    }

    private List<PartidaJogador> estatisticas() {
        if (partidaAtualID > 0)
            return dbs.partidaJogadorDAO().getEstatisticaByPartida(partidaAtualID);
        return partidas != null ? dbs.partidaJogadorDAO().getByPartidas(partidas) : dbs.partidaJogadorDAO().getAllConsolidado();
    }

    public List<RankingJogador> quedas() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (PartidaJogador p : estatisticas()) {
            if (p.getQuedasGanhas() + p.getQuedasPerdidas() == 0)
                continue;
            RankingJogador r = novoItem(p.getJogadorID());
            r.Valor = p.SaldoQuedas();
            r.Desempate = p.getQuedasGanhas();
            r.Detalhe = juntar(plural(R.plurals.qtde_ganhas, p.getQuedasGanhas()), plural(R.plurals.qtde_perdidas, p.getQuedasPerdidas()));
            ranking.add(r);
        }
        return ranking;
    }

    public List<RankingJogador> maos() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (PartidaJogador p : estatisticas()) {
            int total = p.getVitoria() + p.getDerrota();
            if (total == 0)
                continue;
            RankingJogador r = novoItem(p.getJogadorID());
            r.Percentual = true;
            r.Valor = Math.round(p.getVitoria() * 100f / total);
            r.Desempate = total;
            r.Detalhe = juntar(plural(R.plurals.qtde_vitorias, p.getVitoria()), plural(R.plurals.qtde_derrotas, p.getDerrota()));
            ranking.add(r);
        }
        return ranking;
    }

    public List<RankingJogador> pedidos() {
        pedidosResumo = partidaAtualID > 0
                ? dbs.pedidoTrucoDAO().getResumoByPartida(partidaAtualID)
                : partidas != null
                ? dbs.pedidoTrucoDAO().getResumoByPartidas(partidas)
                : dbs.pedidoTrucoDAO().getResumoTodos();
        List<RankingJogador> ranking = new ArrayList<>();
        for (PedidoTrucoResumo p : pedidosResumo) {
            int total = p.Truco + p.Seis + p.Nove + p.Doze;
            if (total == 0)
                continue;
            int ganhos = p.TrucoGanhos + p.SeisGanhos + p.NoveGanhos + p.DozeGanhos;
            RankingJogador r = novoItem(p.JogadorID);
            r.Percentual = true;
            r.Valor = Math.round(ganhos * 100f / total);
            r.Desempate = total;
            r.Detalhe = plural(R.plurals.qtde_ganhos, ganhos) + " " + plural(R.plurals.qtde_pedidos, total);
            ranking.add(r);
        }
        return ranking;
    }

    public List<RankingJogador> duplas() {
        //quedas pela dupla que estava junta na mesa (mãos antigas: pelo time gravado na partida)
        List<DuplaResumo> porPartida = new ArrayList<>();
        for (DuplaResumo d : dbs.partidaJogadorDAO().getDuplasPorPartida())
            if (noPeriodo(d.PartidaID))
                porPartida.add(d);
        List<PartidaJogadaJogador> mesa = partidaAtualID > 0
                ? dbs.partidaJogadaJogadorDAO().getByPartida(partidaAtualID)
                : dbs.partidaJogadaJogadorDAO().getAll();
        List<DuplaResumo> duplas = DuplasUtil.juntar(porPartida, quedasFechadas(), PartidaUtil.mesaPorMao(mesa));
        List<RankingJogador> ranking = new ArrayList<>();
        for (DuplaResumo d : duplas) {
            RankingJogador r = new RankingJogador();
            r.JogadorID = d.Jogador1ID;
            r.Jogador2ID = d.Jogador2ID;
            r.Nome = context.getString(R.string.ranking_dupla_nome, nomeJogador(d.Jogador1ID), nomeJogador(d.Jogador2ID));
            //cor só na partida atual: no histórico a dupla pode ter jogado por times diferentes
            r.Time = partidaAtualID > 0 && d.TimeID > 0 ? dbs.timeDAO().getTime(d.TimeID) : null;
            r.Valor = d.QuedasGanhas - d.QuedasPerdidas;
            r.Desempate = d.QuedasGanhas;
            r.Detalhe = juntar(juntar(plural(R.plurals.qtde_ganhas, d.QuedasGanhas), plural(R.plurals.qtde_perdidas, d.QuedasPerdidas)),
                    plural(R.plurals.qtde_partidas_juntos, d.Partidas));
            ranking.add(r);
        }
        return ranking;
    }

    /** Maior sequência de quedas ganhas seguidas (desempate: a atual). */
    public List<RankingJogador> sequencias() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, SequenciasUtil.Sequencia> e : SequenciasUtil.porJogador(quedasFechadas(), timesPorPartida()).entrySet()) {
            RankingJogador r = novoItem(e.getKey());
            r.Valor = e.getValue().maior;
            r.Desempate = e.getValue().atual;
            r.Contagem = true;
            r.Detalhe = context.getString(R.string.sequencia_detalhe,
                    plural(R.plurals.qtde_seguidas, e.getValue().maior), e.getValue().atual);
            ranking.add(r);
        }
        return ranking;
    }

    /** Percentual de mãos de onze ganhas com o time do jogador em 11 (desempate: total). */
    public List<RankingJogador> maoDeOnze() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : MaoDeOnzeUtil.porJogador(maosDeOnze(), timesPorPartida()).entrySet()) {
            MaoDeOnzeUtil.Placar p = e.getValue();
            RankingJogador r = novoItem(e.getKey());
            r.Percentual = true;
            r.Valor = Math.round(p.ganhas * 100f / p.total());
            r.Desempate = p.total();
            r.Detalhe = juntar(plural(R.plurals.qtde_ganhas, p.ganhas), plural(R.plurals.qtde_perdidas, p.perdidas));
            ranking.add(r);
        }
        return ranking;
    }

    /** Quedas que o time do pé fechou com algum time em 11 (desempate: menos tentativas). */
    public List<RankingJogador> reiDo11() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : MaoDeOnzeUtil.reiDo11(maosDeOnze()).entrySet()) {
            MaoDeOnzeUtil.Placar p = e.getValue();
            RankingJogador r = novoItem(e.getKey());
            r.Valor = p.ganhas;
            r.Desempate = -p.total();
            r.Contagem = true;
            r.Detalhe = context.getString(R.string.rei_do_11_detalhe,
                    plural(R.plurals.qtde_quedas, p.ganhas), plural(R.plurals.qtde_maos_de_onze_pe, p.total()));
            ranking.add(r);
        }
        return ranking;
    }

    /** 11 a 11 pelo pé: saldo das quedas decididas no 11 a 11 dando as cartas (desempate: ganhas). */
    public List<RankingJogador> onzeAOnze() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : MaoDeOnzeUtil.onzeAOnzePe(maosDeOnze()).entrySet()) {
            MaoDeOnzeUtil.Placar p = e.getValue();
            RankingJogador r = novoItem(e.getKey());
            r.Valor = p.ganhas - p.perdidas;
            r.Desempate = p.ganhas;
            r.Detalhe = context.getString(R.string.onze_a_onze_pe_detalhe,
                    juntar(plural(R.plurals.qtde_ganhas, p.ganhas), plural(R.plurals.qtde_perdidas, p.perdidas)));
            ranking.add(r);
        }
        return ranking;
    }

    /** Corridas do período (de pedido ou da mão de 11). */
    public List<Corrida> corridas() {
        List<Corrida> lista = new ArrayList<>();
        for (Corrida c : dbs.pedidoTrucoDAO().getCorridas())
            if (noPeriodo(c.PartidaID))
                lista.add(c);
        return lista;
    }

    /** Mesa de cada mão (para as corridas por jogador e o cara a cara). */
    public Map<Long, List<PartidaJogadaJogador>> mesaPorMao() {
        return PartidaUtil.mesaPorMao(partidaAtualID > 0
                ? dbs.partidaJogadaJogadorDAO().getByPartida(partidaAtualID)
                : dbs.partidaJogadaJogadorDAO().getAll());
    }

    /**
     * Corridas por jogador: quem mais fez o adversário correr dos pedidos dele (empate: quem
     * correu menos), com quantas vezes o time dele correu.
     */
    public List<RankingJogador> rankingCorridas() {
        Map<Long, Integer> fezCorrer = new HashMap<>();
        List<PedidoTrucoResumo> resumo = partidaAtualID > 0
                ? dbs.pedidoTrucoDAO().getResumoByPartida(partidaAtualID)
                : partidas != null
                ? dbs.pedidoTrucoDAO().getResumoByPartidas(partidas)
                : dbs.pedidoTrucoDAO().getResumoTodos();
        for (PedidoTrucoResumo p : resumo)
            if (p.Corridas > 0)
                fezCorrer.merge(p.JogadorID, p.Corridas, Integer::sum);
        Map<Long, Integer> correu = CorridasUtil.porJogador(corridas(), mesaPorMao(), timesPorPartida());

        Set<Long> jogadores = new HashSet<>(fezCorrer.keySet());
        jogadores.addAll(correu.keySet());
        List<RankingJogador> ranking = new ArrayList<>();
        for (long jogadorID : jogadores) {
            int fez = fezCorrer.getOrDefault(jogadorID, 0), correuVezes = correu.getOrDefault(jogadorID, 0);
            RankingJogador r = novoItem(jogadorID);
            r.Valor = fez;
            r.Desempate = -correuVezes;
            r.Contagem = true;
            r.Detalhe = context.getString(R.string.corridas_detalhe, fez, correuVezes);
            ranking.add(r);
        }
        return ranking;
    }

    /** Amigo da Onça: pontos perdidos pedindo com o parceiro no pé, com peso (empate: mais pedidos). */
    public List<RankingJogador> amigoDaOnca() {
        List<PedidoTrucoResumo> resumo = partidaAtualID > 0
                ? dbs.pedidoTrucoDAO().getResumoByPartida(partidaAtualID)
                : partidas != null
                ? dbs.pedidoTrucoDAO().getResumoByPartidas(partidas)
                : dbs.pedidoTrucoDAO().getResumoTodos();
        List<RankingJogador> ranking = new ArrayList<>();
        for (PedidoTrucoResumo p : resumo) {
            if (p.PontosPerdidosNoPeDoParceiro == 0)
                continue;
            RankingJogador r = novoItem(p.JogadorID);
            r.Valor = p.PontosPerdidosNoPeDoParceiro;
            r.Desempate = p.PerdidosNoPeDoParceiro;
            r.Contagem = true;
            r.Detalhe = context.getString(R.string.amigo_da_onca_detalhe, p.PontosPerdidosNoPeDoParceiro, p.PerdidosNoPeDoParceiro);
            ranking.add(r);
        }
        return ranking;
    }

    /** Corridas por time (Nome e cor do time; JogadorID = TimeID). */
    public List<RankingJogador> corridasTimes() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : CorridasUtil.porTime(corridas()).entrySet()) {
            Time time = dbs.timeDAO().getTime(e.getKey());
            RankingJogador r = new RankingJogador();
            r.JogadorID = e.getKey();
            r.Nome = time != null ? time.getNome() : context.getString(R.string.time_excluido);
            r.Time = time;
            r.Valor = e.getValue();
            r.Contagem = true;
            r.Detalhe = plural(R.plurals.qtde_corridas, e.getValue());
            ranking.add(r);
        }
        return ranking;
    }

    /** 11 a 11 por time: quedas ganhas e perdidas (Nome e cor do time; JogadorID = TimeID). */
    public List<RankingJogador> onzeAOnzeTimes() {
        List<RankingJogador> ranking = new ArrayList<>();
        for (Map.Entry<Long, MaoDeOnzeUtil.Placar> e : MaoDeOnzeUtil.onzeAOnzeTimes(maosDeOnze()).entrySet()) {
            MaoDeOnzeUtil.Placar p = e.getValue();
            Time time = dbs.timeDAO().getTime(e.getKey());
            RankingJogador r = new RankingJogador();
            r.JogadorID = e.getKey();
            r.Nome = time != null ? time.getNome() : context.getString(R.string.time_excluido);
            r.Time = time;
            r.Valor = p.ganhas;
            r.Desempate = -p.perdidas;
            r.Contagem = true;
            r.Detalhe = juntar(plural(R.plurals.qtde_ganhas, p.ganhas), plural(R.plurals.qtde_perdidas, p.perdidas));
            ranking.add(r);
        }
        return ranking;
    }

    /** Quedas fechadas do período, em ordem. */
    public List<QuedaFechada> quedasFechadas() {
        List<QuedaFechada> quedas = new ArrayList<>();
        for (QuedaFechada q : dbs.partidaJogadaDAO().getQuedasFechadas())
            if (noPeriodo(q.PartidaID))
                quedas.add(q);
        return quedas;
    }

    /** Mãos com algum time em 11 no período, em ordem. */
    public List<MaoDeOnze> maosDeOnze() {
        List<MaoDeOnze> maos = new ArrayList<>();
        for (MaoDeOnze m : dbs.partidaJogadaDAO().getMaosDeOnze())
            if (noPeriodo(m.PartidaID))
                maos.add(m);
        return maos;
    }

    /** Time de cada jogador por partida: o gravado na partida; nas antigas, o time com que foi pé. */
    public Map<Long, Map<Long, Long>> timesPorPartida() {
        Map<Long, Map<Long, Long>> timesPorPartida = new HashMap<>();
        for (PartidaJogada mao : dbs.partidaJogadaDAO().getAll())
            if (mao.getTimeID() != null && mao.getTimeID() > 0 && noPeriodo(mao.getPartidaID()))
                timesPorPartida.computeIfAbsent(mao.getPartidaID(), k -> new HashMap<>())
                        .put(mao.getJogadorID(), mao.getTimeID());
        for (PartidaJogador p : dbs.partidaJogadorDAO().getAll())
            if (p.getTimeJogadorID() > 0 && noPeriodo(p.getPartidaID()))
                timesPorPartida.computeIfAbsent(p.getPartidaID(), k -> new HashMap<>())
                        .put(p.getJogadorID(), p.getTimeJogadorID());
        return timesPorPartida;
    }

    private RankingJogador novoItem(long jogadorID) {
        RankingJogador r = new RankingJogador();
        r.JogadorID = jogadorID;
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        if (jogador != null) {
            r.Nome = jogador.getNome();
            long timeID = usarTimeAtual ? jogador.getTimeID() : dbs.partidaJogadorDAO().getTimeMaisFrequente(jogadorID);
            r.Time = timeID > 0 ? dbs.timeDAO().getTime(timeID) : null;
        } else {
            r.Nome = context.getString(R.string.jogador_excluido);
        }
        return r;
    }

    public String nomeJogador(long jogadorID) {
        Jogador jogador = dbs.jogadorDAO().getJogador(jogadorID);
        return jogador != null ? jogador.getNome() : context.getString(R.string.jogador_excluido);
    }

    private String plural(int idPlural, int quantidade) {
        return context.getResources().getQuantityString(idPlural, quantidade, quantidade);
    }

    private String juntar(String parte1, String parte2) {
        return parte1 + context.getString(R.string.ranking_separador) + parte2;
    }
}
